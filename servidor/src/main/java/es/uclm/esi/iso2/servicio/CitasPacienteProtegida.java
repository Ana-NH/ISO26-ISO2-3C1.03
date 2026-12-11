package es.uclm.esi.iso2.servicio;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.CodigoErrorAccesoCitas;
import es.uclm.esi.iso2.contratos.ErrorAccesoCitas;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.controlador.CitasPacienteAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.servicio.PoliticaAutorizacion.DecisionAdmision;
import es.uclm.esi.iso2.servicio.PoliticaAutorizacion.Motivo;
import es.uclm.esi.iso2.servicio.DespachoProtegido.Enlace;

final class CitasPacienteProtegida implements CitasPaciente {
    private final Operaciones operaciones;
    private final String referencia;

    CitasPacienteProtegida(Operaciones operaciones, String referencia) {
        this.operaciones = operaciones;
        this.referencia = referencia;
    }

    @Override
    public List<CitaPacienteDto> consultarCitas() {
        return operaciones.consultar.ejecutar(referencia, null);
    }

    @Override
    public boolean confirmarCita(String idCita) {
        return operaciones.confirmar.ejecutar(referencia, idCita);
    }

    @Override
    public boolean solicitarCambioCita(String idCita, String motivo) {
        return operaciones.solicitarCambio.ejecutar(referencia, new Cambio(idCita, motivo));
    }

    @Override
    public boolean cancelarCita(String idCita) {
        return operaciones.cancelar.ejecutar(referencia, idCita);
    }

    static final class Operaciones {
        private final GestionCitasPaciente servicio;
        private final ServicioSesiones sesiones;
        private final RegistradorAuditoria auditoria;
        private final Clock relojAuditoria;
        private final Enlace<Void, List<CitaPacienteDto>> consultar;
        private final Enlace<String, Boolean> confirmar;
        private final Enlace<Cambio, Boolean> solicitarCambio;
        private final Enlace<String, Boolean> cancelar;

        Operaciones(GestionCitasPaciente servicio, ServicioSesiones sesiones, DespachoProtegido despacho) {
            this(servicio, sesiones, despacho, null, null);
        }

        Operaciones(GestionCitasPaciente servicio, ServicioSesiones sesiones, DespachoProtegido despacho,
                RegistradorAuditoria auditoria, Clock relojAuditoria) {
            this.servicio = servicio;
            this.sesiones = sesiones;
            this.auditoria = auditoria;
            this.relojAuditoria = relojAuditoria;
            consultar = enlazar(despacho, RutaProtegida.CONSULTAR_CITAS, (citas, nada) -> citas.consultarCitas());
            confirmar = enlazar(despacho, RutaProtegida.CONFIRMAR_CITA, CitasPaciente::confirmarCita);
            solicitarCambio = enlazar(despacho, RutaProtegida.SOLICITAR_CAMBIO_CITA,
                    (citas, cambio) -> citas.solicitarCambioCita(cambio.idCita(), cambio.motivo()));
            cancelar = enlazar(despacho, RutaProtegida.CANCELAR_CITA, CitasPaciente::cancelarCita);
        }

        private <A, R> Enlace<A, R> enlazar(
                DespachoProtegido despacho, RutaProtegida ruta, BiFunction<CitasPaciente, A, R> operacion) {
            if (auditoria == null) {
                return despacho.vincular(ruta, (referencia, vinculada, argumento) -> operacion.apply(
                        delegado(sesiones.admitir(referencia, vinculada.rol(), vinculada.permisos())), argumento));
            }
            return despacho.vincular(ruta, (referencia, vinculada, argumento) ->
                    ejecutarAuditada(referencia, vinculada, argumento, operacion));
        }

        private <A, R> R ejecutarAuditada(String referencia, RutaProtegida ruta, A argumento,
                BiFunction<CitasPaciente, A, R> operacion) {
            var observada = new AtomicReference<DecisionAdmision>();
            boolean negocioInvocado = false;
            R respuesta;
            try {
                var decision = sesiones.admitirAuditada(referencia, ruta.rol(), ruta.permisos(), observada::set);
                var citas = delegado(decision);
                negocioInvocado = true;
                respuesta = operacion.apply(citas, argumento);
            } catch (RuntimeException fallo) {
                registrar(ruta, observada.get(), argumento, null, fallo, negocioInvocado);
                throw fallo;
            }
            registrar(ruta, observada.get(), argumento, respuesta, null, true);
            return respuesta;
        }

        private void registrar(RutaProtegida ruta, DecisionAdmision decision, Object argumento, Object respuesta,
                RuntimeException fallo, boolean negocioInvocado) {
            auditoria.registrar(() -> {
                var operacion = switch (ruta) {
                    case CONSULTAR_CITAS -> OperacionAuditoria.CU01_CONSULTAR_CITAS;
                    case CONFIRMAR_CITA -> OperacionAuditoria.CU01_CONFIRMAR_CITA;
                    case SOLICITAR_CAMBIO_CITA -> OperacionAuditoria.CU01_SOLICITAR_CAMBIO_CITA;
                    case CANCELAR_CITA -> OperacionAuditoria.CU01_CANCELAR_CITA;
                    default -> throw new IllegalArgumentException("Ruta ajena a la auditoría de citas.");
                };
                var actor = decision == null ? null : decision.actorAuditoria();
                boolean consulta = ruta == RutaProtegida.CONSULTAR_CITAS;
                ResultadoAuditoria resultado;
                CertezaEfectoAuditoria certeza;
                MotivoAuditoria motivo = null;
                if (fallo == null) {
                    boolean sinCambio = Boolean.FALSE.equals(respuesta);
                    resultado = sinCambio ? ResultadoAuditoria.SIN_CAMBIO : ResultadoAuditoria.EXITO;
                    certeza = consulta ? CertezaEfectoAuditoria.NO_APLICA
                            : sinCambio ? CertezaEfectoAuditoria.SIN_EFECTO : CertezaEfectoAuditoria.CONFIRMADO;
                    motivo = sinCambio ? MotivoAuditoria.CAUSA_NO_DETERMINADA : null;
                } else if (fallo instanceof ErrorAccesoCitas) {
                    resultado = ResultadoAuditoria.RECHAZO;
                    certeza = consulta ? CertezaEfectoAuditoria.NO_APLICA : CertezaEfectoAuditoria.SIN_EFECTO;
                    motivo = MotivoAuditoria.ACCESO_DENEGADO;
                } else if (!consulta && negocioInvocado && fallo instanceof IllegalArgumentException
                        && entradaInvalida(argumento)) {
                    resultado = ResultadoAuditoria.RECHAZO;
                    certeza = CertezaEfectoAuditoria.SIN_EFECTO;
                    motivo = MotivoAuditoria.ENTRADA_INVALIDA;
                } else {
                    resultado = ResultadoAuditoria.FALLO;
                    certeza = consulta ? CertezaEfectoAuditoria.NO_APLICA
                            : negocioInvocado ? CertezaEfectoAuditoria.INCIERTO : CertezaEfectoAuditoria.SIN_EFECTO;
                    motivo = MotivoAuditoria.FALLO_TECNICO;
                }
                return new HechoAuditoria(relojAuditoria.instant(), operacion,
                        actor == null ? OrigenAuditoria.DESCONOCIDO : OrigenAuditoria.USUARIO,
                        actor == null ? null : actor.idUsuario(), actor == null ? null : actor.rol(),
                        TipoObjetoAuditoria.CITA, null, null, resultado, certeza, motivo);
            });
        }

        private static boolean entradaInvalida(Object argumento) {
            if (argumento instanceof Cambio cambio) {
                return vacio(cambio.idCita()) || vacio(cambio.motivo());
            }
            return vacio((String) argumento);
        }

        private static boolean vacio(String valor) {
            return valor == null || valor.isBlank();
        }

        private CitasPaciente delegado(DecisionAdmision decision) {
            if (!decision.admitida() || decision.dniPaciente() == null) {
                throw new ErrorAccesoCitas(decision.motivo() == Motivo.SESION_INVALIDA
                        ? CodigoErrorAccesoCitas.SESION_INVALIDA : CodigoErrorAccesoCitas.ACCESO_DENEGADO);
            }
            // El delegado solo vive durante esta llamada y utiliza el principal ya admitido.
            var principal = new Principal(decision.dniPaciente(), decision.principal().rol());
            return new CitasPacienteAdaptador(servicio, () -> Optional.of(principal));
        }
    }

    private record Cambio(String idCita, String motivo) {
    }
}

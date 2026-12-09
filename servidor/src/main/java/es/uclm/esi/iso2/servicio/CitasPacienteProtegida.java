package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.CodigoErrorAccesoCitas;
import es.uclm.esi.iso2.contratos.ErrorAccesoCitas;
import es.uclm.esi.iso2.controlador.CitasPacienteAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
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
        private final Enlace<Void, List<CitaPacienteDto>> consultar;
        private final Enlace<String, Boolean> confirmar;
        private final Enlace<Cambio, Boolean> solicitarCambio;
        private final Enlace<String, Boolean> cancelar;

        Operaciones(GestionCitasPaciente servicio, ServicioSesiones sesiones, DespachoProtegido despacho) {
            this.servicio = servicio;
            this.sesiones = sesiones;
            consultar = enlazar(despacho, RutaProtegida.CONSULTAR_CITAS, (citas, nada) -> citas.consultarCitas());
            confirmar = enlazar(despacho, RutaProtegida.CONFIRMAR_CITA, CitasPaciente::confirmarCita);
            solicitarCambio = enlazar(despacho, RutaProtegida.SOLICITAR_CAMBIO_CITA,
                    (citas, cambio) -> citas.solicitarCambioCita(cambio.idCita(), cambio.motivo()));
            cancelar = enlazar(despacho, RutaProtegida.CANCELAR_CITA, CitasPaciente::cancelarCita);
        }

        private <A, R> Enlace<A, R> enlazar(
                DespachoProtegido despacho, RutaProtegida ruta, BiFunction<CitasPaciente, A, R> operacion) {
            return despacho.vincular(ruta, (referencia, vinculada, argumento) ->
                    operacion.apply(admitir(referencia, vinculada), argumento));
        }

        private CitasPaciente admitir(String referencia, RutaProtegida ruta) {
            var decision = sesiones.admitir(referencia, ruta.rol(), ruta.permisos());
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

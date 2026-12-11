package es.uclm.esi.iso2.controlador;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.DatosPrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.PrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.servicio.RegistradorAuditoria;
import es.uclm.esi.iso2.servicio.ServicioSeguimientoPeriodico;
import es.uclm.esi.iso2.servicio.ServicioSeguimientoPeriodico.FaseRegistro;
import es.uclm.esi.iso2.servicio.ServicioSesiones;
import es.uclm.esi.iso2.servicio.ServicioSesiones.AdmisionMedicaAuditada;

public final class PrescripcionSeguimientoAdaptador implements GestionSeguimientoPeriodico {

    private final ServicioSeguimientoPeriodico servicio;
    private final IdentidadMedico identidadMedico;
    private final ServicioSesiones sesiones;
    private final ResolutorIdentidadProfesional resolutor;
    private final String referencia;
    private final RegistradorAuditoria auditoria;
    private final Clock relojAuditoria;

    public PrescripcionSeguimientoAdaptador(ServicioSeguimientoPeriodico servicio, IdentidadMedico identidadMedico) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.identidadMedico = Objects.requireNonNull(identidadMedico, "identidadMedico no puede ser nula");
        this.sesiones = null;
        this.resolutor = null;
        this.referencia = null;
        this.auditoria = null;
        this.relojAuditoria = null;
    }

    public PrescripcionSeguimientoAdaptador(ServicioSeguimientoPeriodico servicio, ServicioSesiones sesiones,
            ResolutorIdentidadProfesional resolutor, String referencia, RegistradorAuditoria auditoria,
            Clock relojAuditoria) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.identidadMedico = null;
        this.sesiones = Objects.requireNonNull(sesiones);
        this.resolutor = Objects.requireNonNull(resolutor);
        this.referencia = referencia;
        this.auditoria = Objects.requireNonNull(auditoria);
        this.relojAuditoria = Objects.requireNonNull(relojAuditoria);
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException si faltan los datos o el servidor rechaza la prescripción
     * @throws SecurityException si falta una identidad médica autorizada
     */
    @Override
    public PrescripcionSeguimientoDto prescribirSeguimientoPeriodico(DatosPrescripcionSeguimientoDto datos) {
        if (auditoria != null) {
            return prescribirAuditada(datos);
        }
        validarDatos(datos);
        return registrarPlan(datos, exigirIdentidadMedica(), null);
    }

    private static void validarDatos(DatosPrescripcionSeguimientoDto datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la prescripción son obligatorios.");
        }
    }

    private PrescripcionSeguimientoDto registrarPlan(DatosPrescripcionSeguimientoDto datos, String idMedico,
            Consumer<FaseRegistro> observar) {
        PrioridadDto prioridadDto = datos.prioridad();
        Prioridad prioridad = prioridadDto == null ? null : Prioridad.valueOf(prioridadDto.name());
        UnidadPeriodicidadDto unidadDto = datos.unidad();
        UnidadPeriodicidad unidad = unidadDto == null ? null : UnidadPeriodicidad.valueOf(unidadDto.name());

        var prescripcion = servicio.registrarPrescripcion(datos.dniPaciente(), idMedico, datos.codigoTipoPrueba(),
                datos.indicacionClinica(), datos.justificacion(), prioridad, datos.fechaInicio(),
                datos.intervalo(), unidad, datos.numeroPruebas(), observar);
        return new PrescripcionSeguimientoDto(prescripcion.getIdPrescripcion());
    }

    private PrescripcionSeguimientoDto prescribirAuditada(DatosPrescripcionSeguimientoDto datos) {
        var observada = new AtomicReference<AdmisionMedicaAuditada>();
        var fase = new AtomicReference<FaseRegistro>();
        boolean accesoDenegado = false;
        PrescripcionSeguimientoDto respuesta;
        try {
            validarDatos(datos);
            var profesional = resolverMedicoAuditado(observada::set);
            if (profesional.isEmpty()) {
                accesoDenegado = true;
                throw new SecurityException("Se requiere una identidad médica autorizada.");
            }
            respuesta = registrarPlan(datos, profesional.orElseThrow(), fase::set);
        } catch (RuntimeException fallo) {
            registrarAuditoria(observada.get(), null, fallo, datos == null, accesoDenegado, fase.get());
            throw fallo;
        }
        registrarAuditoria(observada.get(), respuesta, null, false, false, fase.get());
        return respuesta;
    }

    private Optional<String> resolverMedicoAuditado(Consumer<AdmisionMedicaAuditada> observar) {
        try {
            var admision = sesiones.admitirMedicoAuditado(referencia, observar);
            return Optional.ofNullable(admision.medico())
                    .flatMap(medico -> resolutor.resolverIdMedicoAutorizado(medico.loginCanonico()))
                    .filter(id -> !id.isBlank());
        } catch (IllegalStateException fallo) {
            throw new SecurityException("Se requiere una identidad médica autorizada.", fallo);
        }
    }

    private void registrarAuditoria(AdmisionMedicaAuditada admision, PrescripcionSeguimientoDto respuesta,
            RuntimeException fallo, boolean datosAusentes, boolean accesoDenegado, FaseRegistro fase) {
        auditoria.registrar(() -> {
            String actor = admision == null ? null : admision.idActor();
            ResultadoAuditoria resultado = ResultadoAuditoria.EXITO;
            CertezaEfectoAuditoria certeza = CertezaEfectoAuditoria.CONFIRMADO;
            MotivoAuditoria motivo = null;
            if (fallo != null) {
                certeza = fase == FaseRegistro.ESCRITURA_INICIADA
                        ? CertezaEfectoAuditoria.INCIERTO : CertezaEfectoAuditoria.SIN_EFECTO;
                if (accesoDenegado) {
                    resultado = ResultadoAuditoria.RECHAZO;
                    motivo = MotivoAuditoria.ACCESO_DENEGADO;
                } else if (datosAusentes || fase == FaseRegistro.VALIDACION_RECHAZADA) {
                    resultado = ResultadoAuditoria.RECHAZO;
                    motivo = MotivoAuditoria.ENTRADA_INVALIDA;
                } else {
                    resultado = ResultadoAuditoria.FALLO;
                    motivo = MotivoAuditoria.FALLO_TECNICO;
                }
            }
            var instante = relojAuditoria.instant();
            String idPrescripcion = respuesta == null ? null : respuesta.idPrescripcion();
            return new HechoAuditoria(instante, OperacionAuditoria.CU07_PRESCRIBIR,
                    actor == null ? OrigenAuditoria.DESCONOCIDO : OrigenAuditoria.USUARIO,
                    actor, actor == null ? null : admision.rolActor(), TipoObjetoAuditoria.PRESCRIPCION,
                    HechoAuditoria.esIdentificadorInternoValido(idPrescripcion) ? idPrescripcion : null,
                    null, resultado, certeza, motivo);
        });
    }

    private String exigirIdentidadMedica() {
        try {
            return identidadMedico.obtenerIdMedicoAutenticado()
                    .filter(id -> !id.isBlank())
                    .orElseThrow(() -> new SecurityException("Se requiere una identidad médica autorizada."));
        } catch (IllegalStateException ex) {
            throw new SecurityException("Se requiere una identidad médica autorizada.", ex);
        }
    }
}

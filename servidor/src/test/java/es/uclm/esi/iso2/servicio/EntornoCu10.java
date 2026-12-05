package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;
import java.time.*;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.controlador.GestionRealizacionPruebasAdaptador;
import es.uclm.esi.iso2.integracion.*;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

final class EntornoCu10 {
    static final String MEDICO = "MED-101";
    static final String OTRO_MEDICO = "MED-202";
    static final String DNI_MEDICO = "DNI-M1";
    static final String DNI_OTRO_MEDICO = "DNI-M2";
    static final String PACIENTE = "PAC-101";
    static final String OTRO_PACIENTE = "PAC-202";
    static final String TIPO = "TIPO-SINTETICO";
    static final String DESCRIPCION = "Descripción sintética";
    static final String CITA = "C1";
    static final String SOLICITUD = "S1";
    static final String HUECO = "H1";
    static final LocalDateTime FECHA = LocalDateTime.parse("2026-02-10T10:00");
    static final Instant INSTANTE = Instant.parse("2026-02-10T09:00:00Z");
    static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    static final Duration INACTIVIDAD = Duration.ofMinutes(30);
    static final Duration VIDA = Duration.ofHours(8);
    static final TipoPruebaCatalogo METADATOS = new TipoPruebaCatalogo(ModalidadPrueba.TAC, DESCRIPCION);
    static final ResolutorIdentidadRealizacion IDENTIDADES = dni -> switch (dni) {
        case DNI_MEDICO -> Optional.of(MEDICO);
        case DNI_OTRO_MEDICO -> Optional.of(OTRO_MEDICO);
        default -> Optional.empty();
    };
    static final AutenticacionSSO SSO = (dni, clave) -> "prueba".equals(clave) ? switch (dni) {
        case DNI_MEDICO, DNI_OTRO_MEDICO -> Rol.MEDICO;
        case PACIENTE, OTRO_PACIENTE -> Rol.PACIENTE;
        case "ADM" -> Rol.ADMINISTRATIVO;
        case "ROOT" -> Rol.ADMINISTRADOR;
        default -> null;
    } : null;

    final AtomicInteger escrituras = new AtomicInteger();
    final Reloj reloj = new Reloj();
    final AtomicLong nanos = new AtomicLong();
    final ServicioSesiones sesiones = new ServicioSesiones(SSO, Clock.fixed(INSTANTE, ZoneOffset.UTC),
            nanos::get, new SecureRandom(), INACTIVIDAD, VIDA);
    Intervencion intervencion = (punto, despues) -> { };
    CatalogoTiposPrueba catalogo = EntornoCu10::tipo;
    final AtomicInteger consultasCatalogo = new AtomicInteger();

    final RepositorioPacientes pacientes = new RepositorioPacientes() {
        @Override public void guardar(Paciente paciente) {
            escrituras.incrementAndGet();
            super.guardar(paciente);
        }
    };
    final RepositorioCitas citas = new RepositorioCitas() {
        @Override public synchronized void guardar(Cita cita) {
            escritura(Punto.CITA, () -> super.guardar(cita));
        }
    };
    final RepositorioSolicitudesEnMemoria solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, TIPO::equals) {
        @Override public synchronized void actualizar(SolicitudPrueba solicitud) {
            escritura(Punto.SOLICITUD, () -> super.actualizar(solicitud));
        }
    };
    final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos() {
        @Override public synchronized void guardar(HuecoAgenda hueco) {
            escrituras.incrementAndGet();
            super.guardar(hueco);
        }
    };
    final RepositorioPruebasRealizadas realizaciones = new RepositorioPruebasRealizadas() {
        @Override public synchronized void insertar(PruebaRealizada prueba) {
            escritura(Punto.REALIZACION, () -> super.insertar(prueba));
        }
    };
    final OperacionesCitas operaciones = new OperacionesCitas(citas, solicitudes, agendas);
    final GestionCitasAdministrativoImpl administrativa = new GestionCitasAdministrativoImpl(operaciones, pacientes);
    final GestionPacientesAdministrativoImpl gestionPacientes = new GestionPacientesAdministrativoImpl(pacientes);
    final ServicioRealizacionPruebas servicio = new ServicioRealizacionPruebas(operaciones, realizaciones, codigo -> {
        consultasCatalogo.incrementAndGet();
        assertEquals(TIPO, codigo);
        return catalogo.buscarPorCodigo(codigo);
    }, reloj);

    EntornoCu10() {
        alta(PACIENTE);
        alta(OTRO_PACIENTE);
    }

    static Optional<TipoPruebaCatalogo> tipo(String codigo) {
        return TIPO.equals(codigo) ? Optional.of(METADATOS) : Optional.empty();
    }

    private void alta(String dni) {
        gestionPacientes.darAltaPaciente(dni, "Nombre", "Prueba", LocalDate.of(1990, 1, 1),
                "600000001", "cu10@example.test");
    }

    void base(EstadoCita estado, LocalDateTime fecha) {
        preparar(CITA, SOLICITUD, HUECO, PACIENTE, MEDICO, estado, fecha);
    }

    void preparar(String idCita, String idSolicitud, String idHueco, String dni, String medico,
            EstadoCita estado, LocalDateTime fecha) {
        guardarSolicitud(idSolicitud, dni, TIPO, SolicitudPrueba.CITADA);
        guardarHueco(idHueco, medico, fecha, EstadoHueco.OCUPADO, idCita);
        guardarCita(idCita, idSolicitud, idHueco, dni, estado, fecha);
    }

    void guardarCita(String id, String solicitud, String hueco, String dni, EstadoCita estado, LocalDateTime fecha) {
        var cita = new Cita(id, dni, fecha, TIPO, solicitud, hueco);
        cita.setEstado(estado);
        citas.guardar(cita);
    }

    void guardarSolicitud(String id, String dni, String codigo, String estado) {
        var anterior = solicitudes.buscarPorId(id);
        var solicitud = new SolicitudPrueba(id, dni, OTRO_MEDICO, codigo,
                "Indicación sintética", "Justificación sintética", Prioridad.ORDINARIO);
        solicitud.setEstado(estado);
        if (anterior == null) {
            solicitudes.guardar(solicitud);
        } else {
            solicitudes.actualizar(solicitud);
        }
    }

    void guardarHueco(String id, String medico, LocalDateTime fecha, EstadoHueco estado, String cita) {
        var hueco = new HuecoAgenda(id, medico, fecha.toLocalDate(), fecha.toLocalTime(),
                fecha.toLocalTime().plusMinutes(15));
        hueco.setEstado(estado);
        hueco.setIdCitaAsociada(cita);
        agendas.guardar(hueco);
    }

    PruebaRealizada registrar(String incidencias) {
        var cita = citas.buscarPorId(CITA);
        return servicio.registrarRealizacion(MEDICO, CITA, HUECO, cita.getFecha(), incidencias);
    }

    static String referencia(ServicioSesiones sesiones, String dni) {
        return sesiones.abrirSesion(dni, "prueba").orElseThrow().referencia();
    }

    GestionRealizacionPruebas contrato(String referencia, ResolutorIdentidadRealizacion resolutor) {
        return new GestionRealizacionPruebasAdaptador(servicio, sesiones, resolutor, referencia);
    }

    static DatosRealizacionPruebaDto seleccion() {
        return new DatosRealizacionPruebaDto(CITA, HUECO, FECHA, null);
    }

    static PruebaRealizada prueba(String id, String cita, String dni) {
        return PruebaRealizada.registrar(id, dni, METADATOS.modalidad(), DESCRIPCION, FECHA,
                cita, SOLICITUD, MEDICO, TIPO, null);
    }

    record EstadoNegocio(List<Object> cita, List<Object> solicitud, List<Object> hueco,
            List<Object> paciente, List<Object> realizacion) { }

    EstadoNegocio estado() {
        return estado(CITA, SOLICITUD, HUECO, PACIENTE);
    }

    EstadoNegocio estado(String idCita, String idSolicitud, String idHueco, String dni) {
        var c = citas.buscarPorId(idCita);
        var s = solicitudes.buscarPorId(idSolicitud);
        var h = agendas.buscarPorId(idHueco);
        var p = pacientes.buscarPorDni(dni);
        return new EstadoNegocio(
                c == null ? null : campos(c.getIdCita(), c.getDniPaciente(), c.getFecha(), c.getTipoPrueba(),
                        c.getIdSolicitud(), c.getIdHueco(), c.getEstado(), c.getMotivoCambioPendiente()),
                s == null ? null : campos(s.getIdSolicitud(), s.getDniPaciente(), s.getIdMedico(),
                        s.getCodigoTipoPrueba(), s.getIndicacionClinica(), s.getJustificacion(), s.getPrioridad(),
                        s.getFechaSolicitud(), s.getEstado()),
                h == null ? null : campos(h.getIdHueco(), h.getIdMedico(), h.getFecha(), h.getHoraInicio(),
                        h.getHoraFin(), h.getEstado(), h.getIdCitaAsociada()),
                p == null ? null : campos(p.getDni(), p.getNombre(), p.getApellidos(), p.getFechaNacimiento(),
                        p.getTelefono(), p.getEmail(), p.isActivo()),
                realizaciones.buscarPorCita(idCita).map(EntornoCu10::camposRealizacion).orElse(null));
    }

    static List<Object> camposRealizacion(PruebaRealizada p) {
        return campos(p.getIdPrueba(), p.getDniPaciente(), p.getModalidad(), p.getDescripcion(),
                p.getFechaRealizacion(), p.isInformeDisponible(), p.getIdCita(), p.getIdSolicitud(),
                p.getIdMedico(), p.getCodigoTipoPrueba(), p.getDescripcionIncidencias());
    }

    static List<Object> campos(Object... campos) {
        return Arrays.asList(campos);
    }

    void comprobarRegistro(EstadoNegocio anterior, RegistroRealizacionDto dto, LocalDateTime fecha, String incidencia) {
        var actual = estado();
        assertNotNull(dto.idPrueba());
        assertFalse(dto.idPrueba().isBlank());
        assertEquals(fecha, dto.fechaRealizacion());
        assertEquals(campos(dto.idPrueba(), PACIENTE, METADATOS.modalidad(), DESCRIPCION, fecha, false,
                CITA, SOLICITUD, MEDICO, TIPO, incidencia), actual.realizacion());
        assertEquals(actual.realizacion(), camposRealizacion(realizaciones.buscarPorId(dto.idPrueba()).orElseThrow()));
        assertEquals(1, realizaciones.consultarPorPaciente(PACIENTE).size());
        var cita = new java.util.ArrayList<>(anterior.cita());
        var solicitud = new java.util.ArrayList<>(anterior.solicitud());
        cita.set(6, EstadoCita.REALIZADA);
        solicitud.set(8, SolicitudPrueba.REALIZADA);
        assertEquals(cita, actual.cita());
        assertEquals(solicitud, actual.solicitud());
        assertEquals(anterior.hueco(), actual.hueco());
        assertEquals(anterior.paciente(), actual.paciente());
    }

    <T extends Throwable> T rechazar(Class<T> tipo, org.junit.jupiter.api.function.Executable accion) {
        var anterior = estado();
        int escriturasPrevias = escrituras.get();
        T fallo = assertThrowsExactly(tipo, accion);
        assertEquals(anterior, estado());
        assertEquals(escriturasPrevias, escrituras.get());
        return fallo;
    }

    private void escritura(Punto punto, Runnable guardar) {
        escrituras.incrementAndGet();
        intervencion.en(punto, false);
        guardar.run();
        intervencion.en(punto, true);
    }

    enum Punto { CITA, SOLICITUD, REALIZACION }

    @FunctionalInterface
    interface Intervencion {
        void en(Punto punto, boolean despues);
    }

    static final class Reloj extends Clock {
        private Instant instante = INSTANTE;
        private final AtomicInteger lecturas = new AtomicInteger();

        void fijar(Instant instante) {
            this.instante = instante;
            lecturas.set(0);
        }

        int lecturas() {
            return lecturas.get();
        }

        @Override public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override public Clock withZone(ZoneId zona) {
            return Clock.fixed(instante, zona);
        }

        @Override public Instant instant() {
            return instante.plusNanos(lecturas.getAndIncrement());
        }
    }
}

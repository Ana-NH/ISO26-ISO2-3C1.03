
package es.uclm.esi.iso2.integracion.cu08;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Pruebas de integración del servidor del CU08.
 *
 * Comprueban la consulta de solicitudes y agendas
 * mediante los servicios y repositorios reales
 * compartidos con otros casos de uso.
 */
class ConsultaSolicitudesAgendasCu08IntegracionTest {

    private static final String DNI_MEDICO = "DNI-M1";
    private static final String DNI_OTRO_MEDICO = "DNI-M2";

    private static final String MEDICO = "MED-101";
    private static final String OTRO_MEDICO = "MED-202";

    private static final String PACIENTE = "PAC-101";
    private static final String TIPO = "TIPO-SINTETICO";
    private static final String CLAVE = "prueba";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 6);

    private static final LocalTime INICIO =
            LocalTime.of(10, 0);

    private static final LocalTime FIN =
            LocalTime.of(10, 30);

    private static final Clock RELOJ =
            Clock.fixed(
                    FECHA.atTime(INICIO)
                            .toInstant(ZoneOffset.UTC),
                    ZoneOffset.UTC);

    private ServicioSesiones sesiones;

    private String referenciaMedico;
    private String referenciaOtroMedico;

    private AtomicReference<String> medicoSolicitante;

    private ComposicionCitasAdministrativas.ConCitasPaciente flujo;

    private ComposicionCitasAdministrativas administrativa;

    private ConsultaSolicitudesAgendas consultas;

    private ConsultaSolicitudesAgendas consultasOtroMedico;

    /**
     * Dependencia externa de identidad profesional.
     */
    private static Optional<String> resolver(String dni) {

        return switch (dni) {
            case DNI_MEDICO -> Optional.of(MEDICO);
            case DNI_OTRO_MEDICO -> Optional.of(OTRO_MEDICO);
            default -> Optional.empty();
        };
    }

    private static final ResolutorIdentidadConsulta RESOLUTOR =
            new ResolutorIdentidadConsulta() {

                @Override
                public Optional<String> resolverIdMedicoSolicitudes(
                        String dniAutenticado) {

                    return resolver(dniAutenticado);
                }

                @Override
                public Optional<String> resolverIdMedicoAgenda(
                        String dniAutenticado) {

                    return resolver(dniAutenticado);
                }
            };

    @BeforeEach
    void preparar() {

        // Autenticación externa controlada.

        sesiones = new ServicioSesiones((dni, clave) -> {

            if (!CLAVE.equals(clave)) {
                return null;
            }

            return switch (dni) {
                case DNI_MEDICO, DNI_OTRO_MEDICO -> Rol.MEDICO;
                case PACIENTE -> Rol.PACIENTE;
                case "ADM" -> Rol.ADMINISTRATIVO;
                default -> null;
            };
        });

        referenciaMedico = abrirSesion(DNI_MEDICO);

        referenciaOtroMedico =
                abrirSesion(DNI_OTRO_MEDICO);

        medicoSolicitante =
                new AtomicReference<>(referenciaMedico);

        // Composición real con repositorios compartidos.

        flujo = ComposicionCitasAdministrativas
                .enMemoriaConCitasPaciente(
                        () -> sesiones
                                .admitirMedico(medicoSolicitante.get())
                                .flatMap(
                                    ConsultaSolicitudesAgendasCu08IntegracionTest
                                        ::resolver),
                        TIPO::equals,
                        sesiones);

        administrativa = flujo.administrativa();

        registrarPaciente(administrativa);

        var composicionCu08 =
                flujo.conConsultaSolicitudesAgendas(RESOLUTOR);

        consultas = composicionCu08
                .consultaSolicitudesAgendas(referenciaMedico);

        consultasOtroMedico = composicionCu08
                .consultaSolicitudesAgendas(referenciaOtroMedico);
    }

    // ==================================================
    // INT01: INTEGRACIÓN CON CU06
    // ==================================================

    @Test
    @DisplayName("INT01 - Consultar una solicitud recién registrada")
    void int01ConsultaSolicitudRegistrada() {

        // Preparar.

        var solicitud = crearSolicitud();

        // Ejecutar.

        var resultado = consultas.consultarSolicitudes();

        // Comprobar.

        assertEquals(
                List.of(new SolicitudPruebaDto(
                        solicitud.idSolicitud(),
                        SolicitudPrueba.PENDIENTE_CITACION)),
                resultado);
    }

    // ==================================================
    // INT02: INTEGRACIÓN CON CU13
    // ==================================================

    @Test
    @DisplayName("INT02 - Consultar una solicitud después de asignar cita")
    void int02ConsultaSolicitudCitada() {

        // Preparar.

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        assertEquals(
                SolicitudPrueba.PENDIENTE_CITACION,
                consultas.consultarSolicitudes()
                        .getFirst().estado());

        // Ejecutar.

        var cita = administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                hueco.idHueco());

        var resultado = consultas.consultarSolicitudes();

        // Comprobar.

        assertEquals(
                EstadoCitaDto.PROGRAMADA,
                cita.estado());

        assertEquals(
                List.of(new SolicitudPruebaDto(
                        solicitud.idSolicitud(),
                        SolicitudPrueba.CITADA)),
                resultado);
    }

    // ==================================================
    // INT03: INTEGRACIÓN CON CU14
    // ==================================================

    @Test
    @DisplayName("INT03 - Consultar un hueco recién habilitado")
    void int03ConsultaHuecoHabilitado() {

        // Preparar.

        assertTrue(
                consultas.consultarAgendaDisponible(FECHA)
                        .isEmpty());

        var hueco = habilitarHueco(MEDICO);

        // Ejecutar.

        var resultado =
                consultas.consultarAgendaDisponible(FECHA);

        // Comprobar.

        assertEquals(List.of(hueco), resultado);

        assertEquals(
                EstadoHuecoDto.DISPONIBLE,
                resultado.getFirst().estado());
    }

    // ==================================================
    // INT04: BLOQUEO DE HUECOS
    // ==================================================

    @Test
    @DisplayName("INT04 - Un hueco bloqueado deja de estar disponible")
    void int04ExcluyeHuecoBloqueado() {

        // Preparar.

        var hueco = habilitarHueco(MEDICO);

        assertEquals(
                List.of(hueco),
                consultas.consultarAgendaDisponible(FECHA));

        // Ejecutar.

        assertTrue(
                administrativa.agendas().bloquearHuecoAgenda(
                        hueco.idHueco(),
                        "Mantenimiento"));

        var resultado =
                consultas.consultarAgendaDisponible(FECHA);

        // Comprobar.

        assertTrue(resultado.isEmpty());

        var agendaAdministrativa =
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA);

        assertEquals(1, agendaAdministrativa.size());

        assertEquals(
                EstadoHuecoDto.BLOQUEADO,
                agendaAdministrativa.getFirst().estado());
    }

    // ==================================================
    // INT05: OCUPACIÓN DE HUECOS
    // ==================================================

    @Test
    @DisplayName("INT05 - Un hueco ocupado deja de estar disponible")
    void int05ExcluyeHuecoOcupado() {

        // Preparar.

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        assertEquals(
                List.of(hueco),
                consultas.consultarAgendaDisponible(FECHA));

        // Ejecutar.

        administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                hueco.idHueco());

        var resultado =
                consultas.consultarAgendaDisponible(FECHA);

        // Comprobar.

        assertTrue(resultado.isEmpty());

        var agendaAdministrativa =
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA);

        assertEquals(1, agendaAdministrativa.size());

        assertEquals(
                EstadoHuecoDto.OCUPADO,
                agendaAdministrativa.getFirst().estado());
    }

    // ==================================================
    // INT06: AISLAMIENTO DE SOLICITUDES
    // ==================================================

    @Test
    @DisplayName("INT06 - Cada médico consulta únicamente sus solicitudes")
    void int06ConsultaSoloSolicitudesPropias() {

        // Preparar.

        medicoSolicitante.set(referenciaMedico);

        var primera = crearSolicitud();

        medicoSolicitante.set(referenciaOtroMedico);

        var segunda = crearSolicitud();

        assertNotEquals(
                primera.idSolicitud(),
                segunda.idSolicitud());

        // Ejecutar.

        var resultadoMedico =
                consultas.consultarSolicitudes();

        var resultadoOtroMedico =
                consultasOtroMedico.consultarSolicitudes();

        // Comprobar.

        assertEquals(
                List.of(new SolicitudPruebaDto(
                        primera.idSolicitud(),
                        SolicitudPrueba.PENDIENTE_CITACION)),
                resultadoMedico);

        assertEquals(
                List.of(new SolicitudPruebaDto(
                        segunda.idSolicitud(),
                        SolicitudPrueba.PENDIENTE_CITACION)),
                resultadoOtroMedico);
    }

    // ==================================================
    // INT07: AISLAMIENTO DE AGENDAS
    // ==================================================

    @Test
    @DisplayName("INT07 - Cada médico consulta únicamente su agenda autorizada")
    void int07ConsultaSoloAgendaPropia() {

        // Preparar.

        var primero = habilitarHueco(MEDICO);

        var segundo = habilitarHueco(OTRO_MEDICO);

        // Ejecutar.

        var agendaMedico =
                consultas.consultarAgendaDisponible(FECHA);

        var agendaOtroMedico =
                consultasOtroMedico
                        .consultarAgendaDisponible(FECHA);

        // Comprobar.

        assertEquals(List.of(primero), agendaMedico);

        assertEquals(List.of(segundo), agendaOtroMedico);

        assertTrue(
                consultas.consultarAgendaDisponible(
                        FECHA.plusDays(1)).isEmpty());
    }

    // ==================================================
    // INT08: INTEGRACIÓN CON SESIONES
    // ==================================================

    @Test
    @DisplayName("INT08 - Rechazar consultas después de cerrar sesión")
    void int08RechazaSesionCerrada() {

        // Preparar.

        crearSolicitud();

        habilitarHueco(MEDICO);

        assertFalse(
                consultas.consultarSolicitudes().isEmpty());

        assertFalse(
                consultas.consultarAgendaDisponible(FECHA)
                        .isEmpty());

        // Ejecutar.

        sesiones.cerrarSesion(referenciaMedico);

        // Comprobar.

        assertThrows(
                IllegalStateException.class,
                () -> consultas.consultarSolicitudes());

        assertThrows(
                IllegalStateException.class,
                () -> consultas.consultarAgendaDisponible(FECHA));

        // Una sesión distinta continúa siendo válida.

        assertTrue(
                consultasOtroMedico.consultarSolicitudes()
                        .isEmpty());

        assertTrue(
                consultasOtroMedico
                        .consultarAgendaDisponible(FECHA)
                        .isEmpty());
    }

    // ==================================================
    // INT09: CONSULTAS DE SOLO LECTURA
    // ==================================================

    @Test
    @DisplayName("INT09 - Las consultas repetidas conservan el estado observable")
    void int09ConsultasNoModificanDatos() {

        // Preparar.

        var solicitud = crearSolicitud();

        var huecoOcupado = habilitarHueco(MEDICO);

        administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                huecoOcupado.idHueco());

        administrativa.agendas().habilitarHuecoAgenda(
                MEDICO,
                FECHA,
                LocalTime.of(11, 0),
                LocalTime.of(11, 30));

        var solicitudesAntes =
                consultas.consultarSolicitudes();

        var disponiblesAntes =
                consultas.consultarAgendaDisponible(FECHA);

        var agendaAntes =
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA);

        var citasAntes =
                administrativa.citas()
                        .consultarCitasPorPaciente(PACIENTE);

        var pacienteAntes =
                administrativa.pacientes()
                        .consultarPaciente(PACIENTE);

        assertEquals(1, solicitudesAntes.size());

        assertEquals(1, disponiblesAntes.size());

        assertEquals(2, agendaAntes.size());

        assertEquals(1, citasAntes.size());

        // Ejecutar y comprobar consultas repetidas.

        for (int i = 0; i < 3; i++) {

            assertEquals(
                    solicitudesAntes,
                    consultas.consultarSolicitudes());

            assertEquals(
                    disponiblesAntes,
                    consultas.consultarAgendaDisponible(FECHA));
        }

        // Comprobar el estado compartido.

        assertEquals(
                agendaAntes,
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA));

        assertEquals(
                citasAntes,
                administrativa.citas()
                        .consultarCitasPorPaciente(PACIENTE));

        assertEquals(
                pacienteAntes,
                administrativa.pacientes()
                        .consultarPaciente(PACIENTE));
    }

    // ==================================================
    // INT10: INTEGRACIÓN CON CU07
    // ==================================================

    @Test
    @DisplayName("INT10 - Consultar solicitudes de seguimiento periódico")
    void int10ConsultaSolicitudSeguimiento() {

        // Preparar una composición real que incluya CU07.

        try (var seguimiento =
                ComposicionCitasAdministrativas
                        .enMemoriaConSeguimientoPeriodico(
                                () -> sesiones
                                        .admitirMedico(referenciaMedico)
                                        .flatMap(
                                            ConsultaSolicitudesAgendasCu08IntegracionTest
                                                ::resolver),
                                TIPO::equals,
                                sesiones,
                                ConsultaSolicitudesAgendasCu08IntegracionTest
                                        ::resolver,
                                RELOJ,
                                Duration.ofSeconds(1))) {

            var flujoSeguimiento =
                    seguimiento.citasConSesiones();

            registrarPaciente(
                    flujoSeguimiento.administrativa());

            var consultaCu08 =
                    flujoSeguimiento
                            .conConsultaSolicitudesAgendas(RESOLUTOR)
                            .consultaSolicitudesAgendas(
                                    referenciaMedico);

            assertTrue(
                    consultaCu08.consultarSolicitudes()
                            .isEmpty());

            var datos = new DatosPrescripcionSeguimientoDto(
                    PACIENTE,
                    TIPO,
                    "Control de seguimiento",
                    "Justificación sintética",
                    PrioridadDto.ORDINARIO,
                    FECHA,
                    1,
                    UnidadPeriodicidadDto.DIAS,
                    1);

            // Ejecutar.

            var prescripcion =
                    seguimiento
                            .seguimientoPeriodico(referenciaMedico)
                            .prescribirSeguimientoPeriodico(datos);

            var resultado =
                    consultaCu08.consultarSolicitudes();

            // Comprobar.

            String idEsperado =
                    "SOL-SEG-"
                    + prescripcion.idPrescripcion()
                    + "-1";

            assertEquals(
                    List.of(new SolicitudPruebaDto(
                            idEsperado,
                            SolicitudPrueba.PENDIENTE_CITACION)),
                    resultado);
        }
    }

    // ==================================================
    // INT11: INTEGRACIÓN CON CU10
    // ==================================================

    @Test
    @DisplayName("INT11 - Consultar una solicitud cuya prueba se ha realizado")
    void int11ConsultaSolicitudRealizada() {

        // Preparar.

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        var cita = administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                hueco.idHueco());

        assertEquals(
                SolicitudPrueba.CITADA,
                consultas.consultarSolicitudes()
                        .getFirst().estado());

        var realizacion = flujo
                .conRealizacionPruebas(
                        ConsultaSolicitudesAgendasCu08IntegracionTest
                                ::resolver,
                        codigo -> TIPO.equals(codigo)
                                ? Optional.of(
                                        new TipoPruebaCatalogo(
                                                ModalidadPrueba.TAC,
                                                "Descripción sintética"))
                                : Optional.empty(),
                        RELOJ)
                .realizacionPruebas(referenciaMedico);

        var citaRealizable =
                realizacion.consultarCitas(FECHA)
                        .getFirst();

        assertEquals(
                cita.idCita(),
                citaRealizable.idCita());

        var datos = new DatosRealizacionPruebaDto(
                citaRealizable.idCita(),
                citaRealizable.idHueco(),
                citaRealizable.fechaProgramada(),
                null);

        // Ejecutar.

        var registro =
                realizacion.registrarRealizacion(datos);

        var resultado =
                consultas.consultarSolicitudes();

        // Comprobar.

        assertFalse(registro.idPrueba().isBlank());

        assertEquals(
                List.of(new SolicitudPruebaDto(
                        solicitud.idSolicitud(),
                        SolicitudPrueba.REALIZADA)),
                resultado);

        assertEquals(
                EstadoCitaDto.REALIZADA,
                administrativa.citas()
                        .consultarCitasPorPaciente(PACIENTE)
                        .getFirst().estado());

        assertTrue(
                consultas.consultarAgendaDisponible(FECHA)
                        .isEmpty());
    }

    // ==================================================
    // MÉTODOS AUXILIARES
    // ==================================================

    private String abrirSesion(String dni) {

        return sesiones.abrirSesion(dni, CLAVE)
                .orElseThrow()
                .referencia();
    }

    private static void registrarPaciente(
            ComposicionCitasAdministrativas composicion) {

        composicion.pacientes().darAltaPaciente(
                PACIENTE,
                new DatosPacienteDto(
                        "Nombre",
                        "Prueba",
                        LocalDate.of(1990, 1, 1),
                        "600000001",
                        "cu08@example.test"));
    }

    private SolicitudPruebaDto crearSolicitud() {

        return administrativa.solicitudes()
                .solicitarPruebaDiagnostica(
                        new DatosSolicitudPruebaDto(
                                PACIENTE,
                                TIPO,
                                "Indicación sintética",
                                "Justificación sintética",
                                PrioridadDto.ORDINARIO));
    }

    private HuecoAgendaDto habilitarHueco(String idMedico) {

        return administrativa.agendas()
                .habilitarHuecoAgenda(
                        idMedico,
                        FECHA,
                        INICIO,
                        FIN);
    }
}

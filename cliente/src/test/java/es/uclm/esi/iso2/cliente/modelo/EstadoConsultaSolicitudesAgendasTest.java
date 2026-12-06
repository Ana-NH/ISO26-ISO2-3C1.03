
package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/**
 * Pruebas unitarias del modelo de presentación del CU08.
 *
 * Verifica la gestión del estado, los resultados, las fechas,
 * los mensajes y la independencia de ambas consultas.
 *
 * Casos de prueba M01-M33 documentados en:
 * docs/pruebas/CU08-casos-prueba-cliente.md.
 */
class EstadoConsultaSolicitudesAgendasTest {

    private static final LocalDate FECHA_1 =
            LocalDate.of(2026, 12, 6);

    private static final LocalDate FECHA_2 =
            LocalDate.of(2026, 12, 7);

    private static final SolicitudPruebaDto SOLICITUD_1 =
            new SolicitudPruebaDto("SOL001", "PENDIENTE");

    private static final SolicitudPruebaDto SOLICITUD_2 =
            new SolicitudPruebaDto("SOL002", "CITADA");

    private static final HuecoAgendaDto HUECO_1 =
            new HuecoAgendaDto(
                    "H001",
                    "AGE001",
                    FECHA_1,
                    LocalTime.of(9, 0),
                    LocalTime.of(9, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private static final HuecoAgendaDto HUECO_2 =
            new HuecoAgendaDto(
                    "H002",
                    "AGE001",
                    FECHA_1,
                    LocalTime.of(10, 0),
                    LocalTime.of(10, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private EstadoConsultaSolicitudesAgendas estado;

    @BeforeEach
    void preparar() {
        estado = new EstadoConsultaSolicitudesAgendas();
    }

    @Test
    @DisplayName("M01 - El modelo comienza inactivo y sin resultados")
    void estadoInicial() {

        // Comprobar
        assertAll(
                () -> assertFalse(estado.activo()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertFalse(estado.permiteConsultar()),
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertEquals("", estado.fechaEntrada()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertEquals("", estado.mensajeSolicitudes()),
                () -> assertEquals("", estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M02 - Inicializar el modelo con una fecha válida")
    void inicializarModelo() {

        // Ejecutar
        estado.iniciar(FECHA_1);

        // Comprobar
        assertAll(
                () -> assertTrue(estado.activo()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertEquals(
                        FECHA_1.toString(), estado.fechaEntrada()),
                () -> assertEquals(
                        "Pulse Consultar solicitudes.",
                        estado.mensajeSolicitudes()),
                () -> assertEquals(
                        "Introduzca una fecha y pulse Consultar agenda.",
                        estado.mensajeAgenda()),
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertNull(estado.fechaConsultada()));
    }

    @Test
    @DisplayName("M03 - Rechazar la inicialización con fecha nula")
    void inicializarConFechaNula() {

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.iniciar(null));
    }

    @Test
    @DisplayName("M04 - Limpiar completamente el modelo")
    void limpiarModelo() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarSolicitudes(List.of(SOLICITUD_1));
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));
        estado.iniciarConsultaSolicitudes();

        // Ejecutar
        estado.limpiar();

        // Comprobar
        assertAll(
                () -> assertFalse(estado.activo()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertFalse(estado.permiteConsultar()),
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertEquals("", estado.fechaEntrada()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertEquals("", estado.mensajeSolicitudes()),
                () -> assertEquals("", estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M05 - Cambiar la fecha elimina la agenda anterior")
    void cambiarFechaEliminaAgenda() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        // Ejecutar
        estado.cambiarFecha(FECHA_2.toString());

        // Comprobar
        assertAll(
                () -> assertEquals(
                        FECHA_2.toString(), estado.fechaEntrada()),
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertEquals(
                        "Pulse Consultar agenda.",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M06 - Mantener la fecha conserva la agenda")
    void mantenerFechaConservaAgenda() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        String mensajeAnterior = estado.mensajeAgenda();

        // Ejecutar
        estado.cambiarFecha(FECHA_1.toString());

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(HUECO_1), estado.huecos()),
                () -> assertEquals(
                        FECHA_1, estado.fechaConsultada()),
                () -> assertEquals(
                        mensajeAnterior, estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M07 - Rechazar un cambio de fecha nulo")
    void cambiarFechaNula() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.cambiarFecha(null));
    }

    @Test
    @DisplayName("M08 - Iniciar una consulta de solicitudes")
    void iniciarConsultaSolicitudes() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarSolicitudes(List.of(SOLICITUD_1));

        // Ejecutar
        estado.iniciarConsultaSolicitudes();

        // Comprobar
        assertAll(
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertTrue(estado.consultaEnCurso()),
                () -> assertFalse(estado.permiteConsultar()),
                () -> assertEquals(
                        "Consultando solicitudes...",
                        estado.mensajeSolicitudes()));
    }

    @Test
    @DisplayName("M09 - Iniciar una consulta de agenda")
    void iniciarConsultaAgenda() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        // Ejecutar
        estado.iniciarConsultaAgenda();

        // Comprobar
        assertAll(
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertTrue(estado.consultaEnCurso()),
                () -> assertFalse(estado.permiteConsultar()),
                () -> assertEquals(
                        "Consultando agenda...",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M10 - Instalar una lista vacía de solicitudes")
    void instalarSolicitudesVacias() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.iniciarConsultaSolicitudes();

        // Ejecutar
        estado.instalarSolicitudes(List.of());

        // Comprobar
        assertAll(
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertEquals(
                        "No se han encontrado solicitudes.",
                        estado.mensajeSolicitudes()));
    }

    @Test
    @DisplayName("M11 - Instalar una solicitud")
    void instalarUnaSolicitud() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.iniciarConsultaSolicitudes();

        // Ejecutar
        estado.instalarSolicitudes(List.of(SOLICITUD_1));

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(SOLICITUD_1), estado.solicitudes()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertEquals(
                        "Solicitudes encontradas: 1",
                        estado.mensajeSolicitudes()));
    }

    @Test
    @DisplayName("M12 - Instalar varias solicitudes")
    void instalarVariasSolicitudes() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.iniciarConsultaSolicitudes();

        // Ejecutar
        estado.instalarSolicitudes(
                List.of(SOLICITUD_1, SOLICITUD_2));

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(SOLICITUD_1, SOLICITUD_2),
                        estado.solicitudes()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertEquals(
                        "Solicitudes encontradas: 2",
                        estado.mensajeSolicitudes()));
    }

    @Test
    @DisplayName("M13 - Instalar una agenda vacía")
    void instalarAgendaVacia() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.iniciarConsultaAgenda();

        // Ejecutar
        estado.instalarAgenda(FECHA_1, List.of());

        // Comprobar
        assertAll(
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertEquals(
                        FECHA_1, estado.fechaConsultada()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertEquals(
                        "No hay huecos disponibles para la fecha indicada.",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M14 - Instalar un hueco de agenda")
    void instalarUnHueco() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.iniciarConsultaAgenda();

        // Ejecutar
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(HUECO_1), estado.huecos()),
                () -> assertEquals(
                        FECHA_1, estado.fechaConsultada()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertEquals(
                        "Huecos disponibles: 1",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M15 - Instalar varios huecos de agenda")
    void instalarVariosHuecos() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.iniciarConsultaAgenda();

        // Ejecutar
        estado.instalarAgenda(
                FECHA_1, List.of(HUECO_1, HUECO_2));

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(HUECO_1, HUECO_2),
                        estado.huecos()),
                () -> assertEquals(
                        FECHA_1, estado.fechaConsultada()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertEquals(
                        "Huecos disponibles: 2",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M16 - Gestionar un error de solicitudes")
    void errorSolicitudes() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarSolicitudes(List.of(SOLICITUD_1));

        // Ejecutar
        estado.errorSolicitudes("Error de solicitudes");

        // Comprobar
        assertAll(
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertEquals(
                        "Error de solicitudes",
                        estado.mensajeSolicitudes()));
    }

    @Test
    @DisplayName("M17 - Gestionar un error de agenda")
    void errorAgenda() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        // Ejecutar
        estado.errorAgenda("Error de agenda");

        // Comprobar
        assertAll(
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertEquals(
                        "Error de agenda",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M18 - Permitir consultas con el modelo activo")
    void permiteConsultarActivo() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Comprobar
        assertTrue(estado.permiteConsultar());
    }

    @Test
    @DisplayName("M19 - Impedir consultas simultáneas")
    void impideConsultaSimultanea() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar
        estado.iniciarConsultaSolicitudes();

        // Comprobar
        assertFalse(estado.permiteConsultar());
    }

    @Test
    @DisplayName("M20 - Impedir consultas con el modelo inactivo")
    void impideConsultaInactiva() {

        // Comprobar
        assertFalse(estado.permiteConsultar());
    }

    @Test
    @DisplayName("M21 - Realizar una copia defensiva de solicitudes")
    void copiaDefensivaSolicitudes() {

        // Preparar
        estado.iniciar(FECHA_1);

        List<SolicitudPruebaDto> solicitudes =
                new ArrayList<>(List.of(SOLICITUD_1));

        // Ejecutar
        estado.instalarSolicitudes(solicitudes);
        solicitudes.add(SOLICITUD_2);

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(SOLICITUD_1), estado.solicitudes()),
                () -> assertThrows(
                        UnsupportedOperationException.class,
                        () -> estado.solicitudes().add(SOLICITUD_2)));
    }

    @Test
    @DisplayName("M22 - Realizar una copia defensiva de los huecos")
    void copiaDefensivaHuecos() {

        // Preparar
        estado.iniciar(FECHA_1);

        List<HuecoAgendaDto> huecos =
                new ArrayList<>(List.of(HUECO_1));

        // Ejecutar
        estado.instalarAgenda(FECHA_1, huecos);
        huecos.add(HUECO_2);

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(HUECO_1), estado.huecos()),
                () -> assertThrows(
                        UnsupportedOperationException.class,
                        () -> estado.huecos().add(HUECO_2)));
    }

    @Test
    @DisplayName("M23 - Rechazar una lista nula de solicitudes")
    void solicitudesNulas() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.instalarSolicitudes(null));
    }

    @Test
    @DisplayName("M24 - Rechazar una lista nula de huecos")
    void huecosNulos() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.instalarAgenda(FECHA_1, null));
    }

    @Test
    @DisplayName("M25 - Rechazar una fecha consultada nula")
    void fechaConsultadaNula() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.instalarAgenda(
                        null, List.of(HUECO_1)));
    }

    @Test
    @DisplayName("M26 - Cambiar la fecha conserva las solicitudes")
    void cambiarFechaConservaSolicitudes() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarSolicitudes(List.of(SOLICITUD_1));
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        // Ejecutar
        estado.cambiarFecha(FECHA_2.toString());

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(SOLICITUD_1), estado.solicitudes()),
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertEquals(
                        "Solicitudes encontradas: 1",
                        estado.mensajeSolicitudes()));
    }

    @Test
    @DisplayName("M27 - Reinicializar elimina los resultados anteriores")
    void reinicializarModelo() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarSolicitudes(List.of(SOLICITUD_1));
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));

        // Ejecutar
        estado.iniciar(FECHA_2);

        // Comprobar
        assertAll(
                () -> assertTrue(estado.activo()),
                () -> assertTrue(estado.permiteConsultar()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.solicitudes().isEmpty()),
                () -> assertTrue(estado.huecos().isEmpty()),
                () -> assertNull(estado.fechaConsultada()),
                () -> assertEquals(
                        FECHA_2.toString(), estado.fechaEntrada()),
                () -> assertEquals(
                        "Pulse Consultar solicitudes.",
                        estado.mensajeSolicitudes()),
                () -> assertEquals(
                        "Introduzca una fecha y pulse Consultar agenda.",
                        estado.mensajeAgenda()));
    }

    @Test
    @DisplayName("M28 - Un error de solicitudes conserva la agenda")
    void errorSolicitudesConservaAgenda() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarAgenda(FECHA_1, List.of(HUECO_1));
        estado.iniciarConsultaSolicitudes();

        // Ejecutar
        estado.errorSolicitudes("Error de solicitudes");

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(HUECO_1), estado.huecos()),
                () -> assertEquals(
                        FECHA_1, estado.fechaConsultada()),
                () -> assertEquals(
                        "Huecos disponibles: 1",
                        estado.mensajeAgenda()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()));
    }

    @Test
    @DisplayName("M29 - Un error de agenda conserva las solicitudes")
    void errorAgendaConservaSolicitudes() {

        // Preparar
        estado.iniciar(FECHA_1);
        estado.instalarSolicitudes(List.of(SOLICITUD_1));
        estado.iniciarConsultaAgenda();

        // Ejecutar
        estado.errorAgenda("Error de agenda");

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(SOLICITUD_1), estado.solicitudes()),
                () -> assertEquals(
                        "Solicitudes encontradas: 1",
                        estado.mensajeSolicitudes()),
                () -> assertFalse(estado.consultaEnCurso()),
                () -> assertTrue(estado.permiteConsultar()));
    }

    @Test
    @DisplayName("M30 - Rechazar una lista con solicitudes nulas")
    void listaConSolicitudNula() {

        // Preparar
        estado.iniciar(FECHA_1);

        List<SolicitudPruebaDto> solicitudes =
                Arrays.asList(SOLICITUD_1, null);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.instalarSolicitudes(solicitudes));
    }

    @Test
    @DisplayName("M31 - Rechazar una lista con huecos nulos")
    void listaConHuecoNulo() {

        // Preparar
        estado.iniciar(FECHA_1);

        List<HuecoAgendaDto> huecos =
                Arrays.asList(HUECO_1, null);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.instalarAgenda(FECHA_1, huecos));
    }

    @Test
    @DisplayName("M32 - Rechazar un mensaje de solicitudes nulo")
    void mensajeErrorSolicitudesNulo() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.errorSolicitudes(null));
    }

    @Test
    @DisplayName("M33 - Rechazar un mensaje de agenda nulo")
    void mensajeErrorAgendaNulo() {

        // Preparar
        estado.iniciar(FECHA_1);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> estado.errorAgenda(null));
    }
}

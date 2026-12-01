package es.uclm.esi.iso2;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestionSolicitudesMedicoMockTest {

    private GestionSolicitudesMedicoMock gestion;

    @BeforeEach
    void prepararGestion() {
        gestion = new GestionSolicitudesMedicoMock();
    }

    @Test
    @DisplayName("Inicializa tres solicitudes de prueba para los médicos registrados")
    void inicializaSolicitudesDePrueba() {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudesMedicoUno =
                gestion.consultarSolicitudesPorMedico("MED-001");
        List<SolicitudPrueba> solicitudesMedicoDos =
                gestion.consultarSolicitudesPorMedico("MED-002");

        // Comprobar
        assertEquals(2, solicitudesMedicoUno.size());
        assertEquals(1, solicitudesMedicoDos.size());
    }

    @Test
    @DisplayName("Crea una solicitud con prioridad urgente")
    void creaSolicitudUrgente() {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = solicitarValida(Prioridad.URGENTE);

        // Comprobar
        assertEquals(Prioridad.URGENTE, solicitud.getPrioridad());
        assertEquals("PENDIENTE_CITACION", solicitud.getEstado());
    }

    @Test
    @DisplayName("Crea una solicitud con prioridad preferente")
    void creaSolicitudPreferente() {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = solicitarValida(Prioridad.PREFERENTE);

        // Comprobar
        assertEquals(Prioridad.PREFERENTE, solicitud.getPrioridad());
        assertEquals("PENDIENTE_CITACION", solicitud.getEstado());
    }

    @Test
    @DisplayName("Crea una solicitud con prioridad ordinaria")
    void creaSolicitudOrdinaria() {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = solicitarValida(Prioridad.ORDINARIO);

        // Comprobar
        assertEquals(Prioridad.ORDINARIO, solicitud.getPrioridad());
        assertEquals("PENDIENTE_CITACION", solicitud.getEstado());
    }

    @Test
    @DisplayName("Acepta un carácter no blanco en el identificador médico")
    void aceptaIdentificadorMedicoDeUnCaracter() {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = gestion.solicitarPruebaDiagnostica(
                "12345678A", "M", "RX-TORAX", "Indicación", "Justificación",
                Prioridad.ORDINARIO);

        // Comprobar
        assertEquals("M", solicitud.getIdMedico());
    }

    @Test
    @DisplayName("Acepta una indicación clínica de un carácter")
    void aceptaIndicacionClinicaDeUnCaracter() {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = gestion.solicitarPruebaDiagnostica(
                "12345678A", "MED-PRUEBA", "RX-TORAX", "I", "Justificación",
                Prioridad.ORDINARIO);

        // Comprobar
        assertEquals("I", solicitud.getIndicacionClinica());
    }

    @Test
    @DisplayName("Acepta una justificación de un carácter")
    void aceptaJustificacionDeUnCaracter() {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = gestion.solicitarPruebaDiagnostica(
                "12345678A", "MED-PRUEBA", "RX-TORAX", "Indicación", "J",
                Prioridad.ORDINARIO);

        // Comprobar
        assertEquals("J", solicitud.getJustificacion());
    }

    @Test
    @DisplayName("Acepta un identificador médico largo")
    void aceptaIdentificadorMedicoLargo() {
        // Preparar
        String identificadorLargo = "M".repeat(10_000);

        // Ejecutar
        SolicitudPrueba solicitud = gestion.solicitarPruebaDiagnostica(
                "12345678A", identificadorLargo, "RX-TORAX", "Indicación",
                "Justificación", Prioridad.ORDINARIO);

        // Comprobar
        assertEquals(identificadorLargo, solicitud.getIdMedico());
    }

    @Test
    @DisplayName("Acepta una indicación clínica larga")
    void aceptaIndicacionClinicaLarga() {
        // Preparar
        String indicacionLarga = "I".repeat(10_000);

        // Ejecutar
        SolicitudPrueba solicitud = gestion.solicitarPruebaDiagnostica(
                "12345678A", "MED-PRUEBA", "RX-TORAX", indicacionLarga,
                "Justificación", Prioridad.ORDINARIO);

        // Comprobar
        assertEquals(indicacionLarga, solicitud.getIndicacionClinica());
    }

    @Test
    @DisplayName("Acepta una justificación larga")
    void aceptaJustificacionLarga() {
        // Preparar
        String justificacionLarga = "J".repeat(10_000);

        // Ejecutar
        SolicitudPrueba solicitud = gestion.solicitarPruebaDiagnostica(
                "12345678A", "MED-PRUEBA", "RX-TORAX", "Indicación",
                justificacionLarga, Prioridad.ORDINARIO);

        // Comprobar
        assertEquals(justificacionLarga, solicitud.getJustificacion());
    }

    @Test
    @DisplayName("Rechaza un DNI nulo")
    void rechazaDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        null, "MED-001", "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un identificador médico nulo")
    void rechazaIdentificadorMedicoNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", null, "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un código de prueba nulo")
    void rechazaCodigoTipoPruebaNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", null, "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una indicación clínica nula")
    void rechazaIndicacionClinicaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", null, "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una justificación nula")
    void rechazaJustificacionNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", "Indicación", null,
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un DNI vacío")
    void rechazaDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "", "MED-001", "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un identificador médico vacío")
    void rechazaIdentificadorMedicoVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "", "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un código de prueba vacío")
    void rechazaCodigoTipoPruebaVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una indicación clínica vacía")
    void rechazaIndicacionClinicaVacia() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", "", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una justificación vacía")
    void rechazaJustificacionVacia() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", "Indicación", "",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un DNI compuesto por espacios")
    void rechazaDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        " ", "MED-001", "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un identificador médico compuesto por espacios")
    void rechazaIdentificadorMedicoEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", " ", "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un código de prueba compuesto por espacios")
    void rechazaCodigoTipoPruebaEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", " ", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una indicación clínica compuesta por espacios")
    void rechazaIndicacionClinicaEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", " ", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una justificación compuesta por espacios")
    void rechazaJustificacionEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", "Indicación", " ",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza una prioridad nula")
    void rechazaPrioridadNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX", "Indicación", "Justificación",
                        null));
    }

    @Test
    @DisplayName("Rechaza un paciente inexistente")
    void rechazaPacienteInexistente() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "00000000T", "MED-001", "RX-TORAX", "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un tipo de prueba inexistente")
    void rechazaTipoPruebaInexistente() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "PRUEBA-NO-EXISTE", "Indicación",
                        "Justificación", Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un DNI conocido con espacios añadidos")
    void rechazaDniConEspaciosAñadidos() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        " 12345678A ", "MED-001", "RX-TORAX", "Indicación",
                        "Justificación", Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Rechaza un código conocido con distinta capitalización")
    void rechazaCodigoConDistintaCapitalizacion() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "rx-torax", "Indicación",
                        "Justificación", Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("Acepta solicitudes con datos duplicados y asigna IDs distintos")
    void aceptaSolicitudesDuplicadasConIdsDistintos() {
        // Preparar
        String dni = "12345678A";
        String medico = "MED-DUP";
        String codigo = "RX-TORAX";
        String indicacion = "Indicación";
        String justificacion = "Justificación";

        // Ejecutar
        SolicitudPrueba primera = gestion.solicitarPruebaDiagnostica(
                dni, medico, codigo, indicacion, justificacion, Prioridad.ORDINARIO);
        SolicitudPrueba segunda = gestion.solicitarPruebaDiagnostica(
                dni, medico, codigo, indicacion, justificacion, Prioridad.ORDINARIO);

        // Comprobar
        assertFalse(primera.getIdSolicitud().equals(segunda.getIdSolicitud()));
        assertEquals(2, gestion.consultarSolicitudesPorMedico(medico).size());
    }

    @Test
    @DisplayName("Consulta las dos solicitudes iniciales de MED-001")
    void consultaSolicitudesDeMedicoConDosSolicitudes() {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes = gestion.consultarSolicitudesPorMedico("MED-001");

        // Comprobar
        assertEquals(2, solicitudes.size());
        assertEquals("12345678A", solicitudes.get(0).getDniPaciente());
    }

    @Test
    @DisplayName("Consulta la solicitud inicial de MED-002")
    void consultaSolicitudesDeMedicoConUnaSolicitud() {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes = gestion.consultarSolicitudesPorMedico("MED-002");

        // Comprobar
        assertEquals(1, solicitudes.size());
        assertEquals("87654321B", solicitudes.get(0).getDniPaciente());
    }

    @Test
    @DisplayName("Devuelve una lista vacía para un médico sin solicitudes")
    void consultaSolicitudesDeMedicoSinSolicitudes() {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes = gestion.consultarSolicitudesPorMedico("MED-003");

        // Comprobar
        assertTrue(solicitudes.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar con identificador médico nulo")
    void rechazaConsultaConMedicoNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarSolicitudesPorMedico(null));
    }

    @Test
    @DisplayName("Rechaza consultar con identificador médico vacío")
    void rechazaConsultaConMedicoVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarSolicitudesPorMedico(""));
    }

    @Test
    @DisplayName("Rechaza consultar con identificador médico compuesto por espacios")
    void rechazaConsultaConMedicoEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarSolicitudesPorMedico(" "));
    }

    @Test
    @DisplayName("Devuelve una lista vacía si la capitalización del médico no coincide")
    void consultaMedicoConDistintaCapitalizacion() {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes = gestion.consultarSolicitudesPorMedico("med-001");

        // Comprobar
        assertTrue(solicitudes.isEmpty());
    }

    @Test
    @DisplayName("Devuelve una lista vacía si el identificador del médico tiene espacios")
    void consultaMedicoConEspaciosAñadidos() {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes = gestion.consultarSolicitudesPorMedico(" MED-001 ");

        // Comprobar
        assertTrue(solicitudes.isEmpty());
    }

    private SolicitudPrueba solicitarValida(Prioridad prioridad) {
        return gestion.solicitarPruebaDiagnostica(
                "12345678A", "MED-PRUEBA", "RX-TORAX",
                "Disnea de esfuerzo", "Descartar alteración pulmonar", prioridad);
    }
}

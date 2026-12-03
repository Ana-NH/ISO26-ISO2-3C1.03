package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

class SolicitudPruebaDiagnosticaAdaptadorTest {

    private static final String ID_MEDICO = "MED-PRUEBA";
    private static final String DNI = "12345678A";
    private static final String CODIGO = "RX-TORAX";
    private static final String INDICACION = "Dolor torácico";
    private static final String JUSTIFICACION = "Evaluar el origen del dolor";

    private final RepositorioSolicitudesMock repositorio = new RepositorioSolicitudesMock();
    private final ServicioSolicitudesMedico servicio = new ServicioSolicitudesMedico(repositorio);
    private final SolicitudPruebaDiagnosticaAdaptador adaptador =
            new SolicitudPruebaDiagnosticaAdaptador(servicio, () -> Optional.of(ID_MEDICO));

    @ParameterizedTest
    @CsvSource({"URGENTE, URGENTE", "PREFERENTE, PREFERENTE", "ORDINARIO, ORDINARIO"})
    void registraLosDatosYDevuelveElResultadoPersistido(PrioridadDto entrada, Prioridad esperada) {
        var resultado = adaptador.solicitarPruebaDiagnostica(datos(entrada));
        var solicitudes = repositorio.consultarPorMedico(ID_MEDICO);

        assertEquals(1, solicitudes.size());
        var guardada = solicitudes.getFirst();
        assertEquals(guardada.getIdSolicitud(), resultado.idSolicitud());
        assertEquals(guardada.getEstado(), resultado.estado());
        assertEquals(ID_MEDICO, guardada.getIdMedico());
        assertEquals(DNI, guardada.getDniPaciente());
        assertEquals(CODIGO, guardada.getCodigoTipoPrueba());
        assertEquals(INDICACION, guardada.getIndicacionClinica());
        assertEquals(JUSTIFICACION, guardada.getJustificacion());
        assertEquals(esperada, guardada.getPrioridad());
    }

    @Test
    void rechazaDatosNulos() {
        assertThrows(IllegalArgumentException.class, () -> adaptador.solicitarPruebaDiagnostica(null));
        assertTrue(repositorio.consultarPorMedico(ID_MEDICO).isEmpty());
    }

    @Test
    void conservaElRechazoDelServicioParaPrioridadNula() {
        assertThrows(IllegalArgumentException.class, () -> adaptador.solicitarPruebaDiagnostica(datos(null)));
        assertTrue(repositorio.consultarPorMedico(ID_MEDICO).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"00000000T, RX-TORAX", "12345678A, PRUEBA-NO-EXISTE"})
    void conservaLosRechazosDePacienteOTipoInexistentes(String dni, String codigo) {
        var entrada = new DatosSolicitudPruebaDto(dni, codigo, INDICACION, JUSTIFICACION, PrioridadDto.ORDINARIO);

        assertThrows(IllegalArgumentException.class, () -> adaptador.solicitarPruebaDiagnostica(entrada));
        assertTrue(repositorio.consultarPorMedico(ID_MEDICO).isEmpty());
    }

    @Test
    void rechazaLaAusenciaDeIdentidadSinPersistir() {
        comprobarRechazoDeIdentidad(Optional::empty, "No hay una identidad médica válida.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rechazaUnIdentificadorEnBlancoSinPersistir(String idMedico) {
        comprobarRechazoDeIdentidad(() -> Optional.of(idMedico), "No hay una identidad médica válida.");
        assertTrue(repositorio.consultarPorMedico(idMedico).isEmpty());
    }

    @Test
    void propagaElRechazoDeAutorizacionSinPersistir() {
        String mensaje = "El médico no está autorizado para registrar solicitudes.";
        comprobarRechazoDeIdentidad(() -> {
            throw new IllegalStateException(mensaje);
        }, mensaje);
    }

    @Test
    void conservaElFalloDelRepositorio() {
        repositorio.setSimularFallo(true);

        var fallo = assertThrows(IllegalStateException.class,
                () -> adaptador.solicitarPruebaDiagnostica(datos(PrioridadDto.ORDINARIO)));

        assertEquals("No fue posible registrar la solicitud de prueba.", fallo.getMessage());
        repositorio.setSimularFallo(false);
        assertTrue(repositorio.consultarPorMedico(ID_MEDICO).isEmpty());
    }

    private void comprobarRechazoDeIdentidad(IdentidadMedico identidad, String mensaje) {
        var adaptadorSinAcceso = new SolicitudPruebaDiagnosticaAdaptador(servicio, identidad);
        var fallo = assertThrows(IllegalStateException.class,
                () -> adaptadorSinAcceso.solicitarPruebaDiagnostica(datos(PrioridadDto.ORDINARIO)));

        assertEquals(mensaje, fallo.getMessage());
        assertTrue(repositorio.consultarPorMedico(ID_MEDICO).isEmpty());
        assertEquals(2, repositorio.consultarPorMedico("MED-001").size());
        assertEquals(1, repositorio.consultarPorMedico("MED-002").size());
    }

    private static DatosSolicitudPruebaDto datos(PrioridadDto prioridad) {
        return new DatosSolicitudPruebaDto(DNI, CODIGO, INDICACION, JUSTIFICACION, prioridad);
    }
}

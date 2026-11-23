package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class IntegracionHospitalariaMockTest {

    private IntegracionHospitalariaMock integracion;

    @BeforeEach
    void prepararIntegracion() {
        integracion = new IntegracionHospitalariaMock();
    }

    @Test
    @DisplayName("Inicializa SSO y HCE habilitadas")
    void inicializaSsoYHceHabilitadas() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertEquals(EstadoIntegracion.HABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.SSO));
        assertEquals(EstadoIntegracion.HABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.HCE));
        assertEquals(2, integracion.listarIntegraciones().size());
    }

    @Test
    @DisplayName("Registra una integración deshabilitada y permite cambiar su estado")
    void registraNuevaIntegracionDeshabilitadaYPermiteCambiarSuEstado() {
        // Preparar
        // Ejecutar
        integracion.registrarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Comprobar
        assertEquals(EstadoIntegracion.DESHABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.ADMISION));
        assertFalse(integracion.probarConexion(TipoSistemaHospitalario.ADMISION));

        // Ejecutar
        integracion.habilitarIntegracion(TipoSistemaHospitalario.ADMISION);
        // Comprobar
        assertTrue(integracion.probarConexion(TipoSistemaHospitalario.ADMISION));

        // Ejecutar
        integracion.deshabilitarIntegracion(TipoSistemaHospitalario.ADMISION);
        // Comprobar
        assertFalse(integracion.probarConexion(TipoSistemaHospitalario.ADMISION));
    }

    @Test
    @DisplayName("Rechaza tipos nulos y duplicados")
    void rechazaTiposNulosYDuplicados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> integracion.registrarIntegracion(null));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.registrarIntegracion(TipoSistemaHospitalario.SSO));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.consultarEstado(null));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.habilitarIntegracion(null));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.deshabilitarIntegracion(null));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.probarConexion(null));
    }

    @Test
    @DisplayName("Rechaza sistemas sin integración registrada")
    void rechazaSistemasSinIntegracionRegistrada() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> integracion.consultarEstado(TipoSistemaHospitalario.RIS_PACS));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.habilitarIntegracion(TipoSistemaHospitalario.RIS_PACS));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.deshabilitarIntegracion(TipoSistemaHospitalario.RIS_PACS));
        assertThrows(IllegalArgumentException.class,
                () -> integracion.probarConexion(TipoSistemaHospitalario.RIS_PACS));
    }

    @Test
    @DisplayName("Devuelve un mapa de integraciones no modificable")
    void listarDevuelveUnMapaNoModificable() {
        // Preparar
        // Ejecutar
        Map<TipoSistemaHospitalario, EstadoIntegracion> estados = integracion.listarIntegraciones();

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                () -> estados.put(TipoSistemaHospitalario.RIS_PACS, EstadoIntegracion.HABILITADA));
        assertThrows(UnsupportedOperationException.class, estados::clear);
    }

    @Test
    @DisplayName("Registra RIS_PACS y quedan cuatro integraciones")
    void registraRisPacsYQuedanCuatroIntegraciones() {
        // Preparar
        integracion.registrarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Ejecutar
        integracion.registrarIntegracion(TipoSistemaHospitalario.RIS_PACS);

        // Comprobar
        assertEquals(4, integracion.listarIntegraciones().size());
        assertEquals(EstadoIntegracion.DESHABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.RIS_PACS));
    }

    @Test
    @DisplayName("Rechaza registrar dos veces una integración creada durante la prueba")
    void rechazaRegistrarDosVecesUnaIntegracionNueva() {
        // Preparar
        integracion.registrarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> integracion.registrarIntegracion(TipoSistemaHospitalario.ADMISION));
    }

    @Test
    @DisplayName("Permite habilitar una integración que ya está habilitada")
    void permiteHabilitarUnaIntegracionYaHabilitada() {
        // Preparar
        // SSO se crea habilitada.

        // Ejecutar
        integracion.habilitarIntegracion(TipoSistemaHospitalario.SSO);

        // Comprobar
        assertEquals(EstadoIntegracion.HABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.SSO));
    }

    @Test
    @DisplayName("Permite deshabilitar una integración que ya está deshabilitada")
    void permiteDeshabilitarUnaIntegracionYaDeshabilitada() {
        // Preparar
        integracion.registrarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Ejecutar
        integracion.deshabilitarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Comprobar
        assertEquals(EstadoIntegracion.DESHABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.ADMISION));
    }

    @Test
    @DisplayName("Consulta el estado después de habilitar y deshabilitar una integración")
    void consultaEstadoDespuesDeHabilitarYDeshabilitar() {
        // Preparar
        integracion.registrarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Ejecutar
        integracion.habilitarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Comprobar
        assertEquals(EstadoIntegracion.HABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.ADMISION));

        // Ejecutar
        integracion.deshabilitarIntegracion(TipoSistemaHospitalario.ADMISION);

        // Comprobar
        assertEquals(EstadoIntegracion.DESHABILITADA,
                integracion.consultarEstado(TipoSistemaHospitalario.ADMISION));
    }

    @Test
    @DisplayName("Impide remove y setValue en el mapa devuelto")
    void mapaDevueltoImpideRemoveYSetValue() {
        // Preparar
        Map<TipoSistemaHospitalario, EstadoIntegracion> estados = integracion.listarIntegraciones();
        Map.Entry<TipoSistemaHospitalario, EstadoIntegracion> entrada =
                estados.entrySet().iterator().next();

        // Ejecutar y comprobar
        assertThrows(UnsupportedOperationException.class,
                () -> estados.remove(TipoSistemaHospitalario.SSO));
        assertThrows(UnsupportedOperationException.class,
                () -> entrada.setValue(EstadoIntegracion.DESHABILITADA));
    }
}

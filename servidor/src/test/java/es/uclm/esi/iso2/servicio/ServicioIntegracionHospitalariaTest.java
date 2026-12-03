package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;
import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstandarInteroperabilidad;
import es.uclm.esi.iso2.modelo.EstadoIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.modelo.TipoSistemaHospitalario;

class ServicioIntegracionHospitalariaTest {

    private IntegracionHospitalariaDoble integracionExterna;
    private ServicioIntegracionHospitalaria servicio;

    @BeforeEach
    void preparar() {
        integracionExterna = new IntegracionHospitalariaDoble();
        servicio = new ServicioIntegracionHospitalaria(integracionExterna);
    }

    @Test
    void cp01_registraSsoPendienteYDevuelveCopiaDefensiva() {
        // Preparar
        ConfiguracionIntegracion entrada = configuracion(
                "INT-SSO-01", TipoSistemaHospitalario.SSO, EstandarInteroperabilidad.OIDC_SAML);

        // Ejecutar
        ConfiguracionIntegracion registrada = servicio.registrarIntegracion(Rol.ADMINISTRADOR, entrada);

        // Comprobar
        assertEquals(EstadoIntegracion.PENDIENTE, registrada.getEstado());
        assertNotSame(entrada, registrada);
        registrada.setEstado(EstadoIntegracion.DESHABILITADA);
        assertEquals(EstadoIntegracion.PENDIENTE,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
    }

    @Test
    void cp02_registraHceConEstandarFhir() {
        // Preparar
        ConfiguracionIntegracion entrada = configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR);

        // Ejecutar
        ConfiguracionIntegracion registrada = servicio.registrarIntegracion(Rol.ADMINISTRADOR, entrada);

        // Comprobar
        assertEquals("INT-HCE-01", registrada.getIdIntegracion());
        assertEquals(TipoSistemaHospitalario.HCE, registrada.getTipoSistema());
        assertEquals(EstandarInteroperabilidad.FHIR, registrada.getEstandar());
        assertEquals(EstadoIntegracion.PENDIENTE, registrada.getEstado());
    }

    @Test
    void cp03_rechazaIdentificadorDuplicado() {
        // Preparar
        ConfiguracionIntegracion config = configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR);
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, config);

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIntegracion(Rol.ADMINISTRADOR, config));
        assertEquals(1, servicio.consultarIntegraciones(Rol.ADMINISTRADOR).size());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = Rol.class, mode = EnumSource.Mode.EXCLUDE, names = "ADMINISTRADOR")
    void cp04_rechazaRolesNoAdministradoresEnTodasLasOperaciones(Rol rol) {
        // Preparar
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR));
        ConfiguracionIntegracion otra = configuracion(
                "INT-RIS-01", TipoSistemaHospitalario.RIS_PACS, EstandarInteroperabilidad.DICOM);

        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.registrarIntegracion(rol, otra));
        assertThrows(SecurityException.class, () -> servicio.consultarIntegraciones(rol));
        assertThrows(SecurityException.class, () -> servicio.activarYVerificar(rol, "INT-HCE-01"));
        assertThrows(SecurityException.class, () -> servicio.sincronizar(rol, "INT-HCE-01", "REF-01"));
        assertThrows(SecurityException.class, () -> servicio.deshabilitarIntegracion(rol, "INT-HCE-01"));

        // Comprobar
        assertEquals(EstadoIntegracion.PENDIENTE,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        assertEquals(0, integracionExterna.getVerificaciones());
        assertEquals(0, integracionExterna.getSincronizaciones());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void cp05_rechazaIdentificadoresNulosOVacios(String id) {
        // Preparar, ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionIntegracion(
                        id, TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR, "https://hce.local"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void cp05_rechazaEndpointsNulosOVacios(String endpoint) {
        // Preparar, ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionIntegracion(
                        "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR, endpoint));
    }

    @Test
    void cp05_rechazaTipoYEstandarNulos() {
        // Preparar, ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> new ConfiguracionIntegracion(
                        "INT-HCE-01", null, EstandarInteroperabilidad.FHIR, "https://hce.local"));
        assertThrows(NullPointerException.class,
                () -> new ConfiguracionIntegracion(
                        "INT-HCE-01", TipoSistemaHospitalario.HCE, null, "https://hce.local"));
        assertThrows(NullPointerException.class,
                () -> servicio.registrarIntegracion(Rol.ADMINISTRADOR, null));
    }

    @Test
    void cp06_activaRisPacsCuandoLaVerificacionTieneExito() {
        // Preparar
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-RIS-01", TipoSistemaHospitalario.RIS_PACS, EstandarInteroperabilidad.DICOM));
        integracionExterna.configurarResultadoVerificacion(
                new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Conexión disponible"));

        // Ejecutar
        ResultadoIntegracion resultado = servicio.activarYVerificar(Rol.ADMINISTRADOR, "INT-RIS-01");

        // Comprobar
        assertTrue(resultado.isExito());
        assertEquals(EstadoIntegracion.ACTIVA, resultado.getEstado());
        assertEquals(EstadoIntegracion.ACTIVA,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        assertEquals(1, integracionExterna.getVerificaciones());
        assertEquals(EstandarInteroperabilidad.DICOM,
                integracionExterna.getUltimaConfiguracionVerificada().getEstandar());
    }

    @Test
    void cp07_marcaErrorCuandoFallaLaVerificacionDeAdmision() {
        // Preparar
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-ADM-01", TipoSistemaHospitalario.ADMISION, EstandarInteroperabilidad.HL7));
        integracionExterna.configurarResultadoVerificacion(
                new ResultadoIntegracion(false, EstadoIntegracion.ERROR_CONEXION, "No disponible"));

        // Ejecutar
        ResultadoIntegracion resultado = servicio.activarYVerificar(Rol.ADMINISTRADOR, "INT-ADM-01");

        // Comprobar
        assertEquals(false, resultado.isExito());
        assertEquals(EstadoIntegracion.ERROR_CONEXION, resultado.getEstado());
        assertEquals(EstadoIntegracion.ERROR_CONEXION,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        assertEquals(EstandarInteroperabilidad.HL7,
                integracionExterna.getUltimaConfiguracionVerificada().getEstandar());
    }

    static Stream<String> idsInvalidos() {
        return Stream.of(null, "", "   ", "INT-999");
    }

    @ParameterizedTest
    @MethodSource("idsInvalidos")
    void cp08_rechazaIdsInvalidosAlActivarSincronizarYDeshabilitar(String id) {
        // Preparar
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR));

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.activarYVerificar(Rol.ADMINISTRADOR, id));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.sincronizar(Rol.ADMINISTRADOR, id, "REF-01"));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.deshabilitarIntegracion(Rol.ADMINISTRADOR, id));
        assertEquals(0, integracionExterna.getVerificaciones());
        assertEquals(0, integracionExterna.getSincronizaciones());
    }

    @Test
    void cp09_sincronizaHceActivaYConservaEstado() {
        // Preparar
        prepararIntegracionActiva(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR);
        integracionExterna.configurarResultadoSincronizacion(
                new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Sincronización completada"));

        // Ejecutar
        ResultadoIntegracion resultado = servicio.sincronizar(
                Rol.ADMINISTRADOR, "INT-HCE-01", "REF-FHIR-001");

        // Comprobar
        assertTrue(resultado.isExito());
        assertEquals(EstadoIntegracion.ACTIVA, resultado.getEstado());
        assertEquals(EstadoIntegracion.ACTIVA,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        assertEquals(1, integracionExterna.getSincronizaciones());
        assertEquals("REF-FHIR-001", integracionExterna.getUltimaReferenciaDatos());
    }

    @Test
    void cp10_pasaRisPacsAErrorCuandoFallaLaSincronizacion() {
        // Preparar
        prepararIntegracionActiva(
                "INT-RIS-02", TipoSistemaHospitalario.RIS_PACS, EstandarInteroperabilidad.FHIR);
        integracionExterna.configurarResultadoSincronizacion(
                new ResultadoIntegracion(false, EstadoIntegracion.ERROR_CONEXION, "Fallo de sincronización"));

        // Ejecutar
        ResultadoIntegracion resultado = servicio.sincronizar(
                Rol.ADMINISTRADOR, "INT-RIS-02", "REF-ESTUDIO-02");

        // Comprobar
        assertEquals(false, resultado.isExito());
        assertEquals(EstadoIntegracion.ERROR_CONEXION, resultado.getEstado());
        assertEquals(EstadoIntegracion.ERROR_CONEXION,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        assertEquals(EstandarInteroperabilidad.FHIR,
                integracionExterna.getUltimaConfiguracionSincronizada().getEstandar());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoIntegracion.class, names = {"PENDIENTE", "ERROR_CONEXION", "DESHABILITADA"})
    void cp11_noSincronizaSiLaIntegracionNoEstaActiva(EstadoIntegracion estado) {
        // Preparar
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR));
        if (estado == EstadoIntegracion.ERROR_CONEXION) {
            integracionExterna.configurarResultadoVerificacion(
                    new ResultadoIntegracion(false, EstadoIntegracion.ERROR_CONEXION, "No disponible"));
            servicio.activarYVerificar(Rol.ADMINISTRADOR, "INT-HCE-01");
        } else if (estado == EstadoIntegracion.DESHABILITADA) {
            servicio.deshabilitarIntegracion(Rol.ADMINISTRADOR, "INT-HCE-01");
        }
        integracionExterna.reiniciarInteracciones();

        // Ejecutar
        ResultadoIntegracion resultado = servicio.sincronizar(
                Rol.ADMINISTRADOR, "INT-HCE-01", "REF-01");

        // Comprobar
        assertEquals(false, resultado.isExito());
        assertEquals(estado, resultado.getEstado());
        assertEquals("La integración no está activa", resultado.getMensaje());
        assertEquals(0, integracionExterna.getSincronizaciones());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void cp12_rechazaReferenciaDatosNulaOVacia(String referencia) {
        // Preparar
        prepararIntegracionActiva(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR);
        integracionExterna.reiniciarInteracciones();

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.sincronizar(Rol.ADMINISTRADOR, "INT-HCE-01", referencia));
        assertEquals(0, integracionExterna.getSincronizaciones());
    }

    @Test
    void cp13_deshabilitaIntegracionActiva() {
        // Preparar
        prepararIntegracionActiva(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR);

        // Ejecutar
        EstadoIntegracion estado = servicio.deshabilitarIntegracion(Rol.ADMINISTRADOR, "INT-HCE-01");

        // Comprobar
        assertEquals(EstadoIntegracion.DESHABILITADA, estado);
        assertEquals(EstadoIntegracion.DESHABILITADA,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
    }

    @Test
    void cp14_devuelveListaInmutableDeCopiasIndependientes() {
        // Preparar
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR));
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-RIS-01", TipoSistemaHospitalario.RIS_PACS, EstandarInteroperabilidad.DICOM));

        // Ejecutar
        List<ConfiguracionIntegracion> resultado = servicio.consultarIntegraciones(Rol.ADMINISTRADOR);
        resultado.getFirst().setEstado(EstadoIntegracion.DESHABILITADA);

        // Comprobar
        assertEquals(2, resultado.size());
        assertThrows(UnsupportedOperationException.class, resultado::clear);
        assertEquals(EstadoIntegracion.PENDIENTE,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
    }

    @Test
    void cp15_rechazaDependenciaNulaYResultadosExternosNulos() {
        // Preparar
        assertThrows(NullPointerException.class, () -> new ServicioIntegracionHospitalaria(null));
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(
                "INT-HCE-01", TipoSistemaHospitalario.HCE, EstandarInteroperabilidad.FHIR));
        integracionExterna.configurarResultadoVerificacion(null);

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> servicio.activarYVerificar(Rol.ADMINISTRADOR, "INT-HCE-01"));
        assertEquals(EstadoIntegracion.PENDIENTE,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());

        // Preparar la sincronización con otra integración ya activa
        integracionExterna.configurarResultadoVerificacion(
                new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Conexión disponible"));
        prepararIntegracionActiva(
                "INT-RIS-01", TipoSistemaHospitalario.RIS_PACS, EstandarInteroperabilidad.DICOM);
        integracionExterna.configurarResultadoSincronizacion(null);

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> servicio.sincronizar(Rol.ADMINISTRADOR, "INT-RIS-01", "REF-01"));
        assertEquals(EstadoIntegracion.ACTIVA,
                servicio.consultarIntegraciones(Rol.ADMINISTRADOR).get(1).getEstado());
    }

    private void prepararIntegracionActiva(
            String id,
            TipoSistemaHospitalario tipo,
            EstandarInteroperabilidad estandar) {
        servicio.registrarIntegracion(Rol.ADMINISTRADOR, configuracion(id, tipo, estandar));
        servicio.activarYVerificar(Rol.ADMINISTRADOR, id);
    }

    private static ConfiguracionIntegracion configuracion(
            String id,
            TipoSistemaHospitalario tipo,
            EstandarInteroperabilidad estandar) {
        return new ConfiguracionIntegracion(id, tipo, estandar, "https://hospital.local/integracion");
    }
}

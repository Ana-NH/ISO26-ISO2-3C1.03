package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.ConfiguracionIntegracionDto;
import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;
import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;
import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstadoIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;
import es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria;

class GestionIntegracionesAdaptadorTest {

    private static final String ENDPOINT = "https://hospital.example.test/api";

    static Stream<Arguments> combinacionesPairwise() {
        return Arrays.stream(TipoSistemaHospitalarioDto.values())
                .flatMap(tipo -> Arrays.stream(EstandarInteroperabilidadDto.values())
                        .map(estandar -> Arguments.of(tipo, estandar)));
    }

    @ParameterizedTest(name = "ADP-01-{index}: {0} × {1}")
    @MethodSource("combinacionesPairwise")
    @DisplayName("ADP-01")
    void convierteLasDieciseisCombinacionesDeTipoYEstándar(
            TipoSistemaHospitalarioDto tipo,
            EstandarInteroperabilidadDto estandar) {
        var externo = new IntegracionHospitalariaDoble();
        var adaptador = adaptador(externo);
        String id = "PAIR-" + tipo.name() + "-" + estandar.name();
        var configuracion = new ConfiguracionIntegracionDto(id, tipo, estandar, ENDPOINT);

        var registrada = adaptador.registrarIntegracion(Rol.ADMINISTRADOR, configuracion);
        var consultada = adaptador.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst();

        assertAll(
                () -> assertEquals(id, registrada.idIntegracion()),
                () -> assertEquals(tipo, registrada.tipoSistema()),
                () -> assertEquals(estandar, registrada.estandar()),
                () -> assertEquals(EstadoIntegracionDto.PENDIENTE, registrada.estado()),
                () -> assertEquals(registrada, consultada));
    }

    @Test
    @DisplayName("ADP-02")
    void mapeaResultadosPositivoYNegativoDeVerificacion() {
        var externo = new IntegracionHospitalariaDoble();
        var adaptador = adaptador(externo);
        registrar(adaptador, "VERIFY-01");

        externo.configurarResultadoVerificacion(
                new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Disponible"));
        var positivo = adaptador.activarYVerificar(Rol.ADMINISTRADOR, "VERIFY-01");
        assertAll(
                () -> assertTrue(positivo.exito()),
                () -> assertEquals(EstadoIntegracionDto.ACTIVA, positivo.estado()),
                () -> assertEquals("Disponible", positivo.mensaje()));

        registrar(adaptador, "VERIFY-02");
        externo.configurarResultadoVerificacion(
                new ResultadoIntegracion(false, EstadoIntegracion.ERROR_CONEXION, "No disponible"));
        var negativo = adaptador.activarYVerificar(Rol.ADMINISTRADOR, "VERIFY-02");
        assertAll(
                () -> assertFalse(negativo.exito()),
                () -> assertEquals(EstadoIntegracionDto.ERROR_CONEXION, negativo.estado()),
                () -> assertEquals("No disponible", negativo.mensaje()),
                () -> assertEquals(2, externo.getVerificaciones()));
    }

    @Test
    @DisplayName("ADP-03")
    void consultaTodosLosEstadosDeshabilitaYDevuelveListaInmutable() {
        var externo = new IntegracionHospitalariaDoble();
        var adaptador = adaptador(externo);
        registrar(adaptador, "STATE-P");
        registrar(adaptador, "STATE-A");
        registrar(adaptador, "STATE-E");
        registrar(adaptador, "STATE-D");

        adaptador.activarYVerificar(Rol.ADMINISTRADOR, "STATE-A");
        externo.configurarResultadoVerificacion(
                new ResultadoIntegracion(false, EstadoIntegracion.ERROR_CONEXION, "No disponible"));
        adaptador.activarYVerificar(Rol.ADMINISTRADOR, "STATE-E");
        EstadoIntegracionDto deshabilitado =
                adaptador.deshabilitarIntegracion(Rol.ADMINISTRADOR, "STATE-D");

        var integraciones = adaptador.consultarIntegraciones(Rol.ADMINISTRADOR);
        assertEquals(EstadoIntegracionDto.DESHABILITADA, deshabilitado);
        assertEquals(
                java.util.Map.of(
                        "STATE-P", EstadoIntegracionDto.PENDIENTE,
                        "STATE-A", EstadoIntegracionDto.ACTIVA,
                        "STATE-E", EstadoIntegracionDto.ERROR_CONEXION,
                        "STATE-D", EstadoIntegracionDto.DESHABILITADA),
                integraciones.stream().collect(java.util.stream.Collectors.toMap(
                        item -> item.idIntegracion(), item -> item.estado())));
        assertThrows(UnsupportedOperationException.class, integraciones::clear);
    }

    @Test
    @DisplayName("ADP-04")
    void conservaPrecedenciaDeAutorizacionYPropagaValidacionesDelServicio() {
        var externo = new IntegracionHospitalariaDoble();
        var adaptador = adaptador(externo);
        ConfiguracionIntegracionDto nula = null;

        assertThrows(
                SecurityException.class,
                () -> adaptador.registrarIntegracion(Rol.PACIENTE, nula));
        assertThrows(
                NullPointerException.class,
                () -> adaptador.registrarIntegracion(Rol.ADMINISTRADOR, nula));
        assertThrows(
                IllegalArgumentException.class,
                () -> adaptador.registrarIntegracion(
                        Rol.ADMINISTRADOR,
                        new ConfiguracionIntegracionDto("", TipoSistemaHospitalarioDto.HCE,
                                EstandarInteroperabilidadDto.FHIR, ENDPOINT)));
        assertThrows(
                IllegalArgumentException.class,
                () -> adaptador.registrarIntegracion(
                        Rol.ADMINISTRADOR,
                        new ConfiguracionIntegracionDto("INVALID-ENDPOINT", TipoSistemaHospitalarioDto.HCE,
                                EstandarInteroperabilidadDto.FHIR, "   ")));
        assertThrows(
                IllegalArgumentException.class,
                () -> adaptador.registrarIntegracion(
                        Rol.ADMINISTRADOR,
                        new ConfiguracionIntegracionDto(null, TipoSistemaHospitalarioDto.HCE,
                                EstandarInteroperabilidadDto.FHIR, ENDPOINT)));
        assertThrows(
                IllegalArgumentException.class,
                () -> adaptador.registrarIntegracion(
                        Rol.ADMINISTRADOR,
                        new ConfiguracionIntegracionDto("NULL-ENDPOINT", TipoSistemaHospitalarioDto.HCE,
                                EstandarInteroperabilidadDto.FHIR, null)));
        assertThrows(
                NullPointerException.class,
                () -> adaptador.registrarIntegracion(
                        Rol.ADMINISTRADOR,
                        new ConfiguracionIntegracionDto("INVALID-TYPE", null,
                                EstandarInteroperabilidadDto.FHIR, ENDPOINT)));
        assertThrows(
                NullPointerException.class,
                () -> adaptador.registrarIntegracion(
                        Rol.ADMINISTRADOR,
                        new ConfiguracionIntegracionDto("INVALID-STANDARD", TipoSistemaHospitalarioDto.HCE,
                                null, ENDPOINT)));

        registrar(adaptador, "DUPLICATE");
        assertThrows(
                IllegalArgumentException.class,
                () -> registrar(adaptador, "DUPLICATE"));
        assertEquals(0, externo.getVerificaciones());
    }

    @Test
    @DisplayName("ADP-05")
    void rechazaServicioNulo() {
        assertThrows(NullPointerException.class, () -> new GestionIntegracionesAdaptador(null));
    }

    private static GestionIntegracionesAdaptador adaptador(IntegracionHospitalariaDoble externo) {
        return new GestionIntegracionesAdaptador(new ServicioIntegracionHospitalaria(externo));
    }

    private static void registrar(GestionIntegracionesAdaptador adaptador, String id) {
        adaptador.registrarIntegracion(
                Rol.ADMINISTRADOR,
                new ConfiguracionIntegracionDto(
                        id,
                        TipoSistemaHospitalarioDto.HCE,
                        EstandarInteroperabilidadDto.FHIR,
                        ENDPOINT));
    }

}

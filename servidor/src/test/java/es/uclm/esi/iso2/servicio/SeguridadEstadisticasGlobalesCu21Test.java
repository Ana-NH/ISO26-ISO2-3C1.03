package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU21_GENERAR_ESTADISTICAS_GLOBALES;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;

/**
 * Pruebas de seguridad e integración del CU21 / RF21.
 */
class SeguridadEstadisticasGlobalesCu21Test {

    private final ComposicionCitasAdministrativas.ConEstadisticasGlobales montaje =
            ComposicionCitasAdministrativas
                    .enMemoriaConEstadisticasGlobales(
                            Optional::empty,
                            "TAC"::equals,
                            FixtureCu18.proveedor(),
                            FixtureCu18.semilla());

    private String abrir(String login) {
        return FixtureCu18.abrir(
                montaje.sesiones(), login);
    }

    @Test
    void cp22AdministradorAutorizado() {

        // Preparar
        String referencia = abrir("a01");

        GestionEstadisticasGlobales contrato =
                montaje.estadisticasGlobales(referencia);

        // Ejecutar
        var resultado = contrato.generarEstadisticas();

        // Comprobar
        assertNotNull(resultado);

        assertEquals(
                new EstadisticasGlobalesDto(
                        0, 0, 0, 0,
                        0, 0, 0,
                        0, 0, 0,
                        0.0, 0.0,
                        Map.of(), Map.of()),
                resultado);
    }

    @ParameterizedTest(name = "CP-23 {0}")
    @ValueSource(strings = {
        "p01",
        "m01",
        "t01"
    })
    void cp23RolesNoAutorizados(String login) {

        // Preparar
        String referencia = abrir(login);

        var contrato =
                montaje.estadisticasGlobales(referencia);

        // Ejecutar y comprobar
        assertThrows(
                SecurityException.class,
                contrato::generarEstadisticas);
    }

    @ParameterizedTest(name = "CP-24 {0}")
    @ValueSource(strings = {
        "",
        " ",
        "referencia-inexistente"
    })
    void cp24SesionInvalida(String referencia) {

        var contrato =
                montaje.estadisticasGlobales(referencia);

        assertThrows(
                SecurityException.class,
                contrato::generarEstadisticas);
    }

    @Test
    void cp25SesionCerrada() {

        // Preparar
        String referencia = abrir("a01");

        var contrato =
                montaje.estadisticasGlobales(referencia);

        assertNotNull(contrato.generarEstadisticas());

        // Ejecutar
        montaje.sesiones().cerrarSesion(referencia);

        // Comprobar
        assertThrows(
                SecurityException.class,
                contrato::generarEstadisticas);
    }

    @Test
    void cp26NuevaSesionNoReactivaLaAnterior() {

        // Preparar
        String anterior = abrir("a01");

        var contratoAnterior =
                montaje.estadisticasGlobales(anterior);

        montaje.sesiones().cerrarSesion(anterior);

        // Ejecutar
        String nueva = abrir("a01");

        var contratoNuevo =
                montaje.estadisticasGlobales(nueva);

        // Comprobar
        assertNotEquals(anterior, nueva);

        assertNotNull(
                contratoNuevo.generarEstadisticas());

        assertThrows(
                SecurityException.class,
                contratoAnterior::generarEstadisticas);
    }

    @Test
    void cp27PermisoEnCatalogo() {

        // Preparar
        String referencia = abrir("a01");

        var roles =
                montaje.rolesPermisos(referencia);

        // Ejecutar
        var permiso = roles.consultarCatalogoPermisos()
                .stream()
                .filter(p -> p.permiso()
                        == CU21_GENERAR_ESTADISTICAS_GLOBALES)
                .findFirst()
                .orElseThrow();

        // Comprobar
        assertEquals(
                Set.of(ADMINISTRADOR),
                permiso.rolesElegibles());

        assertTrue(permiso.aplicado());
        assertFalse(permiso.esencial());
    }

    @Test
    void cp28PermisoConcedidoAlAdministrador() {

        // Preparar
        String referencia = abrir("a01");

        var roles =
                montaje.rolesPermisos(referencia);

        // Ejecutar
        var perfil =
                roles.consultarPermisosRol(ADMINISTRADOR);

        // Comprobar
        assertTrue(
                perfil.permisos().contains(
                        CU21_GENERAR_ESTADISTICAS_GLOBALES));

        assertFalse(perfil.editable());
    }

    @Test
    void cp29ComposicionAnteriorSinCu21() {

        // Preparar
        var anterior = FixtureCu18.composicion();

        String referencia = FixtureCu18.abrir(
                anterior.sesiones(), "a01");

        var roles =
                anterior.rolesPermisos(referencia);

        // Ejecutar
        var permiso = roles.consultarCatalogoPermisos()
                .stream()
                .filter(p -> p.permiso()
                        == CU21_GENERAR_ESTADISTICAS_GLOBALES)
                .findFirst()
                .orElseThrow();

        // Comprobar
        assertFalse(permiso.aplicado());

        assertFalse(
                roles.consultarPermisosRol(ADMINISTRADOR)
                        .permisos()
                        .contains(
                                CU21_GENERAR_ESTADISTICAS_GLOBALES));

        assertThrows(
                IllegalStateException.class,
                () -> anterior.estadisticasGlobales(referencia));
    }

    @Test
    void cp30ConsultasIndependientesDeAdministradores() {

        // Preparar
        String primera = abrir("a01");
        String segunda = abrir("a02");

        var contratoPrimero =
                montaje.estadisticasGlobales(primera);

        var contratoSegundo =
                montaje.estadisticasGlobales(segunda);

        // Ejecutar
        var resultadoPrimero =
                contratoPrimero.generarEstadisticas();

        var resultadoSegundo =
                contratoSegundo.generarEstadisticas();

        // Comprobar
        assertEquals(resultadoPrimero, resultadoSegundo);

        montaje.sesiones().cerrarSesion(primera);

        assertThrows(
                SecurityException.class,
                contratoPrimero::generarEstadisticas);

        assertNotNull(
                contratoSegundo.generarEstadisticas());
    }
}
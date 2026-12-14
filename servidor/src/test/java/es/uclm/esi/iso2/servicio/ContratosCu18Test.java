package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_CONSULTAR_CITAS;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.*;

/** CT-01 a CT-05: contratos y proyecciones públicas del servidor CU18. */
class ContratosCu18Test {
    private static final UsuarioAutenticableDto USUARIO = FixtureCu18.USUARIOS.get(2);
    private static final PermisosRolDto PERFIL = FixtureCu18.perfil(PACIENTE);

    @Test
    void ct01FirmasEnumeradosYRoles() throws NoSuchMethodException {
        assertEquals(7, GestionRolesPermisos.class.getDeclaredMethods().length);
        firma("consultarUsuarios", List.class, UsuarioAutenticableDto.class);
        firma("consultarRoles", List.class, Rol.class);
        firma("consultarCatalogoPermisos", List.class, PermisoDto.class);
        firma("consultarPermisosRol", PermisosRolDto.class, null, Rol.class);
        firma("cambiarRolUsuario", ResultadoRolUsuarioDto.class, null, String.class, Rol.class, long.class);
        firma("concederPermiso", ResultadoPermisosRolDto.class, null, Rol.class, PermisoFuncional.class, long.class);
        firma("retirarPermiso", ResultadoPermisosRolDto.class, null, Rol.class, PermisoFuncional.class, long.class);
        assertEquals(FixtureCu18.ROLES, List.of(Rol.values()));
        var esperados = FixtureCu18.PERMISOS.values().stream().flatMap(Set::stream).collect(Collectors.toSet());
        assertEquals(27, esperados.size());
        assertTrue(esperados.add(PermisoFuncional.CU16_GENERAR_INFORMES));
        assertTrue(esperados.add(PermisoFuncional.CU21_GENERAR_ESTADISTICAS_GLOBALES));
        assertEquals(29, PermisoFuncional.values().length);
        assertEquals(esperados, Set.of(PermisoFuncional.values()));
    }

    private static void firma(String nombre, Class<?> retorno, Class<?> elemento, Class<?>... parametros)
            throws NoSuchMethodException {
        Method metodo = GestionRolesPermisos.class.getDeclaredMethod(nombre, parametros);
        assertEquals(retorno, metodo.getReturnType());
        assertEquals(elemento == null ? retorno.getTypeName() : retorno.getTypeName() + "<" + elemento.getName() + ">",
                metodo.getGenericReturnType().getTypeName());
        assertArrayEquals(new Class<?>[] {ErrorRolesPermisos.class}, metodo.getExceptionTypes());
    }

    enum CampoDto { VALIDOS, ID_NULO, ETIQUETA_NULA, ROL_USUARIO_NULO, ROL_PERFIL_NULO,
        SET_NULO, ID_BLANCO, ETIQUETA_BLANCA, REVISION_USUARIO_NEGATIVA, REVISION_PERFIL_NEGATIVA }

    @ParameterizedTest(name = "CT-02 {0}")
    @EnumSource(CampoDto.class)
    void ct02CamposYLimites(CampoDto variante) {
        switch (variante) {
            case VALIDOS -> {
                assertEquals(USUARIO, new UsuarioAutenticableDto(FixtureCu18.id(11), "Cuenta P01", PACIENTE, true, 0));
                assertEquals(PERFIL, new PermisosRolDto(PACIENTE, FixtureCu18.PERMISOS.get(PACIENTE), true, 0));
                assertEquals(0L, new PermisosRolDto(PACIENTE, Set.of(), true, 0).revision());
            }
            case ID_NULO -> assertThrows(NullPointerException.class,
                    () -> new UsuarioAutenticableDto(null, "Cuenta P01", PACIENTE, true, 0));
            case ETIQUETA_NULA -> assertThrows(NullPointerException.class,
                    () -> new UsuarioAutenticableDto(FixtureCu18.id(11), null, PACIENTE, true, 0));
            case ROL_USUARIO_NULO -> assertThrows(NullPointerException.class,
                    () -> new UsuarioAutenticableDto(FixtureCu18.id(11), "Cuenta P01", null, true, 0));
            case ROL_PERFIL_NULO -> assertThrows(NullPointerException.class,
                    () -> new PermisosRolDto(null, Set.of(), true, 0));
            case SET_NULO -> assertThrows(NullPointerException.class,
                    () -> new PermisosRolDto(PACIENTE, null, true, 0));
            case ID_BLANCO -> assertThrows(IllegalArgumentException.class,
                    () -> new UsuarioAutenticableDto(" ", "Cuenta P01", PACIENTE, true, 0));
            case ETIQUETA_BLANCA -> assertThrows(IllegalArgumentException.class,
                    () -> new UsuarioAutenticableDto(FixtureCu18.id(11), " ", PACIENTE, true, 0));
            case REVISION_USUARIO_NEGATIVA -> assertThrows(IllegalArgumentException.class,
                    () -> new UsuarioAutenticableDto(FixtureCu18.id(11), "Cuenta P01", PACIENTE, true, -1));
            case REVISION_PERFIL_NEGATIVA -> assertThrows(IllegalArgumentException.class,
                    () -> new PermisosRolDto(PACIENTE, Set.of(), true, -1));
        }
        assertEquals(0L, USUARIO.revision());
        assertEquals(0L, PERFIL.revision());
    }

    @Test
    void ct03aPermisoCopiaDefensiva() {
        var origen = new HashSet<>(Set.of(PACIENTE));
        var dto = new PermisoDto(CU01_CONSULTAR_CITAS, origen, false, true);
        origen.clear();
        origen.add(MEDICO);
        assertEquals(Set.of(PACIENTE), dto.rolesElegibles());
        assertThrows(UnsupportedOperationException.class, () -> dto.rolesElegibles().add(ADMINISTRADOR));
        assertEquals(Set.of(PACIENTE), dto.rolesElegibles());
    }

    @Test
    void ct03bPerfilCopiaDefensiva() {
        var origen = new HashSet<>(Set.of(CU01_CONSULTAR_CITAS));
        var dto = new PermisosRolDto(PACIENTE, origen, true, 0);
        origen.clear();
        assertEquals(Set.of(CU01_CONSULTAR_CITAS), dto.permisos());
        assertThrows(UnsupportedOperationException.class, () -> dto.permisos().clear());
        assertEquals(Set.of(CU01_CONSULTAR_CITAS), dto.permisos());
    }

    @Test
    void ct03cSinRolesElegibles() {
        assertThrows(IllegalArgumentException.class,
                () -> new PermisoDto(CU01_CONSULTAR_CITAS, Set.of(), false, true));
        assertThrows(NullPointerException.class,
                () -> new PermisoDto(null, Set.of(PACIENTE), false, true));
        assertThrows(NullPointerException.class,
                () -> new PermisoDto(CU01_CONSULTAR_CITAS, null, false, true));
    }

    @ParameterizedTest(name = "CT-04 variante {0}")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void ct04Resultados(int variante) {
        assertEquals(Set.of(CAMBIO_APLICADO, SIN_CAMBIO), Set.of(EstadoModificacion.values()));
        switch (variante) {
            case 1 -> {
                assertEquals(USUARIO, new ResultadoRolUsuarioDto(SIN_CAMBIO, USUARIO).usuario());
                assertEquals(CAMBIO_APLICADO, new ResultadoRolUsuarioDto(CAMBIO_APLICADO, USUARIO).estado());
            }
            case 2 -> {
                assertEquals(PERFIL, new ResultadoPermisosRolDto(SIN_CAMBIO, PERFIL).perfil());
                assertEquals(CAMBIO_APLICADO, new ResultadoPermisosRolDto(CAMBIO_APLICADO, PERFIL).estado());
            }
            case 3 -> assertThrows(NullPointerException.class, () -> new ResultadoRolUsuarioDto(null, USUARIO));
            case 4 -> assertThrows(NullPointerException.class, () -> new ResultadoRolUsuarioDto(SIN_CAMBIO, null));
            case 5 -> assertThrows(NullPointerException.class, () -> new ResultadoPermisosRolDto(null, PERFIL));
            case 6 -> assertThrows(NullPointerException.class, () -> new ResultadoPermisosRolDto(SIN_CAMBIO, null));
            default -> throw new AssertionError("Variante CT-04 desconocida");
        }
    }

    static Stream<String> codigos() {
        return Stream.of("ACCESO_DENEGADO", "ENTRADA_INVALIDA", "USUARIO_NO_ENCONTRADO",
                "CAMBIO_NO_PERMITIDO", "CONFLICTO", "FALLO_PERSISTENCIA");
    }

    @ParameterizedTest(name = "CT-05 Roles {0}")
    @MethodSource("codigos")
    void ct05ErroresRoles(String nombre) {
        var codigo = CodigoErrorRolesPermisos.valueOf(nombre);
        var error = new ErrorRolesPermisos(codigo);
        assertEquals(codigo, error.codigo());
        assertEquals(nombre, error.getMessage());
        assertNull(error.getCause());
        assertEquals(6, CodigoErrorRolesPermisos.values().length);
    }

    @ParameterizedTest(name = "CT-05 Citas {0}")
    @ValueSource(strings = {"SESION_INVALIDA", "ACCESO_DENEGADO"})
    void ct05ErroresCitas(String nombre) {
        var codigo = CodigoErrorAccesoCitas.valueOf(nombre);
        var error = new ErrorAccesoCitas(codigo);
        assertEquals(codigo, error.codigo());
        assertEquals(nombre, error.getMessage());
        assertNull(error.getCause());
        assertEquals(2, CodigoErrorAccesoCitas.values().length);
    }

    @Test
    void ct05CodigoRolesNulo() {
        assertThrows(NullPointerException.class, () -> new ErrorRolesPermisos(null));
    }

    @Test
    void ct05CodigoCitasNulo() {
        assertThrows(NullPointerException.class, () -> new ErrorAccesoCitas(null));
    }

    @Test
    void ct05ProyeccionesSinCredencialesNiVinculos() {
        componentes(UsuarioAutenticableDto.class, "idUsuario", "etiqueta", "rol", "habilitado", "revision");
        componentes(PermisoDto.class, "permiso", "rolesElegibles", "esencial", "aplicado");
        componentes(PermisosRolDto.class, "rol", "permisos", "editable", "revision");
        componentes(ResultadoRolUsuarioDto.class, "estado", "usuario");
        componentes(ResultadoPermisosRolDto.class, "estado", "perfil");
        var composicion = FixtureCu18.composicion();
        var admin = FixtureCu18.admin(composicion);
        assertEquals(FixtureCu18.esperada(), FixtureCu18.configuracion(admin));
        assertEquals(new ResultadoRolUsuarioDto(SIN_CAMBIO, USUARIO),
                admin.cambiarRolUsuario(USUARIO.idUsuario(), PACIENTE, 0));
        assertEquals(new ResultadoPermisosRolDto(SIN_CAMBIO, PERFIL),
                admin.concederPermiso(PACIENTE, CU01_CONSULTAR_CITAS, 0));
    }

    private static void componentes(Class<?> dto, String... nombres) {
        assertTrue(dto.isRecord());
        assertEquals(List.of(nombres), Arrays.stream(dto.getRecordComponents()).map(RecordComponent::getName).toList());
    }
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static es.uclm.esi.iso2.contratos.Rol.PACIENTE;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.ErrorRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;

/** Q-01 a Q-03: consultas directas, precedencia y estabilidad de las proyecciones. */
class ConsultasCu18Test {
    enum Consulta {
        USUARIOS, ROLES, CATALOGO, PERFIL;

        Object ejecutar(GestionRolesPermisos contrato, boolean rolNulo) {
            return switch (this) {
                case USUARIOS -> contrato.consultarUsuarios();
                case ROLES -> contrato.consultarRoles();
                case CATALOGO -> contrato.consultarCatalogoPermisos();
                case PERFIL -> contrato.consultarPermisosRol(rolNulo ? null : PACIENTE);
            };
        }

        Object esperado() {
            return switch (this) {
                case USUARIOS -> FixtureCu18.USUARIOS;
                case ROLES -> FixtureCu18.ROLES;
                case CATALOGO -> FixtureCu18.CATALOGO;
                case PERFIL -> FixtureCu18.perfil(PACIENTE);
            };
        }
    }

    @ParameterizedTest(name = "Q-01 {0}")
    @EnumSource(Consulta.class)
    void q01ConsultasAutorizadas(Consulta consulta) {
        var admin = FixtureCu18.admin(FixtureCu18.composicion());
        assertEquals(consulta.esperado(), consulta.ejecutar(admin, false));
    }

    enum Actor { PACIENTE, MEDICO, ADMINISTRATIVO, INVALIDA, EXPIRADA, REVOCADA }

    static Stream<Arguments> denegaciones() {
        return Arrays.stream(Consulta.values()).flatMap(consulta -> Arrays.stream(Actor.values())
                .map(actor -> Arguments.of(consulta, actor)));
    }

    @ParameterizedTest(name = "Q-02 {0} / {1}")
    @MethodSource("denegaciones")
    void q02DenegacionAntesDeExponerOValidar(Consulta consulta, Actor actor) {
        var fixture = new FixtureCu18.Controlado();
        String referencia = switch (actor) {
            case PACIENTE -> fixture.abrir("p01");
            case MEDICO -> fixture.abrir("m01");
            case ADMINISTRATIVO -> fixture.abrir("t01");
            case INVALIDA -> "ref!";
            case EXPIRADA -> {
                String ref = fixture.abrir("a01");
                fixture.nanos.set(FixtureCu18.INACTIVIDAD.toNanos());
                yield ref;
            }
            case REVOCADA -> {
                String ref = fixture.abrir("a01");
                fixture.sesiones.cerrarSesion(ref);
                yield ref;
            }
        };
        // El observador nace después de preparar la expiración y no renueva al actor.
        var observador = fixture.contrato(fixture.abrir("a02"));
        var antes = FixtureCu18.configuracion(observador);
        assertEquals(FixtureCu18.esperada(), antes);
        var error = assertThrows(ErrorRolesPermisos.class,
                () -> consulta.ejecutar(fixture.contrato(referencia), true));
        assertEquals(ACCESO_DENEGADO, error.codigo());
        assertEquals("ACCESO_DENEGADO", error.getMessage());
        assertNull(error.getCause());
        assertEquals(antes, FixtureCu18.configuracion(observador));
    }

    @Test
    void q02AdministradorSiRecibeErrorDeEntrada() {
        var admin = FixtureCu18.admin(FixtureCu18.composicion());
        var antes = FixtureCu18.configuracion(admin);
        var error = assertThrows(ErrorRolesPermisos.class, () -> admin.consultarPermisosRol(null));
        assertEquals(ENTRADA_INVALIDA, error.codigo());
        assertEquals(antes, FixtureCu18.configuracion(admin));
    }

    @ParameterizedTest(name = "Q-03 {0}")
    @EnumSource(Consulta.class)
    void q03ColeccionesInmutables(Consulta consulta) {
        var composicion = FixtureCu18.composicion();
        var admin = FixtureCu18.admin(composicion);
        var observador = composicion.rolesPermisos(FixtureCu18.abrir(composicion.sesiones(), "a02"));
        var antes = FixtureCu18.configuracion(observador);
        assertThrows(UnsupportedOperationException.class, () -> {
            switch (consulta) {
                case USUARIOS -> admin.consultarUsuarios().clear();
                case ROLES -> admin.consultarRoles().clear();
                case CATALOGO -> admin.consultarCatalogoPermisos().clear();
                case PERFIL -> admin.consultarPermisosRol(PACIENTE).permisos().clear();
            }
        });
        assertEquals(antes, FixtureCu18.configuracion(observador));
        assertEquals(consulta.esperado(), consulta.ejecutar(admin, false));
    }
}

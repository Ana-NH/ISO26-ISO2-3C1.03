package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import es.uclm.esi.iso2.cliente.modelo.EstadoRolesPermisos;

class EstadoRolesPermisosTest {
    @Test
    @DisplayName("MOD-01")
    void reemplazarUsuarios() {
        var estado = new EstadoRolesPermisos();
        var uno = usuario(ID, "Cuenta", PACIENTE, true, 0);
        var dos = usuario(OTRO, "Cuenta", PACIENTE, true, 0);
        assertTrue(estado.usuarios().isEmpty());
        estado.cargarUsuarios(List.of(uno));
        assertEquals("", estado.identificadorVisible(uno));
        estado.seleccionarUsuario(ID);
        estado.cargarUsuarios(List.of(uno, dos));
        assertEquals(ID, estado.identificadorVisible(uno));
        assertEquals(OTRO, estado.identificadorVisible(dos));
        assertSame(uno, estado.usuario());
        var retorno = usuario(ID, "Cuenta", MEDICO, true, 1);
        estado.cargarUsuarios(List.of(retorno));
        assertSame(retorno, estado.usuario());
        estado.cargarUsuarios(List.of());
        assertNull(estado.usuario());
        assertNull(estado.destino());
    }

    @Test
    @DisplayName("MOD-02")
    void conservaRevisionLiteral() {
        var estado = new EstadoRolesPermisos();
        estado.cargarRoles(List.of(PACIENTE, MEDICO));
        estado.cargarUsuarios(List.of(usuario(ID, "Cuenta", PACIENTE, true, 0)));
        estado.seleccionarUsuario(ID);
        for (long revision : new long[] { 0, 1, Long.MAX_VALUE }) {
            estado.seleccionarDestino(MEDICO);
            estado.actualizarUsuario(usuario(ID, "Cuenta", MEDICO, true, revision));
            assertEquals(revision, estado.usuario().revision());
            assertNull(estado.destino());
        }
        estado.seleccionarUsuario("desconocido");
        assertNull(estado.usuario());
    }

    @Test
    @DisplayName("MOD-03")
    void limpiarPerfilYSusSelecciones() {
        var estado = new EstadoRolesPermisos();
        estado.cargarRoles(List.of(PACIENTE, MEDICO));
        estado.seleccionarRol(PACIENTE);
        estado.cargarCatalogo(List.of(permiso(C, PACIENTE, false, true)));
        estado.seleccionarPermiso(C);
        estado.cargarPerfil(perfil(PACIENTE, 1, C));
        assertTrue(estado.puedeEditarPermiso(false));
        estado.cargarCatalogo(List.of(permiso(G, PACIENTE, false, true)));
        assertNull(estado.permiso());
        estado.seleccionarRol(MEDICO);
        assertNull(estado.perfil());
        estado.cargarPerfil(perfil(MEDICO, Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, estado.perfil().revision());
        estado.cargarRoles(List.of(PACIENTE));
        assertNull(estado.rol());
        assertNull(estado.perfil());
    }

    @Test
    @DisplayName("MOD-04")
    void idsDuplicadosBloqueanSoloLaCuentaAmbigua() {
        for (String etiqueta : List.of("Cuenta", "Otra etiqueta")) {
            var estado = new EstadoRolesPermisos();
            estado.cargarRoles(List.of(PACIENTE, MEDICO));
            estado.cargarUsuarios(List.of(usuario(ID, "Cuenta", PACIENTE, true, 0),
                    usuario(ID, etiqueta, PACIENTE, true, 1), usuario(OTRO, "Tercera", PACIENTE, true, 0)));
            estado.seleccionarUsuario(ID);
            estado.seleccionarDestino(MEDICO);
            assertFalse(estado.puedeCambiarRol());
            estado.seleccionarUsuario(OTRO);
            estado.seleccionarDestino(MEDICO);
            assertTrue(estado.puedeCambiarRol());
            assertEquals(3, estado.usuarios().size());
        }
    }
}

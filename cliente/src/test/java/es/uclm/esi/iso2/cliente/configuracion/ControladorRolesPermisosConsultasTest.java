package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.ACCESO_DENEGADO;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.ErrorRolesPermisos;

class ControladorRolesPermisosConsultasTest {
    static Stream<Arguments> consultas() throws IOException { return filas("C"); }

    @ParameterizedTest(name = "{0}")
    @MethodSource("consultas")
    void consulta(String id, String recurso, String momento, String respuesta) {
        try (var e = new EntornoCu18()) {
            boolean permisos = recurso.equals("catalogo") || recurso.equals("perfil");
            boolean recarga = momento.equals("recarga");
            if (recarga || permisos) {
                e.cargar();
                if (recarga && permisos) {
                    e.cargarPerfil(PACIENTE);
                }
            }

            var llamadas = new AtomicInteger();
            switch (recurso) {
                case "usuarios" -> e.servicio.leerUsuarios = () -> responder(respuesta, llamadas,
                        () -> List.of(usuario(OTRO, "Otra cuenta", MEDICO, true, 1)), List.of());
                case "roles" -> e.servicio.leerRoles = () -> responder(respuesta, llamadas,
                        () -> List.of(PACIENTE, ADMINISTRADOR), List.of());
                case "catalogo" -> e.servicio.leerCatalogo = () -> responder(respuesta, llamadas,
                        () -> List.of(permiso(G, PACIENTE, false, false)), List.of());
                case "perfil" -> e.servicio.leerPerfil = rol -> responder(respuesta, llamadas,
                        () -> perfil(rol, 1, G), null);
                default -> throw new AssertionError(recurso);
            }

            if (recarga) {
                e.click("Actualizar");
            } else if (permisos) {
                e.pestanaPermisos();
                if (recurso.equals("perfil")) {
                    e.seleccionarRol(PACIENTE);
                }
            } else {
                e.activar();
            }
            switch (respuesta) {
                case "denegada" -> {
                    esperar(() -> e.mensaje("No se puede acceder"));
                    edt(() -> {
                        assertEquals(0, e.tabla().getRowCount());
                        assertFalse(boton(e.vista, "Actualizar").isEnabled());
                        assertNotNull(e.sesion.get());
                    });
                }
                case "tecnica" -> {
                    String nombre = recurso.equals("catalogo") ? "catálogo" : recurso;
                    esperar(() -> e.mensaje("No se pudo actualizar: " + nombre));
                    assertFalse(e.habilitado(permisos ? "Retirar permiso" : "Cambiar rol"));
                }
                case "vacia" -> {
                    esperar(() -> llamadas.get() == 1 && e.mensaje("No hay usuarios para mostrar")
                            && boton(e.vista, "Actualizar").isEnabled());
                    edt(() -> assertEquals(0, e.tabla().getRowCount()));
                    assertFalse(e.habilitado("Cambiar rol"));
                }
                case "normal" -> esperar(() -> switch (recurso) {
                    case "usuarios" -> e.tabla().getRowCount() == 1
                            && "Otra cuenta".equals(e.tabla().getValueAt(0, 0));
                    case "roles" -> e.combo().getItemCount() == 2;
                    case "catalogo" -> e.tabla().getRowCount() == 1
                            && "Pendiente".equals(e.tabla().getValueAt(0, 2));
                    case "perfil" -> e.tabla().getRowCount() == 2
                            && "Sin conceder".equals(e.tabla().getValueAt(0, 1))
                            && "Concedido".equals(e.tabla().getValueAt(1, 1));
                    default -> throw new AssertionError(recurso);
                });
                default -> fail(respuesta);
            }
            assertEquals(1, llamadas.get(), id);
            assertTrue(e.servicio.escrituras.isEmpty());
        }
    }

    private static <T> T responder(String respuesta, AtomicInteger llamadas, Supplier<T> normal, T vacio) {
        llamadas.incrementAndGet();
        return switch (respuesta) {
            case "normal" -> normal.get();
            case "vacia" -> vacio;
            case "denegada" -> throw new ErrorRolesPermisos(ACCESO_DENEGADO);
            case "tecnica" -> throw new IllegalStateException("Fallo de prueba");
            default -> throw new AssertionError(respuesta);
        };
    }

    @Test
    @DisplayName("CON-02")
    void recuperarRecursosIndependientes() {
        for (String recurso : List.of("usuarios", "roles", "catálogo", "perfil")) {
            try (var e = new EntornoCu18()) {
                e.cargar();
                boolean permisos = List.of("catálogo", "perfil").contains(recurso);
                if (permisos) {
                    e.cargarPerfil(PACIENTE);
                }
                switch (recurso) {
                    case "usuarios" -> e.servicio.leerUsuarios = ControladorRolesPermisosConsultasTest::fallar;
                    case "roles" -> e.servicio.leerRoles = ControladorRolesPermisosConsultasTest::fallar;
                    case "catálogo" -> e.servicio.leerCatalogo = ControladorRolesPermisosConsultasTest::fallar;
                    case "perfil" -> e.servicio.leerPerfil = rol -> fallar();
                    default -> throw new AssertionError(recurso);
                }
                e.click("Actualizar");
                esperar(() -> e.mensaje("No se pudo actualizar: " + recurso)
                        && boton(e.vista, "Actualizar").isEnabled());
                edt(() -> assertEquals(permisos ? 2 : 1, e.tabla().getRowCount()));
                e.servicio.leerUsuarios = () -> e.servicio.usuarios;
                e.servicio.leerRoles = () -> e.servicio.roles;
                e.servicio.leerCatalogo = () -> e.servicio.catalogo;
                e.servicio.leerPerfil = rol -> perfil(rol, 2, C);
                e.click("Actualizar");
                if (permisos) {
                    e.seleccionarFila(0);
                    esperar(() -> boton(e.vista, "Retirar permiso").isEnabled());
                } else {
                    esperar(() -> !e.mensaje("Cargando") && !e.mensaje("No se pudo actualizar"));
                    e.seleccionarUsuario(MEDICO);
                    esperar(() -> boton(e.vista, "Cambiar rol").isEnabled());
                }
                assertFalse(leerEdt(() -> e.mensaje("No se pudo actualizar")));
            }
        }
    }

    private static <T> T fallar() { throw new IllegalStateException("Prueba de fallo parcial"); }
}

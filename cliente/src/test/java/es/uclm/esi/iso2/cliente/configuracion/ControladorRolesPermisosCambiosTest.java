package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import es.uclm.esi.iso2.contratos.*;

class ControladorRolesPermisosCambiosTest {
    static Stream<Arguments> roles() throws IOException { return filas("R"); }
    static Stream<Arguments> permisos() throws IOException { return filas("P"); }

    @ParameterizedTest(name = "{0}")
    @MethodSource("roles")
    void cambiarRol(String id, String objetivo, String cuenta, String destino, String decision) {
        try (var e = new EntornoCu18()) {
            var fila = usuario(ID, "Cuenta de prueba", PACIENTE, cuenta.equals("habilitada"), 7);
            e.servicio.usuarios = switch (objetivo) {
                case "homonimo" -> List.of(fila, usuario(OTRO, fila.etiqueta(), PACIENTE, true, 2));
                case "ambiguo" -> List.of(fila, usuario(ID, fila.etiqueta(), PACIENTE, true, 2));
                default -> List.of(fila);
            };
            e.aceptar = () -> decision.equals("confirmar");
            e.cargar();
            Rol nuevo = switch (destino) {
                case "vigente" -> PACIENTE;
                case "distinto" -> MEDICO;
                default -> null;
            };
            if (!objetivo.equals("sinSeleccion")) {
                e.seleccionarUsuario(nuevo);
            }
            assertEquals(!decision.equals("bloqueada"), e.habilitado("Cambiar rol"), id);
            e.click("Cambiar rol");
            if (decision.equals("confirmar")) {
                esperar(() -> e.mensaje("Rol actualizado"));
                assertEquals(List.of(new Cambio(ID, nuevo, null, 7, false)), e.servicio.escrituras);
                edt(() -> assertEquals("Médico", e.tabla().getValueAt(0, 2)));
            } else {
                assertTrue(e.servicio.escrituras.isEmpty());
            }
            edt(() -> {
                assertEquals(decision.equals("bloqueada") ? 0 : 1, e.confirmaciones.size());
                if (objetivo.equals("homonimo") && !e.confirmaciones.isEmpty()) {
                    assertTrue(e.confirmaciones.getFirst().contains(ID));
                }
            });
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("permisos")
    void editarPermiso(String id, String clase, String asignacion, String accion, String decision) {
        try (var e = new EntornoCu18()) {
            Rol rol = switch (clase) {
                case "fijoEsencial", "fijoOrdinario" -> ADMINISTRADOR;
                case "incompatible" -> MEDICO;
                default -> PACIENTE;
            };
            PermisoDto permiso = switch (clase) {
                case "fijoEsencial" -> permiso(CU18_CONSULTAR, ADMINISTRADOR, true, true);
                case "fijoOrdinario" -> permiso(CU17_CONSULTAR_PARAMETROS, ADMINISTRADOR, false, false);
                case "pendiente" -> permiso(CU02_GESTIONAR_NOTIFICACIONES, PACIENTE, false, false);
                default -> permiso(C, PACIENTE, false, true);
            };
            e.servicio.catalogo = List.of(permiso);
            boolean concedido = asignacion.equals("concedido");
            e.servicio.leerPerfil = elegido -> concedido ? perfil(elegido, 7, permiso.permiso()) : perfil(elegido, 7);
            e.aceptar = () -> decision.equals("confirmar");
            e.cargar();
            e.cargarPerfil(rol);
            if (!clase.equals("sinSeleccion")) {
                e.seleccionarFila(0);
            }
            boolean conceder = accion.equals("conceder");
            String boton = conceder ? "Conceder permiso" : "Retirar permiso";
            assertEquals(!decision.equals("bloqueada"), e.habilitado(boton), id);
            edt(() -> {
                assertEquals(permiso.aplicado() ? "Aplicado" : "Pendiente", e.tabla().getValueAt(0, 2));
                assertEquals(permiso.rolesElegibles().contains(rol) ? "Compatible" : "Incompatible",
                        e.tabla().getValueAt(0, 3));
                assertEquals(permiso.esencial() ? "Sí" : "No", e.tabla().getValueAt(0, 4));
            });
            e.click(boton);
            if (decision.equals("confirmar")) {
                esperar(() -> e.mensaje("Permiso actualizado")
                        && (conceder ? "Concedido" : "Sin conceder").equals(e.tabla().getValueAt(0, 1)));
                assertEquals(List.of(new Cambio(null, rol, permiso.permiso(), 7, conceder)), e.servicio.escrituras);
            } else {
                assertTrue(e.servicio.escrituras.isEmpty());
            }
            edt(() -> assertEquals(decision.equals("bloqueada") ? 0 : 1, e.confirmaciones.size()));
        }
    }
}

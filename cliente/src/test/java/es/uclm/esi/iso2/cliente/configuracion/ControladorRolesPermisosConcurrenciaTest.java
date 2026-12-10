package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.ACCESO_DENEGADO;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.CAMBIO_APLICADO;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.contratos.*;

class ControladorRolesPermisosConcurrenciaTest {
    private static final String ACTUALIZAR = "Actualizar";
    private static final String CAMBIAR = "Cambiar rol";

    static Stream<Arguments> concurrencia() throws IOException { return filas("S"); }

    @ParameterizedTest(name = "{0}")
    @MethodSource("concurrencia")
    void contexto(String id, String trabajo, String contexto, String respuesta) {
        escenario(trabajo, contexto, respuesta, false);
    }

    private static void escenario(String trabajo, String contexto, String respuesta, boolean primeroAntigua) {
        try (var e = new EntornoCu18(); var antigua = new Barrera()) {
            e.cargar();
            boolean lecturaPerfil = trabajo.equals("lecturaPerfil");
            boolean escritura = trabajo.equals("escritura");
            var primera = new AtomicBoolean(true);
            var anterior = List.of(usuario(ID, "Respuesta anterior", MEDICO, true, 1));
            var fresca = List.of(usuario(OTRO, "Consulta nueva", PACIENTE, true, 2));
            if (lecturaPerfil) {
                e.pestanaPermisos();
                e.servicio.leerPerfil = rol -> primera.getAndSet(false)
                        ? antigua.responder(() -> resolver(respuesta, () -> perfil(rol, 1, C)))
                        : perfil(rol, 2, G);
                e.seleccionarRol(PACIENTE);
            } else if (escritura) {
                e.servicio.leerUsuarios = () -> fresca;
                e.servicio.cambiar = orden -> antigua.responder(() -> resolver(respuesta,
                        () -> new ResultadoRolUsuarioDto(CAMBIO_APLICADO, anterior.getFirst())));
                e.seleccionarUsuario(MEDICO);
                e.click(CAMBIAR);
            } else {
                e.servicio.leerUsuarios = () -> primera.getAndSet(false)
                        ? antigua.responder(() -> resolver(respuesta, () -> anterior)) : fresca;
                e.click(ACTUALIZAR);
            }
            aguardar(antigua.entrada);
            var centinela = new CountDownLatch(1);
            SwingUtilities.invokeLater(centinela::countDown);
            aguardar(centinela);
            switch (contexto) {
                case "inactiva" -> e.close();
                case "nuevaSeleccion" -> {
                    if (primeroAntigua) {
                        try (var siguiente = new Barrera()) {
                            e.servicio.leerPerfil = rol -> siguiente.responder(() -> perfil(rol, 2, G));
                            e.seleccionarRol(MEDICO);
                            aguardar(siguiente.entrada);
                            antigua.liberar();
                            drenarTrabajadores();
                            assertFalse(leerEdt(() -> e.mensaje("No se puede acceder")));
                            siguiente.liberar();
                        }
                    } else {
                        e.seleccionarRol(MEDICO);
                        esperar(() -> perfilNuevo(e));
                    }
                }
                case "reentrada", "nuevaSesion" -> {
                    e.close();
                    if (contexto.equals("nuevaSesion")) {
                        e.sesion.set(new SesionUsuario(ADMINISTRADOR));
                    }
                    e.activar();
                    if (escritura && contexto.equals("reentrada")) {
                        edt(() -> {
                            assertFalse(boton(e.vista, ACTUALIZAR).isEnabled());
                            assertTrue(e.mensaje("Esperando"));
                        });
                    } else if (lecturaPerfil) {
                        esperar(() -> e.combo().getItemCount() == 4);
                        e.seleccionarRol(PACIENTE);
                        esperar(() -> perfilNuevo(e));
                    } else {
                        esperar(() -> usuarioNuevo(e));
                    }
                }
                case "vigente" -> { }
                default -> fail(contexto);
            }
            antigua.liberar();
            drenarTrabajadores();
            if (contexto.equals("vigente")) {
                if (respuesta.equals("acceso")) {
                    esperar(() -> e.mensaje("No se puede acceder") && e.tabla().getRowCount() == 0);
                } else if (respuesta.equals("tecnica")) {
                    esperar(() -> e.mensaje(escritura ? "Resultado sin confirmar" : "No se pudo actualizar"));
                } else if (escritura) {
                    esperar(() -> e.mensaje("Rol actualizado"));
                } else {
                    esperar(() -> "Respuesta anterior".equals(e.tabla().getValueAt(0, 0)));
                }
            } else if (contexto.equals("inactiva")) {
                edt(() -> {
                    assertEquals(0, e.tabla().getRowCount());
                    assertFalse(e.mensaje("No se puede acceder"));
                    assertFalse(boton(e.vista, ACTUALIZAR).isEnabled());
                });
            } else {
                esperar(() -> lecturaPerfil ? perfilNuevo(e) : usuarioNuevo(e));
                edt(() -> {
                    assertFalse(e.mensaje("No se puede acceder"));
                    assertFalse(e.mensaje("No se pudo actualizar"));
                    assertFalse(e.mensaje("Resultado sin confirmar"));
                    assertFalse(e.mensaje("Rol actualizado"));
                });
            }
            assertEquals(escritura ? 1 : 0, e.servicio.escrituras.size());
            assertNotNull(e.sesion.get());
        }
    }

    private static boolean usuarioNuevo(EntornoCu18 e) {
        return e.tabla().getRowCount() == 1 && "Consulta nueva".equals(e.tabla().getValueAt(0, 0));
    }

    private static boolean perfilNuevo(EntornoCu18 e) {
        return e.tabla().getRowCount() == 2 && "Concedido".equals(e.tabla().getValueAt(1, 1))
                && "Sin conceder".equals(e.tabla().getValueAt(0, 1));
    }

    private static <T> T resolver(String respuesta, Supplier<T> exito) {
        return switch (respuesta) {
            case "ok" -> exito.get();
            case "acceso" -> throw new ErrorRolesPermisos(ACCESO_DENEGADO);
            case "tecnica" -> throw new IllegalStateException("Respuesta técnica");
            default -> throw new AssertionError(respuesta);
        };
    }

    @Test
    @DisplayName("ASY-01")
    void dobleClicYEdtLibre() {
        try (var e = new EntornoCu18(); var escritura = new Barrera()) {
            e.cargar();
            e.servicio.cambiar = orden -> escritura.responder(() -> new ResultadoRolUsuarioDto(
                    CAMBIO_APLICADO, usuario(ID, "Cuenta", MEDICO, true, 1)));
            e.seleccionarUsuario(MEDICO);
            e.click(CAMBIAR);
            aguardar(escritura.entrada);
            edt(() -> {
                assertFalse(boton(e.vista, CAMBIAR).isEnabled());
                assertFalse(boton(e.vista, ACTUALIZAR).isEnabled());
            });
            e.click(CAMBIAR);
            e.click(ACTUALIZAR);
            escritura.liberar();
            esperar(() -> e.mensaje("Rol actualizado"));
            assertEquals(1, e.servicio.escrituras.size());
            edt(() -> assertEquals("Médico", e.tabla().getValueAt(0, 2)));
        }
    }

    @Test
    @DisplayName("ASY-02")
    void ambosOrdenesDeRespuesta() {
        for (String respuesta : List.of("ok", "acceso", "tecnica")) {
            escenario("lecturaPerfil", "nuevaSeleccion", respuesta, false);
            escenario("lecturaPerfil", "nuevaSeleccion", respuesta, true);
        }
    }

    @Test
    @DisplayName("ASY-03")
    void escrituraAlReentrar() {
        escenario("escritura", "reentrada", "ok", false);
    }

    @Test
    @DisplayName("ASY-04")
    void cierreYEscriturasDeSesionesDistintas() {
        for (String respuesta : List.of("ok", "acceso")) {
            try (var e = new EntornoCu18(); var antigua = new Barrera(); var actual = new Barrera()) {
                var primera = new AtomicBoolean(true);
                e.servicio.cambiar = orden -> primera.getAndSet(false)
                        ? antigua.responder(() -> resolver(respuesta, () -> cambio(orden, "Anterior")))
                        : actual.responder(() -> cambio(orden, "Actual"));
                e.cargar();
                e.seleccionarUsuario(MEDICO);
                e.click(CAMBIAR);
                aguardar(antigua.entrada);
                edt(() -> {
                    e.sesion.set(null);
                    e.controlador.desactivar();
                    e.sesion.set(new SesionUsuario(ADMINISTRADOR));
                });
                e.cargar();
                e.seleccionarUsuario(ADMINISTRATIVO);
                e.click(CAMBIAR);
                aguardar(actual.entrada);
                antigua.liberar();
                drenarTrabajadores();
                assertFalse(e.habilitado(ACTUALIZAR));
                assertFalse(leerEdt(() -> e.mensaje("No se puede acceder")));
                actual.liberar();
                esperar(() -> e.mensaje("Rol actualizado") && "Actual".equals(e.tabla().getValueAt(0, 0)));
                assertEquals(2, e.servicio.escrituras.size());
            }
        }
    }

    private static ResultadoRolUsuarioDto cambio(Cambio orden, String etiqueta) {
        return new ResultadoRolUsuarioDto(CAMBIO_APLICADO,
                usuario(orden.id(), etiqueta, orden.rol(), true, orden.revision() + 1));
    }

    @Test
    @DisplayName("ASY-05")
    void revalidarDespuesDelDialogo() {
        for (boolean cambiarSesion : List.of(true, false)) {
            try (var e = new EntornoCu18()) {
                e.cargar();
                e.seleccionarUsuario(MEDICO);
                e.aceptar = () -> {
                    if (cambiarSesion) {
                        e.sesion.set(new SesionUsuario(ADMINISTRADOR));
                        e.controlador.activar();
                    } else {
                        e.tabla().clearSelection();
                    }
                    return true;
                };
                e.click(CAMBIAR);
                drenarTrabajadores();
                assertTrue(e.servicio.escrituras.isEmpty());
            }
        }
    }

    private static final class Barrera implements AutoCloseable {
        final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch permiso = new CountDownLatch(1);
        private final CountDownLatch salida = new CountDownLatch(1);

        <T> T responder(Supplier<T> respuesta) {
            entrada.countDown();
            try {
                aguardar(permiso);
                return respuesta.get();
            } finally {
                salida.countDown();
            }
        }

        void liberar() {
            permiso.countDown();
            aguardar(salida);
        }

        @Override public void close() { permiso.countDown(); }
    }
}

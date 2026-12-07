package es.uclm.esi.iso2.cliente.configuracion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.*;
import es.uclm.esi.iso2.contratos.*;

class AplicacionClienteGestionCitasTest {
    @ParameterizedTest
    @EnumSource(Rol.class)
    void nav01SoloPermiteEntrarDesdeLaTarjetaAdministrativa(Rol rol) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            var vista = new JPanel();
            var entradas = new AtomicInteger();
            navegador.registrarGestionCitasAdministrativas(vista, () -> true, entradas::incrementAndGet, () -> {});
            navegador.mostrarVistaSegunRol(rol);
            boton(navegador, "Gestionar citas").doClick(0);
            assertEquals(rol == Rol.ADMINISTRATIVO ? 1 : 0, entradas.get());
            assertEquals(rol == Rol.ADMINISTRATIVO, visible(vista, navegador.getPanelPrincipal()));
        });
    }

    @Test
    void nav01LaTarjetaAdministrativaExigeSesionReal() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var navegador = AplicacionCliente.conGestionCitasAdministrativas((dni, clave) -> Rol.ADMINISTRATIVO,
                    dependencia(GestionCitasAdministrativas.class)).crearNavegador();
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            boton(navegador, "Gestionar citas").doClick(0);
            var vista = componentes(navegador.getPanelPrincipal(), VistaGestionCitasAdministrativas.class).getFirst();
            assertFalse(visible(vista, navegador.getPanelPrincipal()));
        });
    }

    @Test
    void nav02EjecutaEntradaYSalidaEnCadaRuta() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var login = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(login);
            var vista = new JPanel();
            var acceso = new AtomicBoolean(true);
            var eventos = new ArrayList<String>();
            navegador.registrarGestionCitasAdministrativas(vista, acceso::get,
                    () -> eventos.add("entrada"), () -> eventos.add("salida"));
            for (Runnable salida : List.<Runnable>of(
                    () -> {
                        boton(navegador, "Volver al área administrativa").doClick(0);
                        assertTrue(areaVisible(navegador, Rol.ADMINISTRATIVO));
                    },
                    () -> {
                        navegador.mostrarInicioSesion();
                        assertTrue(login.isVisible());
                    },
                    () -> {
                        assertTrue(navegador.mostrarVistaSegunRol(Rol.MEDICO));
                        assertTrue(areaVisible(navegador, Rol.MEDICO));
                    },
                    () -> {
                        acceso.set(false);
                        boton(navegador, "Volver al área administrativa").doClick(0);
                        assertTrue(login.isVisible());
                    })) {
                navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
                boton(navegador, "Gestionar citas").doClick(0);
                assertTrue(visible(vista, navegador.getPanelPrincipal()));
                salida.run();
                assertFalse(visible(vista, navegador.getPanelPrincipal()));
            }
            assertEquals(List.of("entrada", "salida", "entrada", "salida", "entrada", "salida",
                    "entrada", "salida"), eventos);
        });
    }

    @Test
    void nav03MantieneComposicionesAnterioresYRegistraLasCuatroVistas() throws Exception {
        AutenticacionSSO sso = (dni, clave) -> Rol.valueOf(dni);
        var pacientes = dependencia(GestionPacientes.class);
        var solicitudes = dependencia(SolicitudPruebaDiagnostica.class);
        var agendas = dependencia(GestionAgendas.class);
        var parametros = dependencia(GestionParametrosSistema.class, "obtenerTodosLosParametros");
        var integraciones = dependencia(GestionIntegraciones.class, "consultarIntegraciones");
        var rutaPacientes = new Ruta(Rol.ADMINISTRATIVO, "Gestionar pacientes",
                "Volver al área administrativa", VistaGestionPacientes.class);
        var rutaSolicitudes = new Ruta(Rol.MEDICO, "Solicitar prueba diagnóstica",
                "Volver al área del médico", VistaSolicitudPruebaDiagnostica.class);
        var rutaAgendas = new Ruta(Rol.ADMINISTRATIVO, "Gestionar agendas",
                "Volver al área administrativa", VistaGestionAgendas.class);
        var rutaParametros = new Ruta(Rol.ADMINISTRADOR, "Configurar parámetros",
                "Volver al área de administrador", VistaConfiguracionParametros.class);
        var rutaIntegraciones = new Ruta(Rol.ADMINISTRADOR, "Gestionar integraciones",
                "Volver al área de administrador", VistaGestionIntegraciones.class);

        comprobarAnterior(new AplicacionCliente(sso));
        comprobarAnterior(new AplicacionCliente(sso, pacientes), rutaPacientes);
        comprobarAnterior(new AplicacionCliente(sso, parametros), rutaParametros);
        comprobarAnterior(new AplicacionCliente(sso, pacientes, parametros), rutaPacientes, rutaParametros);
        comprobarAnterior(AplicacionCliente.conSolicitudesMedico(sso, solicitudes), rutaSolicitudes);
        comprobarAnterior(AplicacionCliente.conSolicitudesMedico(sso, pacientes, parametros, solicitudes),
                rutaPacientes, rutaParametros, rutaSolicitudes);
        comprobarAnterior(AplicacionCliente.conGestionIntegraciones(sso, integraciones), rutaIntegraciones);
        comprobarAnterior(AplicacionCliente.conGestionIntegraciones(sso, pacientes, parametros, solicitudes, integraciones),
                rutaPacientes, rutaParametros, rutaSolicitudes, rutaIntegraciones);
        comprobarAnterior(AplicacionCliente.conGestionAgendas(sso, agendas), rutaAgendas);
        comprobarAnterior(AplicacionCliente.conGestionAgendas(sso, pacientes, parametros, solicitudes, integraciones, agendas),
                rutaPacientes, rutaParametros, rutaSolicitudes, rutaIntegraciones, rutaAgendas);

        SwingUtilities.invokeAndWait(() -> {
            var panel = AplicacionCliente.conGestionCitasAdministrativas(sso,
                    dependencia(GestionCitasAdministrativas.class), solicitudes, pacientes, agendas)
                    .crearNavegador().getPanelPrincipal();
            for (var tipo : List.of(VistaInicioSesion.class, VistaGestionCitasAdministrativas.class,
                    VistaGestionPacientes.class, VistaSolicitudPruebaDiagnostica.class, VistaGestionAgendas.class)) {
                assertEquals(1, componentes(panel, tipo).size());
            }
        });
    }

    private static void comprobarAnterior(AplicacionCliente aplicacion, Ruta... rutas) throws Exception {
        var referencia = new java.util.concurrent.atomic.AtomicReference<NavegadorAplicacion>();
        SwingUtilities.invokeAndWait(() -> {
            var navegador = aplicacion.crearNavegador();
            referencia.set(navegador);
            assertTrue(componentes(navegador.getPanelPrincipal(), VistaGestionCitasAdministrativas.class).isEmpty());
            assertTrue(componentes(navegador.getPanelPrincipal(), JButton.class).stream()
                    .noneMatch(b -> "Gestionar citas".equals(b.getText())));
            var logins = componentes(navegador.getPanelPrincipal(), VistaInicioSesion.class);
            assertEquals(1, logins.size());
            assertTrue(logins.getFirst().isVisible());
        });
        var navegador = referencia.get();
        if (rutas.length == 0) {
            autenticar(navegador, Rol.ADMINISTRATIVO);
            SwingUtilities.invokeAndWait(() -> {
                navegador.mostrarInicioSesion();
                assertTrue(componentes(navegador.getPanelPrincipal(), VistaInicioSesion.class).getFirst().isVisible());
            });
        }
        for (Ruta ruta : rutas) {
            autenticar(navegador, ruta.rol());
            SwingUtilities.invokeAndWait(() -> {
                var panel = navegador.getPanelPrincipal();
                var vistas = componentes(panel, ruta.vista());
                assertEquals(1, vistas.size());
                var vista = vistas.getFirst();
                var entrada = boton(navegador, ruta.entrada());
                assertTrue(visible(entrada, panel));
                entrada.doClick(0);
                assertTrue(visible(vista, panel), ruta.entrada());
                // La cabecera de la propia tarjeta evita confundir botones «Volver» iguales.
                var volver = componentes(vista.getParent(), JButton.class).stream()
                        .filter(b -> ruta.volver().equals(b.getText())).findFirst().orElseThrow();
                volver.doClick(0);
                assertFalse(visible(vista, panel));
                assertTrue(areaVisible(navegador, ruta.rol()));
            });
        }
    }

    private static void autenticar(NavegadorAplicacion navegador, Rol rol) throws Exception {
        var listo = new CountDownLatch(1);
        var timer = new Timer(10, e -> {
            if (areaVisible(navegador, rol)) listo.countDown();
        });
        SwingUtilities.invokeAndWait(() -> {
            navegador.mostrarInicioSesion();
            var login = componentes(navegador.getPanelPrincipal(), VistaInicioSesion.class).getFirst();
            componentes(login, JTextField.class).getFirst().setText(rol.name());
            componentes(login, JPasswordField.class).getFirst().setText("clave");
            boton(navegador, "Iniciar sesión").doClick(0);
            timer.start();
        });
        try {
            assertTrue(listo.await(5, TimeUnit.SECONDS), "No se mostró el área de " + rol);
        } finally {
            SwingUtilities.invokeAndWait(timer::stop);
        }
    }

    private static boolean areaVisible(NavegadorAplicacion navegador, Rol rol) {
        var panel = navegador.getPanelPrincipal();
        return componentes(panel, JLabel.class).stream()
                .anyMatch(l -> ("Área inicial: " + rol.name()).equals(l.getText()) && visible(l, panel));
    }

    private record Ruta(Rol rol, String entrada, String volver, Class<? extends JPanel> vista) {
    }

    private static boolean visible(Component componente, Container raiz) {
        for (Component actual = componente; actual != raiz; actual = actual.getParent()) {
            if (!actual.isVisible()) return false;
        }
        return true;
    }

    private static JButton boton(NavegadorAplicacion navegador, String texto) {
        return componentes(navegador.getPanelPrincipal(), JButton.class).stream()
                .filter(b -> b.getText().equals(texto)).findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo) {
        List<T> resultado = new ArrayList<>();
        if (tipo.isInstance(raiz)) resultado.add(tipo.cast(raiz));
        if (raiz instanceof Container c) {
            for (Component hijo : c.getComponents()) resultado.addAll(componentes(hijo, tipo));
        }
        return resultado;
    }

    private static <T> T dependencia(Class<T> tipo, String... lecturasVacias) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] {tipo},
                (proxy, metodo, args) -> {
                    if (List.of(lecturasVacias).contains(metodo.getName())) {
                        return List.of();
                    }
                    throw new AssertionError(metodo.getName());
                }));
    }
}

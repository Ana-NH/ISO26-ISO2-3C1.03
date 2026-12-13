package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;

class VinculacionInformesOperativosCu16ClienteIntegracionTest {
    private static final String DNI_ADMINISTRATIVO = "11223344C";
    private static final String CLAVE_ADMINISTRATIVO = "administrativo123";

    @ParameterizedTest
    @CsvSource({
        "ADMINISTRATIVO, 11223344C, administrativo123",
        "ADMINISTRADOR, 44332211D, administrador123",
        "MEDICO, 87654321B, medico123",
        "PACIENTE, 12345678A, paciente123"
    })
    void vinculaLaFachadaSoloAlAdministrativoDeLaSesionActual(Rol rol, String dni, String clave) throws Exception {
        // Preparar
        var entorno = new Entorno();
        var interfaz = montar(entorno.aplicacion());

        // Ejecutar
        interfaz.iniciarSesion(dni, clave);

        // Comprobar
        enEdt(() -> {
            var sesion = interfaz.autenticacion().getSesionActual().orElseThrow();
            assertEquals(rol, sesion.rol());
            assertTrue(interfaz.autenticacion().informesOperativosDe(new SesionUsuario(rol)).isEmpty());
            if (rol == ADMINISTRATIVO) {
                assertEquals(1, entorno.enlaces.size());
                var enlace = entorno.enlaces.element();
                assertEquals(entorno.ultimaEmitida.get().referencia(), enlace.referencia());
                assertSame(enlace.fachada(), interfaz.autenticacion().informesOperativosDe(sesion).orElseThrow());
            } else {
                assertTrue(entorno.enlaces.isEmpty());
                assertTrue(interfaz.autenticacion().informesOperativosDe(sesion).isEmpty());
            }
            return null;
        });
        interfaz.cerrarSesion();
    }

    @Test
    void eliminaElAccesoAlCerrarYNoLoRecuperaAlReautenticarElMismoRol() throws Exception {
        // Preparar
        var entorno = new Entorno();
        var interfaz = montar(entorno.aplicacion());
        interfaz.iniciarSesion(DNI_ADMINISTRATIVO, CLAVE_ADMINISTRATIVO);
        var sesionAnterior = enEdt(() -> interfaz.autenticacion().getSesionActual().orElseThrow());
        var enlaceAnterior = entorno.enlaces.remove();
        assertTrue(enlaceAnterior.fachada().generarInforme(new FiltroInformeOperativoDto())
                .ocupacion().porMedico().isEmpty());

        // Ejecutar
        interfaz.cerrarSesion();

        // Comprobar tanto la eliminación en el cliente como la revocación en servidor.
        enEdt(() -> {
            assertTrue(interfaz.autenticacion().getSesionActual().isEmpty());
            assertTrue(interfaz.autenticacion().informesOperativosDe(sesionAnterior).isEmpty());
            return null;
        });
        assertEquals(enlaceAnterior.referencia(), entorno.revocadas.poll(5, TimeUnit.SECONDS));
        assertThrows(SecurityException.class,
                () -> enlaceAnterior.fachada().generarInforme(new FiltroInformeOperativoDto()));

        interfaz.iniciarSesion(DNI_ADMINISTRATIVO, CLAVE_ADMINISTRATIVO);
        enEdt(() -> {
            var sesionNueva = interfaz.autenticacion().getSesionActual().orElseThrow();
            var enlaceNuevo = entorno.enlaces.element();
            assertEquals(sesionAnterior, sesionNueva);
            assertNotSame(sesionAnterior, sesionNueva);
            assertEquals(entorno.ultimaEmitida.get().referencia(), enlaceNuevo.referencia());
            assertTrue(interfaz.autenticacion().informesOperativosDe(sesionAnterior).isEmpty());
            assertSame(enlaceNuevo.fachada(), interfaz.autenticacion().informesOperativosDe(sesionNueva).orElseThrow());
            return null;
        });
        interfaz.cerrarSesion();
    }

    private static Interfaz montar(AplicacionCliente aplicacion) throws Exception {
        return enEdt(() -> {
            var interfaz = invocar(aplicacion, "crearInterfaz");
            var navegador = (NavegadorAplicacion) invocar(interfaz, "navegador");
            var autenticacion = (ControladorAutenticacion) invocar(interfaz, "autenticacion");
            return new Interfaz(navegador.getPanelPrincipal(), autenticacion);
        });
    }

    private static Object invocar(Object instancia, String metodo) throws ReflectiveOperationException {
        Method acceso = instancia.getClass().getDeclaredMethod(metodo);
        assertTrue(acceso.trySetAccessible());
        return acceso.invoke(instancia);
    }

    private static <T> T enEdt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        return tarea.get(5, TimeUnit.SECONDS);
    }

    private static Stream<Component> componentes(Component raiz) {
        return Stream.concat(Stream.of(raiz), raiz instanceof Container contenedor
                ? Arrays.stream(contenedor.getComponents()).flatMap(
                        VinculacionInformesOperativosCu16ClienteIntegracionTest::componentes)
                : Stream.empty());
    }

    private record Interfaz(JPanel panel, ControladorAutenticacion autenticacion) {
        void iniciarSesion(String dni, String clave) throws Exception {
            esperarFin(() -> {
                var inicio = componentes(panel).filter(VistaInicioSesion.class::isInstance)
                        .findFirst().orElseThrow();
                componentes(inicio).filter(c -> c instanceof JTextField && !(c instanceof JPasswordField))
                        .map(JTextField.class::cast).findFirst().orElseThrow().setText(dni);
                componentes(inicio).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                        .findFirst().orElseThrow().setText(clave);
                botonInicio().doClick(0);
            });
        }

        void cerrarSesion() throws Exception {
            esperarFin(autenticacion::cerrarSesion);
        }

        private JButton botonInicio() {
            return componentes(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(boton -> "Iniciar sesión".equals(boton.getText())).findFirst().orElseThrow();
        }

        private void esperarFin(Runnable accion) throws Exception {
            var fin = new CountDownLatch(1);
            java.beans.PropertyChangeListener habilitada = evento -> {
                if (Boolean.TRUE.equals(evento.getNewValue())) {
                    fin.countDown();
                }
            };
            enEdt(() -> {
                var boton = botonInicio();
                boton.addPropertyChangeListener("enabled", habilitada);
                accion.run();
                if (boton.isEnabled()) {
                    fin.countDown();
                }
                return null;
            });
            try {
                assertTrue(fin.await(5, TimeUnit.SECONDS), "CU00 no terminó la operación.");
            } finally {
                enEdt(() -> {
                    botonInicio().removePropertyChangeListener("enabled", habilitada);
                    return null;
                });
            }
        }
    }

    private static final class Entorno {
        private final ComposicionCitasAdministrativas.ConInformesOperativos montaje =
                ComposicionCitasAdministrativas.enMemoriaConInformesOperativos(
                        Optional::empty, "TAC"::equals, new ProveedorSSOMock(), SesionesCu16Prueba.semilla());
        private final AtomicReference<SesionAutenticadaDto> ultimaEmitida = new AtomicReference<>();
        private final ConcurrentLinkedQueue<Enlace> enlaces = new ConcurrentLinkedQueue<>();
        private final LinkedBlockingQueue<String> revocadas = new LinkedBlockingQueue<>();

        AplicacionCliente aplicacion() {
            GestionSesiones sesiones = new GestionSesiones() {
                @Override
                public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
                    var emitida = montaje.sesiones().abrirSesion(dni, contrasena);
                    emitida.ifPresent(ultimaEmitida::set);
                    return emitida;
                }

                @Override
                public void cerrarSesion(String referencia) {
                    montaje.sesiones().cerrarSesion(referencia);
                    revocadas.add(referencia);
                }
            };
            return AplicacionCliente.conInformesOperativos(sesiones, referencia -> {
                var fachada = montaje.informesOperativos(referencia);
                enlaces.add(new Enlace(referencia, fachada));
                return fachada;
            });
        }
    }

    private record Enlace(String referencia, GestionInformesOperativos fachada) { }
}

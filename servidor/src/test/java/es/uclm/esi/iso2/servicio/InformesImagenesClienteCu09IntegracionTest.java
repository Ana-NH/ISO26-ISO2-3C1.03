package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.DNI_MEDICO;
import static es.uclm.esi.iso2.servicio.EntornoCu10.DNI_OTRO_MEDICO;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.configuracion.PanelClienteCu07Prueba;
import es.uclm.esi.iso2.cliente.controlador.PanelClienteCu09Prueba;
import es.uclm.esi.iso2.cliente.modelo.DecodificadorImagenDicom;
import es.uclm.esi.iso2.cliente.vista.VistaInformesImagenes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;

class InformesImagenesClienteCu09IntegracionTest {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void accesoTerminaSiLaSesionSeInvalidaDuranteLaLecturaDelOrigen(boolean expirar) throws Exception {
        var ticks = new AtomicLong();
        var referenciaCliente = new AtomicReference<String>();
        var sesiones = new ServicioSesiones(DemoInformesImagenesCu09::autenticar,
                Clock.fixed(EntornoCu10.INSTANTE, EntornoCu10.MADRID), ticks::get, new SecureRandom(),
                EntornoCu10.INACTIVIDAD, EntornoCu10.VIDA);
        var entorno = DemoInformesImagenesCu09.preparar(sesiones, () -> {
            if (expirar) {
                ticks.addAndGet(EntornoCu10.VIDA.toNanos());
            } else {
                sesiones.cerrarSesion(referenciaCliente.get());
            }
        });
        var app = AplicacionCliente.conCitasPaciente(sesiones, ref -> {
            throw new AssertionError("El montaje solo autentica médicos y administrativos.");
        },
                null, null, null, null, null, null, null, null, null, ref -> {
                    referenciaCliente.set(ref);
                    return entorno.flujo().informesImagenes(ref);
                });
        var panel = edt(() -> PanelClienteCu07Prueba.montar(app));
        var login = edt(() -> componentes(panel, VistaInicioSesion.class).getFirst());
        var vista = edt(() -> componentes(panel, VistaInformesImagenes.class).getFirst());
        entrar(panel, login, DNI_MEDICO);
        esperar(() -> componentes(vista, JTable.class).getFirst().getRowCount() == 2);
        seleccionar(vista, entorno.sinInforme());
        esperar(() -> boton(vista, "Incorporar").isEnabled());
        edt(() -> {
            componentes(vista, JTextField.class).getFirst().setText(DemoInformesImagenesCu09.RECTANGULAR);
            boton(vista, "Incorporar").doClick(0);
            return null;
        });
        esperar(() -> login.isVisible() && boton(login, "Iniciar sesión").isEnabled());
        String solicitante = sesiones.abrirSesion(DNI_OTRO_MEDICO, DemoInformesImagenesCu09.CLAVE)
                .orElseThrow().referencia();
        assertTrue(entorno.flujo().informesImagenes(solicitante).listarImagenes(entorno.sinInforme()).isEmpty());
        sesiones.cerrarSesion(solicitante);
        edt(() -> {
            assertEquals(0, componentes(vista, JTable.class).getFirst().getRowCount());
            assertTrue(componentes(vista, JTextField.class).getFirst().getText().isEmpty());
            return null;
        });
    }

    @Test
    void realizadorIncorporaYSolicitanteVisualizaSinAccesoDelMedicoAjeno() throws Exception {
        var entorno = DemoInformesImagenesCu09.preparar();
        var datos = new DatosInformeMedicoDto("Hallazgo de integración", "Conclusión");
        var panel = edt(() -> PanelClienteCu09Prueba.montar(entorno.flujo().sesiones(),
                entorno.flujo()::informesImagenes, () -> datos));
        var login = edt(() -> componentes(panel, VistaInicioSesion.class).getFirst());
        var vista = edt(() -> componentes(panel, VistaInformesImagenes.class).getFirst());
        var sesiones = entorno.flujo().sesiones();
        String id = entorno.sinInforme();

        entrar(panel, login, DNI_MEDICO);
        esperar(() -> componentes(vista, JTable.class).getFirst().getRowCount() == 2);
        seleccionar(vista, id);
        esperar(() -> boton(vista, "Crear informe").isEnabled());
        String ref = sesiones.abrirSesion(DNI_MEDICO, DemoInformesImagenesCu09.CLAVE).orElseThrow().referencia();
        var real = entorno.flujo().informesImagenes(ref);
        edt(() -> {
            boton(vista, "Crear informe").doClick(0);
            return null;
        });
        esperar(() -> componentes(vista, JTextArea.class).getFirst().getText().equals(datos.hallazgos())
                && boton(vista, "Incorporar").isEnabled());
        var informe = real.consultarInforme(id).orElseThrow();
        assertEquals(datos.conclusiones(), informe.conclusiones());
        edt(() -> {
            componentes(vista, JTextField.class).getFirst().setText(DemoInformesImagenesCu09.RECTANGULAR);
            boton(vista, "Incorporar").doClick(0);
            return null;
        });
        esperar(() -> componentes(vista, JTable.class).getLast().getRowCount() == 1);
        var imagen = real.listarImagenes(id).getFirst();
        var raster = DecodificadorImagenDicom.imageIo().decodificar(real.obtenerImagen(id, imagen.idImagen()));
        assertEquals(512, raster.getWidth());
        assertEquals(64, raster.getRaster().getSample(511, 0, 0));
        assertEquals(255, raster.getRaster().getSample(511, 255, 0));
        sesiones.cerrarSesion(ref);
        cerrar(vista, login);

        entrar(panel, login, DNI_OTRO_MEDICO);
        esperar(() -> componentes(vista, JTable.class).getFirst().getRowCount() == 2);
        seleccionar(vista, id);
        esperar(() -> componentes(vista, JTable.class).getLast().getRowCount() == 1);
        edt(() -> {
            assertFalse(boton(vista, "Crear informe").isEnabled());
            assertFalse(boton(vista, "Incorporar").isEnabled());
            assertEquals(informe.hallazgos(), componentes(vista, JTextArea.class).getFirst().getText());
            componentes(vista, JTable.class).getLast().setRowSelectionInterval(0, 0);
            boton(vista, "Ver imagen").doClick(0);
            return null;
        });
        esperar(() -> componentes(vista, JLabel.class).stream()
                .anyMatch(etiqueta -> etiqueta.getText().equals("Imagen disponible en el visor.")));
        edt(() -> {
            boton(vista.getParent(), "Volver al área del médico").doClick(0);
            assertTrue(boton(panel, "Informes e imágenes").isVisible());
            assertEquals(0, componentes(vista, JTable.class).getLast().getRowCount());
            assertTrue(componentes(vista, JTextArea.class).getFirst().getText().isEmpty());
            boton(panel, "Informes e imágenes").doClick(0);
            return null;
        });
        esperar(() -> componentes(vista, JTable.class).getFirst().getRowCount() == 2);
        cerrar(vista, login);

        entrar(panel, login, DemoInformesImagenesCu09.AJENO);
        esperar(() -> componentes(vista, JLabel.class).stream()
                .anyMatch(etiqueta -> etiqueta.getText().equals("No hay pruebas accesibles.")));
        edt(() -> {
            assertTrue(componentes(vista, JTextArea.class).getFirst().getText().isEmpty());
            assertEquals(0, componentes(vista, JTable.class).getLast().getRowCount());
            assertFalse(boton(vista, "Ver imagen").isEnabled());
            return null;
        });
        String ajeno = sesiones.abrirSesion(DemoInformesImagenesCu09.AJENO, DemoInformesImagenesCu09.CLAVE)
                .orElseThrow().referencia();
        var rechazo = assertThrows(ErrorInformesImagenes.class,
                () -> entorno.flujo().informesImagenes(ajeno).obtenerImagen(id, imagen.idImagen()));
        assertEquals(CodigoErrorInformesImagenes.ACCESO_DENEGADO, rechazo.codigo());
        sesiones.cerrarSesion(ajeno);
        cerrar(vista, login);
    }

    private static void seleccionar(VistaInformesImagenes vista, String id) throws Exception {
        edt(() -> {
            JTable tabla = componentes(vista, JTable.class).getFirst();
            for (int indice = 0; indice < tabla.getRowCount(); indice++) {
                if (id.equals(tabla.getValueAt(indice, 0))) {
                    tabla.setRowSelectionInterval(indice, indice);
                    return null;
                }
            }
            throw new AssertionError("Prueba sintética no encontrada");
        });
    }

    private static void entrar(Container panel, VistaInicioSesion login, String dni) throws Exception {
        edt(() -> {
            componentes(login, JTextField.class).stream().filter(campo -> !(campo instanceof JPasswordField))
                    .findFirst().orElseThrow().setText(dni);
            componentes(login, JPasswordField.class).getFirst().setText(DemoInformesImagenesCu09.CLAVE);
            boton(login, "Iniciar sesión").doClick(0);
            return null;
        });
        esperar(() -> boton(panel, "Informes e imágenes").isVisible());
        edt(() -> { boton(panel, "Informes e imágenes").doClick(0); return null; });
    }

    private static void cerrar(VistaInformesImagenes vista, VistaInicioSesion login) throws Exception {
        edt(() -> { boton(vista.getParent(), "Cerrar sesión").doClick(0); return null; });
        esperar(() -> login.isVisible() && boton(login, "Iniciar sesión").isEnabled());
    }

    private static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(boton -> texto.equals(boton.getText()))
                .findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo) {
        var resultado = new ArrayList<T>();
        if (tipo.isInstance(raiz)) {
            resultado.add(tipo.cast(raiz));
        }
        if (raiz instanceof Container contenedor) {
            for (var hijo : contenedor.getComponents()) {
                resultado.addAll(componentes(hijo, tipo));
            }
        }
        return resultado;
    }

    private static <T> T edt(Callable<T> accion) throws Exception {
        var futuro = new FutureTask<>(accion);
        SwingUtilities.invokeAndWait(futuro);
        return futuro.get();
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var observado = new CountDownLatch(1);
        Timer timer = edt(() -> {
            var nuevo = new Timer(10, evento -> {
                if (condicion.getAsBoolean()) {
                    ((Timer) evento.getSource()).stop();
                    observado.countDown();
                }
            });
            nuevo.start();
            return nuevo;
        });
        try {
            assertTrue(observado.await(5, TimeUnit.SECONDS), "Transición de integración no observada");
        } finally {
            edt(() -> { timer.stop(); return null; });
        }
    }
}

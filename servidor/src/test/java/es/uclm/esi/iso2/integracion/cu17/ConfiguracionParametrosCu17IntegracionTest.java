package es.uclm.esi.iso2.integracion.cu17;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.controlador.ControladorConfiguracionParametros;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.GestionParametrosSistemaAdaptador;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;
import es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl;
import es.uclm.esi.iso2.servicio.IGestionParametrosSistema;

class ConfiguracionParametrosCu17IntegracionTest {

    private RepositorioParametrosSistema repositorio;
    private VistaConfiguracionParametros vista;
    private ControladorConfiguracionParametros controlador;
    private AtomicReference<Optional<SesionUsuario>> sesionActual;

    @BeforeEach
    void setUp() throws Exception {
        repositorio = new RepositorioParametrosSistema();
        IGestionParametrosSistema servicioServidor = new GestionParametrosSistemaImpl(repositorio);
        GestionParametrosSistema adaptador = new GestionParametrosSistemaAdaptador(servicioServidor);
        sesionActual = new AtomicReference<>(Optional.of(new SesionUsuario(Rol.ADMINISTRADOR)));

        SwingUtilities.invokeAndWait(() -> {
            vista = new VistaConfiguracionParametros();
            controlador = new ControladorConfiguracionParametros(vista, adaptador, sesionActual::get);
        });
    }

    @Test
    @DisplayName("CP-IN-01: Flujo completo cliente-servidor (activar, guardar, actualizar, consultar y eliminar)")
    void flujoCompletoClienteServidor() throws Exception {
        // 1. Activar con repositorio vacío
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();
        SwingUtilities.invokeAndWait(() -> assertEquals(0, vista.getNumeroFilasTabla()));

        // 2. Guardar un nuevo parámetro desde la vista
        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("POLITICA_CITACION_MAX_DIAS");
            vista.setValor("30");
            vista.setCategoria("POLITICA_CITACION");
            vista.setDescripcion("Antelación máxima en días");
            vista.pulsarGuardar();
        });
        esperarFinOperacion();

        assertTrue(repositorio.existePorClave("POLITICA_CITACION_MAX_DIAS"));
        assertEquals("30", repositorio.buscarPorClave("POLITICA_CITACION_MAX_DIAS").getValor());
        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals(1, vista.getNumeroFilasTabla()),
                () -> assertEquals("Parámetro guardado correctamente.", vista.getMensajeEstado())));

        // 3. Actualizar el mismo parámetro (con espacios laterales en clave)
        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("  POLITICA_CITACION_MAX_DIAS  ");
            vista.setValor("45");
            vista.setCategoria("CITACION");
            vista.setDescripcion("Plazo ampliado");
            vista.pulsarGuardar();
        });
        esperarFinOperacion();

        assertEquals(1, repositorio.obtenerTodos().size());
        assertEquals("45", repositorio.buscarPorClave("POLITICA_CITACION_MAX_DIAS").getValor());

        // 4. Limpiar y consultar desde la vista
        SwingUtilities.invokeAndWait(() -> {
            vista.limpiarFormulario();
            vista.setClave("POLITICA_CITACION_MAX_DIAS");
            vista.pulsarConsultar();
        });
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals("45", vista.getValor()),
                () -> assertEquals("CITACION", vista.getCategoria()),
                () -> assertEquals("Plazo ampliado", vista.getDescripcion()),
                () -> assertEquals("Parámetro encontrado.", vista.getMensajeEstado())));

        // 5. Eliminar el parámetro desde la vista
        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("POLITICA_CITACION_MAX_DIAS");
            vista.pulsarEliminar();
        });
        esperarFinOperacion();

        assertFalse(repositorio.existePorClave("POLITICA_CITACION_MAX_DIAS"));
        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals(0, vista.getNumeroFilasTabla()),
                () -> assertEquals("Parámetro eliminado correctamente.", vista.getMensajeEstado())));
    }

    @Test
    @DisplayName("CP-IN-02: Un usuario sin rol ADMINISTRADOR no puede modificar el repositorio real")
    void bloquearAccesoSinRolAdministrador() throws Exception {
        sesionActual.set(Optional.of(new SesionUsuario(Rol.PACIENTE)));

        SwingUtilities.invokeAndWait(() -> {
            controlador.activar();
            vista.setClave("HORARIO_APERTURA");
            vista.setValor("08:00");
            vista.setCategoria("HORARIO");
            vista.pulsarGuardar();
            assertEquals("Acceso restringido: se requiere sesión de ADMINISTRADOR.", vista.getMensajeEstado());
        });

        assertTrue(repositorio.obtenerTodos().isEmpty());
    }

    private void esperarFinOperacion() throws Exception {
        CountDownLatch fin = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            if (!controlador.estaOcupado()) {
                fin.countDown();
                return;
            }
            Timer timer = new Timer(10, null);
            timer.addActionListener(e -> {
                if (!controlador.estaOcupado()) {
                    timer.stop();
                    fin.countDown();
                }
            });
            timer.start();
        });
        assertTrue(fin.await(5, TimeUnit.SECONDS), "La operación de integración no finalizó a tiempo");
    }
}
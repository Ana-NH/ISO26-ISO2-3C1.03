package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.ParametroSistemaDto;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorConfiguracionParametrosTest {

    private VistaConfiguracionParametros vista;
    private ServicioParametrosDoble servicio;
    private AtomicReference<Optional<SesionUsuario>> sesionActual;
    private ControladorConfiguracionParametros controlador;

    @BeforeEach
    void setUp() throws Exception {
        servicio = new ServicioParametrosDoble();
        sesionActual = new AtomicReference<>(Optional.of(new SesionUsuario(Rol.ADMINISTRADOR)));
        SwingUtilities.invokeAndWait(() -> {
            vista = new VistaConfiguracionParametros();
            controlador = new ControladorConfiguracionParametros(vista, servicio, sesionActual::get);
        });
    }

    @Test
    @DisplayName("CP-CO-01: Constructor rechaza dependencias nulas")
    void rechazarDependenciasNulas() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new ControladorConfiguracionParametros(null, servicio, sesionActual::get)),
                () -> assertThrows(NullPointerException.class,
                        () -> new ControladorConfiguracionParametros(vista, null, sesionActual::get)),
                () -> assertThrows(NullPointerException.class,
                        () -> new ControladorConfiguracionParametros(vista, servicio, null)));
    }

    @Test
    @DisplayName("CP-CO-02: Activar con sesión de administrador carga los parámetros existentes")
    void activarCargaParametrosExistentes() throws Exception {
        servicio.datos.put("MAX_DIAS", new ParametroSistemaDto("MAX_DIAS", "30", "Desc", "CITACION"));

        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals(1, vista.getNumeroFilasTabla()),
                () -> assertEquals("Parámetros cargados: 1.", vista.getMensajeEstado())));
    }

    @Test
    @DisplayName("CP-CO-03: Sesión no autorizada bloquea acceso y no invoca al contrato")
    void rechazarSesionNoAutorizada() throws Exception {
        sesionActual.set(Optional.of(new SesionUsuario(Rol.MEDICO)));

        SwingUtilities.invokeAndWait(() -> {
            controlador.activar();
            vista.setClave("MAX_DIAS");
            vista.setValor("30");
            vista.setCategoria("CITACION");
            vista.pulsarGuardar();
            assertEquals("Acceso restringido: se requiere sesión de ADMINISTRADOR.", vista.getMensajeEstado());
        });

        assertEquals(0, servicio.llamadas.get());
    }

    @Test
    @DisplayName("CP-CO-04: Validación de presentación rechaza clave o categoría vacías sin invocar contrato")
    void validarCamposObligatoriosAlGuardar() throws Exception {
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();
        int llamadasPrevias = servicio.llamadas.get();

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("   ");
            vista.setValor("30");
            vista.setCategoria("CITACION");
            vista.pulsarGuardar();
            assertEquals("La clave del parámetro es obligatoria.", vista.getMensajeEstado());

            vista.setClave("MAX_DIAS");
            vista.setCategoria("   ");
            vista.pulsarGuardar();
            assertEquals("La categoría del parámetro es obligatoria.", vista.getMensajeEstado());
        });

        assertEquals(llamadasPrevias, servicio.llamadas.get());
    }

    @Test
    @DisplayName("CP-CO-05: Guardar parámetro válido gestiona éxito y rechazo del servicio")
    void guardarParametroExitoYRechazo() throws Exception {
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("MAX_DIAS");
            vista.setValor("30");
            vista.setCategoria("CITACION");
            vista.setDescripcion("Antelación máxima");
            vista.pulsarGuardar();
        });
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals(1, vista.getNumeroFilasTabla()),
                () -> assertEquals("Parámetro guardado correctamente.", vista.getMensajeEstado())));

        servicio.forzarFalloGuardar = true;
        SwingUtilities.invokeAndWait(vista::pulsarGuardar);
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertEquals(
                "No se pudo guardar el parámetro. Revisa los datos introducidos.",
                vista.getMensajeEstado()));
    }

    @Test
    @DisplayName("CP-CO-06: Consultar parámetro con clave vacía, existente e inexistente")
    void consultarParametroEscenarios() throws Exception {
        servicio.datos.put("HORARIO", new ParametroSistemaDto("HORARIO", "08:00", "Apertura", "HORARIO"));
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("");
            vista.pulsarConsultar();
            assertEquals("Introduce la clave del parámetro a consultar.", vista.getMensajeEstado());

            vista.setClave("HORARIO");
            vista.pulsarConsultar();
        });
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals("08:00", vista.getValor()),
                () -> assertEquals("Parámetro encontrado.", vista.getMensajeEstado())));

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("NO_EXISTE");
            vista.pulsarConsultar();
        });
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertEquals(
                "No existe ningún parámetro con la clave indicada.",
                vista.getMensajeEstado()));
    }

    @Test
    @DisplayName("CP-CO-07: Eliminar parámetro con clave vacía, existente e inexistente")
    void eliminarParametroEscenarios() throws Exception {
        servicio.datos.put("BORRAR", new ParametroSistemaDto("BORRAR", "1", "Desc", "CAT"));
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave(" ");
            vista.pulsarEliminar();
            assertEquals("Introduce la clave del parámetro a eliminar.", vista.getMensajeEstado());

            vista.setClave("BORRAR");
            vista.pulsarEliminar();
        });
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals(0, vista.getNumeroFilasTabla()),
                () -> assertEquals("Parámetro eliminado correctamente.", vista.getMensajeEstado())));

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("BORRAR");
            vista.pulsarEliminar();
        });
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertEquals(
                "No se encontró el parámetro a eliminar.",
                vista.getMensajeEstado()));
    }

    @Test
    @DisplayName("CP-CO-08: Excepción técnica del contrato muestra error y libera el estado ocupado")
    void gestionarExcepcionTecnica() throws Exception {
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();

        servicio.excepcionAlOperar = new RuntimeException("Fallo de conexión");
        SwingUtilities.invokeAndWait(vista::pulsarRefrescar);
        esperarFinOperacion();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertFalse(controlador.estaOcupado()),
                () -> assertTrue(vista.estanAccionesHabilitadas()),
                () -> assertEquals("Fallo de conexión", vista.getMensajeEstado())));
    }

    @Test
    @DisplayName("CP-CO-09: Solicitudes simultáneas se ignoran mientras hay una operación en curso")
    void evitarSolicitudesSimultaneas() throws Exception {
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();

        CountDownLatch iniciada = new CountDownLatch(1);
        CountDownLatch liberar = new CountDownLatch(1);
        servicio.alIniciarOperacion = iniciada;
        servicio.esperarParaContinuar = liberar;
        int llamadasAntes = servicio.llamadas.get();

        SwingUtilities.invokeAndWait(vista::pulsarRefrescar);
        assertTrue(iniciada.await(3, TimeUnit.SECONDS));

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(controlador.estaOcupado());
            vista.pulsarRefrescar();
        });

        liberar.countDown();
        esperarFinOperacion();

        assertEquals(llamadasAntes + 1, servicio.llamadas.get());
    }

    @Test
    @DisplayName("CP-CO-10: Controlador desactivado no ejecuta acciones y limpia el formulario")
    void controladorDesactivadoNoEjecutaAcciones() throws Exception {
        SwingUtilities.invokeAndWait(controlador::activar);
        esperarFinOperacion();
        int llamadasPrevias = servicio.llamadas.get();

        SwingUtilities.invokeAndWait(() -> {
            vista.setClave("CLAVE");
            controlador.desactivar();
            assertEquals("", vista.getClave());
            vista.setClave("CLAVE");
            vista.setCategoria("CAT");
            vista.pulsarGuardar();
            vista.pulsarLimpiar();
            assertEquals("", vista.getClave());
        });

        assertEquals(llamadasPrevias, servicio.llamadas.get());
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
        assertTrue(fin.await(5, TimeUnit.SECONDS), "La operación en segundo plano no finalizó a tiempo");
    }

    private static final class ServicioParametrosDoble implements GestionParametrosSistema {

        private final Map<String, ParametroSistemaDto> datos = new LinkedHashMap<>();
        private final AtomicInteger llamadas = new AtomicInteger();
        private boolean forzarFalloGuardar;
        private RuntimeException excepcionAlOperar;
        private CountDownLatch alIniciarOperacion;
        private CountDownLatch esperarParaContinuar;

        private void registrarYSincronizar() {
            llamadas.incrementAndGet();
            if (alIniciarOperacion != null) {
                alIniciarOperacion.countDown();
            }
            if (esperarParaContinuar != null) {
                try {
                    esperarParaContinuar.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (excepcionAlOperar != null) {
                throw excepcionAlOperar;
            }
        }

        @Override
        public boolean establecerParametro(String clave, String valor, String descripcion, String categoria) {
            registrarYSincronizar();
            if (forzarFalloGuardar) {
                return false;
            }
            datos.put(clave.trim(), new ParametroSistemaDto(clave.trim(), valor, descripcion, categoria.trim()));
            return true;
        }

        @Override
        public Optional<ParametroSistemaDto> obtenerParametro(String clave) {
            registrarYSincronizar();
            return Optional.ofNullable(datos.get(clave.trim()));
        }

        @Override
        public List<ParametroSistemaDto> obtenerTodosLosParametros() {
            registrarYSincronizar();
            return new ArrayList<>(datos.values());
        }

        @Override
        public boolean eliminarParametro(String clave) {
            registrarYSincronizar();
            return datos.remove(clave.trim()) != null;
        }
    }
}
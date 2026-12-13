package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.iniciar;
import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.pulsar;
import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.visible;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.boton;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.componentes;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.edt;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.esperar;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.PropertyChangeListener;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelListener;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba;
import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.ResumenCancelacionesDto;
import es.uclm.esi.iso2.contratos.ResumenOcupacionAgendaDto;
import es.uclm.esi.iso2.contratos.ResumenTiemposEsperaDto;
import es.uclm.esi.iso2.contratos.Rol;

@Timeout(20)
class AplicacionClienteInformesOperativosTest {
    private static final String ABRIR = "Generar informes operativos";
    private static final String AREA = "Área inicial: ADMINISTRATIVO";
    private static final String MEDICO = "MED-01";
    private static final String MEDICO_ANTERIOR = "MED-ANTERIOR";
    private static final String MEDICO_NUEVO = "MED-NUEVO";

    @ParameterizedTest(name = "CPC47 — acceso con el rol {0}")
    @EnumSource(Rol.class)
    void limitaElAccesoALaSesionAdministrativa(Rol rol) throws Exception {
        var sesiones = new AccesoCu19Prueba(rol);
        var informes = new FachadaPrueba(referencia -> informe(MEDICO));
        var interfaz = montar(AplicacionCliente.conInformesOperativos(sesiones, informes::vincular));
        boolean administrativo = rol == Rol.ADMINISTRATIVO;

        edt(() -> {
            assertFalse(visible(boton(interfaz.panel(), ABRIR), interfaz.panel()));
            boton(interfaz.panel(), ABRIR).doClick(0);
            assertFalse(interfaz.vista().isVisible());
            assertTrue(componentes(interfaz.panel(), VistaInicioSesion.class).getFirst().isVisible());
        });
        assertTrue(informes.vinculadas.isEmpty());
        assertTrue(informes.consultas.isEmpty());

        iniciar(interfaz.panel());
        edt(() -> {
            var opcion = boton(interfaz.panel(), ABRIR);
            assertEquals(administrativo, visible(opcion, interfaz.panel()));
            if (!administrativo) {
                opcion.doClick(0);
                assertFalse(interfaz.vista().isVisible());
                assertTrue(areaVisible(interfaz.panel(), "Área inicial: " + rol));
            }
        });

        if (administrativo) {
            interfaz.abrirYEsperar(MEDICO);
            informes.comprobarConsultas(sesiones.referencia(1));
            assertEquals(List.of(sesiones.referencia(1)), List.copyOf(informes.vinculadas));
        } else {
            assertTrue(informes.consultas.isEmpty());
            assertTrue(informes.vinculadas.isEmpty());
        }
        assertEquals(1, sesiones.aperturas.get());
    }

    @Test
    @DisplayName("CPC48 — cliente sin proveedor de informes operativos")
    void omiteCu16CuandoNoEstaConfigurado() throws Exception {
        var aplicacion = new AplicacionCliente((dni, contrasena) -> Rol.ADMINISTRATIVO);
        var panel = edt(() -> aplicacion.crearNavegador().getPanelPrincipal());

        iniciar(panel);

        edt(() -> {
            assertTrue(areaVisible(panel, AREA));
            assertTrue(componentes(panel, VistaInformesOperativos.class).isEmpty());
            assertTrue(componentes(panel, JButton.class).stream().noneMatch(boton -> ABRIR.equals(boton.getText())));
        });
    }

    @Test
    @DisplayName("CPC49 — coexistencia de CU14 y CU16 y reentrada")
    void comparteElAreaAdministrativaConAgendasYUnaSolaTarjeta() throws Exception {
        var sesiones = new AccesoCu19Prueba(Rol.ADMINISTRATIVO);
        var informes = new FachadaPrueba(referencia -> informe(MEDICO));
        var agendas = GestionAgendas.class.cast(Proxy.newProxyInstance(GestionAgendas.class.getClassLoader(),
                new Class<?>[] {GestionAgendas.class}, (proxy, metodo, argumentos) -> {
                    throw new AssertionError("Navegar por CU14 no debe invocar " + metodo.getName());
                }));
        var interfaz = montar(AplicacionCliente.conInformesOperativos(sesiones, informes::vincular,
                null, agendas, null, null));
        iniciar(interfaz.panel());

        edt(() -> {
            assertTrue(visible(boton(interfaz.panel(), ABRIR), interfaz.panel()));
            pulsar(interfaz.panel(), "Gestionar agendas");
            var vistaAgendas = componentes(interfaz.panel(), VistaGestionAgendas.class).getFirst();
            assertTrue(visible(vistaAgendas, interfaz.panel()));
            assertFalse(interfaz.vista().isVisible());
            pulsar(interfaz.panel(), "Volver al área administrativa");
            assertTrue(areaVisible(interfaz.panel(), AREA));
        });
        interfaz.abrirYEsperar(MEDICO);
        edt(() -> {
            pulsar(interfaz.panel(), "Volver");
            assertTrue(areaVisible(interfaz.panel(), AREA));
            assertFalse(interfaz.vista().isVisible());
            comprobarPanelLimpio(interfaz.vista());
        });
        interfaz.abrirYEsperar(MEDICO);

        edt(() -> {
            var paneles = componentes(interfaz.panel(), VistaInformesOperativos.class);
            assertEquals(1, paneles.size());
            assertSame(interfaz.vista(), paneles.getFirst());
        });
        assertEquals(1, sesiones.aperturas.get());
        assertTrue(sesiones.cierres.isEmpty());
        assertEquals(List.of(sesiones.referencia(1)), List.copyOf(informes.vinculadas));
        informes.comprobarConsultas(sesiones.referencia(1), sesiones.referencia(1));
    }

    @Test
    @DisplayName("CPC51 — cierre común durante la consulta")
    void cierraLaSesionComunYDescartaLaConsultaPendiente() throws Exception {
        var sesiones = new AccesoCu19Prueba(Rol.ADMINISTRATIVO);
        var retenida = new ConsultaRetenida();
        var informes = new FachadaPrueba(referencia -> referencia.equals(sesiones.referencia(1))
                ? retenida.responder() : informe(MEDICO_NUEVO));
        var interfaz = montar(AplicacionCliente.conInformesOperativos(sesiones, informes::vincular));
        var inicio = edt(() -> componentes(interfaz.panel(), VistaInicioSesion.class).getFirst());
        var repintoInformeAnterior = new AtomicBoolean();
        try {
            iniciar(interfaz.panel());
            edt(() -> {
                interfaz.ocupacion().getModel().addTableModelListener(evento -> {
                    var tabla = interfaz.ocupacion();
                    if (tabla.getRowCount() > 0 && MEDICO_ANTERIOR.equals(tabla.getValueAt(0, 0))) {
                        repintoInformeAnterior.set(true);
                    }
                });
                pulsar(interfaz.panel(), ABRIR);
                assertTrue(interfaz.vista().isVisible());
            });
            esperar(retenida.inicio);

            edt(() -> {
                pulsar(interfaz.panel(), "Cerrar sesión");
                assertTrue(inicio.isVisible());
                assertFalse(interfaz.vista().isVisible());
                assertFalse(visible(boton(interfaz.panel(), ABRIR), interfaz.panel()));
                comprobarPanelLimpio(interfaz.vista());
            });
            assertEquals(sesiones.referencia(1), sesiones.cierre());
            esperar(retenida.interrumpida);
            assertEquals(1, retenida.fin.getCount());
            retenida.liberar.countDown();
            esperar(retenida.fin);
            esperarEntradaHabilitada(inicio);
            iniciar(interfaz.panel());
            interfaz.abrirYEsperar(MEDICO_NUEVO);

            assertFalse(repintoInformeAnterior.get());
            assertTrue(sesiones.cierres.isEmpty());
            assertEquals(2, sesiones.aperturas.get());
            assertEquals(List.of(sesiones.referencia(1), sesiones.referencia(2)), List.copyOf(informes.vinculadas));
            informes.comprobarConsultas(sesiones.referencia(1), sesiones.referencia(2));
        } finally {
            retenida.liberar.countDown();
        }
    }

    private static Interfaz montar(AplicacionCliente aplicacion) throws Exception {
        return edt(() -> {
            var panel = aplicacion.crearNavegador().getPanelPrincipal();
            var vista = componentes(panel, VistaInformesOperativos.class).getFirst();
            var ocupacion = componentes(vista, JTable.class).stream()
                    .filter(tabla -> "Ocupación de agendas".equals(tabla.getAccessibleContext().getAccessibleName()))
                    .findFirst().orElseThrow();
            return new Interfaz(panel, vista, ocupacion);
        });
    }

    private static boolean areaVisible(JPanel panel, String titulo) {
        return componentes(panel, JLabel.class).stream()
                .anyMatch(etiqueta -> titulo.equals(etiqueta.getText()) && visible(etiqueta, panel));
    }

    private static void comprobarPanelLimpio(VistaInformesOperativos vista) {
        assertTrue(componentes(vista, JTable.class).stream().allMatch(tabla -> tabla.getRowCount() == 0));
        assertFalse(boton(vista, "Actualizar").isEnabled());
    }

    private static void esperarEntradaHabilitada(VistaInicioSesion inicio) throws Exception {
        var habilitado = new CountDownLatch(1);
        PropertyChangeListener observar = evento -> {
            if (Boolean.TRUE.equals(evento.getNewValue())) {
                habilitado.countDown();
            }
        };
        var entrar = edt(() -> {
            var boton = boton(inicio, "Iniciar sesión");
            boton.addPropertyChangeListener("enabled", observar);
            if (boton.isEnabled()) {
                habilitado.countDown();
            }
            return boton;
        });
        try {
            esperar(habilitado);
        } finally {
            edt(() -> entrar.removePropertyChangeListener("enabled", observar));
        }
    }

    private static InformeOperativoDto informe(String medico) {
        return new InformeOperativoDto(new ResumenOcupacionAgendaDto(
                List.of(new DetalleOcupacionMedicoDto(medico, 3, 0, 1))),
                new ResumenTiemposEsperaDto(List.of()), new ResumenCancelacionesDto(List.of()));
    }

    private record Interfaz(JPanel panel, VistaInformesOperativos vista, JTable ocupacion) {
        void abrirYEsperar(String medico) throws Exception {
            var actualizado = new CountDownLatch(1);
            TableModelListener observar = evento -> {
                if (ocupacion.getRowCount() == 1 && medico.equals(ocupacion.getValueAt(0, 0))) {
                    actualizado.countDown();
                }
            };
            edt(() -> ocupacion.getModel().addTableModelListener(observar));
            try {
                edt(() -> pulsar(panel, ABRIR));
                esperar(actualizado);
                edt(() -> {
                    assertTrue(vista.isVisible());
                    assertEquals(medico, ocupacion.getValueAt(0, 0));
                    assertEquals(0L, ocupacion.getValueAt(0, 2));
                });
            } finally {
                edt(() -> ocupacion.getModel().removeTableModelListener(observar));
            }
        }
    }

    private record Consulta(String referencia, FiltroInformeOperativoDto filtro, boolean enEdt) { }

    private static final class FachadaPrueba {
        private final Queue<String> vinculadas = new ConcurrentLinkedQueue<>();
        private final Queue<Consulta> consultas = new ConcurrentLinkedQueue<>();
        private final Function<String, InformeOperativoDto> respuesta;

        FachadaPrueba(Function<String, InformeOperativoDto> respuesta) {
            this.respuesta = respuesta;
        }

        GestionInformesOperativos vincular(String referencia) {
            vinculadas.add(referencia);
            return filtro -> {
                consultas.add(new Consulta(referencia, filtro, SwingUtilities.isEventDispatchThread()));
                return respuesta.apply(referencia);
            };
        }

        void comprobarConsultas(String... referencias) {
            var esperadas = List.of(referencias).stream()
                    .map(referencia -> new Consulta(referencia, new FiltroInformeOperativoDto(), false)).toList();
            assertEquals(esperadas, List.copyOf(consultas));
        }
    }

    private static final class ConsultaRetenida {
        private final CountDownLatch inicio = new CountDownLatch(1);
        private final CountDownLatch interrumpida = new CountDownLatch(1);
        private final CountDownLatch liberar = new CountDownLatch(1);
        private final CountDownLatch fin = new CountDownLatch(1);

        InformeOperativoDto responder() {
            inicio.countDown();
            long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
            try {
                while (true) {
                    try {
                        assertTrue(liberar.await(limite - System.nanoTime(), TimeUnit.NANOSECONDS));
                        return informe(MEDICO_ANTERIOR);
                    } catch (InterruptedException cancelada) {
                        interrumpida.countDown();
                    }
                }
            } finally {
                fin.countDown();
            }
        }
    }
}

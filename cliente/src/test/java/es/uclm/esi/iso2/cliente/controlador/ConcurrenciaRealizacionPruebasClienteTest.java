package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.util.EntornoRealizacion.*;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.util.EntornoRealizacion;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class ConcurrenciaRealizacionPruebasClienteTest {

    @Test
    @DisplayName("CP-X-01 · bloquea doble registro antes de que llegue la respuesta")
    void bloqueaDobleRegistro() {
        var e = new EntornoRealizacion();
        var confirmaciones = new AtomicInteger();
        e.confirmar = cita -> confirmaciones.incrementAndGet() == 1;
        e.cargar();
        e.seleccionar(0, "nota");
        try (var bloqueo = new Retencion()) {
            e.contrato.responderRegistro = datos -> {
                bloqueo.esperarLiberacion();
                return RESULTADO;
            };
            e.registrar();
            bloqueo.esperarEntrada();
            enEdt(() -> {
                assertFalse(boton(e.vista, REGISTRAR).isEnabled());
                evento(boton(e.vista, REGISTRAR));
            });
            assertEquals(1, confirmaciones.get());
            assertEquals(1, e.contrato.registros.size());
            assertEquals(1, e.contrato.consultas.size());
        }
        e.esperarTrabajo(2);
        assertEquals(1, e.contrato.registros.size());
    }

    @ParameterizedTest(name = "CP-X-02 · {0}")
    @ValueSource(strings = {"reentrada", "sesion", "activacion", "confirmacion", "fecha", "seleccion"})
    void revalidaConfirmacion(String variante) {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "borrador");
        var dialogos = new AtomicInteger();
        e.confirmar = cita -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            dialogos.incrementAndGet();
            switch (variante) {
                case "reentrada" -> evento(boton(e.vista, REGISTRAR));
                case "sesion" -> e.sesion = new SesionUsuario(Rol.MEDICO);
                case "activacion" -> e.control.activar();
                case "fecha" -> fecha(e.vista).setText(BISIESTO.toString());
                case "seleccion" -> tabla(e.vista).setRowSelectionInterval(1, 1);
                case "confirmacion" -> {
                    tabla(e.vista).setRowSelectionInterval(1, 1);
                    e.confirmar = siguiente -> {
                        assertSame(C2, siguiente);
                        dialogos.incrementAndGet();
                        return true;
                    };
                    evento(boton(e.vista, REGISTRAR));
                }
                default -> throw new AssertionError(variante);
            }
            return true;
        };
        e.contrato.responderRegistro = datos -> RESULTADO;
        e.registrar();
        if (variante.equals("reentrada") || variante.equals("confirmacion")) {
            e.esperarTrabajo(2);
            assertEquals(variante.equals("confirmacion") ? List.of(datos(C2, "")) : List.of(datos(C1, "borrador")),
                    e.contrato.registros);
        } else {
            assertEquals(1, e.completados.size(), "Solo se lanzó la consulta inicial");
            assertTrue(e.contrato.registros.isEmpty());
        }
        assertEquals(variante.equals("confirmacion") ? 2 : 1, dialogos.get());
    }

    @Test
    @DisplayName("CP-X-03 · salida y vuelta con registro pendiente de la misma sesión")
    void mantienePendienteAlReentrar() {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "nota");
        try (var bloqueo = new Retencion()) {
            e.contrato.responderRegistro = datos -> {
                bloqueo.esperarLiberacion();
                return RESULTADO;
            };
            e.registrar();
            bloqueo.esperarEntrada();
            enEdt(() -> {
                e.control.desactivar();
                e.control.activar();
                assertEquals(0, tabla(e.vista).getRowCount());
                assertEquals("", e.vista.leerIncidencias());
                assertFalse(boton(e.vista, "Consultar").isEnabled());
                evento(boton(e.vista, REGISTRAR));
            });
            assertEquals(1, e.contrato.registros.size());
        }
        e.esperarTrabajo(1);
        enEdt(() -> {
            assertTrue(boton(e.vista, "Consultar").isEnabled());
            assertEquals(0, tabla(e.vista).getRowCount());
            assertFalse(mensaje(e.vista).contains(RESULTADO.idPrueba()));
        });
        assertEquals(1, e.contrato.consultas.size());
    }

    @ParameterizedTest(name = "CP-X-04 · consulta previa denegada={0}")
    @ValueSource(booleans = {false, true})
    void descartaConsultaAlCerrar(boolean denegada) {
        var e = new EntornoRealizacion();
        try (var bloqueo = new Retencion()) {
            e.contrato.responderConsulta = fecha -> {
                bloqueo.esperarLiberacion();
                return listaAnterior(denegada);
            };
            e.consultar();
            bloqueo.esperarEntrada();
            enEdt(() -> {
                e.sesion = null;
                e.control.desactivar();
            });
        }
        e.esperarTrabajo(0);
        enEdt(() -> {
            assertEquals(0, tabla(e.vista).getRowCount());
            assertEquals("", e.vista.leerFecha());
            assertEquals("", mensaje(e.vista));
        });
        assertTrue(e.accesosTerminados.isEmpty());
    }

    @ParameterizedTest(name = "CP-X-05 · registro anterior denegado={0}, nuevo pendiente={1}")
    @CsvSource({"false,false", "true,false", "false,true", "true,true"})
    void descartaRegistroDeOtraSesion(boolean denegado, boolean registrarOtra) {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "anterior");
        try (var antiguo = new Retencion(); var nuevo = new Retencion()) {
            e.contrato.responderRegistro = datos -> {
                if (datos.descripcionIncidencias().equals("anterior")) {
                    antiguo.esperarLiberacion();
                    if (denegado) {
                        throw new SecurityException();
                    }
                } else {
                    nuevo.esperarLiberacion();
                }
                return RESULTADO;
            };
            e.registrar();
            antiguo.esperarEntrada();
            var anterior = edt(() -> e.sesion);
            enEdt(() -> {
                e.sesion = null;
                e.control.desactivar();
                e.sesion = new SesionUsuario(Rol.MEDICO);
                assertEquals(anterior, e.sesion);
                assertNotSame(anterior, e.sesion);
                e.control.activar();
            });
            e.cargar();
            if (registrarOtra) {
                e.seleccionar(1, "nuevo");
                e.registrar();
                nuevo.esperarEntrada();
            }
            antiguo.close();
            e.esperarTrabajo(1);
            enEdt(() -> {
                assertFalse(mensaje(e.vista).contains(RESULTADO.idPrueba()));
                assertEquals(!registrarOtra, boton(e.vista, "Consultar").isEnabled());
                if (registrarOtra) {
                    assertTrue(mensaje(e.vista).contains("Registrando"));
                    evento(boton(e.vista, REGISTRAR));
                }
            });
            assertEquals(registrarOtra ? 2 : 1, e.contrato.registros.size());
            assertTrue(e.accesosTerminados.isEmpty());
        }
        if (registrarOtra) {
            e.esperarTrabajo(4);
            e.esperarMensaje(RESULTADO.idPrueba());
        }
        assertEquals(registrarOtra ? 3 : 2, e.contrato.consultas.size());
    }

    @ParameterizedTest(name = "CP-X-06 · consulta anterior denegada={0}, cambia fecha={1}")
    @CsvSource({"false,false", "true,false", "false,true", "true,true"})
    void descartaConsultaAnterior(boolean denegada, boolean cambiaFecha) {
        var e = new EntornoRealizacion();
        try (var bloqueo = new Retencion()) {
            e.contrato.responderConsulta = f -> {
                bloqueo.esperarLiberacion();
                return listaAnterior(denegada);
            };
            e.consultar();
            bloqueo.esperarEntrada();
            enEdt(() -> {
                if (cambiaFecha) {
                    fecha(e.vista).setText(BISIESTO.toString());
                } else {
                    e.control.desactivar();
                    e.control.activar();
                }
            });
            e.contrato.responderConsulta = f -> List.of(cita("NUEVA", f, EstadoCitaDto.PROGRAMADA));
            e.consultar();
            e.esperarTrabajo(1);
        }
        e.esperarTrabajo(0);
        comprobarSoloListaNueva(e);
    }

    @ParameterizedTest(name = "CP-X-07 · refresco anterior denegado={0}, sesión nueva={1}")
    @CsvSource({"false,false", "true,false", "false,true", "true,true"})
    void descartaRefrescoAnterior(boolean denegada, boolean sesionNueva) {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "incidencia");
        try (var bloqueo = new Retencion()) {
            e.contrato.responderRegistro = datos -> RESULTADO;
            e.contrato.responderConsulta = f -> {
                bloqueo.esperarLiberacion();
                return listaAnterior(denegada);
            };
            e.registrar();
            bloqueo.esperarEntrada();
            enEdt(() -> {
                if (sesionNueva) {
                    e.sesion = null;
                    e.control.desactivar();
                    e.sesion = new SesionUsuario(Rol.MEDICO);
                }
                e.control.activar();
            });
            e.contrato.responderConsulta = f -> List.of(cita("NUEVA", f, EstadoCitaDto.CONFIRMADA));
            e.consultar();
            e.esperarTrabajo(3);
        }
        e.esperarTrabajo(2);
        comprobarSoloListaNueva(e);
        assertEquals(1, e.contrato.registros.size());
    }

    @ParameterizedTest(name = "CP-X-09 · denegación de refresco={0}")
    @ValueSource(booleans = {false, true})
    void respetaEdt(boolean error) {
        var e = new EntornoRealizacion();
        var eventosFuera = new ArrayList<String>();
        enEdt(() -> {
            tabla(e.vista).getModel().addTableModelListener(evento -> {
                if (!SwingUtilities.isEventDispatchThread()) {
                    eventosFuera.add("tabla");
                }
            });
            boton(e.vista, "Consultar").addPropertyChangeListener("enabled", evento -> {
                if (!SwingUtilities.isEventDispatchThread()) {
                    eventosFuera.add("control");
                }
            });
            var areaMensaje = componentes(e.vista, javax.swing.JTextArea.class).stream()
                    .filter(a -> !a.isEditable()).findFirst().orElseThrow();
            areaMensaje.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override public void insertUpdate(javax.swing.event.DocumentEvent evento) { comprobar(); }
                @Override public void removeUpdate(javax.swing.event.DocumentEvent evento) { comprobar(); }
                @Override public void changedUpdate(javax.swing.event.DocumentEvent evento) { comprobar(); }

                private void comprobar() {
                    if (!SwingUtilities.isEventDispatchThread()) {
                        eventosFuera.add("mensaje");
                    }
                }
            });
        });
        e.cargar();
        e.seleccionar(0, "");
        e.contrato.responderRegistro = datos -> RESULTADO;
        e.contrato.responderConsulta = fecha -> {
            if (error) {
                throw new SecurityException();
            }
            return List.of(C2);
        };
        e.registrar();
        e.esperarTrabajo(2);
        assertEquals(2, e.contrato.consultas.size());
        assertEquals(1, e.contrato.registros.size());
        assertEquals(error ? List.of(true) : List.of(), e.accesosTerminados);
        assertTrue(eventosFuera.isEmpty(), eventosFuera::toString);
    }

    private static List<CitaRealizacionDto> listaAnterior(boolean denegada) {
        if (denegada) {
            throw new SecurityException("anterior");
        }
        return List.of(C1);
    }

    private static void comprobarSoloListaNueva(EntornoRealizacion e) {
        enEdt(() -> {
            assertEquals(1, tabla(e.vista).getRowCount());
            assertEquals("NUEVA", tabla(e.vista).getValueAt(0, 0));
            assertTrue(boton(e.vista, "Consultar").isEnabled());
            assertFalse(mensaje(e.vista).contains(RESULTADO.idPrueba()));
        });
        assertTrue(e.accesosTerminados.isEmpty());
    }
}

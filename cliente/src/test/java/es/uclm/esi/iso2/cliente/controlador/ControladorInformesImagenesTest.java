package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaInformesImagenes;
import es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.ContenidoImagenDicomDto;
import es.uclm.esi.iso2.contratos.DatosIncorporacionImagenDto;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.ImagenMedicaDto;
import es.uclm.esi.iso2.contratos.InformeMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaParaInformeDto;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorInformesImagenesTest {
    private static final String CREAR = "Crear informe";
    private static final String INCORPORAR = "Incorporar";
    private static final String ACTUALIZAR = "Actualizar";

    private static class Servicio implements GestionInformesImagenes {
        final boolean alta;
        volatile InformeMedicoDto informe;
        volatile List<ImagenMedicaDto> imagenes = List.of();
        volatile int escrituras;
        volatile int consultas;

        Servicio(boolean alta) {
            this.alta = alta;
        }

        @Override public List<PruebaParaInformeDto> consultarPruebas() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            consultas++;
            return List.of(new PruebaParaInformeDto("P", LocalDateTime.of(2026, 2, 1, 10, 0),
                    ModalidadPruebaDto.TAC, informe != null, alta, true));
        }

        @Override public InformeMedicoDto crearInforme(String prueba, DatosInformeMedicoDto datos) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            assertEquals("P", prueba);
            escrituras++;
            informe = new InformeMedicoDto("I", prueba, "M", Instant.EPOCH, datos.hallazgos(), datos.conclusiones());
            return informe;
        }

        @Override public Optional<InformeMedicoDto> consultarInforme(String prueba) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return Optional.ofNullable(informe);
        }

        @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            assertEquals("REF-1", datos.referenciaOrigen());
            escrituras++;
            var imagen = imagen("Y");
            imagenes = List.of(imagen);
            return imagen;
        }

        @Override public List<ImagenMedicaDto> listarImagenes(String prueba) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return imagenes;
        }

        @Override public ContenidoImagenDicomDto obtenerImagen(String prueba, String imagen) {
            throw new AssertionError("Recuperación inesperada");
        }
    }

    private static ImagenMedicaDto imagen(String id) {
        return new ImagenMedicaDto(id, "P", "2.25.403", 1, null, Instant.EPOCH);
    }

    private record Montaje(VistaInformesImagenes vista, ControladorInformesImagenes controlador) {
        JTable pruebas() { return componentes(vista, JTable.class).getFirst(); }
        JTable imagenes() { return componentes(vista, JTable.class).getLast(); }
        JButton boton(String texto) {
            return componentes(vista, JButton.class).stream().filter(b -> texto.equals(b.getText()))
                    .findFirst().orElseThrow();
        }
        String hallazgos() { return componentes(vista, JTextArea.class).getFirst().getText(); }
        String aviso() {
            return componentes(vista, JLabel.class).stream().map(JLabel::getText)
                    .reduce((a, b) -> b).orElse("");
        }
        void seleccionar() { pruebas().setRowSelectionInterval(0, 0); }
    }

    private static Montaje montar(Servicio servicio, Supplier<DatosInformeMedicoDto> dialogo) throws Exception {
        return edt(() -> {
            var vista = new VistaInformesImagenes();
            var sesion = new SesionUsuario(Rol.MEDICO);
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.of(sesion),
                    ignorada -> Optional.of(servicio), (s, confirmada) -> fail("Sesión finalizada inesperadamente"),
                    ignorada -> fail("Decodificación inesperada"), dialogo);
            controlador.activar();
            return new Montaje(vista, controlador);
        });
    }

    @ParameterizedTest(name = "PW-S {index} · {0} informe={1} refresco={2}")
    @CsvSource({"R,false,false", "R,true,true", "S,false,true", "S,true,false", "B,false,false", "B,true,true"})
    void seleccionYPermisos(String vinculo, boolean disponible, boolean refresco) throws Exception {
        var servicio = new Servicio(!vinculo.equals("S"));
        if (disponible) {
            servicio.informe = new InformeMedicoDto("I", "P", "M", Instant.EPOCH, "Hallazgos", "Conclusiones");
        }
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> disponible ? m.hallazgos().equals("Hallazgos")
                : m.aviso().contains("todavía no tiene informe"));
        if (refresco) {
            edt(() -> { m.boton(ACTUALIZAR).doClick(0); return null; });
            esperar(() -> m.pruebas().getSelectedRow() == 0
                    && (disponible ? m.hallazgos().equals("Hallazgos") : m.aviso().contains("todavía")));
        }
        edt(() -> {
            assertEquals(servicio.alta && !disponible, m.boton(CREAR).isEnabled());
            assertEquals(servicio.alta, m.boton(INCORPORAR).isEnabled());
            assertEquals(disponible ? "Disponible" : "No disponible", m.pruebas().getValueAt(0, 3));
            return null;
        });
    }

    @ParameterizedTest(name = "PW-I {index} · hallazgos={0}, conclusiones={1}, normalizar={2}")
    @CsvSource({"1,1,false", "1,4096,true", "4096,1,true", "4096,4096,false"})
    void altaInforme(int longitudHallazgos, int longitudConclusiones, boolean normalizar) throws Exception {
        String h = "🩺".repeat(longitudHallazgos);
        String c = "c".repeat(longitudConclusiones);
        var entrada = new DatosInformeMedicoDto(normalizar ? "\r\n" + h + " " : h, normalizar ? " " + c + "\r" : c);
        var servicio = new Servicio(true);
        var m = montar(servicio, () -> entrada);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(CREAR).isEnabled());
        edt(() -> {
            m.boton(CREAR).doClick(0);
            m.boton(CREAR).doClick(0);
            return null;
        });
        esperar(() -> m.hallazgos().equals(h) && m.aviso().contains("Informe guardado"));
        assertEquals(1, servicio.escrituras);
        assertEquals(c, servicio.informe.conclusiones());
        edt(() -> {
            assertFalse(m.boton(CREAR).isEnabled());
            assertEquals("Disponible", m.pruebas().getValueAt(0, 3));
            return null;
        });
    }

    @ParameterizedTest(name = "PW-M {index} · incorporar={0}, poblado={1}, fallo={2}")
    @CsvSource({"true,false,false", "true,true,true", "false,false,true", "false,true,false"})
    void imagenes(boolean incorporar, boolean poblado, boolean fallo) throws Exception {
        var servicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                if (fallo) {
                    throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.FALLO_PERSISTENCIA);
                }
                return super.incorporarImagen(prueba, datos);
            }
            @Override public List<ImagenMedicaDto> listarImagenes(String prueba) {
                if (!incorporar && fallo) {
                    throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.FALLO_PERSISTENCIA);
                }
                return super.listarImagenes(prueba);
            }
        };
        if (poblado) {
            servicio.imagenes = List.of(imagen("X"));
        }
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        if (incorporar) {
            edt(() -> {
                componentes(m.vista, JTextField.class).getFirst().setText("REF-1");
                m.boton(INCORPORAR).doClick(0);
                return null;
            });
            esperar(() -> m.aviso().contains(fallo ? "No se pudo completar" : "Imagen incorporada"));
        }
        int filas = incorporar && !fallo || poblado ? 1 : 0;
        esperar(() -> m.imagenes().getRowCount() == filas);
        assertEquals(incorporar && !fallo ? 1 : 0, servicio.escrituras);
        if (!incorporar && fallo) {
            assertTrue(edt(() -> m.aviso().contains("No se pudo consultar")));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 4095, 4096, 4097})
    void cuentaPuntosSuplementarios(int longitud) {
        String entrada = "🩺".repeat(longitud);
        assertEquals(longitud <= 4096 ? entrada : null, ControladorInformesImagenes.normalizar(entrada));
    }

    @Test
    void normalizaSinPerderEspaciosInteriores() {
        assertEquals("a  b\nc\nd\ne", ControladorInformesImagenes.normalizar(" \ra  b\r\nc\rd\ne\n "));
        assertNull(ControladorInformesImagenes.normalizar(" \u2003\n"));
        assertNull(ControladorInformesImagenes.normalizar("\uD800"));
        assertNull(ControladorInformesImagenes.normalizar(""));
    }

    @Test
    void cancelarNoEscribe() throws Exception {
        var servicio = new Servicio(true);
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(CREAR).isEnabled());
        edt(() -> {
            m.boton(CREAR).doClick(0);
            assertTrue(m.boton(CREAR).isEnabled());
            return null;
        });
        assertEquals(0, servicio.escrituras);
    }

    @Test
    void reservaHastaElFinAunqueElUsuarioRegrese() throws Exception {
        var entrada = new CountDownLatch(1);
        var salida = new CountDownLatch(1);
        var servicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                entrada.countDown();
                try {
                    assertTrue(salida.await(8, TimeUnit.SECONDS));
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(error);
                }
                return super.incorporarImagen(prueba, datos);
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        try {
            edt(() -> {
                componentes(m.vista, JTextField.class).getFirst().setText("REF-1");
                m.boton(INCORPORAR).doClick(0);
                m.boton(INCORPORAR).doClick(0);
                return null;
            });
            assertTrue(entrada.await(5, TimeUnit.SECONDS));
            edt(() -> {
                m.controlador.desactivar();
                m.controlador.activar();
                assertEquals(0, m.pruebas().getRowCount());
                assertFalse(m.boton(INCORPORAR).isEnabled());
                assertFalse(m.boton(ACTUALIZAR).isEnabled());
                return null;
            });
            assertEquals(1, servicio.consultas);
        } finally {
            salida.countDown();
        }
        esperar(() -> m.pruebas().getRowCount() == 1);
        assertEquals(2, servicio.consultas);
        assertEquals(1, servicio.escrituras);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.imagenes().getRowCount() == 1);
    }

    @ParameterizedTest
    @CsvSource({"false,false", "true,false", "false,true"})
    void denegacionDeDetalleRecompruebaSoloUnaVez(boolean denegarListado, boolean falloTecnico)
            throws Exception {
        var servicio = new Servicio(true) {
            @Override public List<PruebaParaInformeDto> consultarPruebas() {
                var lista = super.consultarPruebas();
                if (consultas == 1) {
                    return lista;
                }
                if (denegarListado || falloTecnico) {
                    throw new ErrorInformesImagenes(denegarListado ? CodigoErrorInformesImagenes.ACCESO_DENEGADO
                            : CodigoErrorInformesImagenes.FALLO_PERSISTENCIA);
                }
                return List.of();
            }

            @Override public Optional<InformeMedicoDto> consultarInforme(String id) {
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ACCESO_DENEGADO);
            }
        };
        var salidas = new AtomicInteger();
        var sesion = new SesionUsuario(Rol.MEDICO);
        var m = edt(() -> {
            var vista = new VistaInformesImagenes();
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.of(sesion),
                    ignorada -> Optional.of(servicio), (actual, confirmada) -> {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        assertSame(sesion, actual);
                        assertFalse(confirmada);
                        salidas.incrementAndGet();
                    }, ignorada -> fail("Decodificación inesperada"));
            controlador.activar();
            return new Montaje(vista, controlador);
        });
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> servicio.consultas == 2 && (denegarListado ? salidas.get() == 1 : m.aviso().contains(
                falloTecnico ? "No se pudo completar" : "No se puede acceder")));
        assertEquals(2, servicio.consultas);
        assertEquals(denegarListado ? 1 : 0, salidas.get());
        edt(() -> {
            assertEquals(0, m.pruebas().getRowCount());
            assertEquals("", m.hallazgos());
            assertFalse(m.boton(CREAR).isEnabled());
            return null;
        });
    }

    @Test
    void escrituraDeOtraSesionNoActualizaNiReautoriza() throws Exception {
        var iniciada = new CountDownLatch(1);
        var finalizar = new CountDownLatch(1);
        var antigua = new SesionUsuario(Rol.MEDICO);
        var nueva = new SesionUsuario(Rol.MEDICO);
        var actual = new AtomicReference<>(antigua);
        var salidas = new AtomicInteger();
        var primerServicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                iniciada.countDown();
                try {
                    assertTrue(finalizar.await(8, TimeUnit.SECONDS));
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(error);
                }
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ACCESO_DENEGADO);
            }
        };
        var nuevoServicio = new Servicio(false);
        nuevoServicio.informe = new InformeMedicoDto("I", "P", "M", Instant.EPOCH, "Nueva sesión", "Conclusión");
        var m = edt(() -> {
            var vista = new VistaInformesImagenes();
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.of(actual.get()),
                    sesion -> Optional.of(sesion == antigua ? primerServicio : nuevoServicio),
                    (sesion, confirmada) -> salidas.incrementAndGet(), ignorada -> fail("Decodificación inesperada"));
            controlador.activar();
            return new Montaje(vista, controlador);
        });
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        try {
            edt(() -> {
                componentes(m.vista, JTextField.class).getFirst().setText("REF-1");
                m.boton(INCORPORAR).doClick(0);
                return null;
            });
            assertTrue(iniciada.await(5, TimeUnit.SECONDS));
            edt(() -> {
                m.controlador.desactivar();
                assertEquals("", m.hallazgos());
                actual.set(nueva);
                m.controlador.activar();
                return null;
            });
            esperar(() -> m.pruebas().getRowCount() == 1);
            edt(() -> { m.seleccionar(); return null; });
            esperar(() -> m.hallazgos().equals("Nueva sesión"));
        } finally {
            finalizar.countDown();
        }
        esperar(() -> !m.controlador.escrituraPendiente(antigua));
        edt(() -> {
            assertEquals(0, salidas.get());
            assertEquals("Nueva sesión", m.hallazgos());
            assertFalse(m.boton(INCORPORAR).isEnabled());
            return null;
        });
        assertEquals(1, nuevoServicio.consultas);
    }

    @ParameterizedTest
    @EnumSource(value = CodigoErrorInformesImagenes.class, names = "ACCESO_DENEGADO",
            mode = EnumSource.Mode.EXCLUDE)
    void erroresDeAltaMantienenSesionYNoReenvian(CodigoErrorInformesImagenes codigo) throws Exception {
        var intentos = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                if (intentos.incrementAndGet() == 1) {
                    throw new ErrorInformesImagenes(codigo);
                }
                return super.incorporarImagen(prueba, datos);
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, "REF-1");
        String fragmento = switch (codigo) {
            case ENTRADA_INVALIDA -> "Revise la referencia";
            case CONFLICTO -> "Los datos han cambiado";
            case LIMITE_SUPERADO -> "un límite";
            case ORIGEN_NO_DISPONIBLE -> "no está disponible";
            case FALLO_PERSISTENCIA -> "No se pudo completar";
            default -> throw new AssertionError(codigo);
        };
        esperar(() -> m.aviso().contains(fragmento));
        if (codigo == CodigoErrorInformesImagenes.FALLO_PERSISTENCIA) {
            assertFalse(edt(() -> m.boton(INCORPORAR).isEnabled()));
            edt(() -> { m.boton(ACTUALIZAR).doClick(0); return null; });
        }
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        assertEquals(1, intentos.get());
        assertEquals(0, servicio.escrituras);
        incorporar(m, "REF-1");
        esperar(() -> m.imagenes().getRowCount() == 1);
        assertEquals(2, intentos.get());
        assertEquals(1, servicio.escrituras);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "ruta/subruta", "https://ejemplo.test", " referencia", "imágen"})
    void rechazaReferenciasLocales(String referencia) throws Exception {
        var servicio = new Servicio(true);
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> {
            assertFalse(m.boton(CREAR).isEnabled());
            assertFalse(m.boton(INCORPORAR).isEnabled());
            assertFalse(m.boton("Ver imagen").isEnabled());
            m.seleccionar();
            return null;
        });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, referencia);
        assertTrue(edt(() -> m.aviso().contains("Revise la referencia")));
        assertEquals(0, servicio.escrituras);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 128, 129})
    void longitudDeReferenciaSeValidaAntesDeEnviar(int longitud) throws Exception {
        String referencia = "A".repeat(longitud);
        var recibida = new AtomicReference<String>();
        var servicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                recibida.set(datos.referenciaOrigen());
                return imagen("Y");
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, referencia);
        if (longitud == 129) {
            assertTrue(edt(() -> m.aviso().contains("Revise la referencia")));
            assertNull(recibida.get());
        } else {
            esperar(() -> m.aviso().contains("Imagen incorporada"));
            assertEquals(referencia, recibida.get());
        }
    }

    @Test
    void primeraSeleccionANoPuedePublicarEnSegundaSeleccionA() throws Exception {
        var entrando = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var consultasA = new AtomicInteger();
        var consultasB = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public List<PruebaParaInformeDto> consultarPruebas() {
                var a = super.consultarPruebas().getFirst();
                return List.of(a, new PruebaParaInformeDto("Q", a.fechaRealizacion(), a.modalidad(),
                        false, true, true));
            }

            @Override public Optional<InformeMedicoDto> consultarInforme(String prueba) {
                if (prueba.equals("Q")) {
                    consultasB.incrementAndGet();
                    return Optional.empty();
                }
                int numero = consultasA.incrementAndGet();
                if (numero == 1) {
                    bloquear(entrando, liberar);
                }
                return Optional.of(new InformeMedicoDto("I", "P", "M", Instant.EPOCH,
                        numero == 1 ? "Resultado antiguo" : "Resultado vigente", "Conclusión"));
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 2);
        try {
            edt(() -> { m.seleccionar(); return null; });
            assertTrue(entrando.await(5, TimeUnit.SECONDS));
            edt(() -> {
                m.pruebas().setRowSelectionInterval(1, 1);
                m.seleccionar();
                assertEquals("", m.hallazgos());
                return null;
            });
        } finally {
            liberar.countDown();
        }
        esperar(() -> m.hallazgos().equals("Resultado vigente"));
        assertEquals(2, consultasA.get());
        assertEquals(0, consultasB.get());
    }

    @Test
    void descartaRasterDeImagenAnteriorYActualizaEnEdt() throws Exception {
        var entrando = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var decodificaciones = new AtomicInteger();
        var servicio = new Servicio(false) {
            @Override public ContenidoImagenDicomDto obtenerImagen(String prueba, String id) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                assertEquals("P", prueba);
                return new ContenidoImagenDicomDto(imagen(id), new byte[] {1});
            }
        };
        servicio.imagenes = List.of(imagen("X"), imagen("Y"));
        var sesion = new SesionUsuario(Rol.MEDICO);
        var m = edt(() -> {
            var vista = new VistaInformesImagenes();
            componentes(vista, JTable.class).getLast().getModel().addTableModelListener(evento ->
                    assertTrue(SwingUtilities.isEventDispatchThread()));
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.of(sesion),
                    ignorada -> Optional.of(servicio), (s, confirmada) -> fail("Reautenticación inesperada"), dto -> {
                        assertFalse(SwingUtilities.isEventDispatchThread());
                        decodificaciones.incrementAndGet();
                        if ("X".equals(dto.imagen().idImagen())) {
                            bloquear(entrando, liberar);
                        }
                        return new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY);
                    });
            controlador.activar();
            return new Montaje(vista, controlador);
        });
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.imagenes().getRowCount() == 2);
        try {
            edt(() -> {
                m.imagenes().getRowSorter().toggleSortOrder(0);
                m.imagenes().getRowSorter().toggleSortOrder(0);
                assertEquals("X", m.imagenes().getValueAt(1, 0));
                m.imagenes().setRowSelectionInterval(1, 1);
                m.boton("Ver imagen").doClick(0);
                return null;
            });
            assertTrue(entrando.await(5, TimeUnit.SECONDS));
            edt(() -> { m.imagenes().setRowSelectionInterval(0, 0); return null; });
        } finally {
            liberar.countDown();
        }
        esperar(() -> m.boton("Ver imagen").isEnabled());
        edt(() -> {
            assertFalse(m.aviso().contains("disponible en el visor"));
            m.boton("Ver imagen").doClick(0);
            return null;
        });
        esperar(() -> m.aviso().contains("disponible en el visor"));
        assertEquals(2, decodificaciones.get());
        edt(() -> {
            m.controlador.desactivar();
            assertEquals(0, m.imagenes().getRowCount());
            assertFalse(m.boton("Ver imagen").isEnabled());
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void refrescaSeleccionYDescartaLaQueYaNoEstaAutorizada(boolean retirada) throws Exception {
        var servicio = new Servicio(true) {
            @Override public List<PruebaParaInformeDto> consultarPruebas() {
                var lista = super.consultarPruebas();
                return retirada && consultas > 1 ? List.of() : lista;
            }
        };
        servicio.informe = new InformeMedicoDto("I", "P", "M", Instant.EPOCH, "Primera lectura", "C");
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.hallazgos().equals("Primera lectura"));
        servicio.informe = new InformeMedicoDto("I", "P", "M", Instant.EPOCH, "Lectura nueva", "C");
        edt(() -> { m.boton(ACTUALIZAR).doClick(0); return null; });
        esperar(() -> retirada ? m.aviso().contains("No hay pruebas") : m.hallazgos().equals("Lectura nueva"));
        edt(() -> {
            assertEquals(retirada ? -1 : 0, m.pruebas().getSelectedRow());
            assertEquals(retirada ? "" : "Lectura nueva", m.hallazgos());
            assertEquals(!retirada, m.boton(INCORPORAR).isEnabled());
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void lecturaParcialConservaSoloLaParteConfirmada(boolean fallaInforme) throws Exception {
        var servicio = new Servicio(true) {
            @Override public Optional<InformeMedicoDto> consultarInforme(String id) {
                if (fallaInforme) {
                    throw new IllegalStateException("detalle técnico sintético");
                }
                return super.consultarInforme(id);
            }

            @Override public List<ImagenMedicaDto> listarImagenes(String id) {
                if (!fallaInforme) {
                    throw new IllegalStateException("detalle técnico sintético");
                }
                return super.listarImagenes(id);
            }
        };
        servicio.informe = new InformeMedicoDto("I", "P", "M", Instant.EPOCH, "Hallazgo", "C");
        servicio.imagenes = List.of(imagen("X"));
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.aviso().contains("No se pudo consultar"));
        edt(() -> {
            assertFalse(m.aviso().contains("detalle técnico sintético"));
            assertEquals(fallaInforme ? "" : "Hallazgo", m.hallazgos());
            assertEquals(fallaInforme ? 1 : 0, m.imagenes().getRowCount());
            assertFalse(m.boton(CREAR).isEnabled());
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void falloDeVisorOLecturaConservaListadoYNoFiltraExcepcion(boolean falloServicio) throws Exception {
        var llamadasDecodificador = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public ContenidoImagenDicomDto obtenerImagen(String prueba, String id) {
                if (falloServicio) {
                    throw new IllegalStateException("interno");
                }
                return new ContenidoImagenDicomDto(imagen(id), new byte[] {1});
            }
        };
        servicio.imagenes = List.of(imagen("X"));
        var sesion = new SesionUsuario(Rol.MEDICO);
        var m = edt(() -> {
            var vista = new VistaInformesImagenes();
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.of(sesion),
                    ignorada -> Optional.of(servicio), (s, confirmada) -> fail("Reautenticación inesperada"), dto -> {
                        llamadasDecodificador.incrementAndGet();
                        throw new IOException("interno");
                    });
            controlador.activar();
            return new Montaje(vista, controlador);
        });
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.imagenes().getRowCount() == 1);
        edt(() -> {
            m.imagenes().setRowSelectionInterval(0, 0);
            m.boton("Ver imagen").doClick(0);
            return null;
        });
        esperar(() -> m.aviso().equals("No se pudo mostrar la imagen."));
        assertEquals(falloServicio ? 0 : 1, llamadasDecodificador.get());
        edt(() -> {
            assertEquals(1, m.imagenes().getRowCount());
            assertTrue(m.boton("Ver imagen").isEnabled());
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void altaConVistaObsoletaRecuperaElInformeSinSobrescribir(boolean equivalente) throws Exception {
        var invocaciones = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public InformeMedicoDto crearInforme(String prueba, DatosInformeMedicoDto datos) {
                invocaciones.incrementAndGet();
                if (!equivalente) {
                    throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.CONFLICTO);
                }
                assertEquals(informe.hallazgos(), datos.hallazgos());
                return informe;
            }
        };
        var m = montar(servicio, () -> new DatosInformeMedicoDto("Reintento", "C"));
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(CREAR).isEnabled());
        var previo = new InformeMedicoDto("I", "P", "M", Instant.EPOCH,
                equivalente ? "Reintento" : "Ya existía", "C");
        servicio.informe = previo;
        edt(() -> { m.boton(CREAR).doClick(0); return null; });
        esperar(() -> m.hallazgos().equals(previo.hallazgos()));
        assertSame(previo, servicio.informe);
        assertEquals(1, invocaciones.get());
        assertFalse(edt(() -> m.boton(CREAR).isEnabled()));
    }

    @Test
    void falloDeRefrescoNoOcultaAltaConfirmadaNiLaReenvia() throws Exception {
        var servicio = new Servicio(true) {
            @Override public Optional<InformeMedicoDto> consultarInforme(String id) {
                if (escrituras == 1) {
                    throw new IllegalStateException("Fallo sintético del refresco");
                }
                return super.consultarInforme(id);
            }
        };
        var m = montar(servicio, () -> new DatosInformeMedicoDto("Confirmado", "C"));
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(CREAR).isEnabled());
        edt(() -> { m.boton(CREAR).doClick(0); return null; });
        esperar(() -> m.aviso().contains("No se pudo actualizar"));
        edt(() -> {
            assertEquals("Confirmado", m.hallazgos());
            assertFalse(m.boton(CREAR).isEnabled());
            assertEquals("Disponible", m.pruebas().getValueAt(0, 3));
            assertTrue(m.boton(ACTUALIZAR).isEnabled());
            return null;
        });
        assertEquals(1, servicio.escrituras);
    }

    @Test
    void confirmacionObsoletaNoEscribe() throws Exception {
        var controlador = new AtomicReference<ControladorInformesImagenes>();
        var servicio = new Servicio(true);
        var m = montar(servicio, () -> {
            controlador.get().desactivar();
            return new DatosInformeMedicoDto("Confirmación antigua", "C");
        });
        controlador.set(m.controlador);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(CREAR).isEnabled());
        edt(() -> {
            m.boton(CREAR).doClick(0);
            assertEquals(0, m.pruebas().getRowCount());
            assertFalse(m.boton(CREAR).isEnabled());
            return null;
        });
        assertEquals(0, servicio.escrituras);
    }

    @Test
    void rechazoDeLanzamientoLiberaLaReservaYExigeReconciliar() throws Exception {
        var lanzamientos = new AtomicInteger();
        var servicio = new Servicio(true);
        var sesion = new SesionUsuario(Rol.MEDICO);
        var m = edt(() -> {
            var vista = new VistaInformesImagenes();
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.of(sesion),
                    ignorada -> Optional.of(servicio), (s, confirmada) -> fail("Reautenticación inesperada"),
                    ignorada -> fail("Decodificación inesperada"), () -> null, worker -> {
                        if (lanzamientos.incrementAndGet() == 3) {
                            throw new RejectedExecutionException("Fallo sintético del lanzador");
                        }
                        worker.execute();
                    });
            controlador.activar();
            return new Montaje(vista, controlador);
        });
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, "REF-1");
        edt(() -> {
            assertFalse(m.controlador.escrituraPendiente(sesion));
            assertFalse(m.boton(INCORPORAR).isEnabled());
            assertFalse(m.aviso().contains("Fallo sintético del lanzador"));
            m.boton(ACTUALIZAR).doClick(0);
            return null;
        });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, "REF-1");
        esperar(() -> m.imagenes().getRowCount() == 1);
        assertEquals(1, servicio.escrituras);
    }

    @Test
    void bloqueaContenidoDeOtroIdentificadorAntesDelDecodificador() throws Exception {
        var servicio = new Servicio(true) {
            @Override public ContenidoImagenDicomDto obtenerImagen(String prueba, String id) {
                return new ContenidoImagenDicomDto(imagen("DISTINTA"), new byte[] {1});
            }
        };
        servicio.imagenes = List.of(imagen("X"));
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.imagenes().getRowCount() == 1);
        edt(() -> {
            m.imagenes().setRowSelectionInterval(0, 0);
            m.boton("Ver imagen").doClick(0);
            return null;
        });
        esperar(() -> servicio.consultas == 2 && m.pruebas().getRowCount() == 1
                && m.aviso().contains("No se puede acceder"));
        edt(() -> {
            assertEquals(0, m.imagenes().getRowCount());
            assertFalse(m.boton("Ver imagen").isEnabled());
            return null;
        });
    }

    @Test
    void noActivaContratoParaOtroRolNiParaSesionAusente() throws Exception {
        var actual = new AtomicReference<>(new SesionUsuario(Rol.ADMINISTRATIVO));
        edt(() -> {
            var vista = new VistaInformesImagenes();
            var controlador = new ControladorInformesImagenes(vista, () -> Optional.ofNullable(actual.get()),
                    sesion -> fail("Se intentó enlazar una sesión sin rol médico"),
                    (sesion, confirmada) -> fail("Cierre inesperado"), dto -> fail("Decodificación inesperada"));
            var m = new Montaje(vista, controlador);
            controlador.activar();
            assertFalse(m.boton(ACTUALIZAR).isEnabled());
            actual.set(null);
            controlador.activar();
            assertFalse(m.boton(ACTUALIZAR).isEnabled());
            assertEquals(0, m.pruebas().getRowCount());
            return null;
        });
    }

    @Test
    void distingueListadoFallidoDeListadoVacioYPermiteActualizar() throws Exception {
        var llamadas = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public List<PruebaParaInformeDto> consultarPruebas() {
                if (llamadas.incrementAndGet() == 1) {
                    throw new IllegalStateException("detalle de diagnóstico que no se muestra");
                }
                return List.of();
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.aviso().contains("No se pudo completar"));
        edt(() -> {
            assertFalse(m.aviso().contains("detalle de diagnóstico"));
            assertFalse(m.aviso().contains("No hay pruebas"));
            assertTrue(m.boton(ACTUALIZAR).isEnabled());
            m.boton(ACTUALIZAR).doClick(0);
            return null;
        });
        esperar(() -> m.aviso().contains("No hay pruebas accesibles"));
        assertEquals(2, llamadas.get());
    }

    @Test
    void altaConCampoObligatorioVacioNoSeEnvia() throws Exception {
        var servicio = new Servicio(true);
        var m = montar(servicio, () -> new DatosInformeMedicoDto("Hallazgos", "\u2003\r\n"));
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(CREAR).isEnabled());
        edt(() -> {
            m.boton(CREAR).doClick(0);
            assertTrue(m.aviso().contains("son obligatorios"));
            assertTrue(m.boton(CREAR).isEnabled());
            return null;
        });
        assertEquals(0, servicio.escrituras);
    }

    @Test
    void reintentoDelMismoOrigenMuestraUnaSolaImagen() throws Exception {
        var intentos = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                if (intentos.incrementAndGet() > 1) {
                    return imagenes.getFirst();
                }
                return super.incorporarImagen(prueba, datos);
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, "REF-1");
        esperar(() -> m.imagenes().getRowCount() == 1 && m.boton(INCORPORAR).isEnabled());
        incorporar(m, "REF-1");
        esperar(() -> intentos.get() == 2 && m.boton(INCORPORAR).isEnabled());
        assertEquals(1, servicio.escrituras);
        assertEquals(1, edt(() -> m.imagenes().getRowCount()));
    }

    private static void bloquear(CountDownLatch entrada, CountDownLatch salida) {
        entrada.countDown();
        try {
            assertTrue(salida.await(8, TimeUnit.SECONDS), "No se liberó la barrera");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static void incorporar(Montaje montaje, String referencia) throws Exception {
        edt(() -> {
            componentes(montaje.vista, JTextField.class).getFirst().setText(referencia);
            montaje.boton(INCORPORAR).doClick(0);
            return null;
        });
    }

    @Test
    void reentradaConDetalleFallidoNoPermiteRepetirUnAltaIncierta() throws Exception {
        var fallarDetalle = new java.util.concurrent.atomic.AtomicBoolean();
        var intentos = new AtomicInteger();
        var servicio = new Servicio(true) {
            @Override public ImagenMedicaDto incorporarImagen(String prueba, DatosIncorporacionImagenDto datos) {
                intentos.incrementAndGet();
                fallarDetalle.set(true);
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.FALLO_PERSISTENCIA);
            }

            @Override public List<ImagenMedicaDto> listarImagenes(String prueba) {
                if (fallarDetalle.get()) {
                    throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.FALLO_PERSISTENCIA);
                }
                return super.listarImagenes(prueba);
            }
        };
        var m = montar(servicio, () -> null);
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
        incorporar(m, "REF-1");
        esperar(() -> m.aviso().contains("No se pudo completar"));
        edt(() -> {
            m.controlador.desactivar();
            m.controlador.activar();
            return null;
        });
        esperar(() -> m.pruebas().getRowCount() == 1);
        edt(() -> { m.seleccionar(); return null; });
        esperar(() -> m.aviso().contains("No se pudo consultar"));
        assertFalse(edt(() -> m.boton(INCORPORAR).isEnabled()));
        assertEquals(1, intentos.get());
        fallarDetalle.set(false);
        edt(() -> { m.boton(ACTUALIZAR).doClick(0); return null; });
        esperar(() -> m.boton(INCORPORAR).isEnabled());
    }

    @Test
    void tablaMuestraFechasLegiblesYPermiteConsultarElIdentificadorCompleto() throws Exception {
        edt(() -> {
            var vista = new VistaInformesImagenes();
            String id = "prueba-con-identificador-ficticio-largo";
            var modalidad = ModalidadPruebaDto.TAC;
            vista.mostrarPruebas(List.of(
                    new PruebaParaInformeDto(id, LocalDateTime.of(2026, 2, 1, 10, 0), modalidad, false, true, true),
                    new PruebaParaInformeDto("anterior", LocalDateTime.of(2026, 1, 30, 11, 0),
                            modalidad, false, true, true)), id);
            vista.mostrarImagenes(List.of(new ImagenMedicaDto("imagen", id, "2.25.403", 100,
                    es.uclm.esi.iso2.contratos.OrigenImagenDto.PROVEEDOR_SINTETICO, Instant.EPOCH)));
            var tablas = componentes(vista, JTable.class);
            var pruebas = tablas.getFirst();
            var imagenes = tablas.getLast();
            pruebas.getColumnModel().getColumn(0).setWidth(40);
            pruebas.getRowSorter().toggleSortOrder(1);
            assertEquals("anterior", pruebas.getValueAt(0, 0));
            assertEquals("30/01/2026 11:00", textoCelda(pruebas, 0, 1));
            var celda = pruebas.getCellRect(1, 0, true);
            var movimiento = new java.awt.event.MouseEvent(pruebas, java.awt.event.MouseEvent.MOUSE_MOVED,
                    0, 0, celda.x + 1, celda.y + 1, 0, false);
            assertEquals(id, pruebas.getToolTipText(movimiento));
            assertEquals("01/01/1970 01:00", textoCelda(imagenes, 0, 1));
            assertEquals("Proveedor sintético", imagenes.getValueAt(0, 3));
            assertEquals(java.awt.event.KeyEvent.VK_A, new Montaje(vista, null).boton(ACTUALIZAR).getMnemonic());
            return null;
        });
    }

    private static String textoCelda(JTable tabla, int fila, int columna) {
        var etiqueta = (JLabel) tabla.prepareRenderer(tabla.getCellRenderer(fila, columna), fila, columna);
        return etiqueta.getText();
    }

    private static <T> T edt(java.util.concurrent.Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeAndWait(tarea);
        return tarea.get();
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var completado = new CountDownLatch(1);
        Timer timer = edt(() -> {
            var nuevo = new Timer(10, evento -> {
                if (condicion.getAsBoolean()) {
                    ((Timer) evento.getSource()).stop();
                    completado.countDown();
                }
            });
            nuevo.start();
            return nuevo;
        });
        try {
            assertTrue(completado.await(5, TimeUnit.SECONDS), "No se observó el estado esperado");
        } finally {
            edt(() -> { timer.stop(); return null; });
        }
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
}

package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

class ControladorSolicitudesMedicoTest {

    private static final List<String> ETIQUETAS =
            List.of("DNI del paciente", "Código del tipo de prueba", "Indicación clínica", "Justificación");
    private static final List<String> TEXTOS = List.of("12345678A", "RX-TORAX", "Indicación", "Justificación");
    private static final List<String> PAIRWISE = List.of("0000U", "1111U", "0011P", "1100P", "0101O", "1010O");
    private static final List<String> EACH_USE =
            List.of("EVVVU", "BVVVU", "VEVVU", "VBVVU", "VVEVU", "VVBVU", "VVVEU", "VVVBU", "VVVVN");
    private static final List<String> NIVELES = List.of("01", "01", "01", "01", "UPO");
    private static final SolicitudPruebaDto RESPUESTA = new SolicitudPruebaDto("SOL-DEL-CONTRATO", "ESTADO-DEVUELTO");
    private static final DatosSolicitudPruebaDto ENTRADA = datosPairwise("0000U");
    private static final DatosSolicitudPruebaDto VACIO = new DatosSolicitudPruebaDto("", "", "", "", null);
    private static final String VALIDACION = "La solicitud fue rechazada. Revise los datos introducidos.";
    private static final String TECNICO =
            "No se pudo confirmar el registro. Compruebe el resultado antes de volver a enviar la solicitud.";

    @Test
    void lasMatricesCubrenLasCategoriasDeclaradas() {
        var filasEachUse = Stream.concat(EACH_USE.stream(), Stream.of("VVVVU", "VVVVP", "VVVVO")).toList();
        int pares = 0;
        for (int primera = 0; primera < NIVELES.size(); primera++) {
            assertEquals(conjunto(primera == 4 ? "UPON" : "VEB"), nivelesObservados(filasEachUse, primera));
            for (int segunda = primera + 1; segunda < NIVELES.size(); segunda++) {
                var esperados = new HashSet<String>();
                for (char a : NIVELES.get(primera).toCharArray()) {
                    for (char b : NIVELES.get(segunda).toCharArray()) {
                        esperados.add("" + a + b);
                    }
                }
                var observados = new HashSet<String>();
                for (String fila : PAIRWISE) {
                    observados.add("" + fila.charAt(primera) + fila.charAt(segunda));
                }
                assertEquals(esperados, observados, "Columnas " + primera + " y " + segunda);
                pares += observados.size();
            }
        }
        assertEquals(48, pares);
    }

    @ParameterizedTest(name = "PW {0}")
    @MethodSource("filasPairwise")
    void registraUnaVezYConservaLosDatosExactos(String fila) throws Exception {
        var entorno = entorno(Rol.MEDICO, datos -> RESPUESTA);
        DatosSolicitudPruebaDto entrada = datosPairwise(fila);
        enEdt(() -> entorno.enviar(entrada));
        comprobarExito(entorno, entrada);
    }

    @ParameterizedTest(name = "EU {0}")
    @MethodSource("filasEachUse")
    void rechazaCamposObligatoriosIncompletos(String fila) throws Exception {
        var textos = new ArrayList<>(TEXTOS);
        for (int indice = 0; indice < textos.size(); indice++) {
            switch (fila.charAt(indice)) {
                case 'E' -> textos.set(indice, "");
                case 'B' -> textos.set(indice, "   ");
                default -> { }
            }
        }
        var entrada = datos(textos, fila.endsWith("N") ? null : PrioridadDto.URGENTE);
        var entorno = entorno(Rol.MEDICO, datos -> RESPUESTA);

        enEdt(() -> {
            entorno.enviar(entrada);
            assertEquals("Rellene todos los campos y seleccione una prioridad.", entorno.mensaje());
            assertEquals(entrada, entorno.leer());
            assertTrue(entorno.registrar.isEnabled());
        });
        assertTrue(entorno.contrato.llamadas.isEmpty());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = Rol.class, names = "MEDICO", mode = EnumSource.Mode.EXCLUDE)
    void rechazaSesionesSinRolMedico(Rol rol) throws Exception {
        comprobarRechazoDeAcceso(entorno(rol, datos -> RESPUESTA));
    }

    @Test
    void rechazaOtraInstanciaDeSesionMedica() throws Exception {
        var entorno = entorno(Rol.MEDICO, datos -> RESPUESTA);
        enEdt(() -> entorno.sesion.set(new SesionUsuario(Rol.MEDICO)));
        comprobarRechazoDeAcceso(entorno);
    }

    @ParameterizedTest
    @ValueSource(strings = {"validacion", "estado", "inesperado", "nulo"})
    void conservaElBorradorYPresentaUnMensajeSeguro(String resultado) throws Exception {
        String detalleInterno = "Detalle interno del doble";
        var entorno = entorno(Rol.MEDICO, datos -> switch (resultado) {
            case "validacion" -> throw new IllegalArgumentException(detalleInterno);
            case "estado" -> throw new IllegalStateException(detalleInterno);
            case "inesperado" -> throw new UnsupportedOperationException(detalleInterno);
            default -> null;
        });
        enEdt(() -> entorno.enviar(ENTRADA));
        esperarEnEdt(entorno.registrar::isEnabled);
        enEdt(() -> {
            assertEquals(ENTRADA, entorno.leer());
            assertEquals("validacion".equals(resultado) ? VALIDACION : TECNICO, entorno.mensaje());
            assertTrue(entorno.limpiar.isEnabled());
        });
        assertEquals(List.of(ENTRADA), entorno.contrato.llamadas);
    }

    @Test
    void limpiaManualmenteSinRegistrar() throws Exception {
        var entorno = entorno(Rol.MEDICO, datos -> RESPUESTA);
        enEdt(() -> {
            entorno.rellenar(ENTRADA);
            entorno.vista.mostrarError("Mensaje anterior");
            entorno.limpiar.doClick(0);
            assertEquals(VACIO, entorno.leer());
            assertEquals("", entorno.mensaje());
        });
        assertTrue(entorno.contrato.llamadas.isEmpty());
    }

    @Test
    void evitaEnviosSimultaneos() throws Exception {
        try (var pausa = new Pausa()) {
            var entorno = entorno(Rol.MEDICO, pausa::responder);
            enEdt(() -> entorno.enviar(ENTRADA));
            pausa.esperarEntrada();
            enEdt(() -> {
                assertFalse(entorno.registrar.isEnabled());
                assertFalse(entorno.limpiar.isEnabled());
                entorno.registrar.doClick(0);
            });
            assertEquals(List.of(ENTRADA), entorno.contrato.llamadas);
            pausa.liberar();
            comprobarExito(entorno, ENTRADA);
        }
    }

    @Test
    void descartaLaRespuestaTrasDesactivar() throws Exception {
        try (var pausa = new Pausa()) {
            var entorno = entorno(Rol.MEDICO, pausa::responder);
            enEdt(() -> entorno.enviar(ENTRADA));
            pausa.esperarEntrada();
            enEdt(entorno.controlador::desactivar);
            pausa.liberar();
            esperarFinDescartado(entorno);
            enEdt(() -> {
                assertEquals(VACIO, entorno.leer());
                assertEquals("", entorno.mensaje());
                assertTrue(entorno.registrar.isEnabled());
            });
            assertEquals(List.of(ENTRADA), entorno.contrato.llamadas);
        }
    }

    @ParameterizedTest(name = "CTL-08 sesión médica sustituida={0}")
    @ValueSource(booleans = {false, true})
    void limpiaElFormularioEInvalidaElAccesoSiCambiaLaSesionDuranteElRegistro(boolean sustituida) throws Exception {
        try (var pausa = new Pausa()) {
            var entorno = entorno(Rol.MEDICO, pausa::responder);
            SesionUsuario sesionOriginal = entorno.sesion.get();
            enEdt(() -> entorno.enviar(ENTRADA));
            pausa.esperarEntrada();
            enEdt(() -> entorno.sesion.set(sustituida ? new SesionUsuario(Rol.MEDICO) : null));
            pausa.liberar();
            esperarFinDescartado(entorno);
            enEdt(() -> {
                assertEquals(VACIO, entorno.leer());
                assertEquals("Registrar solicitud", entorno.registrar.getText());
                assertTrue(entorno.registrar.isEnabled());
                assertTrue(entorno.limpiar.isEnabled());
                assertEquals("La sesión de médico ya no está activa. No se pudo confirmar el registro.",
                        entorno.mensaje());

                entorno.enviar(ENTRADA);
                assertEquals("Se requiere una sesión de médico.", entorno.mensaje());

                entorno.sesion.set(sesionOriginal);
                entorno.registrar.doClick(0);
                assertEquals("Se requiere una sesión de médico.", entorno.mensaje());
                assertTrue(entorno.registrar.isEnabled());
            });
            assertEquals(List.of(ENTRADA), entorno.contrato.llamadas);
        }
    }

    @Test
    void protegeElNuevoBorradorYPermiteEnviarAlTerminarElRegistroAnterior() throws Exception {
        try (var pausa = new Pausa()) {
            var entorno = entorno(Rol.MEDICO, pausa::responder);
            var siguiente = datosPairwise("1111U");
            enEdt(() -> entorno.enviar(ENTRADA));
            pausa.esperarEntrada();
            enEdt(() -> {
                entorno.controlador.desactivar();
                entorno.controlador.activar();
                entorno.enviar(siguiente);
                assertTrue(entorno.mensaje().contains("Todavía hay un registro en curso"));
            });
            assertEquals(List.of(ENTRADA), entorno.contrato.llamadas);
            pausa.liberar();
            esperarFinDescartado(entorno);
            enEdt(() -> {
                assertEquals(siguiente, entorno.leer());
                assertTrue(entorno.mensaje().contains("Todavía hay un registro en curso"));
                assertEquals("Registrar solicitud", entorno.registrar.getText());
                assertTrue(entorno.registrar.isEnabled());
                assertTrue(entorno.limpiar.isEnabled());
                entorno.registrar.doClick(0);
            });
            esperarEnEdt(entorno.registrar::isEnabled);
            enEdt(() -> {
                assertEquals(VACIO, entorno.leer());
                assertEquals(confirmacion(), entorno.mensaje());
            });
            assertEquals(List.of(ENTRADA, siguiente), entorno.contrato.llamadas);
        }
    }

    @Test
    void iniciarVariasVecesNoDuplicaListeners() throws Exception {
        var entorno = entorno(Rol.MEDICO, datos -> RESPUESTA);
        enEdt(() -> {
            entorno.controlador.iniciar();
            entorno.controlador.iniciar();
            entorno.controlador.activar();
            assertEquals(1, entorno.registrar.getActionListeners().length);
            assertEquals(1, entorno.limpiar.getActionListeners().length);
            entorno.enviar(ENTRADA);
        });
        comprobarExito(entorno, ENTRADA);
    }

    private static Stream<String> filasPairwise() {
        return PAIRWISE.stream();
    }

    private static Stream<String> filasEachUse() {
        return EACH_USE.stream();
    }

    private static Set<Character> conjunto(String niveles) {
        var valores = new HashSet<Character>();
        niveles.chars().forEach(nivel -> valores.add((char) nivel));
        return valores;
    }

    private static Set<Character> nivelesObservados(List<String> filas, int columna) {
        var valores = new HashSet<Character>();
        filas.forEach(fila -> valores.add(fila.charAt(columna)));
        return valores;
    }

    private static DatosSolicitudPruebaDto datosPairwise(String fila) {
        var textos = new ArrayList<String>();
        for (int indice = 0; indice < TEXTOS.size(); indice++) {
            String texto = TEXTOS.get(indice);
            textos.add(fila.charAt(indice) == '0' ? texto : " " + texto + " ");
        }
        var prioridad = switch (fila.charAt(4)) {
            case 'U' -> PrioridadDto.URGENTE;
            case 'P' -> PrioridadDto.PREFERENTE;
            case 'O' -> PrioridadDto.ORDINARIO;
            default -> throw new IllegalArgumentException(fila);
        };
        return datos(textos, prioridad);
    }

    private static DatosSolicitudPruebaDto datos(List<String> textos, PrioridadDto prioridad) {
        return new DatosSolicitudPruebaDto(textos.get(0), textos.get(1), textos.get(2), textos.get(3), prioridad);
    }

    private static Entorno entorno(Rol rol, Function<DatosSolicitudPruebaDto, SolicitudPruebaDto> respuesta)
            throws Exception {
        return enEdt(() -> new Entorno(rol, new ContratoDoble(respuesta)));
    }

    private static void comprobarRechazoDeAcceso(Entorno entorno) throws Exception {
        enEdt(() -> {
            entorno.enviar(ENTRADA);
            assertEquals("Se requiere una sesión de médico.", entorno.mensaje());
            assertEquals(ENTRADA, entorno.leer());
        });
        assertTrue(entorno.contrato.llamadas.isEmpty());
    }

    private static void comprobarExito(Entorno entorno, DatosSolicitudPruebaDto entrada) throws Exception {
        esperarEnEdt(entorno.registrar::isEnabled);
        enEdt(() -> {
            assertEquals(VACIO, entorno.leer());
            assertEquals(confirmacion(), entorno.mensaje());
            assertTrue(entorno.limpiar.isEnabled());
        });
        assertEquals(List.of(entrada), entorno.contrato.llamadas);
    }

    private static String confirmacion() {
        return "Solicitud registrada: SOL-DEL-CONTRATO\nEstado: ESTADO-DEVUELTO";
    }

    private static void esperarFinDescartado(Entorno entorno) throws Exception {
        // El camino descartado no emite una actualización observable en Swing.
        Field registro = ControladorSolicitudesMedico.class.getDeclaredField("registroEnCurso");
        registro.setAccessible(true);
        esperarEnEdt(() -> {
            try {
                return !registro.getBoolean(entorno.controlador);
            } catch (IllegalAccessException excepcion) {
                throw new AssertionError(excepcion);
            }
        });
    }

    private static final class ContratoDoble implements SolicitudPruebaDiagnostica {
        private final List<DatosSolicitudPruebaDto> llamadas = new CopyOnWriteArrayList<>();
        private final Function<DatosSolicitudPruebaDto, SolicitudPruebaDto> respuesta;

        ContratoDoble(Function<DatosSolicitudPruebaDto, SolicitudPruebaDto> respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public SolicitudPruebaDto solicitarPruebaDiagnostica(DatosSolicitudPruebaDto datos) {
            llamadas.add(datos);
            assertFalse(SwingUtilities.isEventDispatchThread(), "El contrato debe ejecutarse fuera del EDT");
            return respuesta.apply(datos);
        }
    }

    private static final class Pausa implements AutoCloseable {
        private final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch salida = new CountDownLatch(1);

        SolicitudPruebaDto responder(DatosSolicitudPruebaDto datos) {
            entrada.countDown();
            try {
                assertTrue(salida.await(10, TimeUnit.SECONDS), "El escenario no liberó el contrato");
                return RESPUESTA;
            } catch (InterruptedException excepcion) {
                Thread.currentThread().interrupt();
                throw new AssertionError(excepcion);
            }
        }

        void esperarEntrada() throws InterruptedException {
            assertTrue(entrada.await(5, TimeUnit.SECONDS), "El contrato no recibió la solicitud");
        }

        @Override
        public void close() {
            liberar();
        }

        void liberar() {
            salida.countDown();
        }
    }

    private static final class Entorno {
        private final AtomicReference<SesionUsuario> sesion;
        private final ContratoDoble contrato;
        private final VistaSolicitudPruebaDiagnostica vista = new VistaSolicitudPruebaDiagnostica();
        private final ControladorSolicitudesMedico controlador;
        private final JButton registrar = boton(vista, "Registrar solicitud");
        private final JButton limpiar = boton(vista, "Limpiar");

        Entorno(Rol rol, ContratoDoble contrato) {
            sesion = new AtomicReference<>(rol == null ? null : new SesionUsuario(rol));
            this.contrato = contrato;
            controlador = new ControladorSolicitudesMedico(vista, contrato, () -> Optional.ofNullable(sesion.get()));
            controlador.activar();
        }

        void enviar(DatosSolicitudPruebaDto entrada) {
            rellenar(entrada);
            registrar.doClick(0);
        }

        void rellenar(DatosSolicitudPruebaDto datos) {
            List<String> valores = List.of(datos.dniPaciente(), datos.codigoTipoPrueba(),
                    datos.indicacionClinica(), datos.justificacion());
            for (int indice = 0; indice < ETIQUETAS.size(); indice++) {
                String nombre = ETIQUETAS.get(indice);
                var campo = componentes(vista).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                        .filter(etiqueta -> nombre.equals(etiqueta.getText()))
                        .map(etiqueta -> (JTextComponent) etiqueta.getLabelFor()).findFirst().orElseThrow();
                campo.setText(valores.get(indice));
            }
            if (datos.prioridad() != null) {
                componentes(vista).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast)
                        .filter(radio -> datos.prioridad().name().equals(radio.getText()))
                        .findFirst().orElseThrow().doClick(0);
            }
        }

        DatosSolicitudPruebaDto leer() {
            return new DatosSolicitudPruebaDto(vista.getDniPacienteIntroducido(), vista.getCodigoTipoPruebaIntroducido(),
                    vista.getIndicacionClinicaIntroducida(), vista.getJustificacionIntroducida(),
                    vista.getPrioridadSeleccionada());
        }

        String mensaje() {
            return componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                    .filter(area -> !area.isEditable()).findFirst().orElseThrow().getText();
        }
    }
}

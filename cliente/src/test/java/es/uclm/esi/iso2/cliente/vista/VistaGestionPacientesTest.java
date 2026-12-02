package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionPacientes;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.PacienteDto;

class VistaGestionPacientesTest {

    private static final List<String> CAMPOS =
            List.of("DNI", "Nombre", "Apellidos", "Nacimiento (AAAA-MM-DD)", "Teléfono", "Correo electrónico");
    private static final List<String> ACCIONES =
            List.of("Consultar", "Nueva alta", "Guardar cambios", "Dar de baja", "Limpiar");
    private static final DatosPacienteDto DATOS =
            new DatosPacienteDto("Ana", "Prueba Uno", LocalDate.of(1990, 5, 14), "600000001", "ana@example.test");

    @Test
    @DisplayName("VIS-01")
    void presentaCamposYAccionesEsperados() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();

            assertEquals(7, componentes(vista).filter(JTextField.class::isInstance).count());
            assertEquals(5, componentes(vista).filter(JButton.class::isInstance)
                    .map(JButton.class::cast).filter(boton -> ACCIONES.contains(boton.getText())).count());
            comprobarBloqueo(vista);
            assertEquals("", mensajes(vista).getText());
            assertEquals("—", estadoVisible(vista));
        });
    }

    @Test
    @DisplayName("VIS-02")
    void leeFormularioYEnviaConsulta() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            var estado = new EstadoGestionPacientes();
            estado.prepararAlta();
            vista.actualizarControles(estado, true);
            var consultas = new AtomicInteger();
            vista.agregarListenerConsulta(evento -> consultas.incrementAndGet());
            List<String> valores = List.of(" TeSt ", " Ana ", "Prueba", "2000-02-29", "123", "correo");
            for (int indice = 0; indice < CAMPOS.size(); indice++) {
                campo(vista, CAMPOS.get(indice)).setText(valores.get(indice));
            }
            var busqueda = campo(vista, "DNI de búsqueda");
            busqueda.setText(" TEST002 ");

            boton(vista, "Consultar").doClick(0);
            assertEquals(1, consultas.get());
            busqueda.postActionEvent();

            assertEquals(2, consultas.get());
            assertEquals(" TEST002 ", vista.leerDniBusqueda());
            assertEquals(new VistaGestionPacientes.EntradaFormulario(
                    " TeSt ", " Ana ", "Prueba", "2000-02-29", "123", "correo"), vista.leerFormulario());
        });
    }

    @ParameterizedTest(name = "VIS-03 activa={0}")
    @ValueSource(booleans = {true, false})
    void muestraTodosLosDatosYElEstado(boolean activa) throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();

            vista.mostrarPaciente(ficha(activa));

            assertEquals(new VistaGestionPacientes.EntradaFormulario(
                    "TEST001", "Ana", "Prueba Uno", "1990-05-14", "600000001", "ana@example.test"),
                    vista.leerFormulario());
            assertEquals(activa ? "Activo" : "Dado de baja", estadoVisible(vista));
        });
    }

    @Test
    @DisplayName("VIS-04")
    void aplicaDisponibilidadDelPanel() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            var estado = new EstadoGestionPacientes();
            estado.seleccionar(ficha(true));

            vista.actualizarControles(estado, false);
            comprobarBloqueo(vista);
            estado.establecerOperacionEnCurso(true);
            vista.actualizarControles(estado, true);
            comprobarBloqueo(vista);
            estado.establecerOperacionEnCurso(false);
            vista.actualizarControles(estado, true);

            assertTrue(boton(vista, "Consultar").isEnabled());
            assertTrue(boton(vista, "Guardar cambios").isEnabled());
        });
    }

    @Test
    @DisplayName("VIS-05")
    void aplicaControlesSegunModo() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            var estado = new EstadoGestionPacientes();

            vista.actualizarControles(estado, true);
            assertTrue(boton(vista, "Consultar").isEnabled());
            assertTrue(boton(vista, "Nueva alta").isEnabled());
            assertFalse(boton(vista, "Guardar cambios").isEnabled());
            assertFalse(boton(vista, "Dar de baja").isEnabled());

            estado.prepararAlta();
            vista.actualizarControles(estado, true);
            CAMPOS.forEach(nombre -> assertTrue(campo(vista, nombre).isEditable(), nombre));
            assertTrue(boton(vista, "Guardar alta").isEnabled());
            assertFalse(boton(vista, "Dar de baja").isEnabled());

            estado.seleccionar(ficha(true));
            vista.actualizarControles(estado, true);
            assertFalse(campo(vista, "DNI").isEditable());
            CAMPOS.stream().skip(1).forEach(nombre -> assertTrue(campo(vista, nombre).isEditable(), nombre));
            assertTrue(boton(vista, "Guardar cambios").isEnabled());
            assertTrue(boton(vista, "Dar de baja").isEnabled());
        });
    }

    @Test
    @DisplayName("VIS-06")
    void muestraFichaInactivaEnSoloLectura() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            var estado = new EstadoGestionPacientes();
            estado.seleccionar(ficha(false));
            vista.mostrarPaciente(ficha(false));

            vista.actualizarControles(estado, true);

            assertEquals("Dado de baja", estadoVisible(vista));
            CAMPOS.forEach(nombre -> assertFalse(campo(vista, nombre).isEditable(), nombre));
            assertFalse(boton(vista, "Guardar cambios").isEnabled());
            assertFalse(boton(vista, "Dar de baja").isEnabled());
            assertTrue(boton(vista, "Consultar").isEnabled());
            assertTrue(boton(vista, "Nueva alta").isEnabled());
        });
    }

    @Test
    @DisplayName("VIS-07")
    void preparaUnaFichaNueva() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            vista.mostrarPaciente(ficha(true));

            vista.prepararFormularioAlta("TEST002");

            assertEquals(new VistaGestionPacientes.EntradaFormulario("TEST002", "", "", "", "", ""),
                    vista.leerFormulario());
            assertEquals("Pendiente de alta", estadoVisible(vista));
        });
    }

    @Test
    @DisplayName("VIS-08")
    void limpiaDatosSegunElAlcance() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            campo(vista, "DNI de búsqueda").setText("TEST002");
            vista.mostrarPaciente(ficha(true));
            vista.mostrarMensaje("Consulta");

            vista.limpiarFicha();
            assertEquals("TEST002", vista.leerDniBusqueda());
            CAMPOS.forEach(nombre -> assertTrue(campo(vista, nombre).getText().isEmpty(), nombre));
            assertEquals("—", estadoVisible(vista));

            vista.mostrarPaciente(ficha(true));
            vista.limpiarFormulario();

            assertEquals("", vista.leerDniBusqueda());
            assertEquals("", mensajes(vista).getText());
            CAMPOS.forEach(nombre -> assertTrue(campo(vista, nombre).getText().isEmpty(), nombre));
            assertEquals("—", estadoVisible(vista));
        });
    }

    @Test
    @DisplayName("VIS-09")
    void muestraMensajesDeExitoYError() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionPacientes();
            var mensajes = mensajes(vista);

            vista.mostrarMensaje("Cambios guardados.");
            assertEquals("Cambios guardados.", mensajes.getText());
            var colorExito = mensajes.getForeground();
            String error = "El servidor ha rechazado los cambios. ".repeat(5);
            vista.mostrarError(error);

            assertEquals(error, mensajes.getText());
            assertNotEquals(colorExito, mensajes.getForeground());
            assertTrue(mensajes.getLineWrap());
        });
    }

    @ParameterizedTest(name = "VIS-10 respuesta={0}")
    @ValueSource(ints = {JOptionPane.YES_OPTION, JOptionPane.NO_OPTION, JOptionPane.CLOSED_OPTION})
    void solicitaConfirmacionSinAbrirVentana(int respuesta) throws Exception {
        enEdt(() -> {
            var solicitudes = new AtomicInteger();
            var vista = new VistaGestionPacientes((padre, dni) -> {
                assertInstanceOf(VistaGestionPacientes.class, padre);
                assertEquals("TEST001", dni);
                solicitudes.incrementAndGet();
                return respuesta;
            });

            assertEquals(respuesta == JOptionPane.YES_OPTION, vista.confirmarBaja("TEST001"));
            assertEquals(1, solicitudes.get());
        });
    }

    private static void comprobarBloqueo(VistaGestionPacientes vista) {
        assertFalse(campo(vista, "DNI de búsqueda").isEnabled());
        CAMPOS.forEach(nombre -> assertFalse(campo(vista, nombre).isEditable(), nombre));
        ACCIONES.forEach(nombre -> assertFalse(boton(vista, nombre).isEnabled(), nombre));
    }

    private static String estadoVisible(VistaGestionPacientes vista) {
        return componentes(vista).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> "Estado".equals(etiqueta.getText()))
                .map(etiqueta -> ((JLabel) etiqueta.getLabelFor()).getText()).findFirst().orElseThrow();
    }

    private static PacienteDto ficha(boolean activa) {
        return new PacienteDto("TEST001", DATOS, activa);
    }
}

package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.contratos.PrioridadDto;

class VistaSolicitudPruebaDiagnosticaTest {

    @Test
    void presentaElFormularioInicial() throws Exception {
        enEdt(() -> {
            var vista = new VistaSolicitudPruebaDiagnostica();
            comprobarFormularioVacio(vista);
            assertTrue(componentes(vista).anyMatch(componente -> componente instanceof JLabel etiqueta
                    && "Solicitar prueba diagnóstica".equals(etiqueta.getText())));
            assertEquals(List.of("URGENTE", "PREFERENTE", "ORDINARIO"),
                    opciones(vista).stream().map(JRadioButton::getText).toList());
            assertTrue(controles(vista).stream().allMatch(Component::isEnabled));
        });
    }

    @Test
    void conservaElTextoIntroducido() throws Exception {
        enEdt(() -> {
            var vista = new VistaSolicitudPruebaDiagnostica();
            rellenar(vista);
            assertEquals(" DNI ", vista.getDniPacienteIntroducido());
            assertEquals(" CODIGO ", vista.getCodigoTipoPruebaIntroducido());
            assertEquals(" Primera línea\nSegunda línea ", vista.getIndicacionClinicaIntroducida());
            assertEquals(" Justificación ", vista.getJustificacionIntroducida());
        });
    }

    @ParameterizedTest
    @EnumSource(PrioridadDto.class)
    void permiteSoloUnaPrioridad(PrioridadDto prioridad) throws Exception {
        enEdt(() -> {
            var vista = new VistaSolicitudPruebaDiagnostica();
            var radios = opciones(vista);
            radios.stream().filter(radio -> !prioridad.name().equals(radio.getText()))
                    .findFirst().orElseThrow().doClick(0);
            radios.stream().filter(radio -> prioridad.name().equals(radio.getText()))
                    .findFirst().orElseThrow().doClick(0);

            assertEquals(prioridad, vista.getPrioridadSeleccionada());
            assertEquals(List.of(prioridad.name()),
                    radios.stream().filter(JRadioButton::isSelected).map(JRadioButton::getText).toList());
        });
    }

    @Test
    void limpiaCamposPrioridadYMensaje() throws Exception {
        enEdt(() -> {
            var vista = new VistaSolicitudPruebaDiagnostica();
            rellenar(vista);
            opciones(vista).getFirst().doClick(0);
            vista.mostrarError("Error temporal");

            vista.limpiarFormulario();

            comprobarFormularioVacio(vista);
        });
    }

    @Test
    void bloqueaYDesbloqueaTodosLosControles() throws Exception {
        enEdt(() -> {
            var vista = new VistaSolicitudPruebaDiagnostica();
            var registrar = boton(vista, "Registrar solicitud");
            var controles = controles(vista);

            vista.establecerOperacionEnCurso(true);
            assertTrue(controles.stream().noneMatch(Component::isEnabled));
            assertEquals("Registrando...", registrar.getText());

            vista.establecerOperacionEnCurso(false);
            assertTrue(controles.stream().allMatch(Component::isEnabled));
            assertEquals("Registrar solicitud", registrar.getText());
        });
    }

    @Test
    void presentaValidacionErrorYConfirmacion() throws Exception {
        enEdt(() -> {
            var vista = new VistaSolicitudPruebaDiagnostica();
            var mensaje = mensaje(vista);

            vista.mostrarErrorValidacion("Seleccione una prioridad.");
            assertEquals("Seleccione una prioridad.", mensaje.getText());
            var colorError = mensaje.getForeground();
            vista.mostrarError("Fallo de registro.");
            assertEquals("Fallo de registro.", mensaje.getText());
            assertEquals(colorError, mensaje.getForeground());
            vista.mostrarConfirmacion("SOL-VERIFICADA", "PENDIENTE_CITACION");
            assertEquals("Solicitud registrada: SOL-VERIFICADA\nEstado: PENDIENTE_CITACION", mensaje.getText());
            assertNotEquals(colorError, mensaje.getForeground());
        });
    }

    private static void rellenar(VistaSolicitudPruebaDiagnostica vista) {
        campo(vista, "DNI del paciente").setText(" DNI ");
        campo(vista, "Código del tipo de prueba").setText(" CODIGO ");
        area(vista, "Indicación clínica").setText(" Primera línea\nSegunda línea ");
        area(vista, "Justificación").setText(" Justificación ");
    }

    private static List<Component> controles(VistaSolicitudPruebaDiagnostica vista) {
        List<Component> controles = new ArrayList<>(opciones(vista));
        controles.add(campo(vista, "DNI del paciente"));
        controles.add(campo(vista, "Código del tipo de prueba"));
        controles.add(area(vista, "Indicación clínica"));
        controles.add(area(vista, "Justificación"));
        controles.add(boton(vista, "Registrar solicitud"));
        controles.add(boton(vista, "Limpiar"));
        return controles;
    }

    private static void comprobarFormularioVacio(VistaSolicitudPruebaDiagnostica vista) {
        assertEquals("", vista.getDniPacienteIntroducido());
        assertEquals("", vista.getCodigoTipoPruebaIntroducido());
        assertEquals("", vista.getIndicacionClinicaIntroducida());
        assertEquals("", vista.getJustificacionIntroducida());
        assertNull(vista.getPrioridadSeleccionada());
        assertTrue(opciones(vista).stream().noneMatch(JRadioButton::isSelected));
        assertEquals("", mensaje(vista).getText());
    }

    private static List<JRadioButton> opciones(VistaSolicitudPruebaDiagnostica vista) {
        return componentes(vista).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast).toList();
    }

    private static JTextArea area(VistaSolicitudPruebaDiagnostica vista, String nombre) {
        return componentes(vista).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> nombre.equals(etiqueta.getText()))
                .map(etiqueta -> (JTextArea) etiqueta.getLabelFor()).findFirst().orElseThrow();
    }

    private static JTextArea mensaje(VistaSolicitudPruebaDiagnostica vista) {
        return componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .filter(area -> !area.isEditable()).findFirst().orElseThrow();
    }
}

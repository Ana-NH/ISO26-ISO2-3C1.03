package es.uclm.esi.iso2.cliente.vista;

import java.awt.Color;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.modelo.EstadoSeguimientoPeriodico.TipoMensaje;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico.EntradaFormulario;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

class VistaSeguimientoPeriodicoTest {
    @Test
    void iniciaYLimpiaSinSelecciones() {
        enEdt(() -> {
            var vista = new VistaSeguimientoPeriodico();
            assertEquals(VACIO, vista.leerFormulario());
            assertEquals("", areaMensaje(vista).getText());
            disponibilidad(vista, false);
            vista.actualizarControles(true, false);
            rellenar(vista, F);
            assertEquals(F, vista.leerFormulario());
            vista.limpiarFormulario();
            assertEquals(VACIO, vista.leerFormulario());
        });
    }

    @ParameterizedTest
    @CsvSource({"URGENTE,DIAS", "PREFERENTE,SEMANAS", "ORDINARIO,MESES"})
    void capturaLosNueveCampos(PrioridadDto prioridad, UnidadPeriodicidadDto unidad) {
        enEdt(() -> {
            var vista = new VistaSeguimientoPeriodico();
            vista.actualizarControles(true, false);
            var entrada = new EntradaFormulario(" 12345678Z ", "ECO", "Control ficticio",
                    "Seguimiento de prueba", prioridad, "2027-01-31", "2", unidad, "3");
            rellenar(vista, entrada);
            assertEquals(entrada, vista.leerFormulario());
        });
    }

    @Test
    void notificaAccionesYConservaMensajeAlEditar() {
        enEdt(() -> {
            var vista = new VistaSeguimientoPeriodico();
            var registros = new AtomicInteger();
            var limpiezas = new AtomicInteger();
            vista.actualizarControles(true, false);
            vista.alRegistrar(registros::incrementAndGet);
            vista.alLimpiar(limpiezas::incrementAndGet);
            vista.mostrarMensaje("Aviso", TipoMensaje.ERROR);
            registrar(vista).doClick(0);
            boton(vista, "Limpiar").doClick(0);
            assertEquals(1, registros.get());
            assertEquals(1, limpiezas.get());
            texto(vista, 0).setText("Otro dato");
            assertEquals("Aviso", areaMensaje(vista).getText());
            vista.limpiarMensaje();
            assertEquals("", areaMensaje(vista).getText());
        });
    }

    @ParameterizedTest
    @EnumSource(TipoMensaje.class)
    void muestraTiposDeMensaje(TipoMensaje tipo) {
        enEdt(() -> {
            var vista = new VistaSeguimientoPeriodico();
            vista.mostrarMensaje("Aviso", tipo);
            assertEquals("Aviso", areaMensaje(vista).getText());
            assertFalse(areaMensaje(vista).isEditable());
            Color esperado = switch (tipo) {
                case INFORMACION, CONFIRMACION -> new Color(31, 78, 95);
                case VALIDACION, ERROR, RESULTADO_INCIERTO -> new Color(169, 50, 50);
            };
            assertEquals(esperado, areaMensaje(vista).getForeground());
        });
    }

    @ParameterizedTest
    @CsvSource({"false,false", "false,true", "true,true", "true,false"})
    void actualizaDisponibilidadYTexto(boolean acceso, boolean ocupado) {
        enEdt(() -> {
            var vista = new VistaSeguimientoPeriodico();
            rellenar(vista, F);
            vista.actualizarControles(acceso, ocupado);
            disponibilidad(vista, acceso && !ocupado);
            assertEquals(ocupado ? "Registrando..." : "Registrar prescripción", registrar(vista).getText());
            assertEquals(F, vista.leerFormulario());
        });
    }
}

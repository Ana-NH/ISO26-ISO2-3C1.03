package es.uclm.esi.iso2.aplicacion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.function.Supplier;
import javax.swing.*;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.configuracion.PanelIntegrado;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;

class NavegacionTest {
    @Test
    void menusEnLaMismaVentana() throws Exception {
        try (var entorno = Entorno.crear()) {
            var panel = edt(() -> PanelIntegrado.crear(AplicacionCliente.completa(entorno.servicios())));
            comprobar(panel, Datos.PACIENTE, "paciente123", "Mis citas", "Notificaciones",
                    "Historial de pruebas", "Incidencias y encuestas", "Seguimientos");
            comprobar(panel, Datos.LOGIN_MEDICO, "medico123", "Solicitar prueba diagnóstica",
                    "Prescribir seguimiento periódico", "Consultar solicitudes y agendas", "Informes e imágenes",
                    "Registrar realización de pruebas", "Consultar estadísticas");
            comprobar(panel, "11223344C", "administrativo123", "Gestionar pacientes", "Gestionar citas",
                    "Gestionar agendas", "Listas de espera", "Generar informes operativos");
            comprobar(panel, "44332211D", "administrador123", "Configurar parámetros",
                    "Gestionar roles y permisos", "Auditar actividades y accesos",
                    "Gestionar integraciones", "Estadísticas globales");
        }
    }

    private void comprobar(JPanel panel, String dni, String clave, String... opciones) throws Exception {
        esperar(panel, "Iniciar sesión");
        edt(() -> {
            for (var c : visibles(panel)) {
                if (c instanceof JTextField campo) {
                    campo.setText(c instanceof JPasswordField ? clave : dni);
                }
            }
            boton(panel, "Iniciar sesión").doClick(0);
            return null;
        });
        esperar(panel, "Cerrar sesión");
        edt(() -> {
            var botones = visibles(panel).stream().filter(JButton.class::isInstance)
                    .map(JButton.class::cast).map(JButton::getText).toList();
            assertEquals(opciones.length + 1, botones.size(), botones.toString());
            assertTrue(botones.containsAll(List.of(opciones)), botones.toString());
            return null;
        });
        for (String opcion : opciones) {
            pulsar(panel, opcion);
            pulsar(panel, "Volver");
        }
        pulsar(panel, "Cerrar sesión");
        esperar(panel, "Iniciar sesión");
    }

    private void pulsar(JPanel panel, String texto) throws Exception {
        esperar(panel, texto);
        edt(() -> {
            boton(panel, texto).doClick(0);
            return null;
        });
    }

    private void esperar(JPanel panel, String texto) throws Exception {
        for (int i = 0; i < 250; i++) {
            if (edt(() -> boton(panel, texto) != null)) {
                return;
            }
            Thread.sleep(20);
        }
        fail(texto);
    }

    private JButton boton(JPanel panel, String texto) {
        return visibles(panel).stream().filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(b -> b.isEnabled() && b.getText() != null && b.getText().startsWith(texto)).findFirst().orElse(null);
    }

    private List<Component> visibles(Container padre) {
        var lista = new ArrayList<Component>();
        for (var c : padre.getComponents()) {
            if (c.isVisible()) {
                lista.add(c);
                if (c instanceof Container hijo) {
                    lista.addAll(visibles(hijo));
                }
            }
        }
        return lista;
    }

    private <T> T edt(Supplier<T> tarea) throws Exception {
        var futuro = new FutureTask<T>(tarea::get);
        SwingUtilities.invokeAndWait(futuro);
        return futuro.get();
    }
}

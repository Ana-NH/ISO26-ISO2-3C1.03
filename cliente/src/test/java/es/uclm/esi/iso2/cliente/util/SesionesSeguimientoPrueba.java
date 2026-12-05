package es.uclm.esi.iso2.cliente.util;

import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.assertFalse;

public final class SesionesSeguimientoPrueba implements GestionSesiones {
    public final AtomicInteger aperturas = new AtomicInteger();
    public final List<String> revocadas = new CopyOnWriteArrayList<>();
    public volatile Rol rol = Rol.MEDICO;

    @Override
    public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        return Optional.of(new SesionAutenticadaDto("R" + aperturas.incrementAndGet(), rol));
    }

    @Override
    public void cerrarSesion(String referencia) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        revocadas.add(referencia);
    }

    public static void acceder(VistaInicioSesion vista) {
        enEdt(() -> {
            componentes(vista, JTextField.class).stream().filter(c -> !(c instanceof JPasswordField))
                    .findFirst().orElseThrow().setText("87654321B");
            componentes(vista, JPasswordField.class).getFirst().setText("clave-ficticia");
            boton(vista, "Iniciar sesión").doClick(0);
        });
    }

    public static CitasPaciente citasSinOperaciones() {
        return new CitasPaciente() {
            public List<CitaPacienteDto> consultarCitas() { throw new AssertionError("Consulta de CU01 inesperada"); }
            public boolean confirmarCita(String id) { throw new AssertionError("Confirmación de CU01 inesperada"); }
            public boolean solicitarCambioCita(String id, String motivo) {
                throw new AssertionError("Cambio de CU01 inesperado");
            }
            public boolean cancelarCita(String id) { throw new AssertionError("Cancelación de CU01 inesperada"); }
        };
    }
}

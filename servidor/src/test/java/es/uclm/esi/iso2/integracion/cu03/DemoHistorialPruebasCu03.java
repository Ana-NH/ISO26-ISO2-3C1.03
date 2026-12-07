package es.uclm.esi.iso2.integracion.cu03;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.cliente.controlador.ControladorHistorialPruebasPaciente;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.HistorialPruebasPacienteAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.persistencia.LecturaPruebasRealizadas;
import es.uclm.esi.iso2.servicio.GestionHistorialPruebasPacienteService;

/**
 * Lanzador de demostración gráfica para CU03 en entorno de pruebas (fuera de producción).
 */
public final class DemoHistorialPruebasCu03 {

    private DemoHistorialPruebasCu03() {
    }

    public static void main(String[] args) {
        String dniDemo = "12345678A";
        List<PruebaRealizada> datos = List.of(
                new PruebaRealizada("PRU-01", dniDemo, ModalidadPrueba.TAC,
                        "TAC craneal de control", LocalDateTime.of(2026, 11, 10, 10, 30), true),
                new PruebaRealizada("PRU-02", dniDemo, ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía de tórax PA y lateral", LocalDateTime.of(2026, 11, 12, 9, 15), false),
                new PruebaRealizada("PRU-03", dniDemo, ModalidadPrueba.ECOGRAFIA,
                        "Ecografía abdominal completa", LocalDateTime.of(2026, 11, 18, 12, 0), true));

        LecturaPruebasRealizadas lectura = new LecturaPruebasRealizadas() {
            @Override
            public Optional<PruebaRealizada> buscarPorId(String idPrueba) {
                return datos.stream().filter(p -> p.getIdPrueba().equals(idPrueba)).findFirst();
            }

            @Override
            public Optional<PruebaRealizada> buscarPorCita(String idCita) {
                return Optional.empty();
            }

            @Override
            public List<PruebaRealizada> consultarPorPaciente(String dniPaciente) {
                return datos.stream().filter(p -> p.getDniPaciente().equals(dniPaciente)).toList();
            }

            @Override
            public List<PruebaRealizada> listarRealizaciones() {
                return datos;
            }
        };

        var servicio = new GestionHistorialPruebasPacienteService(lectura);
        IdentidadPaciente identidad = () -> Optional.of(new IdentidadPaciente.Principal(dniDemo, Rol.PACIENTE));
        HistorialPruebasPaciente adaptador = new HistorialPruebasPacienteAdaptador(servicio, identidad);

        SwingUtilities.invokeLater(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente controlador = new ControladorHistorialPruebasPaciente(
                    vista, adaptador, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));

            JFrame ventana = new JFrame("Demo CU03 — Historial de pruebas del paciente");
            ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            ventana.setContentPane(vista);
            ventana.setSize(760, 480);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
            controlador.activar();
        });
    }
}
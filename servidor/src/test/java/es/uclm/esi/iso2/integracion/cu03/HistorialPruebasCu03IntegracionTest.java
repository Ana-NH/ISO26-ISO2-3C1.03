package es.uclm.esi.iso2.integracion.cu03;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.cliente.controlador.ControladorHistorialPruebasPaciente;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.HistorialPruebasPacienteAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.persistencia.LecturaPruebasRealizadas;
import es.uclm.esi.iso2.servicio.GestionHistorialPruebasPacienteService;

class HistorialPruebasCu03IntegracionTest {

    private static final String DNI_PACIENTE_1 = "12345678A";
    private static final String DNI_PACIENTE_2 = "87654321B";

    private static void esperarLibre(ControladorHistorialPruebasPaciente controlador) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < limite) {
            boolean[] ocupado = new boolean[1];
            SwingUtilities.invokeAndWait(() -> ocupado[0] = controlador.estaOcupado());
            if (!ocupado[0]) {
                return;
            }
            Thread.onSpinWait();
        }
        fail("El controlador no finalizó la operación en segundo plano a tiempo.");
    }

    private static LecturaPruebasRealizadas crearLecturaPrueba() {
        List<PruebaRealizada> datos = List.of(
                new PruebaRealizada("PRU-01", DNI_PACIENTE_1, ModalidadPrueba.TAC,
                        "TAC craneal", LocalDateTime.of(2026, 11, 10, 10, 30), true),
                new PruebaRealizada("PRU-02", DNI_PACIENTE_1, ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía de tórax", LocalDateTime.of(2026, 11, 12, 9, 15), false),
                new PruebaRealizada("PRU-03", DNI_PACIENTE_2, ModalidadPrueba.TAC,
                        "TAC abdominal", LocalDateTime.of(2026, 11, 14, 16, 0), true));

        return new LecturaPruebasRealizadas() {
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
    }

    @Test
    @DisplayName("CP-IN-01: Flujo completo cliente-servidor de consulta, filtro y detalle del paciente")
    void flujoCompletoHistorialPruebas() throws Exception {
        var servicioReal = new GestionHistorialPruebasPacienteService(crearLecturaPrueba());
        IdentidadPaciente identidad = () -> Optional.of(new IdentidadPaciente.Principal(DNI_PACIENTE_1, Rol.PACIENTE));
        HistorialPruebasPaciente adaptador = new HistorialPruebasPacienteAdaptador(servicioReal, identidad);

        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();
        AtomicReference<ControladorHistorialPruebasPaciente> ctrlRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente ctrl = new ControladorHistorialPruebasPaciente(
                    vista, adaptador, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));
            vistaRef.set(vista);
            ctrlRef.set(ctrl);
            ctrl.activar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, vistaRef.get().getNumeroFilasTabla());
            vistaRef.get().seleccionarModalidad(ModalidadPruebaDto.TAC);
            vistaRef.get().pulsarFiltrar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, vistaRef.get().getNumeroFilasTabla());
            vistaRef.get().seleccionarFila(0);
            vistaRef.get().pulsarVerDetalle();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(vistaRef.get().getTextoDetalle().contains("PRU-01"));
            assertTrue(vistaRef.get().getTextoDetalle().contains("TAC craneal"));
            assertTrue(vistaRef.get().getMensajeEstado().contains("Detalle cargado"));
        });
    }

    @Test
    @DisplayName("CP-IN-02: Autorización en servidor impide acceso si la identidad del servidor no es PACIENTE")
    void denegacionAutorizacionEnServidor() throws Exception {
        var servicioReal = new GestionHistorialPruebasPacienteService(crearLecturaPrueba());
        IdentidadPaciente identidadInvalida = () -> Optional.of(new IdentidadPaciente.Principal(DNI_PACIENTE_1, Rol.MEDICO));
        HistorialPruebasPaciente adaptador = new HistorialPruebasPacienteAdaptador(servicioReal, identidadInvalida);

        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();
        AtomicReference<ControladorHistorialPruebasPaciente> ctrlRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente ctrl = new ControladorHistorialPruebasPaciente(
                    vista, adaptador, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));
            vistaRef.set(vista);
            ctrlRef.set(ctrl);
            ctrl.activar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, vistaRef.get().getNumeroFilasTabla());
            assertTrue(vistaRef.get().getMensajeEstado().contains("Acceso denegado"));
        });
    }
}
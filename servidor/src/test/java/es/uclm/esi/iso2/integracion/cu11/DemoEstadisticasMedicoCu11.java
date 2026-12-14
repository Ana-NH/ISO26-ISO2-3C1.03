package es.uclm.esi.iso2.integracion.cu11;

import java.awt.GraphicsEnvironment;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.controlador.GestionEstadisticasMedicoAdaptador;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

public final class DemoEstadisticasMedicoCu11 {

    private static final String DNI_MEDICO = "87654321B";
    private static final String DNI_PACIENTE = "11111111H";
    private static final String CLAVE = "clave-cu11";
    private static final String ID_MEDICO = "MED-CU11";

    private DemoEstadisticasMedicoCu11() {
    }

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("La demostración del CU11 requiere un entorno gráfico.");
        }

        ServicioSesiones sesiones = new ServicioSesiones(
                new AutenticacionSSOService(DemoEstadisticasMedicoCu11::autenticar));
        ServicioEstadisticasMedico estadisticas = crearServicioConDatos();
        AplicacionCliente aplicacion = AplicacionCliente.conEstadisticasMedico(
                sesiones,
                referencia -> new GestionEstadisticasMedicoAdaptador(
                        estadisticas, sesiones, DemoEstadisticasMedicoCu11::resolverMedico));

        System.out.println("========================================");
        System.out.println("DEMOSTRACION GRAFICA CU11");
        System.out.println("========================================");
        System.out.println("Médico: " + DNI_MEDICO);
        System.out.println("Contraseña: " + CLAVE);
        System.out.println("Solicitudes precargadas: RX realizadas, TAC citada, ECO pendiente y MAM cancelada.");
        System.out.println("Incluye una prescripción de seguimiento radiológico cumplida.");

        SwingUtilities.invokeLater(aplicacion::iniciar);
    }

    private static ServicioEstadisticasMedico crearServicioConDatos() {
        RepositorioPacientes pacientes = new RepositorioPacientes();
        pacientes.guardar(new Paciente(
                DNI_PACIENTE,
                "Ana",
                "Paciente de demostración",
                LocalDate.of(1985, 6, 15),
                "600000001",
                "ana@example.test"));

        Map<String, TipoPruebaCatalogo> tipos = Map.of(
                "RX-CU11", new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografía"),
                "TAC-CU11", new TipoPruebaCatalogo(ModalidadPrueba.TAC, "Tomografía"),
                "ECO-CU11", new TipoPruebaCatalogo(ModalidadPrueba.ECOGRAFIA, "Ecografía"),
                "MAM-CU11", new TipoPruebaCatalogo(ModalidadPrueba.MAMOGRAFIA, "Mamografía"));

        RepositorioSolicitudesEnMemoria solicitudes =
                new RepositorioSolicitudesEnMemoria(pacientes, tipos::containsKey);
        RepositorioCitas citas = new RepositorioCitas();
        RepositorioPruebasRealizadas realizaciones = new RepositorioPruebasRealizadas();
        RepositorioPrescripcionesSeguimiento prescripciones =
                new RepositorioPrescripcionesSeguimiento();

        SolicitudPrueba rxUno = guardarSolicitud(
                solicitudes, "SOL-DEMO-RX-1", "RX-CU11", Prioridad.URGENTE, SolicitudPrueba.REALIZADA);
        SolicitudPrueba rxDos = guardarSolicitud(
                solicitudes, "SOL-DEMO-RX-2", "RX-CU11", Prioridad.PREFERENTE, SolicitudPrueba.REALIZADA);
        SolicitudPrueba tac = guardarSolicitud(
                solicitudes, "SOL-DEMO-TAC-1", "TAC-CU11", Prioridad.URGENTE, SolicitudPrueba.CITADA);
        SolicitudPrueba eco = guardarSolicitud(
                solicitudes, "SOL-DEMO-ECO-1", "ECO-CU11", Prioridad.ORDINARIO, SolicitudPrueba.PENDIENTE_CITACION);
        SolicitudPrueba mam = guardarSolicitud(
                solicitudes, "SOL-DEMO-MAM-1", "MAM-CU11", Prioridad.PREFERENTE, SolicitudPrueba.PENDIENTE_CITACION);

        agregarCita(citas, rxUno, "CITA-DEMO-RX-1", 2, EstadoCita.PROGRAMADA);
        agregarCita(citas, rxDos, "CITA-DEMO-RX-2", 4, EstadoCita.PROGRAMADA);
        agregarCita(citas, tac, "CITA-DEMO-TAC-1", 3, EstadoCita.PROGRAMADA);
        agregarCita(citas, mam, "CITA-DEMO-MAM-1", 8, EstadoCita.CANCELADA);
        agregarRealizacion(realizaciones, tipos, rxUno, "CITA-DEMO-RX-1", "PRU-DEMO-RX-1", 5);
        agregarRealizacion(realizaciones, tipos, rxDos, "CITA-DEMO-RX-2", "PRU-DEMO-RX-2", 9);

        prescripciones.guardar(new PrescripcionSeguimiento(
                "SEG-DEMO-RX-1",
                DNI_PACIENTE,
                ID_MEDICO,
                "RX-CU11",
                "Control radiológico",
                "Seguimiento periódico",
                Prioridad.URGENTE,
                LocalDate.now().minusDays(1),
                1,
                UnidadPeriodicidad.DIAS,
                2));

        return new ServicioEstadisticasMedico(
                solicitudes,
                citas,
                realizaciones,
                prescripciones,
                codigo -> Optional.ofNullable(tipos.get(codigo)));
    }

    private static SolicitudPrueba guardarSolicitud(
            RepositorioSolicitudesEnMemoria solicitudes,
            String id,
            String codigo,
            Prioridad prioridad,
            String estado) {
        SolicitudPrueba solicitud = new SolicitudPrueba(
                id,
                DNI_PACIENTE,
                ID_MEDICO,
                codigo,
                "Indicación clínica de demostración",
                "Solicitud sintética CU11",
                prioridad);
        solicitud.setEstado(estado);
        return solicitudes.guardar(solicitud);
    }

    private static void agregarCita(
            RepositorioCitas citas,
            SolicitudPrueba solicitud,
            String idCita,
            int dias,
            EstadoCita estado) {
        Cita cita = new Cita(
                idCita,
                DNI_PACIENTE,
                solicitud.getFechaSolicitud().plusDays(dias),
                solicitud.getCodigoTipoPrueba(),
                solicitud.getIdSolicitud(),
                "HUECO-" + idCita);
        cita.setEstado(estado);
        citas.guardar(cita);
    }

    private static void agregarRealizacion(
            RepositorioPruebasRealizadas realizaciones,
            Map<String, TipoPruebaCatalogo> tipos,
            SolicitudPrueba solicitud,
            String idCita,
            String idPrueba,
            int dias) {
        realizaciones.insertar(PruebaRealizada.registrar(
                idPrueba,
                DNI_PACIENTE,
                tipos.get(solicitud.getCodigoTipoPrueba()).modalidad(),
                "Prueba realizada para demostración",
                solicitud.getFechaSolicitud().plusDays(dias),
                idCita,
                solicitud.getIdSolicitud(),
                ID_MEDICO,
                solicitud.getCodigoTipoPrueba(),
                null));
    }

    private static Rol autenticar(String dni, String clave) {
        return CLAVE.equals(clave) && DNI_MEDICO.equals(dni) ? Rol.MEDICO : null;
    }

    private static Optional<String> resolverMedico(String dni) {
        return DNI_MEDICO.equals(dni) ? Optional.of(ID_MEDICO) : Optional.empty();
    }
}

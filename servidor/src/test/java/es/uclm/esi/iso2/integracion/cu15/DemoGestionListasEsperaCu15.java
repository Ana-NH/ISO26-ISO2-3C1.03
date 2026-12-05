package es.uclm.esi.iso2.integracion.cu15;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Lanzador gráfico para las comprobaciones manuales de CU15. */
public final class DemoGestionListasEsperaCu15 {

    private static final String MEDICO = "MED-101";
    private static final String PRUEBA = "RX";
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private static final String PACIENTE_INACTIVO = "22222222J";

    private DemoGestionListasEsperaCu15() {
    }

    public static void main(String[] args) {
        var sesiones = new ServicioSesiones(new AutenticacionSSOService(new ProveedorSSOMock()));
        var servidor = ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                () -> Optional.of(MEDICO), PRUEBA::equals, sesiones);
        var administrativa = servidor.administrativa();
        cargarDatosDemostracion(administrativa);

        AplicacionCliente.conCitasPaciente(servidor.sesiones(), servidor::citasPaciente,
                administrativa.citas(), administrativa.solicitudes(), administrativa.pacientes(),
                administrativa.agendas(), null, null, servidor::listasEspera).iniciar();
    }

    private static void cargarDatosDemostracion(ComposicionCitasAdministrativas administrativa) {
        registrarSolicitud(administrativa, "12345678A", "Ana", "600000001", "ana@example.test",
                PrioridadDto.ORDINARIO);
        registrarSolicitud(administrativa, "11111111H", "Luis", "600000002", "luis@example.test",
                PrioridadDto.PREFERENTE);
        registrarSolicitud(administrativa, PACIENTE_INACTIVO, "Eva", "600000003", "eva@example.test",
                PrioridadDto.ORDINARIO);
        administrativa.pacientes().darBajaPaciente(PACIENTE_INACTIVO);

        administrativa.agendas().habilitarHuecoAgenda(MEDICO, FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));
        administrativa.agendas().habilitarHuecoAgenda(MEDICO, FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30));
    }

    private static void registrarSolicitud(ComposicionCitasAdministrativas administrativa, String dni,
            String nombre, String telefono, String correo, PrioridadDto prioridad) {
        administrativa.pacientes().darAltaPaciente(dni,
                new DatosPacienteDto(nombre, "Prueba Demo", LocalDate.of(1990, 4, 12), telefono, correo));
        administrativa.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                dni, PRUEBA, "Indicación ficticia para la demostración", "Solicitud de ejemplo", prioridad));
    }
}

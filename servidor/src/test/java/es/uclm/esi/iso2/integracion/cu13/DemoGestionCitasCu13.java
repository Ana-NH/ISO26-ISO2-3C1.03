package es.uclm.esi.iso2.integracion.cu13;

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

/** Lanzador gráfico para las comprobaciones manuales de CU13. */
public final class DemoGestionCitasCu13 {

    private DemoGestionCitasCu13() {
    }

    public static void main(String[] args) {
        var servidor = ComposicionCitasAdministrativas.enMemoria(() -> Optional.of("MED-101"), "RX"::equals);
        cargarDatosDemostracion(servidor);

        var autenticacion = new AutenticacionSSOService(new ProveedorSSOMock());
        AplicacionCliente.conGestionCitasAdministrativas(autenticacion,
                servidor.citas(), servidor.solicitudes(), servidor.pacientes(), servidor.agendas()).iniciar();
    }

    private static void cargarDatosDemostracion(ComposicionCitasAdministrativas servidor) {
        String dni = "12345678Z";
        servidor.pacientes().darAltaPaciente(dni, new DatosPacienteDto("Ana", "Ruiz Demo",
                LocalDate.of(1990, 4, 12), "600000001", "ana@example.test"));
        servidor.pacientes().darAltaPaciente("11111111H", new DatosPacienteDto("Luis", "Vega Demo",
                LocalDate.of(1982, 8, 24), "600000002", "luis@example.test"));

        servidor.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                dni, "RX", "Indicación ficticia para la demostración", "Solicitud de ejemplo", PrioridadDto.ORDINARIO));

        servidor.agendas().habilitarHuecoAgenda("MED-101", LocalDate.of(2028, 2, 29),
                LocalTime.of(9, 0), LocalTime.of(9, 30));
        servidor.agendas().habilitarHuecoAgenda("MED-101", LocalDate.of(2028, 2, 29),
                LocalTime.of(10, 0), LocalTime.of(10, 30));
        servidor.agendas().habilitarHuecoAgenda("MED-101", LocalDate.of(2028, 3, 1),
                LocalTime.of(11, 0), LocalTime.of(11, 30));
    }
}

package es.uclm.esi.iso2.integracion.cu07;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;

import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ServicioSeguimientoPeriodico;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

public final class EntornoServicioCu07 {
    public final RelojCu07 reloj = new RelojCu07();
    public final AtomicBoolean tipoDisponible = new AtomicBoolean(true);
    public final RepositorioPacientes pacientes = new RepositorioPacientes();
    public final RepositorioPrescripcionesSeguimiento planes = new RepositorioPrescripcionesSeguimiento();
    public final RepositorioSolicitudesEnMemoria solicitudes =
            new RepositorioSolicitudesEnMemoria(pacientes, tipo -> TIPO.equals(tipo) && tipoDisponible.get());
    public final ServicioSolicitudesMedico medico = new ServicioSolicitudesMedico(solicitudes);
    public final ServicioSeguimientoPeriodico servicio = crearServicio(reloj);

    public EntornoServicioCu07() {
        pacientes.guardar(new Paciente(PACIENTE, "Ana", "Prueba", LocalDate.of(1990, 1, 1),
                "600000001", "ana@example.test"));
    }

    public ServicioSeguimientoPeriodico crearServicio(Clock relojRevision) {
        return new ServicioSeguimientoPeriodico(planes, solicitudes, relojRevision, medico);
    }

    public PrescripcionSeguimiento registrar(LocalDate inicio) {
        return registrar(servicio, inicio);
    }

    public static PrescripcionSeguimiento registrar(ServicioSeguimientoPeriodico servicio, LocalDate inicio) {
        return servicio.registrarPrescripcion(PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION,
                Prioridad.ORDINARIO, inicio, 1, UnidadPeriodicidad.MESES, 3);
    }
}

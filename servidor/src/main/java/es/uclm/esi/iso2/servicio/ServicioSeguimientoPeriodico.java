package es.uclm.esi.iso2.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;

public final class ServicioSeguimientoPeriodico {

    private final RepositorioPrescripcionesSeguimiento prescripciones;
    private final RepositorioSolicitudes solicitudes;
    private final Clock reloj;

    public ServicioSeguimientoPeriodico(RepositorioPrescripcionesSeguimiento prescripciones,
            RepositorioSolicitudes solicitudes, Clock reloj) {
        this.prescripciones = Objects.requireNonNull(prescripciones, "El repositorio de prescripciones es obligatorio.");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio.");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio.");
    }

    /** Prepara una prescripción con la identidad médica ya verificada, sin persistirla. */
    PrescripcionSeguimiento prepararPrescripcion(String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion,
            Prioridad prioridad, LocalDate fechaInicio, int intervalo,
            UnidadPeriodicidad unidad, int numeroPruebas) {
        var prescripcion = new PrescripcionSeguimiento(
                generarIdPrescripcion(), dniPaciente, idMedico, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad, fechaInicio, intervalo, unidad, numeroPruebas);

        if (prescripcion.getFechaInicio().isBefore(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser anterior a la fecha actual.");
        }
        if (!solicitudes.existePaciente(prescripcion.getDniPaciente())) {
            throw new IllegalArgumentException("El paciente no existe en el sistema.");
        }
        if (!solicitudes.existeTipoPrueba(prescripcion.getCodigoTipoPrueba())) {
            throw new IllegalArgumentException("El tipo de prueba no existe en el sistema.");
        }
        return prescripcion;
    }

    private String generarIdPrescripcion() {
        String idPrescripcion;
        do {
            idPrescripcion = UUID.randomUUID().toString();
        } while (prescripciones.existePorId(idPrescripcion));
        return idPrescripcion;
    }
}

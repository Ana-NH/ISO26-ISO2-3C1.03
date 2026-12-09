package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.util.Objects;

/** Resumen de una prescripción del paciente, con el calendario accesible por páginas. */
public record SeguimientoPacienteDto(
        String idPrescripcion,
        String codigoTipoPrueba,
        LocalDate fechaInicio,
        int intervalo,
        UnidadPeriodicidadDto unidad,
        int numeroPruebas) {

    public SeguimientoPacienteDto {
        if (idPrescripcion == null || idPrescripcion.isBlank()) {
            throw new IllegalArgumentException("El identificador de la prescripción es obligatorio.");
        }
        if (codigoTipoPrueba == null || codigoTipoPrueba.isBlank()) {
            throw new IllegalArgumentException("El código del tipo de prueba es obligatorio.");
        }
        Objects.requireNonNull(fechaInicio, "La fecha de inicio es obligatoria.");
        Objects.requireNonNull(unidad, "La unidad de periodicidad es obligatoria.");
        if (intervalo <= 0 || numeroPruebas <= 0) {
            throw new IllegalArgumentException("El intervalo y el número de pruebas deben ser positivos.");
        }
    }
}

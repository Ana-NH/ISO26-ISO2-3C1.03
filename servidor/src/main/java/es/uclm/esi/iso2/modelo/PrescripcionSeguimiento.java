package es.uclm.esi.iso2.modelo;

import java.time.DateTimeException;
import java.time.LocalDate;

public final class PrescripcionSeguimiento {

    private final String idPrescripcion;
    private final String dniPaciente;
    private final String idMedico;
    private final String codigoTipoPrueba;
    private final String indicacionClinica;
    private final String justificacion;
    private final Prioridad prioridad;
    private final LocalDate fechaInicio;
    private final int intervalo;
    private final UnidadPeriodicidad unidad;
    private final int numeroPruebas;

    public PrescripcionSeguimiento(String idPrescripcion, String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion,
            Prioridad prioridad, LocalDate fechaInicio, int intervalo,
            UnidadPeriodicidad unidad, int numeroPruebas) {
        this.idPrescripcion = exigirTexto(idPrescripcion, "El identificador de la prescripción");
        this.dniPaciente = exigirTexto(dniPaciente, "El DNI del paciente");
        this.idMedico = exigirTexto(idMedico, "El identificador del médico");
        this.codigoTipoPrueba = exigirTexto(codigoTipoPrueba, "El código del tipo de prueba");
        this.indicacionClinica = exigirTexto(indicacionClinica, "La indicación clínica");
        this.justificacion = exigirTexto(justificacion, "La justificación");
        if (prioridad == null || fechaInicio == null || unidad == null) {
            throw new IllegalArgumentException("La prioridad, la fecha de inicio y la unidad son obligatorias.");
        }
        if (intervalo <= 0 || numeroPruebas <= 0) {
            throw new IllegalArgumentException("El intervalo y el número de pruebas deben ser positivos.");
        }
        this.prioridad = prioridad;
        this.fechaInicio = fechaInicio;
        this.intervalo = intervalo;
        this.unidad = unidad;
        this.numeroPruebas = numeroPruebas;

        // Las fechas se ordenan desde el inicio. Validar la última basta para comprobar el rango.
        calcularFechaOcurrencia(numeroPruebas);
    }

    public String getIdPrescripcion() {
        return idPrescripcion;
    }

    public String getDniPaciente() {
        return dniPaciente;
    }

    public String getIdMedico() {
        return idMedico;
    }

    public String getCodigoTipoPrueba() {
        return codigoTipoPrueba;
    }

    public String getIndicacionClinica() {
        return indicacionClinica;
    }

    public String getJustificacion() {
        return justificacion;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public int getIntervalo() {
        return intervalo;
    }

    public UnidadPeriodicidad getUnidad() {
        return unidad;
    }

    public int getNumeroPruebas() {
        return numeroPruebas;
    }

    public LocalDate calcularFechaOcurrencia(int numeroOcurrencia) {
        if (numeroOcurrencia < 1 || numeroOcurrencia > numeroPruebas) {
            throw new IllegalArgumentException("El número de ocurrencia está fuera del rango de la prescripción.");
        }
        long desplazamiento = (numeroOcurrencia - 1L) * intervalo;
        try {
            return switch (unidad) {
                case DIAS -> fechaInicio.plusDays(desplazamiento);
                case SEMANAS -> fechaInicio.plusWeeks(desplazamiento);
                case MESES -> fechaInicio.plusMonths(desplazamiento);
            };
        } catch (DateTimeException | ArithmeticException ex) {
            throw new IllegalArgumentException("La fecha de la ocurrencia no es representable.", ex);
        }
    }

    private static String exigirTexto(String valor, String nombre) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(nombre + " es un dato obligatorio.");
        }
        return valor;
    }
}

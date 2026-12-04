package es.uclm.esi.iso2.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

public class HuecoAgenda {
    private String idHueco;
    private String idMedico;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private EstadoHueco estado;
    private String idCitaAsociada;

    public HuecoAgenda(String idHueco, String idMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        if (idMedico == null || idMedico.isBlank() || fecha == null || horaInicio == null || horaFin == null) {
            throw new IllegalArgumentException("Los datos básicos del hueco de agenda no pueden ser nulos o vacíos.");
        }
        if (!horaFin.isAfter(horaInicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio.");
        }
        this.idHueco = idHueco;
        this.idMedico = idMedico;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.estado = EstadoHueco.DISPONIBLE;
        this.idCitaAsociada = null;
    }

    public HuecoAgenda(HuecoAgenda original) {
        this(original.idHueco, original.idMedico, original.fecha, original.horaInicio, original.horaFin);
        this.estado = original.estado;
        this.idCitaAsociada = original.idCitaAsociada;
    }

    public String getIdHueco() { return idHueco; }
    public String getIdMedico() { return idMedico; }
    public LocalDate getFecha() { return fecha; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public EstadoHueco getEstado() { return estado; }
    public String getIdCitaAsociada() { return idCitaAsociada; }

    public void setEstado(EstadoHueco estado) { this.estado = estado; }
    public void setIdCitaAsociada(String idCitaAsociada) { this.idCitaAsociada = idCitaAsociada; }
}

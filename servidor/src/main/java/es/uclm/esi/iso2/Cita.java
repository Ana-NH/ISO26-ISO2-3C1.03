package es.uclm.esi.iso2;

public class Cita {
    private String idCita;
    private String dniPaciente;
    private String fecha;
    private String tipoPrueba;
    private EstadoCita estado;

    public Cita(String idCita, String dniPaciente, String fecha, String tipoPrueba) {
        this(idCita, dniPaciente, fecha, tipoPrueba, EstadoCita.PROGRAMADA);
    }

    public Cita(String idCita, String dniPaciente, String fecha, String tipoPrueba,
                EstadoCita estado) {
        this.idCita = idCita;
        this.dniPaciente = dniPaciente;
        this.fecha = fecha;
        this.tipoPrueba = tipoPrueba;
        this.estado = estado == null ? EstadoCita.PROGRAMADA : estado;
    }
    
    public String getIdCita() { return idCita; }
    public String getDniPaciente() { return dniPaciente; }
    public String getFecha() { return fecha; }
    public String getTipoPrueba() { return tipoPrueba; }
    public EstadoCita getEstado() { return estado; }

    public void setEstado(EstadoCita estado) {
        this.estado = estado == null ? EstadoCita.PROGRAMADA : estado;
    }

    public void cancelar() {
        this.estado = EstadoCita.CANCELADA;
    }
}
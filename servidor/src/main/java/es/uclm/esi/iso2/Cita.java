package es.uclm.esi.iso2;

public class Cita {
    private String idCita;
    private String dniPaciente;
    private String fecha;
    private String tipoPrueba;

    public Cita(String idCita, String dniPaciente, String fecha, String tipoPrueba) {
        this.idCita = idCita;
        this.dniPaciente = dniPaciente;
        this.fecha = fecha;
        this.tipoPrueba = tipoPrueba;
    }
    
    public String getIdCita() { return idCita; }
    public String getDniPaciente() { return dniPaciente; }
    public String getFecha() { return fecha; }
    public String getTipoPrueba() { return tipoPrueba; }
}
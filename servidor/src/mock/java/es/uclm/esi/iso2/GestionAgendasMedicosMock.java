package es.uclm.esi.iso2;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicos;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;

public class GestionAgendasMedicosMock implements GestionAgendasMedicos {

    private final GestionAgendasMedicos servicio;

    public GestionAgendasMedicosMock() {
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();
        LocalDate fechaBase = LocalDate.of(2026, 11, 24);
        HuecoAgenda h1 = new HuecoAgenda("H-001", "MED-101", fechaBase, LocalTime.of(9, 0), LocalTime.of(9, 30));
        HuecoAgenda h2 = new HuecoAgenda("H-002", "MED-101", fechaBase, LocalTime.of(9, 30), LocalTime.of(10, 0));
        h2.setEstado(EstadoHueco.OCUPADO);
        h2.setIdCitaAsociada("CITA-500");

        HuecoAgenda h3 = new HuecoAgenda("H-003", "MED-102", fechaBase, LocalTime.of(10, 0), LocalTime.of(10, 30));

        repositorio.guardar(h1);
        repositorio.guardar(h2);
        repositorio.guardar(h3);
        servicio = new GestionAgendasMedicosImpl(repositorio);
    }

    @Override
    public List<HuecoAgenda> consultarAgendaDiaria(String idMedico, LocalDate fecha) {
        return servicio.consultarAgendaDiaria(idMedico, fecha);
    }

    @Override
    public HuecoAgenda habilitarHuecoAgenda(String idMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        return servicio.habilitarHuecoAgenda(idMedico, fecha, horaInicio, horaFin);
    }

    @Override
    public boolean bloquearHuecoAgenda(String idHueco, String motivo) {
        return servicio.bloquearHuecoAgenda(idHueco, motivo);
    }

    @Override
    public boolean desbloquearHuecoAgenda(String idHueco) {
        return servicio.desbloquearHuecoAgenda(idHueco);
    }
}
package es.uclm.esi.iso2;

import java.util.ArrayList;
import java.util.List;

public class GestionCitasPacienteMock implements GestionCitasPaciente {

    private final List<Cita> citas;

    public GestionCitasPacienteMock() {
        citas = new ArrayList<>();
        citas.add(new Cita("CITA-001", "12345678A", "2026-01-15", "Radiografía"));
        citas.add(new Cita("CITA-002", "12345678A", "2026-02-20", "Resonancia magnética"));
    }

    @Override
    public List<Cita> consultarCitas(String dniPaciente) {
        return citas.stream()
                .filter(cita -> cita.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    @Override
    public boolean cancelarCita(String idCita) {
        return citas.removeIf(cita -> cita.getIdCita().equals(idCita));
    }
}

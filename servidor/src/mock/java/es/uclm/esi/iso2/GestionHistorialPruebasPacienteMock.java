package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class GestionHistorialPruebasPacienteMock implements GestionHistorialPruebasPaciente {

    private final List<PruebaRealizada> pruebas;

    public GestionHistorialPruebasPacienteMock() {
        pruebas = new ArrayList<>();
        pruebas.add(new PruebaRealizada(
                "PRUEBA-001",
                "12345678A",
                ModalidadPrueba.RADIOGRAFIA,
                "Radiografía de tórax",
                LocalDateTime.of(2026, 3, 10, 10, 30),
                true));
        pruebas.add(new PruebaRealizada(
                "PRUEBA-002",
                "12345678A",
                ModalidadPrueba.ECOGRAFIA,
                "Ecografía abdominal",
                LocalDateTime.of(2026, 4, 8, 12, 15),
                false));
        pruebas.add(new PruebaRealizada(
                "PRUEBA-003",
                "99999999X",
                ModalidadPrueba.TAC,
                "TAC craneal",
                LocalDateTime.of(2026, 5, 6, 9, 45),
                true));
    }

    @Override
    public List<PruebaRealizada> consultarHistorialPruebas(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");

        return pruebas.stream()
                .filter(prueba -> prueba.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    @Override
    public List<PruebaRealizada> consultarHistorialPorModalidad(
            String dniPaciente,
            ModalidadPrueba modalidad) {
        validarObligatorio(dniPaciente, "dniPaciente");
        if (modalidad == null) {
            throw new IllegalArgumentException("La modalidad no puede ser nula");
        }

        return pruebas.stream()
                .filter(prueba -> prueba.getDniPaciente().equals(dniPaciente))
                .filter(prueba -> prueba.getModalidad() == modalidad)
                .toList();
    }

    @Override
    public PruebaRealizada consultarDetallePrueba(String dniPaciente, String idPrueba) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idPrueba, "idPrueba");

        return pruebas.stream()
                .filter(prueba -> prueba.getIdPrueba().equals(idPrueba))
                .filter(prueba -> prueba.getDniPaciente().equals(dniPaciente))
                .findFirst()
                .orElse(null);
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }
}

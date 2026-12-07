package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.GestionHistorialPruebasPaciente;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.persistencia.LecturaPruebasRealizadas;

/**
 * Implementación real del servicio de consulta del historial de pruebas realizadas (CU03 / RF03).
 */
public class GestionHistorialPruebasPacienteService implements GestionHistorialPruebasPaciente {

    private final LecturaPruebasRealizadas lecturaPruebas;

    public GestionHistorialPruebasPacienteService(LecturaPruebasRealizadas lecturaPruebas) {
        this.lecturaPruebas = Objects.requireNonNull(lecturaPruebas, "lecturaPruebas no puede ser nulo");
    }

    @Override
    public List<PruebaRealizada> consultarHistorialPruebas(String dniPaciente) {
        String dni = validarTextoObligatorio(dniPaciente, "El dniPaciente no puede ser nulo ni estar en blanco");
        return List.copyOf(lecturaPruebas.consultarPorPaciente(dni));
    }

    @Override
    public List<PruebaRealizada> consultarHistorialPorModalidad(String dniPaciente, ModalidadPrueba modalidad) {
        String dni = validarTextoObligatorio(dniPaciente, "El dniPaciente no puede ser nulo ni estar en blanco");
        if (modalidad == null) {
            throw new IllegalArgumentException("La modalidad no puede ser nula");
        }
        return lecturaPruebas.consultarPorPaciente(dni).stream()
                .filter(prueba -> prueba.getModalidad() == modalidad)
                .toList();
    }

    @Override
    public PruebaRealizada consultarDetallePrueba(String dniPaciente, String idPrueba) {
        String dni = validarTextoObligatorio(dniPaciente, "El dniPaciente no puede ser nulo ni estar en blanco");
        String id = validarTextoObligatorio(idPrueba, "El idPrueba no puede ser nulo ni estar en blanco");

        return lecturaPruebas.buscarPorId(id)
                .filter(prueba -> dni.equals(prueba.getDniPaciente()))
                .orElse(null);
    }

    private static String validarTextoObligatorio(String valor, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensajeError);
        }
        return valor.strip();
    }
}
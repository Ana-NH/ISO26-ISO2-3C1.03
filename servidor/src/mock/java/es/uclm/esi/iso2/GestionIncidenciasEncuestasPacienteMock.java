package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class GestionIncidenciasEncuestasPacienteMock
        implements GestionIncidenciasEncuestasPaciente {

    private final List<Incidencia> incidencias;
    private final List<EncuestaSatisfaccion> encuestas;
    private int siguienteNumeroIncidencia;
    private int siguienteNumeroEncuesta;

    public GestionIncidenciasEncuestasPacienteMock() {
        incidencias = new ArrayList<>();
        encuestas = new ArrayList<>();
        siguienteNumeroIncidencia = 3;
        siguienteNumeroEncuesta = 2;

        incidencias.add(new Incidencia(
                "INC-001",
                "12345678A",
                "Retraso en la sala de espera",
                LocalDateTime.of(2026, 4, 14, 10, 15)));
        incidencias.add(new Incidencia(
                "INC-002",
                "99999999X",
                "Error al descargar el informe",
                LocalDateTime.of(2026, 4, 13, 16, 40)));
        encuestas.add(new EncuestaSatisfaccion(
                "ENC-001",
                "12345678A",
                5,
                "Trato excelente",
                LocalDateTime.of(2026, 4, 14, 11, 0)));
    }

    @Override
    public Incidencia registrarIncidencia(String dniPaciente, String descripcion) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(descripcion, "descripcion");

        Incidencia incidencia = new Incidencia(
                String.format("INC-%03d", siguienteNumeroIncidencia++),
                dniPaciente,
                descripcion,
                LocalDateTime.now());
        incidencias.add(incidencia);
        return incidencia;
    }

    @Override
    public List<Incidencia> consultarIncidencias(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");

        return incidencias.stream()
                .filter(incidencia -> incidencia.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    @Override
    public EncuestaSatisfaccion registrarEncuesta(
            String dniPaciente,
            int puntuacion,
            String comentario) {
        validarObligatorio(dniPaciente, "dniPaciente");
        if (puntuacion < 1 || puntuacion > 5) {
            throw new IllegalArgumentException("La puntuacion debe estar entre 1 y 5");
        }
        if (comentario == null) {
            throw new IllegalArgumentException("El comentario no puede ser nulo");
        }

        EncuestaSatisfaccion encuesta = new EncuestaSatisfaccion(
                String.format("ENC-%03d", siguienteNumeroEncuesta++),
                dniPaciente,
                puntuacion,
                comentario,
                LocalDateTime.now());
        encuestas.add(encuesta);
        return encuesta;
    }

    @Override
    public List<EncuestaSatisfaccion> consultarEncuestas(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");

        return encuestas.stream()
                .filter(encuesta -> encuesta.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }
}

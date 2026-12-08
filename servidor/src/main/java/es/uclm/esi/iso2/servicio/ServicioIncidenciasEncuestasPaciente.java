
package es.uclm.esi.iso2.servicio;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.EncuestaSatisfaccion;
import es.uclm.esi.iso2.GestionIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.Incidencia;
import es.uclm.esi.iso2.persistencia.RepositorioEncuestas;
import es.uclm.esi.iso2.persistencia.RepositorioIncidencias;

/**
 * Implementación real de la gestión de incidencias y encuestas
 * de satisfacción de los pacientes.
 */
public final class ServicioIncidenciasEncuestasPaciente
        implements GestionIncidenciasEncuestasPaciente {

    private final RepositorioIncidencias incidencias;
    private final RepositorioEncuestas encuestas;
    private final Clock reloj;

    public ServicioIncidenciasEncuestasPaciente(
            RepositorioIncidencias incidencias,
            RepositorioEncuestas encuestas,
            Clock reloj) {

        this.incidencias = Objects.requireNonNull(incidencias);
        this.encuestas = Objects.requireNonNull(encuestas);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public Incidencia registrarIncidencia(
            String dniPaciente, String descripcion) {

        validarObligatorio(dniPaciente, "DNI del paciente");
        validarObligatorio(descripcion, "descripción");

        Incidencia incidencia = new Incidencia(
                incidencias.siguienteIdentificador(),
                dniPaciente,
                descripcion,
                LocalDateTime.now(reloj));

        return incidencias.guardar(incidencia);
    }

    @Override
    public List<Incidencia> consultarIncidencias(
            String dniPaciente) {

        validarObligatorio(dniPaciente, "DNI del paciente");

        return List.copyOf(
                incidencias.consultarPorPaciente(dniPaciente));
    }

    @Override
    public EncuestaSatisfaccion registrarEncuesta(
            String dniPaciente,
            int puntuacion,
            String comentario) {

        validarObligatorio(dniPaciente, "DNI del paciente");

        if (puntuacion < 1 || puntuacion > 5) {
            throw new IllegalArgumentException(
                    "La puntuación debe estar entre 1 y 5.");
        }

        if (comentario == null) {
            throw new IllegalArgumentException(
                    "El comentario no puede ser nulo.");
        }

        EncuestaSatisfaccion encuesta = new EncuestaSatisfaccion(
                encuestas.siguienteIdentificador(),
                dniPaciente,
                puntuacion,
                comentario,
                LocalDateTime.now(reloj));

        return encuestas.guardar(encuesta);
    }

    @Override
    public List<EncuestaSatisfaccion> consultarEncuestas(
            String dniPaciente) {

        validarObligatorio(dniPaciente, "DNI del paciente");

        return List.copyOf(
                encuestas.consultarPorPaciente(dniPaciente));
    }

    private static void validarObligatorio(
            String valor, String nombreParametro) {

        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El campo " + nombreParametro
                            + " no puede ser nulo ni estar en blanco.");
        }
    }
}

package es.uclm.esi.iso2.cliente.modelo;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;

/**
 * Representa el estado de presentación del CU04.
 *
 * Almacena las incidencias y encuestas del paciente
 * autenticado y la fase actual de la interfaz.
 */
public final class EstadoIncidenciasEncuestasPaciente {

    public enum Fase {
        INICIAL,
        LISTO,
        CARGANDO,
        REGISTRANDO_INCIDENCIA,
        REGISTRANDO_ENCUESTA,
        ERROR
    }

    private List<IncidenciaDto> incidencias = List.of();

    private List<EncuestaSatisfaccionDto> encuestas = List.of();

    private Fase fase = Fase.INICIAL;

    /**
     * Devuelve las incidencias disponibles para su presentación.
     */
    public List<IncidenciaDto> incidencias() {
        return incidencias;
    }

    /**
     * Devuelve las encuestas disponibles para su presentación.
     */
    public List<EncuestaSatisfaccionDto> encuestas() {
        return encuestas;
    }

    /**
     * Devuelve la fase actual de la interfaz.
     */
    public Fase fase() {
        return fase;
    }

    /**
     * Sustituye el listado de incidencias por los datos
     * obtenidos del servidor.
     */
    public void establecerIncidencias(
            List<IncidenciaDto> incidencias) {

        this.incidencias = List.copyOf(
                Objects.requireNonNull(incidencias));
    }

    /**
     * Sustituye el listado de encuestas por los datos
     * obtenidos del servidor.
     */
    public void establecerEncuestas(
            List<EncuestaSatisfaccionDto> encuestas) {

        this.encuestas = List.copyOf(
                Objects.requireNonNull(encuestas));
    }

    /**
     * Incorpora una incidencia registrada correctamente
     * por el servidor.
     */
    public void agregarIncidencia(IncidenciaDto incidencia) {

        Objects.requireNonNull(incidencia);

        var nuevasIncidencias = new ArrayList<>(incidencias);

        nuevasIncidencias.removeIf(elemento ->
                elemento.idIncidencia().equals(
                        incidencia.idIncidencia()));

        nuevasIncidencias.add(incidencia);

        incidencias = List.copyOf(nuevasIncidencias);
    }

    /**
     * Incorpora una encuesta registrada correctamente
     * por el servidor.
     */
    public void agregarEncuesta(
            EncuestaSatisfaccionDto encuesta) {

        Objects.requireNonNull(encuesta);

        var nuevasEncuestas = new ArrayList<>(encuestas);

        nuevasEncuestas.removeIf(elemento ->
                elemento.idEncuesta().equals(
                        encuesta.idEncuesta()));

        nuevasEncuestas.add(encuesta);

        encuestas = List.copyOf(nuevasEncuestas);
    }

    /**
     * Actualiza la fase de presentación.
     */
    public void cambiarFase(Fase fase) {
        this.fase = Objects.requireNonNull(fase);
    }

    /**
     * Elimina los datos de presentación y restablece
     * el estado inicial.
     *
     * Se utiliza al abandonar la pantalla o finalizar
     * la sesión del paciente.
     */
    public void limpiar() {
        incidencias = List.of();
        encuestas = List.of();
        fase = Fase.INICIAL;
    }
}
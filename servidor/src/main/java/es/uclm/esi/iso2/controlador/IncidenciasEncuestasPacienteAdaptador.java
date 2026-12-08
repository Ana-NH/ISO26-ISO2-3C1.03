
package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.EncuestaSatisfaccion;
import es.uclm.esi.iso2.GestionIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.Incidencia;
import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Adaptador del CU04 vinculado a una sesión autenticada.
 * Comprueba la autorización antes de cada operación.
 */
public final class IncidenciasEncuestasPacienteAdaptador
        implements IncidenciasEncuestasPaciente {

    private final GestionIncidenciasEncuestasPaciente servicio;
    private final ServicioSesiones sesiones;
    private final String referenciaSesion;

    public IncidenciasEncuestasPacienteAdaptador(
            GestionIncidenciasEncuestasPaciente servicio,
            ServicioSesiones sesiones,
            String referenciaSesion) {

        this.servicio = Objects.requireNonNull(servicio);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.referenciaSesion = referenciaSesion;
    }

    @Override
    public IncidenciaDto registrarIncidencia(String descripcion) {

        String dniPaciente = dniPacienteActual();

        Incidencia incidencia = servicio.registrarIncidencia(
                dniPaciente, descripcion);

        return convertirIncidencia(incidencia);
    }

    @Override
    public List<IncidenciaDto> consultarIncidencias() {

        String dniPaciente = dniPacienteActual();

        return servicio.consultarIncidencias(dniPaciente)
                .stream()
                .map(IncidenciasEncuestasPacienteAdaptador
                        ::convertirIncidencia)
                .toList();
    }

    @Override
    public EncuestaSatisfaccionDto registrarEncuesta(
            int puntuacion, String comentario) {

        String dniPaciente = dniPacienteActual();

        EncuestaSatisfaccion encuesta = servicio.registrarEncuesta(
                dniPaciente, puntuacion, comentario);

        return convertirEncuesta(encuesta);
    }

    @Override
    public List<EncuestaSatisfaccionDto> consultarEncuestas() {

        String dniPaciente = dniPacienteActual();

        return servicio.consultarEncuestas(dniPaciente)
                .stream()
                .map(IncidenciasEncuestasPacienteAdaptador
                        ::convertirEncuesta)
                .toList();
    }

    private String dniPacienteActual() {

        return sesiones.admitirPaciente(referenciaSesion)
                .map(Principal::dni)
                .filter(dni -> !dni.isBlank())
                .orElseThrow(() -> new SecurityException(
                        "No hay una identidad de paciente autorizada."));
    }

    private static IncidenciaDto convertirIncidencia(
            Incidencia incidencia) {

        return new IncidenciaDto(
                incidencia.getIdIncidencia(),
                incidencia.getDescripcion(),
                incidencia.getFechaRegistro(),
                EstadoIncidenciaDto.valueOf(
                        incidencia.getEstado().name()));
    }

    private static EncuestaSatisfaccionDto convertirEncuesta(
            EncuestaSatisfaccion encuesta) {

        return new EncuestaSatisfaccionDto(
                encuesta.getIdEncuesta(),
                encuesta.getPuntuacion(),
                encuesta.getComentario(),
                encuesta.getFechaEnvio());
    }
}

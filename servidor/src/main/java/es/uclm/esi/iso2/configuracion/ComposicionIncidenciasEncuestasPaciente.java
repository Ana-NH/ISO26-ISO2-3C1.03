
package es.uclm.esi.iso2.configuracion;

import java.time.Clock;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.controlador.IncidenciasEncuestasPacienteAdaptador;
import es.uclm.esi.iso2.persistencia.RepositorioEncuestasEnMemoria;
import es.uclm.esi.iso2.persistencia.RepositorioIncidenciasEnMemoria;
import es.uclm.esi.iso2.servicio.ServicioIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Composición de los componentes reales del CU04.
 *
 * Comparte los repositorios y el servicio entre las distintas
 * sesiones de paciente durante la ejecución de la aplicación.
 */
public final class ComposicionIncidenciasEncuestasPaciente {

    private final ServicioSesiones sesiones;
    private final ServicioIncidenciasEncuestasPaciente servicio;

    private ComposicionIncidenciasEncuestasPaciente(
            ServicioSesiones sesiones, Clock reloj) {

        this.sesiones = Objects.requireNonNull(sesiones);

        this.servicio = new ServicioIncidenciasEncuestasPaciente(
                new RepositorioIncidenciasEnMemoria(),
                new RepositorioEncuestasEnMemoria(),
                Objects.requireNonNull(reloj));
    }

    /**
     * Crea una composición en memoria con el servicio común
     * de sesiones y el reloj proporcionado.
     *
     * @param sesiones servicio común de sesiones
     * @param reloj reloj utilizado para registrar las fechas
     * @return composición del CU04
     */
    public static ComposicionIncidenciasEncuestasPaciente enMemoria(
            ServicioSesiones sesiones, Clock reloj) {

        return new ComposicionIncidenciasEncuestasPaciente(
                sesiones, reloj);
    }

    /**
     * Obtiene el contrato del CU04 vinculado a una sesión.
     * La autorización se comprueba en cada operación.
     *
     * @param referenciaSesion referencia de sesión del servidor
     * @return adaptador del CU04
     */
    public IncidenciasEncuestasPaciente incidenciasEncuestasPaciente(
            String referenciaSesion) {

        return new IncidenciasEncuestasPacienteAdaptador(
                servicio, sesiones, referenciaSesion);
    }
}

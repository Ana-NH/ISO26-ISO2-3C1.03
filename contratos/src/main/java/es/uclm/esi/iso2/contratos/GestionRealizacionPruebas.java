package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.util.List;

/** Operaciones del médico, ligadas a una sesión del servidor. */
public interface GestionRealizacionPruebas {
    /**
     * Devuelve las citas seleccionables del médico, ordenadas por fecha e identificador.
     * @throws SecurityException si no se puede verificar la sesión o la identidad profesional
     * @throws IllegalArgumentException si la fecha es nula
     */
    List<CitaRealizacionDto> consultarCitas(LocalDate fecha);

    /**
     * Registra la realización para la asignación observada por el médico.
     * @throws SecurityException si la sesión, la identidad o la cita no son accesibles
     * @throws IllegalArgumentException si faltan datos de la selección
     * @throws IllegalStateException si la selección cambió, la cita no es elegible,
     *         su hora programada no identifica un instante único en Europe/Madrid,
     *         aún no ha llegado ese instante, faltan metadatos válidos o falla el registro
     */
    RegistroRealizacionDto registrarRealizacion(DatosRealizacionPruebaDto datos);
}

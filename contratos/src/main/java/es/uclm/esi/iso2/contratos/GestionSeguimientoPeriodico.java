package es.uclm.esi.iso2.contratos;

/** Operación de registro de prescripciones de seguimiento periódico disponible para el cliente. */
public interface GestionSeguimientoPeriodico {

    /**
     * Registra una prescripción de pruebas de seguimiento periódico.
     * La operación requiere una identidad médica autorizada en el servidor.
     *
     * @param datos datos de la prescripción aportados por el médico
     * @return identificador de la prescripción registrada
     */
    PrescripcionSeguimientoDto prescribirSeguimientoPeriodico(DatosPrescripcionSeguimientoDto datos);
}

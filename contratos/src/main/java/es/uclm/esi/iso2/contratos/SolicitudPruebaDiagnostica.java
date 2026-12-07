package es.uclm.esi.iso2.contratos;

/** Operación de alta de solicitudes de pruebas diagnósticas disponible para el cliente. */
public interface SolicitudPruebaDiagnostica {

    /**
     * Registra una solicitud y devuelve el resultado del registro en el servidor.
     *
     * @param datos datos de la solicitud aportados por el médico
     * @return identificador y estado de la solicitud registrada
     * @throws IllegalArgumentException si algún dato de la solicitud es inválido
     * @throws IllegalStateException si no se puede registrar la solicitud
     */
    SolicitudPruebaDto solicitarPruebaDiagnostica(DatosSolicitudPruebaDto datos);
}

package es.uclm.esi.iso2.integracion;

import java.util.Optional;

/** Frontera de integración del servidor con una fuente profesional de confianza. */
@FunctionalInterface
public interface ResolutorIdentidadProfesional {

    /**
     * Resuelve la identidad profesional autorizada para prescribir.
     *
     * @param dniAutenticado DNI previamente autenticado por el servidor
     * @return identificador profesional autorizado o un Optional vacío si no existe tal correspondencia
     */
    Optional<String> resolverIdMedicoAutorizado(String dniAutenticado);
}

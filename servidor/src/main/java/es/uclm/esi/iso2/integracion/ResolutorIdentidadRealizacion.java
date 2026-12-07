package es.uclm.esi.iso2.integracion;

import java.util.Optional;

/** Resuelve desde el DNI autenticado un ID de agenda autorizado para registrar realizaciones. */
@FunctionalInterface
public interface ResolutorIdentidadRealizacion {
    /** Devuelve un Optional no nulo, vacío si no puede verificar la identidad autorizada. */
    Optional<String> resolverIdMedicoAutorizado(String dniAutenticado);
}

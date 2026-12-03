package es.uclm.esi.iso2.integracion;

import java.util.Optional;

/**
 * Acceso a la identidad médica de la operación en curso.
 * En producción, la infraestructura común debe vincular la operación a una
 * identidad autenticada, resolver su identificador médico y comprobar su autorización.
 */
@FunctionalInterface
public interface IdentidadMedico {

    /**
     * Obtiene el identificador de un médico autorizado para registrar solicitudes.
     *
     * @return identificador no blanco, o un Optional vacío si no hay identidad médica
     * @throws IllegalStateException si la identidad no está autorizada para el alta
     */
    Optional<String> obtenerIdMedicoAutenticado();
}

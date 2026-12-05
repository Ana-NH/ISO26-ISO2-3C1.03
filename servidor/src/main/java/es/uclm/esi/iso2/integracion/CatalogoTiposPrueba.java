package es.uclm.esi.iso2.integracion;

import java.util.Optional;

/**
 * Consulta local de metadatos autorizados sobre datos previamente disponibles.
 * La consulta se ejecuta con los monitores de citación y realizaciones adquiridos.
 * El proveedor debe evitar operaciones de red, E/S y bloqueos incompatibles con
 * el orden de coordinación de esos almacenes.
 */
@FunctionalInterface
public interface CatalogoTiposPrueba {
    /** Devuelve un Optional no nulo, vacío si el código carece de metadatos. */
    Optional<TipoPruebaCatalogo> buscarPorCodigo(String codigoTipoPrueba);
}

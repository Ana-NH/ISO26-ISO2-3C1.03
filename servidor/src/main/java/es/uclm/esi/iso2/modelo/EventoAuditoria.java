package es.uclm.esi.iso2.modelo;

import java.util.Objects;

/** Hecho publicado, identificado por su secuencia de anexado. */
public record EventoAuditoria(long secuencia, HechoAuditoria hecho) {

    public EventoAuditoria {
        if (secuencia <= 0) {
            throw new IllegalArgumentException("La secuencia debe ser positiva.");
        }
        Objects.requireNonNull(hecho);
    }
}

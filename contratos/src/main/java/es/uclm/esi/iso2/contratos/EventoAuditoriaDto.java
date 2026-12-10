package es.uclm.esi.iso2.contratos;

import java.time.Instant;
import java.util.Objects;

public record EventoAuditoriaDto(
        long secuencia,
        Instant instante,
        OperacionAuditoria operacion,
        OrigenAuditoria origen,
        String idActor,
        Rol rolActor,
        TipoObjetoAuditoria tipoObjeto,
        String idObjeto,
        String idRelacionado,
        ResultadoAuditoria resultado,
        CertezaEfectoAuditoria certeza,
        MotivoAuditoria motivo) {

    public EventoAuditoriaDto {
        if (secuencia <= 0) {
            throw new IllegalArgumentException("La secuencia debe ser positiva.");
        }
        Objects.requireNonNull(instante);
        Objects.requireNonNull(operacion);
        Objects.requireNonNull(origen);
        Objects.requireNonNull(tipoObjeto);
        Objects.requireNonNull(resultado);
        Objects.requireNonNull(certeza);
        if (origen == OrigenAuditoria.USUARIO) {
            Objects.requireNonNull(idActor);
            Objects.requireNonNull(rolActor);
        } else if (idActor != null || rolActor != null) {
            throw new IllegalArgumentException("El origen no admite datos de un usuario.");
        }
    }
}

package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public final class ErrorAuditoria extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final CodigoErrorAuditoria codigo;

    public ErrorAuditoria(CodigoErrorAuditoria codigo) {
        super(Objects.requireNonNull(codigo).name(), null);
        this.codigo = codigo;
    }

    public CodigoErrorAuditoria codigo() {
        return codigo;
    }
}

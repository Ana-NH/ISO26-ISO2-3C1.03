package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public final class ErrorAccesoCitas extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final CodigoErrorAccesoCitas codigo;

    public ErrorAccesoCitas(CodigoErrorAccesoCitas codigo) {
        super(Objects.requireNonNull(codigo).name(), null);
        this.codigo = codigo;
    }

    public CodigoErrorAccesoCitas codigo() {
        return codigo;
    }
}

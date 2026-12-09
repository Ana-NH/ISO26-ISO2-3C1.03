package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public final class ErrorRolesPermisos extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final CodigoErrorRolesPermisos codigo;

    public ErrorRolesPermisos(CodigoErrorRolesPermisos codigo) {
        super(Objects.requireNonNull(codigo).name(), null);
        this.codigo = codigo;
    }

    public CodigoErrorRolesPermisos codigo() {
        return codigo;
    }
}

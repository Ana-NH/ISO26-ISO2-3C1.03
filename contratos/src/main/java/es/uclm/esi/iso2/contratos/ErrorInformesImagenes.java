package es.uclm.esi.iso2.contratos;

public final class ErrorInformesImagenes extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final CodigoErrorInformesImagenes codigo;

    public ErrorInformesImagenes(CodigoErrorInformesImagenes codigo) {
        super(switch (codigo) {
            case ACCESO_DENEGADO -> "Acceso denegado.";
            case ENTRADA_INVALIDA -> "Entrada inválida.";
            case CONFLICTO -> "La operación es incompatible con un registro existente.";
            case LIMITE_SUPERADO -> "Se ha superado un límite de la operación.";
            case ORIGEN_NO_DISPONIBLE -> "El origen de la imagen no está disponible.";
            case FALLO_PERSISTENCIA -> "No se pudo completar la operación.";
        });
        this.codigo = codigo;
    }

    public CodigoErrorInformesImagenes codigo() { return codigo; }
}

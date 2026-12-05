package es.uclm.esi.iso2.contratos;

/** La referencia es una credencial de sesión. El rol se devuelve para presentación. */
public record SesionAutenticadaDto(String referencia, Rol rol) {

    @Override
    public String toString() {
        return "SesionAutenticadaDto[rol=" + rol + "]";
    }
}

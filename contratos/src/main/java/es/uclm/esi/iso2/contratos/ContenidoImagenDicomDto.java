package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public final class ContenidoImagenDicomDto {
    private final ImagenMedicaDto imagen;
    private final byte[] contenido;

    public ContenidoImagenDicomDto(ImagenMedicaDto imagen, byte[] contenido) {
        this.imagen = Objects.requireNonNull(imagen);
        this.contenido = contenido.clone();
    }

    public ImagenMedicaDto imagen() { return imagen; }
    public String tipoMedio() { return "application/dicom"; }
    public byte[] contenido() { return contenido.clone(); }
}

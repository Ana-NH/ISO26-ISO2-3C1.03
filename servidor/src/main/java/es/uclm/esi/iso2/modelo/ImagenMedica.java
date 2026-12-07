package es.uclm.esi.iso2.modelo;

import java.time.Instant;
import java.util.Arrays;

public final class ImagenMedica {
    private final String id;
    private final String idPrueba;
    private final String autor;
    private final Instant fecha;
    private final String uid;
    private final String huella;
    private final byte[] contenido;

    public ImagenMedica(String id, String idPrueba, String autor, Instant fecha, String uid,
            String huella, byte[] contenido) {
        this.id = id;
        this.idPrueba = idPrueba;
        this.autor = autor;
        this.fecha = fecha;
        this.uid = uid;
        this.huella = huella;
        this.contenido = contenido.clone();
    }

    public String id() { return id; }
    public String idPrueba() { return idPrueba; }
    public String autor() { return autor; }
    public Instant fecha() { return fecha; }
    public String uid() { return uid; }
    public long tamano() { return contenido.length; }
    public byte[] contenido() { return contenido.clone(); }

    public boolean mismoContenido(ImagenMedica otra) {
        return huella.equals(otra.huella) && Arrays.equals(contenido, otra.contenido);
    }
}

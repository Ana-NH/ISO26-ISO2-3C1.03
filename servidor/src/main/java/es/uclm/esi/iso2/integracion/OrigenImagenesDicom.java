package es.uclm.esi.iso2.integracion;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/** Proveedor sintético. El catálogo del servidor selecciona las referencias que puede abrir. */
@FunctionalInterface
public interface OrigenImagenesDicom {
    Entrada abrir(String referencia) throws IOException;

    record Entrada(String proveedor, InputStream contenido) implements AutoCloseable {
        public Entrada {
            Objects.requireNonNull(proveedor);
            Objects.requireNonNull(contenido);
        }

        @Override public void close() throws IOException { contenido.close(); }
        @Override public String toString() { return "EntradaDicom"; }
    }
}

package es.uclm.esi.iso2.integracion;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Asocia una referencia de un proveedor fijo a una realización y a sus atributos sintéticos esperados. */
public final class CatalogoImagenesSinteticas {
    private static final Pattern REFERENCIA = Pattern.compile("[A-Za-z0-9_-]{1,128}");
    private final Map<String, Vinculo> vinculos;

    public CatalogoImagenesSinteticas(Map<String, Vinculo> vinculos) {
        this.vinculos = new ConcurrentHashMap<>();
        vinculos.forEach(this::registrar);
    }

    /** Aprovisionamiento interno de fixtures después de que CU10 emita el id de realización. */
    public void registrar(String referencia, Vinculo vinculo) {
        if (!referenciaValida(referencia) || vinculos.putIfAbsent(referencia, vinculo) != null) {
            throw new IllegalArgumentException("Referencia sintética inválida o ya configurada.");
        }
    }

    public static boolean referenciaValida(String referencia) {
        return referencia != null && referencia.length() <= 128 && REFERENCIA.matcher(referencia).matches();
    }

    public Optional<Vinculo> buscar(String idPrueba, String referencia) {
        return Optional.ofNullable(vinculos.get(referencia)).filter(v -> v.idPrueba().equals(idPrueba));
    }

    public record Vinculo(String idPrueba, String proveedor, String pacienteSintetico, String estudioUid,
            String serieUid, String instanciaUid) {
        public Vinculo {
            Objects.requireNonNull(idPrueba);
            Objects.requireNonNull(proveedor);
            Objects.requireNonNull(pacienteSintetico);
            Objects.requireNonNull(estudioUid);
            Objects.requireNonNull(serieUid);
            Objects.requireNonNull(instanciaUid);
        }

        @Override public String toString() { return "VinculoDicomSintetico"; }
    }
}

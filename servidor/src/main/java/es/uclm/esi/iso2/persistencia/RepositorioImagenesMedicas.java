package es.uclm.esi.iso2.persistencia;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.modelo.ImagenMedica;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.*;

public class RepositorioImagenesMedicas {
    public static final int MAX_BYTES_OBJETO = 8 * 1024 * 1024;
    private static final long MAX_BYTES_TOTAL = 64L * 1024 * 1024;
    private static final int MAX_IMAGENES = 16;
    private static final int MAX_REFERENCIAS = 32;

    private record Entrada(ImagenMedica imagen, Set<String> referencias) { }

    // Una sola publicación modifica simultáneamente los metadatos, los bytes y sus referencias.
    private final Map<String, Entrada> porUid = new HashMap<>();

    public synchronized Optional<ImagenMedica> buscarPorReferencia(String idPrueba, String referencia) {
        return porUid.values().stream().filter(e -> e.imagen().idPrueba().equals(idPrueba))
                .filter(e -> e.referencias().contains(referencia)).map(Entrada::imagen).findFirst();
    }

    public synchronized List<ImagenMedica> listar(String idPrueba) {
        return porUid.values().stream().map(Entrada::imagen).filter(i -> i.idPrueba().equals(idPrueba))
                .sorted(Comparator.comparing(ImagenMedica::fecha).thenComparing(ImagenMedica::id)).toList();
    }

    public synchronized Optional<ImagenMedica> buscar(String idPrueba, String idImagen) {
        return porUid.values().stream().map(Entrada::imagen)
                .filter(i -> i.idPrueba().equals(idPrueba) && i.id().equals(idImagen)).findFirst();
    }

    public final synchronized ImagenMedica publicar(ImagenMedica candidata, String referencia) {
        var previaPorReferencia = buscarPorReferencia(candidata.idPrueba(), referencia);
        if (previaPorReferencia.isPresent()) {
            ImagenMedica anterior = previaPorReferencia.orElseThrow();
            if (anterior.uid().equals(candidata.uid()) && anterior.mismoContenido(candidata)) {
                return anterior;
            }
            throw new ErrorInformesImagenes(CONFLICTO);
        }

        Entrada anterior = porUid.get(candidata.uid());
        if (anterior != null && !anterior.imagen().idPrueba().equals(candidata.idPrueba())) {
            throw new ErrorInformesImagenes(ACCESO_DENEGADO);
        }
        if (anterior != null && !anterior.imagen().mismoContenido(candidata)) {
            throw new ErrorInformesImagenes(CONFLICTO);
        }
        long referencias = porUid.values().stream().filter(e -> e.imagen().idPrueba().equals(candidata.idPrueba()))
                .mapToLong(e -> e.referencias().size()).sum();
        if (referencias >= MAX_REFERENCIAS) {
            throw new ErrorInformesImagenes(LIMITE_SUPERADO);
        }
        Entrada nueva = anterior == null ? crearEntrada(candidata, referencia) : agregarAlias(anterior, referencia);
        antesDePublicar();
        porUid.put(candidata.uid(), nueva);
        return nueva.imagen();
    }

    private Entrada crearEntrada(ImagenMedica candidata, String referencia) {
        long total = porUid.values().stream().mapToLong(e -> e.imagen().tamano()).sum();
        if (candidata.tamano() > MAX_BYTES_OBJETO || candidata.tamano() > MAX_BYTES_TOTAL - total
                || listar(candidata.idPrueba()).size() >= MAX_IMAGENES) {
            throw new ErrorInformesImagenes(LIMITE_SUPERADO);
        }
        if (porUid.values().stream().anyMatch(e -> e.imagen().id().equals(candidata.id()))) {
            throw new ErrorInformesImagenes(FALLO_PERSISTENCIA);
        }
        return new Entrada(candidata, Set.of(referencia));
    }

    private static Entrada agregarAlias(Entrada anterior, String referencia) {
        var referencias = new HashSet<>(anterior.referencias());
        referencias.add(referencia);
        return new Entrada(anterior.imagen(), Set.copyOf(referencias));
    }

    protected void antesDePublicar() { }
}

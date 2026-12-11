package es.uclm.esi.iso2.servicio;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;

/** Construye los enlaces ejecutables del ensamblaje antes de exponer sus contratos. */
final class DespachoProtegido {
    private final Set<RutaProtegida> registradas = EnumSet.noneOf(RutaProtegida.class);
    private Set<RutaProtegida> cobertura;

    <A, R> Enlace<A, R> vincular(RutaProtegida ruta, Operacion<A, R> operacion) {
        Objects.requireNonNull(operacion);
        if (cobertura != null || !registradas.add(ruta)) {
            throw new IllegalStateException("El despacho está cerrado o la ruta ya está vinculada.");
        }
        return new Enlace<>((referencia, argumento) -> operacion.ejecutar(referencia, ruta, argumento));
    }

    void cerrar() {
        cobertura = Set.copyOf(registradas);
    }

    Set<RutaProtegida> cobertura() {
        return Objects.requireNonNull(cobertura, "El despacho todavía no está cerrado.");
    }

    @FunctionalInterface
    interface Operacion<A, R> {
        R ejecutar(String referencia, RutaProtegida ruta, A argumento);
    }

    static final class Enlace<A, R> {
        private final BiFunction<String, A, R> ejecutar;

        private Enlace(BiFunction<String, A, R> ejecutar) {
            this.ejecutar = ejecutar;
        }

        R ejecutar(String referencia, A argumento) {
            return ejecutar.apply(referencia, argumento);
        }
    }
}

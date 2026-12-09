package es.uclm.esi.iso2.servicio;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import es.uclm.esi.iso2.servicio.InstantaneaSeguridad.Sesion;

/** Único punto de publicación del conjunto de privilegios y sesiones protegidas. */
final class EstadoSeguridadEnMemoria {
    private final Object monitor = new Object();
    private InstantaneaSeguridad vigente;

    EstadoSeguridadEnMemoria(InstantaneaPrivilegios inicial) {
        vigente = new InstantaneaSeguridad(inicial, Map.of());
    }

    <T> T operarSesiones(Function<InstantaneaSeguridad, PlanSesiones<T>> preparar) {
        synchronized (monitor) {
            var plan = preparar.apply(vigente);
            if (plan.sesiones() != null) {
                publicar(new InstantaneaSeguridad(vigente.privilegios(), plan.sesiones()));
            }
            return plan.resultado();
        }
    }

    <T> T cambiarPrivilegios(Function<InstantaneaSeguridad, PlanCambio<T>> preparar) {
        synchronized (monitor) {
            var plan = preparar.apply(vigente);
            if (plan.candidata() != null) {
                publicar(plan.candidata());
            }
            return plan.resultado();
        }
    }

    private void publicar(InstantaneaSeguridad candidata) {
        vigente = candidata;
    }

    record PlanSesiones<T>(Map<String, Sesion> sesiones, T resultado) {
        PlanSesiones {
            Objects.requireNonNull(resultado);
            if (sesiones != null) {
                sesiones = Map.copyOf(sesiones);
            }
        }

        static <T> PlanSesiones<T> sinCambios(T resultado) {
            return new PlanSesiones<>(null, resultado);
        }
    }

    record PlanCambio<T>(InstantaneaSeguridad candidata, T resultado) {
        PlanCambio {
            Objects.requireNonNull(resultado);
        }

        static <T> PlanCambio<T> sinCambios(T resultado) {
            return new PlanCambio<>(null, resultado);
        }
    }
}

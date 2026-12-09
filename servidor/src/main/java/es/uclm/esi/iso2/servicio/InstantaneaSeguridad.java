package es.uclm.esi.iso2.servicio;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

record InstantaneaSeguridad(InstantaneaPrivilegios privilegios, Map<String, Sesion> sesiones) {
    InstantaneaSeguridad {
        Objects.requireNonNull(privilegios);
        sesiones = Map.copyOf(sesiones);
    }

    record Sesion(PrincipalAutenticado principal, Instant creada, Instant ultimaActividad,
            long creadaNanos, long ultimaActividadNanos) {
        Sesion {
            Objects.requireNonNull(principal);
            Objects.requireNonNull(creada);
            Objects.requireNonNull(ultimaActividad);
        }

        Sesion renovar(Instant ahora, long ahoraNanos) {
            return new Sesion(principal, creada, ahora, creadaNanos, ahoraNanos);
        }
    }
}

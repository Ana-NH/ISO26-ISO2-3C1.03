package es.uclm.esi.iso2.cliente.modelo;

import java.util.Objects;
import java.util.Optional;

/** Mensaje visible en la entrada activa de CU07, gestionado en el EDT. */
public final class EstadoSeguimientoPeriodico {

    public enum TipoMensaje {
        INFORMACION,
        CONFIRMACION,
        VALIDACION,
        ERROR,
        RESULTADO_INCIERTO
    }

    public record Mensaje(String texto, TipoMensaje tipo) {
        public Mensaje {
            Objects.requireNonNull(texto);
            Objects.requireNonNull(tipo);
        }
    }

    private Mensaje mensaje;

    public Optional<Mensaje> mensaje() {
        return Optional.ofNullable(mensaje);
    }

    public void mostrarMensaje(String texto, TipoMensaje tipo) {
        mensaje = new Mensaje(texto, tipo);
    }

    public void limpiar() {
        mensaje = null;
    }
}

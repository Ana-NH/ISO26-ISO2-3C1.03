
package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import es.uclm.esi.iso2.EncuestaSatisfaccion;

/** Repositorio en memoria de las encuestas de satisfacción. */
public final class RepositorioEncuestasEnMemoria
        implements RepositorioEncuestas {

    private final Map<String, EncuestaSatisfaccion> encuestas =
            new LinkedHashMap<>();

    private long siguienteNumero = 1;

    @Override
    public synchronized String siguienteIdentificador() {
        String identificador;

        do {
            identificador = String.format(
                    Locale.ROOT, "ENC-%03d", siguienteNumero++);
        } while (encuestas.containsKey(identificador));

        return identificador;
    }

    @Override
    public synchronized EncuestaSatisfaccion guardar(
            EncuestaSatisfaccion encuesta) {

        if (encuesta == null) {
            throw new IllegalArgumentException(
                    "La encuesta no puede ser nula.");
        }

        String identificador = encuesta.getIdEncuesta();

        if (encuestas.containsKey(identificador)) {
            throw new IllegalArgumentException(
                    "El identificador de la encuesta ya existe.");
        }

        EncuestaSatisfaccion almacenada = copiar(encuesta);
        encuestas.put(identificador, almacenada);

        return almacenada;
    }

    @Override
    public synchronized List<EncuestaSatisfaccion> consultarPorPaciente(
            String dniPaciente) {

        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException(
                    "El DNI del paciente es obligatorio.");
        }

        return encuestas.values().stream()
                .filter(encuesta -> encuesta.getDniPaciente()
                        .equals(dniPaciente))
                .toList();
    }

    private static EncuestaSatisfaccion copiar(
            EncuestaSatisfaccion original) {

        return new EncuestaSatisfaccion(
                original.getIdEncuesta(),
                original.getDniPaciente(),
                original.getPuntuacion(),
                original.getComentario(),
                original.getFechaEnvio());
    }
}

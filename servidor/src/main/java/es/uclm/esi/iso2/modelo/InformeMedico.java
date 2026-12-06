package es.uclm.esi.iso2.modelo;

import java.time.Instant;

import es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;

public record InformeMedico(String id, String idPrueba, String autor, Instant fecha,
        String hallazgos, String conclusiones) {
    public InformeMedico {
        hallazgos = normalizar(hallazgos);
        conclusiones = normalizar(conclusiones);
    }

    public boolean equivale(InformeMedico otro) {
        return autor.equals(otro.autor) && hallazgos.equals(otro.hallazgos)
                && conclusiones.equals(otro.conclusiones);
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ENTRADA_INVALIDA);
        }
        int inicio = 0;
        int fin = texto.length();
        while (inicio < fin && Character.isWhitespace(texto.codePointAt(inicio))) {
            inicio += Character.charCount(texto.codePointAt(inicio));
        }
        while (fin > inicio && Character.isWhitespace(texto.codePointBefore(fin))) {
            fin -= Character.charCount(texto.codePointBefore(fin));
        }
        if (inicio == fin) {
            throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ENTRADA_INVALIDA);
        }
        var resultado = new StringBuilder(Math.min(fin - inicio, 4096));
        int puntos = 0;
        for (int i = inicio; i < fin;) {
            int punto = texto.codePointAt(i);
            i += Character.charCount(punto);
            if (++puntos > 4096 || (punto >= Character.MIN_SURROGATE && punto <= Character.MAX_SURROGATE)) {
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ENTRADA_INVALIDA);
            }
            if (punto == '\r') {
                if (i < fin && texto.charAt(i) == '\n') {
                    i++;
                }
                punto = '\n';
            }
            resultado.appendCodePoint(punto);
        }
        return resultado.toString();
    }

    @Override public String toString() { return "InformeMedico"; }
}

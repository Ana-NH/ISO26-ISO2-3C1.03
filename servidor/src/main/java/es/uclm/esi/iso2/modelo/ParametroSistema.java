package es.uclm.esi.iso2.modelo;

import java.util.Objects;

/**
 * Clase de dominio que representa un parámetro de configuración del sistema SESCAM.
 * Controla aspectos como políticas de citación, prioridades, protocolos u horarios.
 */
public class ParametroSistema {

    private final String clave;
    private String valor;
    private String descripcion;
    private String categoria;

    /**
     * Constructor con validación de parámetros obligatorios.
     *
     * @param clave Identificador único del parámetro (inmutable).
     * @param valor Valor configurado para el parámetro.
     * @param descripcion Breve explicación de la utilidad del parámetro.
     * @param categoria Categoría del parámetro (ej. "POLITICA_CITACION", "PRIORIDAD").
     */
    public ParametroSistema(String clave, String valor, String descripcion, String categoria) {
        if (clave == null || clave.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave del parámetro no puede ser nula ni vacía.");
        }
        if (valor == null) {
            throw new IllegalArgumentException("El valor del parámetro no puede ser nulo.");
        }
        if (categoria == null || categoria.trim().isEmpty()) {
            throw new IllegalArgumentException("La categoría del parámetro no puede ser nula ni vacía.");
        }
        this.clave = clave.trim();
        this.valor = valor;
        this.descripcion = descripcion;
        this.categoria = categoria.trim();
    }

    public String getClave() {
        return clave;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) {
        if (valor == null) {
            throw new IllegalArgumentException("El valor del parámetro no puede ser nulo.");
        }
        this.valor = valor;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        if (categoria == null || categoria.trim().isEmpty()) {
            throw new IllegalArgumentException("La categoría del parámetro no puede ser nula ni vacía.");
        }
        this.categoria = categoria.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ParametroSistema that)) {
            return false;
        }
        return Objects.equals(clave, that.clave);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clave);
    }
}
package es.uclm.esi.iso2;

/**
 * Clase de dominio que representa un parámetro de configuración del sistema SESCAM.
 * Controla aspectos como políticas de citación, prioridades, protocolos u horarios.
 */
public class ParametroSistema {
    private String clave;
    private String valor;
    private String descripcion;
    private String categoria; // Ej: "POLITICA_CITACION", "PRIORIDAD", "PROTOCOLO", "HORARIO"

    /**
     * Constructor con validación de parámetros obligatorios.
     */
    public ParametroSistema(String clave, String valor, String descripcion, String categoria) {
        if (clave == null || clave.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave del parámetro no puede ser nula ni vacía.");
        }
        if (valor == null) {
            throw new IllegalArgumentException("El valor del parámetro no puede ser nulo.");
        }
        this.clave = clave;
        this.valor = valor;
        this.descripcion = descripcion;
        this.categoria = categoria;
    }

    // Getters y Setters
    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave no puede ser vacía.");
        }
        this.clave = clave;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) {
        if (valor == null) {
            throw new IllegalArgumentException("El valor no puede ser nulo.");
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
        this.categoria = categoria;
    }
}

package es.uclm.esi.iso2.modelo;

import java.util.Objects;

public class ConfiguracionIntegracion {

    private final String idIntegracion;
    private final TipoSistemaHospitalario tipoSistema;
    private final EstandarInteroperabilidad estandar;
    private final String endpointUrl;
    private volatile EstadoIntegracion estado;

    public ConfiguracionIntegracion(
            String idIntegracion,
            TipoSistemaHospitalario tipoSistema,
            EstandarInteroperabilidad estandar,
            String endpointUrl) {
        this.idIntegracion = validarTexto(idIntegracion, "El identificador de integración");
        this.tipoSistema = Objects.requireNonNull(tipoSistema, "El tipo de sistema no puede ser nulo");
        this.estandar = Objects.requireNonNull(estandar, "El estándar no puede ser nulo");
        this.endpointUrl = validarTexto(endpointUrl, "La URL del endpoint");
        this.estado = EstadoIntegracion.PENDIENTE;
    }

    public String getIdIntegracion() {
        return idIntegracion;
    }

    public TipoSistemaHospitalario getTipoSistema() {
        return tipoSistema;
    }

    public EstandarInteroperabilidad getEstandar() {
        return estandar;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public EstadoIntegracion getEstado() {
        return estado;
    }

    public void setEstado(EstadoIntegracion estado) {
        this.estado = Objects.requireNonNull(estado, "El estado no puede ser nulo");
    }

    private static String validarTexto(String valor, String nombre) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(nombre + " no puede ser nulo ni estar en blanco");
        }
        return valor;
    }
}

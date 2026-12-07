package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.NotificacionDto;

/** Estado de presentación de la tarjeta de notificaciones. */
public final class EstadoNotificacionesPaciente {

    private List<NotificacionDto> avisos = List.of();
    private boolean soloPendientes;
    private String idSeleccionado;

    public void actualizarAvisos(List<NotificacionDto> avisos) {
        this.avisos = List.copyOf(avisos);
        idSeleccionado = null;
    }

    public boolean soloPendientes() {
        return soloPendientes;
    }

    public void establecerSoloPendientes(boolean soloPendientes) {
        this.soloPendientes = soloPendientes;
    }

    public void seleccionar(String id) {
        idSeleccionado = id;
    }

    public Optional<NotificacionDto> seleccionada() {
        return avisos.stream().filter(aviso -> aviso.idNotificacion().equals(idSeleccionado)).findFirst();
    }

    public void limpiar() {
        avisos = List.of();
        soloPendientes = false;
        idSeleccionado = null;
    }
}

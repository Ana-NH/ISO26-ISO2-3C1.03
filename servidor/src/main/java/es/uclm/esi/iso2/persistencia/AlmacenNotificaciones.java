package es.uclm.esi.iso2.persistencia;

import java.util.List;
import java.util.function.Consumer;

import es.uclm.esi.iso2.modelo.Notificacion;

/** Acceso a los datos que utiliza el servicio de notificaciones. */
public interface AlmacenNotificaciones {

    /** Devuelve copias independientes de las notificaciones del titular o una lista vacía. */
    List<Notificacion> consultarPorPaciente(String dniPaciente);

    /**
     * Busca por titular e identificador y aplica el cambio en una sola operación atómica.
     * Devuelve true si se aplicó el cambio a una notificación propia, incluso cuando
     * su estado ya era el solicitado. Devuelve false si falta o tiene otro titular.
     * Si el cambio falla, se propaga el error y se conserva el estado anterior.
     */
    boolean actualizarPorPacienteYId(String dniPaciente, String idNotificacion, Consumer<Notificacion> cambio);
}

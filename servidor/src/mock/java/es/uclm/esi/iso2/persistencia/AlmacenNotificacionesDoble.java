package es.uclm.esi.iso2.persistencia;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.modelo.Notificacion;

/** Almacén para pruebas con copias independientes y registro de las operaciones. */
public final class AlmacenNotificacionesDoble implements AlmacenNotificaciones {

    public record Clave(String dniPaciente, String idNotificacion) {
    }

    private final Map<Clave, Notificacion> registros = new LinkedHashMap<>();
    private final List<String> consultas = new ArrayList<>();
    private final List<Clave> actualizaciones = new ArrayList<>();
    private RuntimeException falloLectura;
    private RuntimeException falloEscritura;

    public AlmacenNotificacionesDoble(List<Notificacion> avisos) {
        for (Notificacion aviso : avisos) {
            registros.put(new Clave(aviso.getDniPaciente(), aviso.getIdNotificacion()), copiar(aviso));
        }
    }

    @Override
    public synchronized List<Notificacion> consultarPorPaciente(String dniPaciente) {
        consultas.add(dniPaciente);
        if (falloLectura != null) {
            throw falloLectura;
        }
        return registros.entrySet().stream()
                .filter(entrada -> entrada.getKey().dniPaciente().equals(dniPaciente))
                .map(entrada -> copiar(entrada.getValue()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public synchronized boolean actualizarPorPacienteYId(String dniPaciente, String idNotificacion,
            Consumer<Notificacion> cambio) {
        var clave = new Clave(dniPaciente, idNotificacion);
        actualizaciones.add(clave);
        if (falloEscritura != null) {
            throw falloEscritura;
        }
        Notificacion anterior = registros.get(clave);
        if (anterior == null) {
            return false;
        }
        Notificacion modificada = copiar(anterior);
        cambio.accept(modificada);
        registros.put(clave, copiar(modificada));
        return true;
    }

    public void fallarLecturaCon(RuntimeException fallo) {
        falloLectura = fallo;
    }

    public void fallarEscrituraCon(RuntimeException fallo) {
        falloEscritura = fallo;
    }

    public List<String> consultas() {
        return List.copyOf(consultas);
    }

    public List<Clave> actualizaciones() {
        return List.copyOf(actualizaciones);
    }

    public List<Notificacion> estado() {
        return registros.values().stream().map(AlmacenNotificacionesDoble::copiar).toList();
    }

    private static Notificacion copiar(Notificacion original) {
        var copia = new Notificacion(original.getIdNotificacion(), original.getDniPaciente(), original.getTipo(),
                original.getMensaje(), original.getFechaEnvio());
        if (original.isLeida()) {
            copia.marcarComoLeida();
        }
        return copia;
    }
}

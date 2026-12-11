package es.uclm.esi.iso2.persistencia;

import java.util.ArrayList;
import java.util.List;

import es.uclm.esi.iso2.modelo.EventoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;

public final class RepositorioEventosAuditoriaEnMemoria implements RepositorioEventosAuditoria {

    private final Object monitor = new Object();
    private final List<EventoAuditoria> eventos = new ArrayList<>();
    private long ultimaSecuencia;

    public RepositorioEventosAuditoriaEnMemoria() {
    }

    @Override
    public EventoAuditoria anexar(HechoAuditoria hecho) {
        synchronized (monitor) {
            long secuencia = Math.incrementExact(ultimaSecuencia);
            EventoAuditoria evento = new EventoAuditoria(secuencia, hecho);
            eventos.add(evento);
            ultimaSecuencia = secuencia;
            return evento;
        }
    }

    @Override
    public List<EventoAuditoria> instantanea() {
        synchronized (monitor) {
            return List.copyOf(eventos);
        }
    }
}

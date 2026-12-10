package es.uclm.esi.iso2.persistencia;

import java.util.List;

import es.uclm.esi.iso2.modelo.EventoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;

public interface RepositorioEventosAuditoria {

    /** Devuelve el evento publicado como confirmación del anexado. */
    EventoAuditoria anexar(HechoAuditoria hecho);

    /** Devuelve una instantánea ordenada por secuencia. */
    List<EventoAuditoria> instantanea();
}

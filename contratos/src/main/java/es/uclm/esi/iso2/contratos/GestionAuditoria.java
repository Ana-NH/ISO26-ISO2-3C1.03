package es.uclm.esi.iso2.contratos;

import java.util.List;

public interface GestionAuditoria {

    /** Devuelve una instantánea inmutable ordenada por secuencia. */
    List<EventoAuditoriaDto> consultarEventos() throws ErrorAuditoria;
}

package es.uclm.esi.iso2.servicio;

import java.util.function.Supplier;

import es.uclm.esi.iso2.modelo.HechoAuditoria;

public sealed interface RegistradorAuditoria permits ServicioAuditoria {

    /** Prepara el hecho una vez y devuelve si su anexado quedó confirmado. */
    boolean registrar(Supplier<HechoAuditoria> preparar);
}

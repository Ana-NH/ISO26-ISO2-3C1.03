package es.uclm.esi.iso2.contratos;

/** Consulta administrativa de los datos operativos disponibles en el flujo de citación. */
public interface GestionInformesOperativos {
    InformeOperativoDto generarInforme(FiltroInformeOperativoDto filtro);
}

package es.uclm.esi.iso2.servicio;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.CodigoErrorAuditoria;
import es.uclm.esi.iso2.contratos.ErrorAuditoria;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.servicio.DespachoProtegido.Enlace;
import es.uclm.esi.iso2.servicio.PoliticaAutorizacion.DecisionAdmision;

final class GestionAuditoriaAdaptador implements GestionAuditoria {
    private final String referencia;
    private final Enlace<Void, List<EventoAuditoriaDto>> consultar;

    GestionAuditoriaAdaptador(String referencia, Enlace<Void, List<EventoAuditoriaDto>> consultar) {
        this.referencia = referencia;
        this.consultar = consultar;
    }

    @Override
    public List<EventoAuditoriaDto> consultarEventos() {
        return consultar.ejecutar(referencia, null);
    }

    static Enlace<Void, List<EventoAuditoriaDto>> vincular(DespachoProtegido despacho, ServicioSesiones sesiones,
            ServicioAuditoria auditoria, Clock relojAuditoria) {
        return despacho.vincular(RutaProtegida.CONSULTAR_AUDITORIA, (referencia, ruta, nada) ->
                consultar(referencia, ruta, sesiones, auditoria, relojAuditoria));
    }

    private static List<EventoAuditoriaDto> consultar(String referencia, RutaProtegida ruta, ServicioSesiones sesiones,
            ServicioAuditoria auditoria, Clock relojAuditoria) {
        var observada = new AtomicReference<DecisionAdmision>();
        DecisionAdmision decision;
        try {
            decision = sesiones.admitirAuditada(referencia, ruta.rol(), ruta.permisos(), observada::set);
        } catch (RuntimeException fallo) {
            registrar(auditoria, relojAuditoria, observada.get(), ResultadoAuditoria.FALLO,
                    MotivoAuditoria.FALLO_TECNICO);
            throw new ErrorAuditoria(CodigoErrorAuditoria.ADMISION_NO_DISPONIBLE);
        }
        if (!decision.admitida()) {
            registrar(auditoria, relojAuditoria, decision, ResultadoAuditoria.RECHAZO, MotivoAuditoria.ACCESO_DENEGADO);
            throw new ErrorAuditoria(CodigoErrorAuditoria.ACCESO_DENEGADO);
        }

        List<EventoAuditoriaDto> instantanea;
        try {
            instantanea = auditoria.instantanea();
        } catch (ErrorAuditoria fallo) {
            registrar(auditoria, relojAuditoria, decision, ResultadoAuditoria.FALLO,
                    MotivoAuditoria.LECTURA_NO_DISPONIBLE);
            throw fallo;
        }
        if (!registrar(auditoria, relojAuditoria, decision, ResultadoAuditoria.EXITO, null)) {
            throw new ErrorAuditoria(CodigoErrorAuditoria.REGISTRO_NO_DISPONIBLE);
        }
        return instantanea;
    }

    private static boolean registrar(ServicioAuditoria auditoria, Clock relojAuditoria, DecisionAdmision decision,
            ResultadoAuditoria resultado, MotivoAuditoria motivo) {
        return auditoria.registrar(() -> {
            var actor = decision == null ? null : decision.actorAuditoria();
            return new HechoAuditoria(relojAuditoria.instant(), OperacionAuditoria.CU19_CONSULTAR_EVENTOS,
                    actor == null ? OrigenAuditoria.DESCONOCIDO : OrigenAuditoria.USUARIO,
                    actor == null ? null : actor.idUsuario(), actor == null ? null : actor.rol(),
                    TipoObjetoAuditoria.REGISTRO_AUDITORIA, null, null, resultado, CertezaEfectoAuditoria.NO_APLICA,
                    motivo);
        });
    }
}

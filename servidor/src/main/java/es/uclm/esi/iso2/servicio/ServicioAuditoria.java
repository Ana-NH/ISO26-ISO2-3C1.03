package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import es.uclm.esi.iso2.contratos.CodigoErrorAuditoria;
import es.uclm.esi.iso2.contratos.ErrorAuditoria;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.modelo.EventoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.persistencia.RepositorioEventosAuditoria;

public final class ServicioAuditoria implements RegistradorAuditoria {

    private final RepositorioEventosAuditoria repositorio;
    private final AtomicLong fallosAnexado = new AtomicLong();
    private final AtomicLong fallosLectura = new AtomicLong();

    public ServicioAuditoria(RepositorioEventosAuditoria repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    @Override
    public boolean registrar(Supplier<HechoAuditoria> preparar) {
        try {
            HechoAuditoria hecho = Objects.requireNonNull(preparar.get());
            EventoAuditoria publicado = repositorio.anexar(hecho);
            if (publicado != null && hecho.equals(publicado.hecho())) {
                return true;
            }
        } catch (RuntimeException fallo) {
            // El diagnóstico conserva solo el contador.
        }
        fallosAnexado.incrementAndGet();
        return false;
    }

    List<EventoAuditoriaDto> instantanea() {
        try {
            return repositorio.instantanea().stream()
                    .map(ServicioAuditoria::proyectar)
                    .toList();
        } catch (RuntimeException fallo) {
            fallosLectura.incrementAndGet();
            throw new ErrorAuditoria(CodigoErrorAuditoria.LECTURA_NO_DISPONIBLE);
        }
    }

    EstadoAuditoria estado() {
        return new EstadoAuditoria(fallosAnexado.get(), fallosLectura.get());
    }

    private static EventoAuditoriaDto proyectar(EventoAuditoria evento) {
        HechoAuditoria hecho = evento.hecho();
        return new EventoAuditoriaDto(evento.secuencia(), hecho.instante(), hecho.operacion(), hecho.origen(),
                hecho.idActor(), hecho.rolActor(), hecho.tipoObjeto(), hecho.idObjeto(), hecho.idRelacionado(),
                hecho.resultado(), hecho.certeza(), hecho.motivo());
    }
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ProveedorSSO;

final class MontajeAuditoriaCu19 {
    static final Duration INACTIVIDAD = Duration.ofSeconds(10);
    static final Duration VIDA = Duration.ofSeconds(30);
    final Registro registro = new Registro();
    final Reloj relojAuditoria = new Reloj();
    final Reloj relojSesion = new Reloj();
    final AtomicLong nanos = new AtomicLong();
    final ServicioAuditoria auditoria = new ServicioAuditoria(registro);
    final EstadoSeguridadEnMemoria estado;
    final ServicioSesiones sesiones;
    final ServicioRolesPermisos roles;
    final CitasPacienteProtegida.Operaciones citas;
    final DespachoProtegido.Enlace<Void, List<EventoAuditoriaDto>> consulta;
    LongSupplier monotono = nanos::get;

    MontajeAuditoriaCu19(boolean permiso, boolean auditarSesiones, GestionCitasPaciente dominio) {
        this(permiso, auditarSesiones, dominio, proveedor());
    }

    MontajeAuditoriaCu19(boolean permiso, boolean auditarSesiones, GestionCitasPaciente dominio, ProveedorSSO sso) {
        this(permiso, auditarSesiones, dominio, sso, MontajeCu18.semilla());
    }

    MontajeAuditoriaCu19(boolean permiso, boolean auditarSesiones, GestionCitasPaciente dominio, ProveedorSSO sso,
            SemillaSeguridad semilla) {
        var repositorio = new RepositorioPrivilegiosEnMemoria();
        var inicial = repositorio.inicial(semilla);
        if (!permiso) {
            var permisos = EnumSet.copyOf(inicial.perfil(Rol.ADMINISTRADOR).permisos());
            permisos.remove(PermisoFuncional.CU19_AUDITAR_ACCESOS);
            inicial = repositorio.prepararPerfil(inicial, new PerfilPermisosRol(Rol.ADMINISTRADOR, permisos, 0));
        }
        estado = new EstadoSeguridadEnMemoria(inicial);
        var autenticacion = new AutenticacionSSOService(sso);
        sesiones = auditarSesiones
                ? new ServicioSesiones(estado, autenticacion, relojSesion, () -> monotono.getAsLong(),
                        new SecureRandom(), INACTIVIDAD, VIDA, auditoria, relojAuditoria)
                : new ServicioSesiones(estado, autenticacion, relojSesion, () -> monotono.getAsLong(),
                        new SecureRandom(), INACTIVIDAD, VIDA);
        var despacho = new DespachoProtegido();
        roles = new ServicioRolesPermisos(estado, repositorio, sesiones, despacho, auditoria, relojAuditoria);
        citas = new CitasPacienteProtegida.Operaciones(dominio, sesiones, despacho, auditoria, relojAuditoria);
        consulta = GestionAuditoriaAdaptador.vincular(despacho, sesiones, auditoria, relojAuditoria);
        despacho.cerrar();
    }

    static ProveedorSSO proveedor() {
        return (login, clave) -> !CLAVE.equals(clave) ? null : switch (login) {
            case "a01", "a02" -> Rol.ADMINISTRADOR;
            case "p01", "p02" -> Rol.PACIENTE;
            case "m01" -> Rol.MEDICO;
            case "t01" -> Rol.ADMINISTRATIVO;
            default -> null;
        };
    }

    GestionAuditoria consulta(String ref) { return new GestionAuditoriaAdaptador(ref, consulta); }
    GestionRolesPermisos roles(String ref) { return new GestionRolesPermisosAdaptador(roles, ref); }
    CitasPaciente citas(String ref) { return new CitasPacienteProtegida(citas, ref); }
    String abrir(String login) { return ApoyoAuditoriaCu19.abrir(sesiones, login); }
    InstantaneaSeguridad observar() { return estado.operarSesiones(EstadoSeguridadEnMemoria.PlanSesiones::sinCambios); }

    void invalidarIdentidad(int cuenta) {
        estado.cambiarPrivilegios(actual -> {
            var anterior = actual.privilegios();
            var usuarios = new HashMap<>(anterior.porId());
            usuarios.remove(id(cuenta));
            var candidata = new InstantaneaPrivilegios(usuarios, anterior.idPorLogin(), anterior.perfiles());
            return new EstadoSeguridadEnMemoria.PlanCambio<>(new InstantaneaSeguridad(candidata, actual.sesiones()), true);
        });
    }
}

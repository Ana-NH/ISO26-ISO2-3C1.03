package es.uclm.esi.iso2.servicio;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.LongSupplier;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ProveedorSSO;

/** Ensamblaje de CU00, CU18 y del piloto CU01 con un único estado protegido. */
public final class ComposicionSeguridad {
    private final GestionSesiones accesoSesiones;
    private final ServicioRolesPermisos roles;
    private final CitasPacienteProtegida.Operaciones citas;
    private final DespachoProtegido.Enlace<Void, List<EventoAuditoriaDto>> consultaAuditoria;

    public static ComposicionSeguridad enMemoria(
            ProveedorSSO proveedor, SemillaSeguridad semilla, GestionCitasPaciente servicioCitas) {
        return ensamblar(proveedor, semilla, servicioCitas, null, null, ServicioSesiones::new,
                (composicion, sesiones) -> composicion);
    }

    public static <T> T ensamblarConAuditoria(ProveedorSSO proveedor, SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas, ServicioAuditoria auditoria, Clock relojAuditoria,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {
        return ensamblarConAuditoria(proveedor, semilla, servicioCitas, auditoria, relojAuditoria,
                Clock.systemUTC(), System::nanoTime, completar);
    }

    static <T> T ensamblarConAuditoria(ProveedorSSO proveedor, SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas, ServicioAuditoria auditoria, Clock relojAuditoria,
            Clock relojSesiones, LongSupplier nanoTiempo, BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {
        Objects.requireNonNull(auditoria);
        Objects.requireNonNull(relojAuditoria);
        return ensamblar(proveedor, semilla, servicioCitas, auditoria, relojAuditoria,
                (autenticacion, estado) -> new ServicioSesiones(estado, autenticacion, relojSesiones, nanoTiempo,
                        new SecureRandom(), Duration.ofMinutes(30), Duration.ofHours(8), auditoria, relojAuditoria),
                completar);
    }

    private static <T> T ensamblar(ProveedorSSO proveedor, SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas, ServicioAuditoria auditoria, Clock relojAuditoria,
            BiFunction<AutenticacionSSO, EstadoSeguridadEnMemoria, ServicioSesiones> crearSesiones,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {
        Objects.requireNonNull(completar);
        var autenticacion = new AutenticacionSSOService(proveedor);
        var repositorio = new RepositorioPrivilegiosEnMemoria();
        var estado = new EstadoSeguridadEnMemoria(repositorio.inicial(Objects.requireNonNull(semilla)));
        var sesiones = crearSesiones.apply(autenticacion, estado);
        var despacho = new DespachoProtegido();
        var roles = new ServicioRolesPermisos(estado, repositorio, sesiones, despacho, auditoria, relojAuditoria);
        var citas = new CitasPacienteProtegida.Operaciones(Objects.requireNonNull(servicioCitas), sesiones, despacho,
                auditoria, relojAuditoria);
        var consulta = auditoria == null ? null
                : GestionAuditoriaAdaptador.vincular(despacho, sesiones, auditoria, relojAuditoria);
        despacho.cerrar();
        return completar.apply(new ComposicionSeguridad(sesiones, roles, citas, consulta), sesiones);
    }

    private ComposicionSeguridad(ServicioSesiones sesiones, ServicioRolesPermisos roles,
            CitasPacienteProtegida.Operaciones citas,
            DespachoProtegido.Enlace<Void, List<EventoAuditoriaDto>> consultaAuditoria) {
        this.roles = roles;
        this.citas = citas;
        this.consultaAuditoria = consultaAuditoria;
        // La vista de apertura/cierre no entrega el registro a los ensamblajes históricos.
        this.accesoSesiones = new GestionSesiones() {
            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
                return sesiones.abrirSesion(dni, contrasena);
            }

            @Override
            public void cerrarSesion(String referencia) {
                sesiones.cerrarSesion(referencia);
            }
        };
    }

    public GestionSesiones sesiones() {
        return accesoSesiones;
    }

    public GestionRolesPermisos rolesPermisos(String referencia) {
        return new GestionRolesPermisosAdaptador(roles, referencia);
    }

    public CitasPaciente citasPaciente(String referencia) {
        return new CitasPacienteProtegida(citas, referencia);
    }

    public GestionAuditoria auditoria(String referencia) {
        if (consultaAuditoria == null) {
            throw new IllegalStateException("El montaje no tiene habilitada la consulta de auditoría.");
        }
        return new GestionAuditoriaAdaptador(referencia, consultaAuditoria);
    }
}

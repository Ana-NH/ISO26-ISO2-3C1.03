package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU16_GENERAR_INFORMES;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU21_GENERAR_ESTADISTICAS_GLOBALES;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.LongSupplier;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.controlador.GestionEstadisticasGlobalesAdaptador;
import es.uclm.esi.iso2.controlador.GestionInformesOperativosAdaptador;
import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Informe;

/** Ensamblaje de los casos de uso con un único estado protegido. */
public final class ComposicionSeguridad {

    private final GestionSesiones accesoSesiones;
    private final ServicioRolesPermisos roles;
    private final CitasPacienteProtegida.Operaciones citas;

    private final DespachoProtegido.Enlace<Void, List<EventoAuditoriaDto>>
            consultaAuditoria;

    private final DespachoProtegido.Enlace<Void, Informe>
            consultaInformesOperativos;

    private final DespachoProtegido.Enlace<Void, EstadisticasGlobalesDto>
            consultaEstadisticasGlobales;

    public static ComposicionSeguridad enMemoria(
            ProveedorSSO proveedor,
            SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas) {

        return ensamblar(
                proveedor, semilla, servicioCitas,
                null, null, null, null,
                ServicioSesiones::new,
                (composicion, sesiones) -> composicion);
    }

    public static <T> T ensamblarConInformesOperativos(
            ProveedorSSO proveedor,
            SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas,
            ServicioInformesOperativos informesOperativos,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {

        return ensamblar(
                proveedor, semilla, servicioCitas,
                null, null,
                Objects.requireNonNull(informesOperativos),
                null,
                ServicioSesiones::new,
                completar);
    }

    public static <T> T ensamblarConEstadisticasGlobales(
            ProveedorSSO proveedor,
            SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas,
            ServicioInformesOperativos informesOperativos,
            ServicioEstadisticasGlobales estadisticasGlobales,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {

        return ensamblar(
                proveedor, semilla, servicioCitas,
                null, null,
                Objects.requireNonNull(informesOperativos),
                Objects.requireNonNull(estadisticasGlobales),
                ServicioSesiones::new,
                completar);
    }

    public static <T> T ensamblarConAuditoria(
            ProveedorSSO proveedor,
            SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas,
            ServicioAuditoria auditoria,
            Clock relojAuditoria,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {

        return ensamblarConAuditoria(
                proveedor, semilla, servicioCitas,
                auditoria, relojAuditoria,
                Clock.systemUTC(), System::nanoTime,
                completar);
    }

    static <T> T ensamblarConAuditoria(
            ProveedorSSO proveedor,
            SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas,
            ServicioAuditoria auditoria,
            Clock relojAuditoria,
            Clock relojSesiones,
            LongSupplier nanoTiempo,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {

        return ensamblarCompleto(proveedor, semilla, servicioCitas, auditoria, relojAuditoria,
                relojSesiones, nanoTiempo, null, null, completar);
    }

    public static <T> T ensamblarCompleto(ProveedorSSO proveedor, SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas, ServicioAuditoria auditoria, Clock relojAuditoria,
            Clock relojSesiones, LongSupplier nanoTiempo, ServicioInformesOperativos informes,
            ServicioEstadisticasGlobales estadisticas,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {
        Objects.requireNonNull(auditoria);
        Objects.requireNonNull(relojAuditoria);

        return ensamblar(
                proveedor, semilla, servicioCitas,
                auditoria, relojAuditoria, informes, estadisticas,
                (autenticacion, estado) -> new ServicioSesiones(
                        estado, autenticacion, relojSesiones,
                        nanoTiempo, new SecureRandom(),
                        Duration.ofMinutes(30),
                        Duration.ofHours(8),
                        auditoria, relojAuditoria),
                completar);
    }

    private static <T> T ensamblar(
            ProveedorSSO proveedor,
            SemillaSeguridad semilla,
            GestionCitasPaciente servicioCitas,
            ServicioAuditoria auditoria,
            Clock relojAuditoria,
            ServicioInformesOperativos informesOperativos,
            ServicioEstadisticasGlobales estadisticasGlobales,
            BiFunction<AutenticacionSSO,
                    EstadoSeguridadEnMemoria, ServicioSesiones> crearSesiones,
            BiFunction<ComposicionSeguridad, ServicioSesiones, T> completar) {

        Objects.requireNonNull(completar);

        var autenticacion = new AutenticacionSSOService(proveedor);
        var repositorio = new RepositorioPrivilegiosEnMemoria();
        var privilegios = repositorio.inicial(
                Objects.requireNonNull(semilla));

        // Permiso del CU16.
        if (informesOperativos != null) {
            var perfil = privilegios.perfil(ADMINISTRATIVO);
            var permisos = EnumSet.copyOf(perfil.permisos());

            permisos.add(CU16_GENERAR_INFORMES);

            privilegios = repositorio.prepararPerfil(
                    privilegios,
                    new PerfilPermisosRol(
                            ADMINISTRATIVO,
                            permisos,
                            perfil.revision()));
        }

        // Permiso del CU21.
        if (estadisticasGlobales != null) {
            var perfil = privilegios.perfil(ADMINISTRADOR);
            var permisos = EnumSet.copyOf(perfil.permisos());

            permisos.add(CU21_GENERAR_ESTADISTICAS_GLOBALES);

            privilegios = repositorio.prepararPerfil(
                    privilegios,
                    new PerfilPermisosRol(
                            ADMINISTRADOR,
                            permisos,
                            perfil.revision()));
        }

        var estado = new EstadoSeguridadEnMemoria(privilegios);

        var sesiones = crearSesiones.apply(
                autenticacion, estado);

        var despacho = new DespachoProtegido();

        var roles = new ServicioRolesPermisos(
                estado, repositorio, sesiones, despacho,
                auditoria, relojAuditoria);

        var citas = new CitasPacienteProtegida.Operaciones(
                Objects.requireNonNull(servicioCitas),
                sesiones, despacho,
                auditoria, relojAuditoria);

        var consulta = auditoria == null ? null
                : GestionAuditoriaAdaptador.vincular(
                        despacho, sesiones, auditoria, relojAuditoria);

        var informes = informesOperativos == null ? null
                : despacho.<Void, Informe>vincular(
                        RutaProtegida.GENERAR_INFORMES_OPERATIVOS,
                        (referencia, ruta, nada) -> {

                            if (!sesiones.admitir(
                                    referencia,
                                    ruta.rol(),
                                    ruta.permisos()).admitida()) {

                                throw new SecurityException(
                                        "Acceso denegado a los informes operativos.");
                            }

                            return informesOperativos.generarInforme();
                        });

        var estadisticas = estadisticasGlobales == null ? null
                : despacho.<Void, EstadisticasGlobalesDto>vincular(
                        RutaProtegida.GENERAR_ESTADISTICAS_GLOBALES,
                        (referencia, ruta, nada) -> {

                            if (!sesiones.admitir(
                                    referencia,
                                    ruta.rol(),
                                    ruta.permisos()).admitida()) {

                                throw new SecurityException(
                                        "Acceso denegado a las estadísticas globales.");
                            }

                            return estadisticasGlobales.generarEstadisticas();
                        });

        despacho.cerrar();

        return completar.apply(
                new ComposicionSeguridad(
                        sesiones, roles, citas,
                        consulta, informes, estadisticas),
                sesiones);
    }

    private ComposicionSeguridad(
            ServicioSesiones sesiones,
            ServicioRolesPermisos roles,
            CitasPacienteProtegida.Operaciones citas,
            DespachoProtegido.Enlace<Void, List<EventoAuditoriaDto>>
                    consultaAuditoria,
            DespachoProtegido.Enlace<Void, Informe>
                    consultaInformesOperativos,
            DespachoProtegido.Enlace<Void, EstadisticasGlobalesDto>
                    consultaEstadisticasGlobales) {

        this.roles = roles;
        this.citas = citas;
        this.consultaAuditoria = consultaAuditoria;
        this.consultaInformesOperativos = consultaInformesOperativos;
        this.consultaEstadisticasGlobales = consultaEstadisticasGlobales;

        // La vista de apertura/cierre no entrega el registro
        // a los ensamblajes históricos.
        this.accesoSesiones = new GestionSesiones() {

            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(
                    String dni, String contrasena) {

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
            throw new IllegalStateException(
                    "El montaje no tiene habilitada la consulta de auditoría.");
        }

        return new GestionAuditoriaAdaptador(
                referencia, consultaAuditoria);
    }

    public GestionInformesOperativos informesOperativos(
            String referencia) {

        if (consultaInformesOperativos == null) {
            throw new IllegalStateException(
                    "El montaje no tiene habilitados los informes operativos.");
        }

        return new GestionInformesOperativosAdaptador(
                () -> consultaInformesOperativos.ejecutar(
                        referencia, null));
    }

    public GestionEstadisticasGlobales estadisticasGlobales(
            String referencia) {

        if (consultaEstadisticasGlobales == null) {
            throw new IllegalStateException(
                    "El montaje no tiene habilitadas las estadísticas globales.");
        }

        return new GestionEstadisticasGlobalesAdaptador(
                () -> consultaEstadisticasGlobales.ejecutar(
                        referencia, null));
    }
}
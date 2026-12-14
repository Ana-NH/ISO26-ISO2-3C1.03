package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static es.uclm.esi.iso2.contratos.Rol.*;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

/** B0/S0/T0. Datos sintéticos; expectativas de §6 independientes de la política ejecutada. */
final class FixtureCu18 {
    static final String CLAVE = "prueba-correcta";
    static final Duration INACTIVIDAD = Duration.ofMinutes(30);
    static final Duration VIDA = Duration.ofHours(8);
    static final List<Rol> ROLES = List.of(PACIENTE, MEDICO, ADMINISTRATIVO, ADMINISTRADOR);
    static final Map<Rol, Set<PermisoFuncional>> PERMISOS = Map.of(
            PACIENTE, Set.of(CU01_CONSULTAR_CITAS, CU01_GESTIONAR_CITAS,
                    CU02_GESTIONAR_NOTIFICACIONES, CU03_CONSULTAR_HISTORIAL,
                    CU04_GESTIONAR_INCIDENCIAS_ENCUESTAS, CU05_CONSULTAR_SEGUIMIENTOS),
            MEDICO, Set.of(CU06_SOLICITAR_PRUEBAS, CU07_PRESCRIBIR_SEGUIMIENTO,
                    CU08_CONSULTAR_SOLICITUDES_AGENDAS, CU09_CONSULTAR_INFORMES_IMAGENES,
                    CU09_CREAR_INFORMES_IMAGENES, CU10_REGISTRAR_REALIZACION),
            ADMINISTRATIVO, Set.of(CU12_CONSULTAR_PACIENTES, CU12_GESTIONAR_PACIENTES,
                    CU13_CONSULTAR_CITACION, CU13_GESTIONAR_CITACION, CU14_CONSULTAR_AGENDAS,
                    CU14_GESTIONAR_AGENDAS, CU15_CONSULTAR_LISTA_ESPERA, CU15_GESTIONAR_LISTA_ESPERA),
            ADMINISTRADOR, Set.of(CU17_CONSULTAR_PARAMETROS, CU17_GESTIONAR_PARAMETROS,
                    CU18_CONSULTAR, CU18_GESTIONAR, CU19_AUDITAR_ACCESOS,
                    CU20_CONSULTAR_INTEGRACIONES, CU20_GESTIONAR_INTEGRACIONES));
    private static final Set<PermisoFuncional> ESENCIALES = Set.of(CU18_CONSULTAR, CU18_GESTIONAR);
    private static final Set<PermisoFuncional> APLICADOS = Set.of(CU01_CONSULTAR_CITAS,
            CU01_GESTIONAR_CITAS, CU18_CONSULTAR, CU18_GESTIONAR);
    static final List<PermisoDto> CATALOGO = java.util.stream.Stream.concat(
        PERMISOS.entrySet().stream()
                .flatMap(e -> e.getValue().stream()
                        .map(p -> new PermisoDto(
                                p,
                                Set.of(e.getKey()),
                                ESENCIALES.contains(p),
                                APLICADOS.contains(p)))),
        java.util.stream.Stream.of(
                new PermisoDto(
                        CU21_GENERAR_ESTADISTICAS_GLOBALES,
                        Set.of(ADMINISTRADOR),
                        false,
                        false)))
        .sorted(Comparator.comparing(p -> p.permiso().name()))
        .toList();
    static final List<UsuarioAutenticableDto> USUARIOS = List.of(
            fila(1, "A01", ADMINISTRADOR, true), fila(2, "A02", ADMINISTRADOR, true),
            fila(11, "P01", PACIENTE, true), fila(12, "P02", PACIENTE, true),
            fila(21, "M01", MEDICO, true), fila(31, "T01", ADMINISTRATIVO, true),
            fila(41, "D01", PACIENTE, false));

    private FixtureCu18() { }

    static String id(int sufijo) {
        return "00000000-0000-0000-0000-" + String.format(java.util.Locale.ROOT, "%012d", sufijo);
    }

    private static UsuarioAutenticableDto fila(int sufijo, String etiqueta, Rol rol, boolean habilitado) {
        return new UsuarioAutenticableDto(id(sufijo), "Cuenta " + etiqueta, rol, habilitado, 0);
    }

    static SemillaSeguridad semilla() {
        return new SemillaSeguridad(List.of(
                identidad(1, "A01", ADMINISTRADOR, true, null, null, false),
                identidad(2, "A02", ADMINISTRADOR, true, null, null, false),
                identidad(11, "P01", PACIENTE, true, "DP01", null, false),
                identidad(12, "P02", PACIENTE, true, "DP02", null, false),
                identidad(21, "M01", MEDICO, true, null, "PM01", false),
                identidad(31, "T01", ADMINISTRATIVO, true, null, null, true),
                identidad(41, "D01", PACIENTE, false, "DD01", null, false)));
    }

    private static Identidad identidad(int sufijo, String nombre, Rol rol, boolean habilitada,
            String dni, String profesional, boolean administrativo) {
        return new Identidad(id(sufijo), "Cuenta " + nombre, nombre.toLowerCase(java.util.Locale.ROOT),
                habilitada, true, rol, dni, profesional, administrativo);
    }

    static ProveedorSSO proveedor() {
        var roles = Map.of("a01", ADMINISTRADOR, "a02", ADMINISTRADOR, "p01", PACIENTE,
                "p02", PACIENTE, "m01", MEDICO, "t01", ADMINISTRATIVO, "d01", PACIENTE,
                "externa", PACIENTE);
        return (login, clave) -> CLAVE.equals(clave) ? roles.get(login) : null;
    }

    static GestionCitasPaciente dominioVacio() {
        return new GestionCitasPacienteService(new OperacionesCitas(new RepositorioCitas(),
                new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "RX"::equals),
                new RepositorioAgendasMedicos()));
    }

    static ComposicionSeguridad composicion() {
        return ComposicionSeguridad.enMemoria(proveedor(), semilla(), dominioVacio());
    }

    static String abrir(GestionSesiones sesiones, String login) {
        return sesiones.abrirSesion(login, CLAVE).orElseThrow().referencia();
    }

    static GestionRolesPermisos admin(ComposicionSeguridad composicion) {
        return composicion.rolesPermisos(abrir(composicion.sesiones(), "a01"));
    }

    static PermisosRolDto perfil(Rol rol) {
        return new PermisosRolDto(rol, PERMISOS.get(rol), rol != ADMINISTRADOR, 0);
    }

    static Configuracion configuracion(GestionRolesPermisos admin) {
        return new Configuracion(admin.consultarUsuarios(), admin.consultarRoles(),
                admin.consultarCatalogoPermisos(), ROLES.stream().map(admin::consultarPermisosRol).toList());
    }

    static Configuracion esperada() {
        return new Configuracion(USUARIOS, ROLES, CATALOGO, ROLES.stream().map(FixtureCu18::perfil).toList());
    }

    record Configuracion(List<UsuarioAutenticableDto> usuarios, List<Rol> roles,
            List<PermisoDto> catalogo, List<PermisosRolDto> perfiles) { }

    /** Mismo cableado de producción; solo cambia el reloj y el origen monotónico. */
    static final class Controlado {
        final AtomicLong nanos = new AtomicLong();
        final RepositorioPrivilegiosEnMemoria repositorio = new RepositorioPrivilegiosEnMemoria();
        final EstadoSeguridadEnMemoria estado = new EstadoSeguridadEnMemoria(repositorio.inicial(semilla()));
        final ServicioSesiones sesiones = new ServicioSesiones(estado, new AutenticacionSSOService(proveedor()),
                Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC),
                nanos::get, new SecureRandom(), INACTIVIDAD, VIDA);
        final DespachoProtegido despacho = new DespachoProtegido();
        final ServicioRolesPermisos roles = new ServicioRolesPermisos(estado, repositorio, sesiones, despacho);
        final CitasPacienteProtegida.Operaciones citas = new CitasPacienteProtegida.Operaciones(
                dominioVacio(), sesiones, despacho);

        Controlado() { despacho.cerrar(); }

        GestionRolesPermisos contrato(String referencia) {
            return new GestionRolesPermisosAdaptador(roles, referencia);
        }

        String abrir(String login) { return FixtureCu18.abrir(sesiones, login); }
    }
}

package es.uclm.esi.iso2.integracion.cu18;

import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.contratos.Rol.MEDICO;
import static es.uclm.esi.iso2.contratos.Rol.PACIENTE;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ComposicionSeguridad;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteService;
import es.uclm.esi.iso2.servicio.OperacionesCitas;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

/** Tres ventanas del cliente sobre un único servidor en memoria, con identidades sintéticas. */
public final class DemoGestionRolesPermisosCu18 {
    public static final String CLAVE = "cu18-demo";
    private static final Map<String, Rol> ROLES_SSO = Map.of(
            "a01", ADMINISTRADOR, "a02", ADMINISTRADOR, "p01", PACIENTE, "p02", PACIENTE,
            "p03", PACIENTE, "p04", PACIENTE, "m01", MEDICO, "t01", ADMINISTRATIVO);

    private DemoGestionRolesPermisosCu18() { }

    public static void main(String[] args) {
        var composicion = crearComposicion(true);
        var roles = AplicacionCliente.conRolesPermisos(composicion.sesiones(), composicion::rolesPermisos);
        roles.iniciar();
        roles.iniciar();
        AplicacionCliente.conCitasPaciente(composicion.sesiones(), composicion::citasPaciente,
                null, null, null, null).iniciar();
    }

    public static String id(int numero) {
        return "00000000-0000-0000-0000-%012d".formatted(numero);
    }

    public static ComposicionSeguridad crearComposicion(boolean segundoAdministrador) {
        var identidades = new ArrayList<>(List.of(
                identidad(1, "Administradora principal", "a01", true, null, "PR-A01", false),
                identidad(11, "Cuenta de ejemplo", "p01", true, "DP01", null, false),
                identidad(12, "Cuenta de ejemplo", "p02", true, "DP02", "PR-P02", false),
                identidad(13, "Paciente sin vínculo profesional", "p03", true, "DP03", null, false),
                identidad(14, "Cuenta deshabilitada", "p04", false, "DP04", null, false),
                identidad(21, "Profesional de ejemplo", "m01", true, null, "PR-M01", false),
                identidad(31, "Administrativo de ejemplo", "t01", true, null, null, true)));
        if (segundoAdministrador) {
            identidades.add(identidad(2, "Administrador de apoyo", "a02", true, null, null, false));
        }
        var citas = new RepositorioCitas();
        var fecha = LocalDateTime.of(2099, 1, 10, 10, 0);
        citas.guardar(new Cita("C01", "DP01", fecha, "RX"));
        citas.guardar(new Cita("C02", "DP02", fecha.plusHours(1), "RX"));
        citas.guardar(new Cita("C03", "DP01", fecha.plusHours(2), "RX"));
        var operaciones = new OperacionesCitas(citas, new RepositorioSolicitudesEnMemoria(
                new RepositorioPacientes(), "RX"::equals), new RepositorioAgendasMedicos());
        return ComposicionSeguridad.enMemoria((login, clave) -> CLAVE.equals(clave) ? ROLES_SSO.get(login) : null,
                new SemillaSeguridad(identidades), new GestionCitasPacienteService(operaciones));
    }

    private static Identidad identidad(int numero, String etiqueta, String login, boolean habilitado,
            String dni, String profesional, boolean administrativo) {
        return new Identidad(id(numero), etiqueta, login, habilitado, true,
                ROLES_SSO.get(login.toLowerCase(Locale.ROOT)), dni, profesional, administrativo);
    }
}

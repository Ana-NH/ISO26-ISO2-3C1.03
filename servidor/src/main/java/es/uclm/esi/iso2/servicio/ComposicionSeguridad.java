package es.uclm.esi.iso2.servicio;

import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ProveedorSSO;

/** Ensamblaje de CU00, CU18 y del piloto CU01 con un único estado protegido. */
public final class ComposicionSeguridad {
    private final GestionSesiones accesoSesiones;
    private final ServicioRolesPermisos roles;
    private final CitasPacienteProtegida.Operaciones citas;

    public static ComposicionSeguridad enMemoria(
            ProveedorSSO proveedor, SemillaSeguridad semilla, GestionCitasPaciente servicioCitas) {
        var autenticacion = new AutenticacionSSOService(proveedor);
        var repositorio = new RepositorioPrivilegiosEnMemoria();
        var estado = new EstadoSeguridadEnMemoria(repositorio.inicial(Objects.requireNonNull(semilla)));
        var sesiones = new ServicioSesiones(autenticacion, estado);
        var despacho = new DespachoProtegido();
        var roles = new ServicioRolesPermisos(estado, repositorio, sesiones, despacho);
        var citas = new CitasPacienteProtegida.Operaciones(Objects.requireNonNull(servicioCitas), sesiones, despacho);
        despacho.cerrar();
        return new ComposicionSeguridad(sesiones, roles, citas);
    }

    private ComposicionSeguridad(ServicioSesiones sesiones, ServicioRolesPermisos roles,
            CitasPacienteProtegida.Operaciones citas) {
        this.roles = roles;
        this.citas = citas;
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
}

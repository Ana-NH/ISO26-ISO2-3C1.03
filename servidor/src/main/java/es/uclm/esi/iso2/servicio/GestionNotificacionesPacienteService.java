package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.persistencia.AlmacenNotificaciones;

/** Consulta y marcado de las notificaciones del paciente autenticado (CU02). */
public final class GestionNotificacionesPacienteService implements GestionNotificacionesPaciente {

    private static final String ACCESO_DENEGADO = "No hay una identidad de paciente autorizada.";

    private final IdentidadPaciente identidadPaciente;
    private final AlmacenNotificaciones almacen;

    public GestionNotificacionesPacienteService(IdentidadPaciente identidadPaciente, AlmacenNotificaciones almacen) {
        this.identidadPaciente = Objects.requireNonNull(identidadPaciente, "identidadPaciente no puede ser nula");
        this.almacen = Objects.requireNonNull(almacen, "almacen no puede ser nulo");
    }

    public List<Notificacion> consultarNotificaciones() {
        return consultarTodasDelTitular(dniPacienteActual());
    }

    @Override
    public List<Notificacion> consultarNotificaciones(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");
        return consultarTodasDelTitular(autorizarPaciente(dniPaciente));
    }

    public List<Notificacion> consultarNotificacionesNoLeidas() {
        return consultarPendientesDelTitular(dniPacienteActual());
    }

    @Override
    public List<Notificacion> consultarNotificacionesNoLeidas(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");
        return consultarPendientesDelTitular(autorizarPaciente(dniPaciente));
    }

    public boolean marcarComoLeida(String idNotificacion) {
        validarObligatorio(idNotificacion, "idNotificacion");
        return marcarAvisoDelTitular(dniPacienteActual(), idNotificacion);
    }

    @Override
    public boolean marcarComoLeida(String dniPaciente, String idNotificacion) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idNotificacion, "idNotificacion");
        return marcarAvisoDelTitular(autorizarPaciente(dniPaciente), idNotificacion);
    }

    private List<Notificacion> consultarTodasDelTitular(String dniPaciente) {
        return List.copyOf(almacen.consultarPorPaciente(dniPaciente));
    }

    private List<Notificacion> consultarPendientesDelTitular(String dniPaciente) {
        return almacen.consultarPorPaciente(dniPaciente).stream()
                .filter(notificacion -> !notificacion.isLeida())
                .toList();
    }

    private boolean marcarAvisoDelTitular(String dniPaciente, String idNotificacion) {
        return almacen.actualizarPorPacienteYId(dniPaciente, idNotificacion, Notificacion::marcarComoLeida);
    }

    private String autorizarPaciente(String dniPaciente) {
        String dniAutenticado = dniPacienteActual();
        if (!dniAutenticado.equals(dniPaciente)) {
            throw new SecurityException(ACCESO_DENEGADO);
        }
        return dniAutenticado;
    }

    private String dniPacienteActual() {
        return identidadPaciente.identidadActual()
                .filter(principal -> principal.rol() == Rol.PACIENTE)
                .map(Principal::dni)
                .filter(dni -> !dni.isBlank())
                .orElseThrow(() -> new SecurityException(ACCESO_DENEGADO));
    }

    private static void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }
}

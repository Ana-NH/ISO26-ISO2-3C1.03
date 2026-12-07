package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.persistencia.AlmacenNotificaciones;

/** Consulta y marcado de las notificaciones del paciente autenticado (CU02). */
public final class GestionNotificacionesPacienteService implements GestionNotificacionesPaciente {

    private final IdentidadPaciente identidadPaciente;
    private final AlmacenNotificaciones almacen;

    public GestionNotificacionesPacienteService(IdentidadPaciente identidadPaciente, AlmacenNotificaciones almacen) {
        this.identidadPaciente = Objects.requireNonNull(identidadPaciente, "identidadPaciente no puede ser nula");
        this.almacen = Objects.requireNonNull(almacen, "almacen no puede ser nulo");
    }

    @Override
    public List<Notificacion> consultarNotificaciones(String dniPaciente) {
        return List.copyOf(consultarPropias(dniPaciente));
    }

    @Override
    public List<Notificacion> consultarNotificacionesNoLeidas(String dniPaciente) {
        return consultarPropias(dniPaciente).stream()
                .filter(notificacion -> !notificacion.isLeida())
                .toList();
    }

    @Override
    public boolean marcarComoLeida(String dniPaciente, String idNotificacion) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idNotificacion, "idNotificacion");
        autorizarPaciente(dniPaciente);
        return almacen.actualizarPorPacienteYId(dniPaciente, idNotificacion, Notificacion::marcarComoLeida);
    }

    private List<Notificacion> consultarPropias(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");
        autorizarPaciente(dniPaciente);
        return almacen.consultarPorPaciente(dniPaciente);
    }

    private void autorizarPaciente(String dniPaciente) {
        identidadPaciente.identidadActual()
                .filter(principal -> principal.rol() == Rol.PACIENTE && dniPaciente.equals(principal.dni()))
                .orElseThrow(() -> new SecurityException("No hay una identidad de paciente autorizada."));
    }

    private static void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }
}

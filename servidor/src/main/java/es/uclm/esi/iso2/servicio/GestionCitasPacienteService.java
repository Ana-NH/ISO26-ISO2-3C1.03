package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.GestionCitasPaciente;

public final class GestionCitasPacienteService implements GestionCitasPaciente {

    private final OperacionesCitas operaciones;

    public GestionCitasPacienteService(OperacionesCitas operaciones) {
        this.operaciones = Objects.requireNonNull(operaciones);
    }

    @Override
    public List<Cita> consultarCitas(String dniPaciente) {
        validarObligatorio(dniPaciente, "DNI");
        return operaciones.citas().consultarPorPaciente(dniPaciente);
    }

    @Override
    public boolean confirmarCita(String dniPaciente, String idCita) {
        validarCita(dniPaciente, idCita);
        return operaciones.actualizarCitaPaciente(dniPaciente, idCita,
                estado -> estado == EstadoCita.PROGRAMADA,
                cita -> cita.setEstado(EstadoCita.CONFIRMADA));
    }

    @Override
    public boolean solicitarCambioCita(String dniPaciente, String idCita, String motivo) {
        validarCita(dniPaciente, idCita);
        validarObligatorio(motivo, "motivo");
        return operaciones.actualizarCitaPaciente(dniPaciente, idCita,
                estado -> estado == EstadoCita.PROGRAMADA || estado == EstadoCita.CONFIRMADA,
                cita -> cita.registrarSolicitudCambio(motivo));
    }

    @Override
    public boolean cancelarCita(String dniPaciente, String idCita) {
        validarCita(dniPaciente, idCita);
        return operaciones.cancelarPaciente(dniPaciente, idCita);
    }

    private static void validarCita(String dniPaciente, String idCita) {
        validarObligatorio(dniPaciente, "DNI");
        validarObligatorio(idCita, "identificador de cita");
    }

    private static void validarObligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Campo obligatorio: " + campo);
        }
    }
}

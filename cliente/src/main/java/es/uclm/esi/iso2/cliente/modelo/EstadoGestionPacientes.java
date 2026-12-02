package es.uclm.esi.iso2.cliente.modelo;

import java.util.Objects;

import es.uclm.esi.iso2.contratos.PacienteDto;

/** Estado de presentación del formulario, gestionado en el EDT. */
public final class EstadoGestionPacientes {

    public enum Modo {
        VACIO, ALTA, FICHA
    }

    private Modo modo = Modo.VACIO;
    private PacienteDto pacienteSeleccionado;
    private boolean operacionEnCurso;

    public Modo modo() {
        return modo;
    }

    public PacienteDto pacienteSeleccionado() {
        return pacienteSeleccionado;
    }

    public boolean operacionEnCurso() {
        return operacionEnCurso;
    }

    public void limpiar() {
        modo = Modo.VACIO;
        pacienteSeleccionado = null;
    }

    public void prepararAlta() {
        modo = Modo.ALTA;
        pacienteSeleccionado = null;
    }

    public void seleccionar(PacienteDto paciente) {
        pacienteSeleccionado = Objects.requireNonNull(paciente);
        modo = Modo.FICHA;
    }

    public void establecerOperacionEnCurso(boolean enCurso) {
        operacionEnCurso = enCurso;
    }
}

package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.CitaPacienteDto;

public final class EstadoCitasPaciente {

    public enum Accion {
        CONFIRMAR, SOLICITAR_CAMBIO, CANCELAR;

        public boolean disponiblePara(CitaPacienteDto cita) {
            if (cita == null) {
                return false;
            }
            return switch (cita.estado()) {
                case PROGRAMADA -> true;
                case CONFIRMADA -> this != CONFIRMAR;
                case CAMBIO_SOLICITADO -> this == CANCELAR;
                case REALIZADA, CANCELADA -> false;
            };
        }
    }

    private List<CitaPacienteDto> citas = List.of();
    private String seleccion;

    public int actualizar(List<CitaPacienteDto> nuevas, String idSeleccionado) {
        citas = List.copyOf(nuevas);
        for (int i = 0; i < citas.size(); i++) {
            if (Objects.equals(citas.get(i).idCita(), idSeleccionado)) {
                seleccionar(i);
                return i;
            }
        }
        seleccionar(-1);
        return -1;
    }

    public void seleccionar(int fila) {
        seleccion = fila >= 0 && fila < citas.size() ? citas.get(fila).idCita() : null;
    }

    public Optional<CitaPacienteDto> seleccionada() {
        return citas.stream().filter(cita -> cita.idCita().equals(seleccion)).findFirst();
    }

    public void limpiar() {
        citas = List.of();
        seleccion = null;
    }
}

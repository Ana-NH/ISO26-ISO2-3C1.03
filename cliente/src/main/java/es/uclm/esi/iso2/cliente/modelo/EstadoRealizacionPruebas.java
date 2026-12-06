package es.uclm.esi.iso2.cliente.modelo;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.contratos.CitaRealizacionDto;
import es.uclm.esi.iso2.contratos.RegistroRealizacionDto;

/** Estado de presentación de CU10, confinado al EDT. */
public final class EstadoRealizacionPruebas {

    public enum Fase {
        INACTIVA, INICIAL, ESPERANDO_REGISTRO, CONSULTANDO, SIN_CITAS, DISPONIBLE,
        CONFIRMANDO, REGISTRANDO, REFRESCANDO, RECHAZADA, INCIERTA, ERROR_CONSULTA
    }

    private String fechaEntrada = "";
    private LocalDate fechaConsultada;
    private List<CitaRealizacionDto> citas = List.of();
    private CitaRealizacionDto seleccion;
    private RegistroRealizacionDto confirmacion;
    private Fase fase = Fase.INACTIVA;
    private String mensaje = "";

    public String fechaEntrada() { return fechaEntrada; }
    public LocalDate fechaConsultada() { return fechaConsultada; }
    public List<CitaRealizacionDto> citas() { return citas; }
    public CitaRealizacionDto seleccion() { return seleccion; }
    public RegistroRealizacionDto confirmacion() { return confirmacion; }
    public String mensaje() { return mensaje; }

    public void iniciar(LocalDate fecha) {
        limpiar();
        fechaEntrada = fecha.toString();
        mostrar(Fase.INICIAL, "");
    }

    public void limpiar() {
        fechaEntrada = "";
        invalidarListado();
        confirmacion = null;
        mostrar(Fase.INACTIVA, "");
    }

    public void cambiarFecha(String fecha) {
        fechaEntrada = fecha;
        invalidarListado();
        confirmacion = null;
        mostrar(Fase.INICIAL, "");
    }

    public void invalidarListado() {
        fechaConsultada = null;
        citas = List.of();
        seleccion = null;
    }

    public void instalarCitas(LocalDate fecha, List<CitaRealizacionDto> resultado) {
        citas = List.copyOf(resultado);
        fechaConsultada = fecha;
        seleccion = null;
        if (citas.isEmpty()) {
            mostrar(Fase.SIN_CITAS, "No hay citas disponibles para esa fecha.");
        } else {
            mostrar(Fase.DISPONIBLE, "");
        }
    }

    public boolean seleccionar(int filaModelo) {
        CitaRealizacionDto anterior = seleccion;
        seleccion = filaModelo >= 0 && filaModelo < citas.size() ? citas.get(filaModelo) : null;
        return anterior != seleccion;
    }

    public void confirmar(RegistroRealizacionDto resultado) {
        confirmacion = resultado;
    }

    public void mostrar(Fase fase, String mensaje) {
        this.fase = fase;
        this.mensaje = mensaje;
    }

    public boolean permiteConsultar() {
        return switch (fase) {
            case INICIAL, SIN_CITAS, DISPONIBLE, RECHAZADA, INCIERTA, ERROR_CONSULTA -> true;
            default -> false;
        };
    }

    public boolean permiteSeleccionar() {
        return fase == Fase.DISPONIBLE;
    }

    public boolean permiteRegistrar() {
        return permiteSeleccionar() && seleccion != null;
    }
}

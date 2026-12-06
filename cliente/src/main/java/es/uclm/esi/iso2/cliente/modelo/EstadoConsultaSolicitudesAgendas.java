package es.uclm.esi.iso2.cliente.modelo;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/**
 * Representa el estado de presentación del caso de uso CU08.
 *
 * Almacena los resultados de las consultas y el estado de la
 * interfaz sin incorporar lógica de negocio ni acceder
 * directamente a los servicios del servidor.
 *
 * Su utilización se realiza desde el EDT.
 */
public final class EstadoConsultaSolicitudesAgendas {

    private List<SolicitudPruebaDto> solicitudes = List.of();
    private List<HuecoAgendaDto> huecos = List.of();

    private String fechaEntrada = "";
    private LocalDate fechaConsultada;

    private String mensajeSolicitudes = "";
    private String mensajeAgenda = "";

    private boolean activo;
    private boolean consultaEnCurso;

    /**
     * Inicializa el estado de presentación para una nueva entrada
     * en el caso de uso.
     *
     * @param fecha fecha inicial de consulta
     */
    public void iniciar(LocalDate fecha) {
        Objects.requireNonNull(fecha);

        limpiar();

        activo = true;
        fechaEntrada = fecha.toString();

        mensajeSolicitudes = "Pulse Consultar solicitudes.";
        mensajeAgenda = "Introduzca una fecha y pulse Consultar agenda.";
    }

    /**
     * Elimina los resultados y restablece el estado inicial.
     */
    public void limpiar() {
        solicitudes = List.of();
        huecos = List.of();

        fechaEntrada = "";
        fechaConsultada = null;

        mensajeSolicitudes = "";
        mensajeAgenda = "";

        activo = false;
        consultaEnCurso = false;
    }

    /**
     * Actualiza la fecha introducida e invalida los resultados
     * correspondientes a la fecha anterior.
     *
     * @param fecha nueva fecha introducida
     */
    public void cambiarFecha(String fecha) {
        Objects.requireNonNull(fecha);

        if (!fechaEntrada.equals(fecha)) {
            fechaEntrada = fecha;
            huecos = List.of();
            fechaConsultada = null;
            mensajeAgenda = "Pulse Consultar agenda.";
        }
    }

    /**
     * Prepara el estado para consultar las solicitudes.
     */
    public void iniciarConsultaSolicitudes() {
        solicitudes = List.of();
        consultaEnCurso = true;
        mensajeSolicitudes = "Consultando solicitudes...";
    }

    /**
     * Prepara el estado para consultar la agenda.
     */
    public void iniciarConsultaAgenda() {
        huecos = List.of();
        fechaConsultada = null;
        consultaEnCurso = true;
        mensajeAgenda = "Consultando agenda...";
    }

    /**
     * Instala los resultados de una consulta de solicitudes.
     *
     * @param resultados solicitudes devueltas por el servidor
     */
    public void instalarSolicitudes(
            List<SolicitudPruebaDto> resultados) {

        solicitudes = List.copyOf(resultados);
        consultaEnCurso = false;

        mensajeSolicitudes = solicitudes.isEmpty()
                ? "No se han encontrado solicitudes."
                : "Solicitudes encontradas: " + solicitudes.size();
    }

    /**
     * Instala los resultados de una consulta de agenda.
     *
     * @param fecha fecha consultada
     * @param resultados huecos devueltos por el servidor
     */
    public void instalarAgenda(
            LocalDate fecha,
            List<HuecoAgendaDto> resultados) {

        Objects.requireNonNull(fecha);

        huecos = List.copyOf(resultados);
        fechaConsultada = fecha;
        consultaEnCurso = false;

        mensajeAgenda = huecos.isEmpty()
                ? "No hay huecos disponibles para la fecha indicada."
                : "Huecos disponibles: " + huecos.size();
    }

    /**
     * Registra un error en la consulta de solicitudes.
     *
     * @param mensaje mensaje que se mostrará al usuario
     */
    public void errorSolicitudes(String mensaje) {
        solicitudes = List.of();
        consultaEnCurso = false;
        mensajeSolicitudes = Objects.requireNonNull(mensaje);
    }

    /**
     * Registra un error en la consulta de agenda.
     *
     * @param mensaje mensaje que se mostrará al usuario
     */
    public void errorAgenda(String mensaje) {
        huecos = List.of();
        fechaConsultada = null;
        consultaEnCurso = false;
        mensajeAgenda = Objects.requireNonNull(mensaje);
    }

    public List<SolicitudPruebaDto> solicitudes() {
        return solicitudes;
    }

    public List<HuecoAgendaDto> huecos() {
        return huecos;
    }

    public String fechaEntrada() {
        return fechaEntrada;
    }

    public LocalDate fechaConsultada() {
        return fechaConsultada;
    }

    public String mensajeSolicitudes() {
        return mensajeSolicitudes;
    }

    public String mensajeAgenda() {
        return mensajeAgenda;
    }

    public boolean activo() {
        return activo;
    }

    public boolean consultaEnCurso() {
        return consultaEnCurso;
    }

    /**
     * Indica si la interfaz permite iniciar una consulta.
     *
     * No representa una autorización del servidor.
     *
     * @return true si la pantalla está activa y no hay
     *         una consulta en curso
     */
    public boolean permiteConsultar() {
        return activo && !consultaEnCurso;
    }
}
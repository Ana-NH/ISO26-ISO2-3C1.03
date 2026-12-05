package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;

class RealizacionPruebasCu10IntegracionTest {
    private static final Clock RELOJ = Clock.fixed(INSTANTE, ZoneOffset.UTC);

    @Test
    @DisplayName("CP-INT-01 · composición y estado compartido con citas, agenda y lista")
    void comparteFlujoDeCitacion() {
        var sesiones = new ServicioSesiones(SSO);
        var flujo = crearFlujo(sesiones);
        var administrativa = flujo.administrativa();
        String idCita = prepararCita(administrativa);
        var huella = referencia(sesiones, DNI_MEDICO);
        var composicionCu10 = flujo.conRealizacionPruebas(IDENTIDADES, EntornoCu10::tipo, RELOJ);
        var primero = composicionCu10.realizacionPruebas(huella);
        var segundo = flujo.conRealizacionPruebas(IDENTIDADES, EntornoCu10::tipo, RELOJ)
                .realizacionPruebas(huella);
        var cita = primero.consultarCitas(FECHA.toLocalDate()).getFirst();
        assertEquals(idCita, cita.idCita());
        var seleccion = seleccionar(cita);
        var registro = primero.registrarRealizacion(seleccion);
        assertFalse(registro.idPrueba().isBlank());
        assertEquals(FECHA, registro.fechaRealizacion());
        assertTrue(segundo.consultarCitas(FECHA.toLocalDate()).isEmpty());
        assertThrowsExactly(IllegalStateException.class, () -> segundo.registrarRealizacion(seleccion));

        var citasPaciente = flujo.citasPaciente(referencia(sesiones, PACIENTE));
        assertEquals(List.of(new CitaPacienteDto(idCita, FECHA, TIPO, EstadoCitaDto.REALIZADA)),
                citasPaciente.consultarCitas());
        assertFalse(citasPaciente.cancelarCita(idCita));
        assertThrowsExactly(IllegalArgumentException.class, () -> administrativa.citas().cancelarCita(idCita));
        var destino = administrativa.agendas().habilitarHuecoAgenda(MEDICO, FECHA.toLocalDate(),
                FECHA.plusHours(1).toLocalTime(), FECHA.plusHours(2).toLocalTime());
        assertThrowsExactly(IllegalArgumentException.class,
                () -> administrativa.citas().reprogramarCita(idCita, destino.idHueco()));
        var testigoPendiente = administrativa.solicitudes().solicitarPruebaDiagnostica(datosSolicitud());
        var espera = flujo.listasEspera(referencia(sesiones, "ADM")).consultarListaEspera();
        assertEquals(List.of(testigoPendiente.idSolicitud()), espera.stream().map(SolicitudPendienteDto::idSolicitud).toList());
        var hueco = administrativa.agendas().consultarAgendaDiaria(MEDICO, FECHA.toLocalDate()).stream()
                .filter(h -> h.idHueco().equals(cita.idHueco())).findFirst().orElseThrow();
        assertEquals(new HuecoAgendaDto(cita.idHueco(), MEDICO, FECHA.toLocalDate(), FECHA.toLocalTime(),
                FECHA.plusMinutes(15).toLocalTime(), EstadoHuecoDto.OCUPADO), hueco);
        assertEquals(idCita, administrativa.citas().consultarCitasPorPaciente(PACIENTE).getFirst().idCita());
    }

    @Test
    @DisplayName("CP-INT-02 · registro tras baja lógica del paciente")
    void registraTrasBajaLogica() {
        var sesiones = new ServicioSesiones(SSO);
        var flujo = crearFlujo(sesiones);
        prepararCita(flujo.administrativa());
        var ficha = flujo.administrativa().pacientes().darBajaPaciente(PACIENTE);
        assertFalse(ficha.activo());
        var contrato = flujo.conRealizacionPruebas(IDENTIDADES, EntornoCu10::tipo, RELOJ)
                .realizacionPruebas(referencia(sesiones, DNI_MEDICO));
        var seleccion = seleccionar(contrato.consultarCitas(FECHA.toLocalDate()).getFirst());
        assertEquals(FECHA, contrato.registrarRealizacion(seleccion).fechaRealizacion());
        assertEquals(ficha, flujo.administrativa().pacientes().consultarPaciente(PACIENTE).orElseThrow());
        assertEquals(EstadoCitaDto.REALIZADA,
                flujo.administrativa().citas().consultarCitasPorPaciente(PACIENTE).getFirst().estado());
    }

    @Test
    @DisplayName("CP-INT-03 · reprocesamiento CU07 conserva la solicitud realizada")
    void conservaSolicitudDeSeguimientoRealizada() {
        // Montaje con repositorios compartidos para invocar un ciclo real y leer el estado de la solicitud.
        var entorno = new EntornoCu10();
        var solicitudesMedico = new ServicioSolicitudesMedico(entorno.solicitudes);
        var seguimiento = new ServicioSeguimientoPeriodico(new RepositorioPrescripcionesSeguimiento(),
                entorno.solicitudes, RELOJ, solicitudesMedico);
        var prescripcion = seguimiento.registrarPrescripcion(PACIENTE, OTRO_MEDICO, TIPO,
                "Indicación sintética", "Justificación sintética", Prioridad.ORDINARIO,
                FECHA.toLocalDate(), 1, UnidadPeriodicidad.DIAS, 1);
        String idSolicitud = "SOL-SEG-" + prescripcion.getIdPrescripcion() + "-1";
        assertEquals(SolicitudPrueba.PENDIENTE_CITACION, entorno.solicitudes.buscarPorId(idSolicitud).getEstado());
        entorno.guardarHueco(HUECO, MEDICO, FECHA, es.uclm.esi.iso2.modelo.EstadoHueco.DISPONIBLE, null);
        var cita = entorno.administrativa.asignarCita(idSolicitud, HUECO);
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_MEDICO), IDENTIDADES);
        var seleccion = seleccionar(contrato.consultarCitas(FECHA.toLocalDate()).getFirst());
        var realizado = contrato.registrarRealizacion(seleccion);
        var antes = entorno.estado(cita.getIdCita(), idSolicitud, HUECO, PACIENTE);
        seguimiento.procesarOcurrenciasPendientes();
        assertEquals(antes, entorno.estado(cita.getIdCita(), idSolicitud, HUECO, PACIENTE));
        var solicitudes = entorno.solicitudes.consultarPorMedico(OTRO_MEDICO);
        assertEquals(1, solicitudes.size());
        assertEquals(idSolicitud, solicitudes.getFirst().getIdSolicitud());
        assertEquals(SolicitudPrueba.REALIZADA, solicitudes.getFirst().getEstado());
        var prueba = entorno.realizaciones.buscarPorId(realizado.idPrueba()).orElseThrow();
        assertEquals(MEDICO, prueba.getIdMedico());
        assertEquals(OTRO_MEDICO, solicitudes.getFirst().getIdMedico());
        assertEquals(idSolicitud, prueba.getIdSolicitud());
    }

    private static ComposicionCitasAdministrativas.ConCitasPaciente crearFlujo(ServicioSesiones sesiones) {
        return ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                () -> Optional.of(OTRO_MEDICO), TIPO::equals, sesiones);
    }

    private static String prepararCita(ComposicionCitasAdministrativas administrativa) {
        administrativa.pacientes().darAltaPaciente(PACIENTE, new DatosPacienteDto("Nombre", "Prueba",
                LocalDate.of(1990, 1, 1), "600000001", "cu10@example.test"));
        var solicitud = administrativa.solicitudes().solicitarPruebaDiagnostica(datosSolicitud());
        var hueco = administrativa.agendas().habilitarHuecoAgenda(MEDICO, FECHA.toLocalDate(),
                FECHA.toLocalTime(), FECHA.plusMinutes(15).toLocalTime());
        return administrativa.citas().asignarCita(solicitud.idSolicitud(), hueco.idHueco()).idCita();
    }

    private static DatosSolicitudPruebaDto datosSolicitud() {
        return new DatosSolicitudPruebaDto(PACIENTE, TIPO, "Indicación sintética",
                "Justificación sintética", PrioridadDto.ORDINARIO);
    }

    private static DatosRealizacionPruebaDto seleccionar(CitaRealizacionDto cita) {
        return new DatosRealizacionPruebaDto(cita.idCita(), cita.idHueco(), cita.fechaProgramada(), null);
    }
}

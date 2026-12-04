package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.servicio.GestionCitasAdministrativo;

class GestionCitasAdministrativasAdaptadorTest {
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private final List<String> llamadas = new ArrayList<>();

    @ParameterizedTest
    @EnumSource(EstadoCita.class)
    void dto01ConvierteCadaEstado(EstadoCita estado) {
        var cita = new Cita("C", "D", FECHA.atStartOfDay(), "RX", "S", "H");
        cita.setEstado(estado);
        assertEquals(List.of(new CitaDto("C", "D", "S", "H", FECHA.atStartOfDay(), "RX",
                EstadoCitaDto.valueOf(estado.name()))), adaptador(List.of(cita)).consultarCitasPorPaciente("D"));
        assertEquals(List.of("consultarCitasPorPaciente[D]"), llamadas);
    }

    @ParameterizedTest
    @EnumSource(Prioridad.class)
    void dto01ConvierteCadaPrioridadSinTextoClinico(Prioridad prioridad) {
        var s = new SolicitudPrueba("S", "D", "M", "RX", "Indicación", "Justificación", prioridad);
        assertEquals(List.of(new SolicitudPendienteDto("S", "D", "M", "RX",
                PrioridadDto.valueOf(prioridad.name()), s.getFechaSolicitud())),
                adaptador(List.of(s)).consultarSolicitudesPendientes("D"));
        assertEquals(List.of("consultarSolicitudesPendientes[D]"), llamadas);
    }

    @Test
    void adp01MapeaHuecoYDelegaFiltros() {
        var inicio = FECHA.atTime(9, 0).toLocalTime();
        var fin = inicio.plusMinutes(30);
        var hueco = new HuecoAgenda("H", "M", FECHA, inicio, fin);
        assertEquals(List.of(new HuecoAgendaDto("H", "M", FECHA, inicio, fin, EstadoHuecoDto.DISPONIBLE)),
                adaptador(List.of(hueco)).consultarHuecosDisponibles("M", FECHA));
        assertEquals(List.of("consultarHuecosDisponibles[M, " + FECHA + "]"), llamadas);
    }

    @Test
    void adp01DelegaEscriturasYConvierteRespuestas() {
        var a = adaptador(new Cita("C", "D", FECHA.atStartOfDay(), "RX", "S", "H"));
        var esperado = new CitaDto("C", "D", "S", "H", FECHA.atStartOfDay(), "RX", EstadoCitaDto.PROGRAMADA);
        assertEquals(esperado, a.asignarCita("S", "H"));
        assertEquals(esperado, a.reprogramarCita("C", "N"));
        assertEquals(esperado, a.cancelarCita("C"));
        assertEquals(List.of("asignarCita[S, H]", "reprogramarCita[C, N]", "cancelarCita[C]"), llamadas);
    }

    @Test
    void adp01ConservaRechazoYFallo() {
        var rechazo = new IllegalArgumentException();
        var fallo = new IllegalStateException();
        assertSame(rechazo, assertThrows(IllegalArgumentException.class, () -> adaptador(rechazo).asignarCita("S", "H")));
        assertSame(fallo, assertThrows(IllegalStateException.class, () -> adaptador(fallo).asignarCita("S", "H")));
        assertThrows(NullPointerException.class, () -> new GestionCitasAdministrativasAdaptador(null));
    }

    private GestionCitasAdministrativasAdaptador adaptador(Object respuesta) {
        var servicio = (GestionCitasAdministrativo) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {GestionCitasAdministrativo.class}, (proxy, metodo, args) -> {
                    llamadas.add(metodo.getName() + List.of(args));
                    if (respuesta instanceof RuntimeException error) throw error;
                    return respuesta;
                });
        return new GestionCitasAdministrativasAdaptador(servicio);
    }
}

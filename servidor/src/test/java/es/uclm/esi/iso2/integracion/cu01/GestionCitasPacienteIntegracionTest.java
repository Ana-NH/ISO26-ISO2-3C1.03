package es.uclm.esi.iso2.integracion.cu01;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class GestionCitasPacienteIntegracionTest {

    private static final String DNI = "12345678A";
    private static final String OTRO_DNI = "99999999R";
    private static final String CLAVE = "paciente123";
    private static final String MEDICO = "M";
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);

    private final ComposicionCitasAdministrativas.ConCitasPaciente composicion = crearComposicion();
    private final ComposicionCitasAdministrativas administrativo = composicion.administrativa();
    private final CitasPaciente paciente = contrato(composicion, DNI);

    @Test
    void cu13YCu01CompartenAsignacionConfirmacionCambioYReprogramacion() {
        var datos = preparar();
        var asignada = administrativo.citas().asignarCita(datos.solicitud(), datos.origen());
        var propia = paciente.consultarCitas().getFirst();
        assertEquals(asignada.idCita(), propia.idCita());
        assertEquals(asignada.fecha(), propia.fecha());
        assertEquals("RX", propia.tipoPrueba());
        assertEquals(EstadoCitaDto.PROGRAMADA, propia.estado());
        assertTrue(paciente.confirmarCita(propia.idCita()));
        assertEquals(EstadoCitaDto.CONFIRMADA, administrativo.citas().consultarCitasPorPaciente(DNI).getFirst().estado());
        assertTrue(paciente.solicitarCambioCita(propia.idCita(), "Temprano"));
        assertEquals(EstadoCitaDto.CAMBIO_SOLICITADO,
                administrativo.citas().consultarCitasPorPaciente(DNI).getFirst().estado());

        administrativo.citas().reprogramarCita(propia.idCita(), datos.destino());
        var reprogramada = paciente.consultarCitas().getFirst();
        assertEquals(propia.idCita(), reprogramada.idCita());
        assertEquals(FECHA.atTime(10, 0), reprogramada.fecha());
        assertEquals(EstadoCitaDto.PROGRAMADA, reprogramada.estado());
        assertTrue(administrativo.citas().consultarSolicitudesPendientes(DNI).isEmpty());
        assertEquals(EstadoHuecoDto.DISPONIBLE, hueco(datos.origen()));
        assertEquals(EstadoHuecoDto.OCUPADO, hueco(datos.destino()));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCitaDto.class, names = {"PROGRAMADA", "CONFIRMADA", "CAMBIO_SOLICITADO"})
    void cancelarDesdeCu01ConservaHistoricoYPermiteReasignar(EstadoCitaDto inicial) {
        var datos = preparar();
        var asignada = administrativo.citas().asignarCita(datos.solicitud(), datos.origen());
        prepararEstado(asignada.idCita(), inicial);
        assertTrue(paciente.cancelarCita(asignada.idCita()));

        var cancelada = administrativo.citas().consultarCitasPorPaciente(DNI).getFirst();
        assertEquals(asignada.idCita(), cancelada.idCita());
        assertEquals(asignada.idHueco(), cancelada.idHueco());
        assertEquals(asignada.idSolicitud(), cancelada.idSolicitud());
        assertEquals(asignada.fecha(), cancelada.fecha());
        assertEquals(EstadoCitaDto.CANCELADA, cancelada.estado());
        assertEquals(EstadoCitaDto.CANCELADA, paciente.consultarCitas().getFirst().estado());
        assertEquals(datos.solicitud(), administrativo.citas().consultarSolicitudesPendientes(DNI).getFirst().idSolicitud());
        assertEquals(EstadoHuecoDto.DISPONIBLE, hueco(datos.origen()));

        var reasignada = administrativo.citas().asignarCita(datos.solicitud(), datos.destino());
        assertNotEquals(asignada.idCita(), reasignada.idCita());
        assertEquals(List.of(EstadoCitaDto.CANCELADA, EstadoCitaDto.PROGRAMADA),
                paciente.consultarCitas().stream().map(cita -> cita.estado()).toList());
        assertEquals(EstadoHuecoDto.OCUPADO, hueco(datos.destino()));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCitaDto.class, names = {"CONFIRMADA", "CAMBIO_SOLICITADO"})
    void cancelarDesdeCu13ActualizaElHistoricoDeCu01(EstadoCitaDto inicial) {
        var datos = preparar();
        var asignada = administrativo.citas().asignarCita(datos.solicitud(), datos.origen());
        prepararEstado(asignada.idCita(), inicial);
        assertEquals(EstadoCitaDto.CANCELADA, administrativo.citas().cancelarCita(asignada.idCita()).estado());
        assertEquals(EstadoCitaDto.CANCELADA, paciente.consultarCitas().getFirst().estado());
        assertFalse(paciente.cancelarCita(asignada.idCita()));
        assertThrows(IllegalArgumentException.class, () -> administrativo.citas().cancelarCita(asignada.idCita()));
        assertEquals(EstadoHuecoDto.DISPONIBLE, hueco(datos.origen()));
    }

    @Test
    void aislaLosContratosPorIdentidadYLasComposicionesPorAlmacen() {
        var datos = preparar();
        var asignada = administrativo.citas().asignarCita(datos.solicitud(), datos.origen());
        var otro = contrato(composicion, OTRO_DNI);
        var independiente = crearComposicion();
        administrativo.pacientes().darAltaPaciente(OTRO_DNI,
                new DatosPacienteDto("Eva", "Ruiz", LocalDate.of(1990, 1, 1), "600000001", "eva@example.test"));
        String solicitudAjena = administrativo.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                OTRO_DNI, "RX", "Indicación", "Justificación", PrioridadDto.ORDINARIO)).idSolicitud();
        var citaAjena = administrativo.citas().asignarCita(solicitudAjena, datos.destino());
        assertEquals(List.of(citaAjena.idCita()), otro.consultarCitas().stream().map(c -> c.idCita()).toList());
        assertEquals(List.of(asignada.idCita()), paciente.consultarCitas().stream().map(c -> c.idCita()).toList());
        assertFalse(otro.confirmarCita(asignada.idCita()));
        assertFalse(otro.solicitarCambioCita(asignada.idCita(), "Motivo"));
        assertFalse(otro.cancelarCita(asignada.idCita()));
        assertEquals(EstadoCitaDto.PROGRAMADA, paciente.consultarCitas().getFirst().estado());
        assertTrue(contrato(independiente, DNI).consultarCitas().isEmpty());

        var previa = ComposicionCitasAdministrativas.enMemoria(() -> Optional.of(MEDICO), "RX"::equals);
        var reconstruida = new ComposicionCitasAdministrativas(
                previa.citas(), previa.solicitudes(), previa.pacientes(), previa.agendas());
        assertEquals(previa, reconstruida);
        assertTrue(reconstruida.citas().consultarCitasPorPaciente(DNI).isEmpty());
    }

    private Datos preparar() {
        administrativo.pacientes().darAltaPaciente(DNI,
                new DatosPacienteDto("Ana", "Ruiz", LocalDate.of(1990, 1, 1), "600000000", "ana@example.test"));
        String solicitud = administrativo.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                DNI, "RX", "Indicación", "Justificación", PrioridadDto.ORDINARIO)).idSolicitud();
        String origen = administrativo.agendas().habilitarHuecoAgenda(
                MEDICO, FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30)).idHueco();
        String destino = administrativo.agendas().habilitarHuecoAgenda(
                MEDICO, FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30)).idHueco();
        return new Datos(solicitud, origen, destino);
    }

    private void prepararEstado(String id, EstadoCitaDto inicial) {
        switch (inicial) {
            case PROGRAMADA -> { }
            case CONFIRMADA -> assertTrue(paciente.confirmarCita(id));
            case CAMBIO_SOLICITADO -> assertTrue(paciente.solicitarCambioCita(id, "Preferencia"));
            default -> throw new AssertionError(inicial);
        }
    }

    private EstadoHuecoDto hueco(String id) {
        return administrativo.agendas().consultarAgendaDiaria(MEDICO, FECHA)
                .stream().filter(hueco -> hueco.idHueco().equals(id)).findFirst().orElseThrow().estado();
    }

    private static CitasPaciente contrato(ComposicionCitasAdministrativas.ConCitasPaciente composicion, String dni) {
        var sesion = composicion.sesiones().abrirSesion(dni, CLAVE).orElseThrow();
        assertEquals(Rol.PACIENTE, sesion.rol());
        return composicion.citasPaciente(sesion.referencia());
    }

    private static ComposicionCitasAdministrativas.ConCitasPaciente crearComposicion() {
        var proveedor = new ProveedorSSOMock();
        var autenticacion = new AutenticacionSSOService((dni, contrasena) ->
                OTRO_DNI.equals(dni) && CLAVE.equals(contrasena) ? Rol.PACIENTE : proveedor.autenticar(dni, contrasena));
        return ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                () -> Optional.of(MEDICO), "RX"::equals, new ServicioSesiones(autenticacion));
    }

    private record Datos(String solicitud, String origen, String destino) {
    }
}

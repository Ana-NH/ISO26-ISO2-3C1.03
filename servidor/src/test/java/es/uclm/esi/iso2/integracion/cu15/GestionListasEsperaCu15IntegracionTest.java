package es.uclm.esi.iso2.integracion.cu15;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class GestionListasEsperaCu15IntegracionTest {

    private static final String DNI = "12345678A";
    private static final String MEDICO = "MED-01";
    private static final String CLAVE = "clave-prueba";
    private static final LocalDate FECHA = LocalDate.of(2026, 12, 10);

    @Test
    @DisplayName("CP-20: consulta huecos disponibles")
    void cp20_devuelveLosHuecosDisponiblesDeCu13() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        entorno.composicion.administrativa().agendas().habilitarHuecoAgenda(
                MEDICO, FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));
        entorno.composicion.administrativa().agendas().habilitarHuecoAgenda(
                "MED-02", FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30));

        var resultado = entorno.listas.consultarHuecosDisponibles(MEDICO, FECHA);

        assertEquals(1, resultado.size());
        assertEquals(MEDICO, resultado.getFirst().idMedico());
        assertEquals(FECHA, resultado.getFirst().fecha());
        assertEquals(EstadoHuecoDto.DISPONIBLE, resultado.getFirst().estado());
    }

    @Test
    @DisplayName("CP-21: consulta sin huecos")
    void cp21_devuelveListaVaciaCuandoNoHayHuecosDisponibles() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);

        assertTrue(entorno.listas.consultarHuecosDisponibles(MEDICO, FECHA).isEmpty());
    }

    @Test
    @DisplayName("CP-22: asigna solicitud pendiente a hueco disponible")
    void cp22_asignaYActualizaSolicitudHuecoYCita() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        String idSolicitud = entorno.registrarSolicitud(PrioridadDto.ORDINARIO);
        String idHueco = entorno.crearHueco();

        CitaDto cita = entorno.listas.asignarHueco(idSolicitud, idHueco);

        assertAll(
                () -> assertEquals(idSolicitud, cita.idSolicitud()),
                () -> assertEquals(idHueco, cita.idHueco()),
                () -> assertEquals(DNI, cita.dniPaciente()),
                () -> assertEquals(EstadoCitaDto.PROGRAMADA, cita.estado()),
                () -> assertTrue(entorno.listas.consultarListaEspera().isEmpty()),
                () -> assertEquals(EstadoHuecoDto.OCUPADO,
                        entorno.composicion.administrativa().agendas()
                                .consultarAgendaDiaria(MEDICO, FECHA).getFirst().estado()),
                () -> assertEquals(cita.idCita(), entorno.composicion.administrativa().citas()
                        .consultarCitasPorPaciente(DNI).getFirst().idCita()));
    }

    @Test
    @DisplayName("CP-23: rechaza hueco ocupado sin alterar la solicitud")
    void cp23_rechazaHuecoOcupadoSinAlterarLosDatos() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        String primera = entorno.registrarSolicitud(PrioridadDto.URGENTE);
        String segunda = entorno.registrarSolicitud(PrioridadDto.ORDINARIO);
        String idHueco = entorno.crearHueco();
        entorno.listas.asignarHueco(primera, idHueco);

        assertThrows(IllegalArgumentException.class, () -> entorno.listas.asignarHueco(segunda, idHueco));

        List<SolicitudPendienteDto> pendientes = entorno.listas.consultarListaEspera();
        assertEquals(List.of(segunda), pendientes.stream().map(SolicitudPendienteDto::idSolicitud).toList());
        assertEquals(1, entorno.composicion.administrativa().citas().consultarCitasPorPaciente(DNI).size());
        assertEquals(EstadoHuecoDto.OCUPADO,
                entorno.composicion.administrativa().agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA).getFirst().estado());
    }

    @Test
    @DisplayName("CP-24: rechaza hueco inexistente sin alterar los datos")
    void cp24_rechazaHuecoInexistenteSinAlterarLosDatos() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        String idSolicitud = entorno.registrarSolicitud(PrioridadDto.URGENTE);

        assertThrows(IllegalArgumentException.class,
                () -> entorno.listas.asignarHueco(idSolicitud, "H-99"));

        assertEquals(List.of(idSolicitud), entorno.listas.consultarListaEspera().stream()
                .map(SolicitudPendienteDto::idSolicitud).toList());
        assertTrue(entorno.composicion.administrativa().citas().consultarCitasPorPaciente(DNI).isEmpty());
    }

    @Test
    @DisplayName("CP-25: operaciones autorizadas y DTO")
    void cp25_sesionAdministrativaPuedeEjecutarLasCuatroOperaciones() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        String idSolicitud = entorno.registrarSolicitud(PrioridadDto.ORDINARIO);
        String idHueco = entorno.crearHueco();

        SolicitudPendienteDto solicitud = entorno.listas.consultarListaEspera().getFirst();
        entorno.listas.cambiarPrioridad(idSolicitud, PrioridadDto.PREFERENTE);
        var huecos = entorno.listas.consultarHuecosDisponibles(MEDICO, FECHA);
        PrioridadDto prioridadActualizada = entorno.composicion.administrativa().citas()
                .consultarSolicitudesPendientes(DNI).getFirst().prioridad();
        CitaDto cita = entorno.listas.asignarHueco(idSolicitud, idHueco);

        assertAll(
                () -> assertEquals(idSolicitud, solicitud.idSolicitud()),
                () -> assertEquals(DNI, solicitud.dniPaciente()),
                () -> assertEquals(PrioridadDto.ORDINARIO, solicitud.prioridad()),
                () -> assertEquals(PrioridadDto.PREFERENTE, prioridadActualizada),
                () -> assertEquals(idHueco, huecos.getFirst().idHueco()),
                () -> assertEquals(idSolicitud, cita.idSolicitud()),
                () -> assertEquals(idHueco, cita.idHueco()));
    }

    @Test
    @DisplayName("CP-26: sesión ausente")
    void cp26_deniegaSesionAusenteEnLasCuatroOperaciones() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        GestionListasEspera sinSesion = entorno.composicion.listasEspera(null);

        comprobarDenegacion(sinSesion);
    }

    @Test
    @DisplayName("CP-27: sesión expirada")
    void cp27_deniegaSesionExpiradaEnLasCuatroOperaciones() {
        AtomicLong nanoTiempo = new AtomicLong();
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO, nanoTiempo);
        nanoTiempo.addAndGet(Duration.ofNanos(11).toNanos());

        comprobarDenegacion(entorno.listas);
    }

    @Test
    @DisplayName("CP-28: sesión revocada")
    void cp28_deniegaSesionRevocadaEnLasCuatroOperaciones() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        entorno.sesiones.cerrarSesion(entorno.referencia);

        comprobarDenegacion(entorno.listas);
    }

    @ParameterizedTest(name = "CP-29: deniega rol {0}")
    @EnumSource(value = Rol.class, names = {"PACIENTE", "MEDICO", "ADMINISTRADOR"})
    void cp29_deniegaSesionConRolNoAdministrativo(Rol rol) {
        Entorno entorno = nuevoEntorno(rol);

        comprobarDenegacion(entorno.listas);
    }

    @Test
    @DisplayName("CP-32: cancelación devuelve solicitud a la lista")
    void cp32_cancelarCitaDesdeCu13DevuelveSolicitudPendiente() {
        Entorno entorno = nuevoEntorno(Rol.ADMINISTRATIVO);
        String idSolicitud = entorno.registrarSolicitud(PrioridadDto.PREFERENTE);
        String idHueco = entorno.crearHueco();
        CitaDto cita = entorno.listas.asignarHueco(idSolicitud, idHueco);

        CitaDto cancelada = entorno.composicion.administrativa().citas().cancelarCita(cita.idCita());

        assertAll(
                () -> assertEquals(EstadoCitaDto.CANCELADA, cancelada.estado()),
                () -> assertEquals(List.of(idSolicitud), entorno.listas.consultarListaEspera().stream()
                        .map(SolicitudPendienteDto::idSolicitud).toList()),
                () -> assertEquals(EstadoHuecoDto.DISPONIBLE,
                        entorno.composicion.administrativa().agendas()
                                .consultarAgendaDiaria(MEDICO, FECHA).getFirst().estado()));
    }

    private static void comprobarDenegacion(GestionListasEspera contrato) {
        assertAll(
                () -> assertThrows(SecurityException.class, contrato::consultarListaEspera),
                () -> assertThrows(SecurityException.class,
                        () -> contrato.cambiarPrioridad("S01", PrioridadDto.URGENTE)),
                () -> assertThrows(SecurityException.class,
                        () -> contrato.consultarHuecosDisponibles(MEDICO, FECHA)),
                () -> assertThrows(SecurityException.class, () -> contrato.asignarHueco("S01", "H01")));
    }

    private static Entorno nuevoEntorno(Rol rol) {
        return nuevoEntorno(rol, new AtomicLong());
    }

    private static Entorno nuevoEntorno(Rol rol, AtomicLong nanoTiempo) {
        ServicioSesiones sesiones = crearSesiones(nanoTiempo);
        String referencia = sesiones.abrirSesion(usuario(rol), CLAVE).orElseThrow().referencia();
        ComposicionCitasAdministrativas.ConCitasPaciente composicion =
                ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                        () -> Optional.of(MEDICO), "RX"::equals, sesiones);
        return new Entorno(sesiones, referencia, composicion);
    }

    private static ServicioSesiones crearSesiones(AtomicLong nanoTiempo) {
        AutenticacionSSOService autenticacion = new AutenticacionSSOService((dni, contrasena) -> {
            if (!CLAVE.equals(contrasena)) {
                return null;
            }
            return switch (dni) {
                case "admin-cu15" -> Rol.ADMINISTRATIVO;
                case "paciente-cu15" -> Rol.PACIENTE;
                case "medico-cu15" -> Rol.MEDICO;
                case "administrador-cu15" -> Rol.ADMINISTRADOR;
                default -> null;
            };
        });
        return new ServicioSesiones(
                autenticacion,
                Clock.fixed(Instant.parse("2026-12-05T00:00:00Z"), ZoneOffset.UTC),
                nanoTiempo::get,
                new SecureRandom(),
                Duration.ofNanos(10),
                Duration.ofHours(8));
    }

    private static String usuario(Rol rol) {
        return switch (rol) {
            case ADMINISTRATIVO -> "admin-cu15";
            case PACIENTE -> "paciente-cu15";
            case MEDICO -> "medico-cu15";
            case ADMINISTRADOR -> "administrador-cu15";
        };
    }

    private static final class Entorno {
        private final ServicioSesiones sesiones;
        private final String referencia;
        private final ComposicionCitasAdministrativas.ConCitasPaciente composicion;
        private final GestionListasEspera listas;
        private boolean pacienteRegistrado;

        private Entorno(
                ServicioSesiones sesiones,
                String referencia,
                ComposicionCitasAdministrativas.ConCitasPaciente composicion) {
            this.sesiones = sesiones;
            this.referencia = referencia;
            this.composicion = composicion;
            this.listas = composicion.listasEspera(referencia);
        }

        private String registrarSolicitud(PrioridadDto prioridad) {
            if (!pacienteRegistrado) {
                composicion.administrativa().pacientes().darAltaPaciente(
                        DNI,
                        new DatosPacienteDto(
                                "Ana", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "ana@example.test"));
                pacienteRegistrado = true;
            }
            return composicion.administrativa().solicitudes().solicitarPruebaDiagnostica(
                    new DatosSolicitudPruebaDto(DNI, "RX", "Indicación", "Justificación", prioridad))
                    .idSolicitud();
        }

        private String crearHueco() {
            return composicion.administrativa().agendas().habilitarHuecoAgenda(
                    MEDICO, FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30)).idHueco();
        }
    }
}

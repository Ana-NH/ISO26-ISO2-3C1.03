package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.EstadoCita.CANCELADA;
import static es.uclm.esi.iso2.EstadoCita.PROGRAMADA;
import static es.uclm.esi.iso2.EstadoCita.REALIZADA;
import static es.uclm.esi.iso2.modelo.EstadoHueco.BLOQUEADO;
import static es.uclm.esi.iso2.modelo.EstadoHueco.DISPONIBLE;
import static es.uclm.esi.iso2.modelo.EstadoHueco.OCUPADO;
import static es.uclm.esi.iso2.modelo.Prioridad.ORDINARIO;
import static es.uclm.esi.iso2.modelo.Prioridad.PREFERENTE;
import static es.uclm.esi.iso2.modelo.Prioridad.URGENTE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Cancelacion;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Espera;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Informe;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Ocupacion;

class ServicioInformesOperativosTest {
    private static final LocalDate DIA = LocalDate.of(2030, 4, 16);
    private static final String PACIENTE = "PAC-01";
    private static final String OTRO_PACIENTE = "PAC-02";
    private final RepositorioCitas citas = new RepositorioCitas();
    private final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos();
    private final RepositorioSolicitudesEnMemoria solicitudes =
            new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "TAC"::equals);
    private final RepositorioPruebasRealizadas realizaciones = new RepositorioPruebasRealizadas();
    private final ServicioInformesOperativos servicio =
            new ServicioInformesOperativos(new OperacionesCitas(citas, solicitudes, agendas), realizaciones);

    @Test
    void cp01SinRegistros() {
        // Preparar: almacenes recién creados.
        // Ejecutar
        var informe = servicio.generarInforme();

        // Comprobar
        assertEquals(new Informe(List.of(), List.of(), List.of()), informe);
    }

    @Test
    void cp02OcupacionPorMedico() {
        // Preparar
        guardarHueco("H-05", "MED-02", 8, OCUPADO);
        guardarHueco("H-01", "MED-01", 8, DISPONIBLE);
        guardarHueco("H-02", "MED-01", 9, DISPONIBLE);
        guardarHueco("H-03", "MED-01", 10, OCUPADO);
        guardarHueco("H-04", "MED-01", 11, BLOQUEADO);

        // Ejecutar
        var informe = servicio.generarInforme();

        // Comprobar
        assertEquals(List.of(new Ocupacion("MED-01", 2, 1, 1), new Ocupacion("MED-02", 0, 1, 0)),
                informe.ocupacion());
    }

    enum Eventos {
        SOLICITUD_SOLA, CITA_PROGRAMADA, CITA_CANCELADA, REALIZACION
    }

    @ParameterizedTest(name = "CP-03 {0}")
    @EnumSource(Eventos.class)
    void cp03DisponibilidadPorEvento(Eventos eventos) {
        // Preparar
        guardarSolicitud("SOL-01", URGENTE);
        Espera esperada = switch (eventos) {
            case SOLICITUD_SOLA -> new Espera(URGENTE, 1, 1, 0, 0);
            case CITA_PROGRAMADA -> {
                guardarCita("C-01", PACIENTE, "SOL-01", "TAC", PROGRAMADA);
                yield new Espera(URGENTE, 1, 1, 1, 0);
            }
            case CITA_CANCELADA -> {
                guardarCita("C-01", PACIENTE, "SOL-01", "TAC", CANCELADA);
                yield new Espera(URGENTE, 1, 1, 1, 0);
            }
            case REALIZACION -> {
                guardarCita("C-01", PACIENTE, "SOL-01", "TAC", REALIZADA);
                guardarRealizacion("R-01", PACIENTE, "C-01", "SOL-01");
                yield new Espera(URGENTE, 1, 1, 1, 1);
            }
        };

        // Ejecutar
        var informe = servicio.generarInforme();

        // Comprobar
        assertEquals(List.of(esperada), informe.esperas());
    }

    @Test
    void cp04CruzaVinculosSinDuplicar() {
        // Preparar
        guardarSolicitud("SOL-04", ORDINARIO);
        guardarSolicitud("SOL-03", PREFERENTE);
        guardarSolicitud("SOL-02", URGENTE);
        guardarSolicitud("SOL-01", URGENTE);
        guardarCita("C-01", PACIENTE, "SOL-01", "TAC", CANCELADA);
        guardarCita("C-02", PACIENTE, "SOL-01", "TAC", REALIZADA);
        guardarCita("C-03", OTRO_PACIENTE, "SOL-02", "TAC", REALIZADA);
        guardarCita("C-LEGADA", PACIENTE, null, "TAC", PROGRAMADA);
        guardarRealizacion("R-01", PACIENTE, "C-02", "SOL-01");
        guardarRealizacion("R-02", OTRO_PACIENTE, "C-03", "SOL-02");
        guardarRealizacion("R-03", PACIENTE, "C-04", "SOL-INEXISTENTE");

        // Ejecutar
        var informe = servicio.generarInforme();

        // Comprobar
        assertEquals(List.of(new Espera(URGENTE, 2, 2, 1, 1), new Espera(PREFERENTE, 1, 1, 0, 0),
                new Espera(ORDINARIO, 1, 1, 0, 0)), informe.esperas());
    }

    @Test
    void cp05SoloCanceladasPorTipo() {
        // Preparar
        guardarCita("C-01", PACIENTE, null, "TAC", CANCELADA);
        guardarCita("C-02", PACIENTE, null, "TAC", CANCELADA);
        guardarCita("C-03", PACIENTE, null, "ECO", CANCELADA);
        guardarCita("C-04", PACIENTE, null, "TAC", PROGRAMADA);
        guardarCita("C-05", PACIENTE, null, "ECO", REALIZADA);

        // Ejecutar
        var informe = servicio.generarInforme();

        // Comprobar
        assertEquals(List.of(new Cancelacion("ECO", 1), new Cancelacion("TAC", 2)), informe.cancelaciones());
    }

    @ParameterizedTest(name = "CP-15 {0}, {1}, {2}")
    @CsvSource({
        "DISPONIBLE, ORDINARIO, PENDIENTE_CITACION",
        "DISPONIBLE, PREFERENTE, CITADA",
        "DISPONIBLE, URGENTE, REALIZADA",
        "OCUPADO, ORDINARIO, CITADA",
        "OCUPADO, PREFERENTE, REALIZADA",
        "OCUPADO, URGENTE, PENDIENTE_CITACION",
        "BLOQUEADO, ORDINARIO, REALIZADA",
        "BLOQUEADO, PREFERENTE, PENDIENTE_CITACION",
        "BLOQUEADO, URGENTE, CITADA"
    })
    void cp15CombinacionesPorPares(EstadoHueco estadoHueco, Prioridad prioridad, String estadoSolicitud) {
        // Preparar: hueco y solicitud independientes para comprobar que las categorías no se mezclan.
        guardarHueco("H-MATRIZ", "MED-01", 8, estadoHueco);
        guardarSolicitud("SOL-MATRIZ", prioridad);
        var solicitud = solicitudes.buscarPorId("SOL-MATRIZ");
        solicitud.setEstado(estadoSolicitud);
        solicitudes.actualizar(solicitud);
        if (!SolicitudPrueba.PENDIENTE_CITACION.equals(estadoSolicitud)) {
            boolean realizada = SolicitudPrueba.REALIZADA.equals(estadoSolicitud);
            guardarCita("C-MATRIZ", PACIENTE, "SOL-MATRIZ", "TAC", realizada ? REALIZADA : PROGRAMADA);
            if (realizada) {
                guardarRealizacion("R-MATRIZ", PACIENTE, "C-MATRIZ", "SOL-MATRIZ");
            }
        }

        // Ejecutar
        var informe = servicio.generarInforme();

        // Comprobar
        assertEquals(List.of(new Ocupacion("MED-01", estadoHueco == DISPONIBLE ? 1 : 0,
                estadoHueco == OCUPADO ? 1 : 0, estadoHueco == BLOQUEADO ? 1 : 0)), informe.ocupacion());
        assertEquals(List.of(new Espera(prioridad, 1, 1,
                SolicitudPrueba.PENDIENTE_CITACION.equals(estadoSolicitud) ? 0 : 1,
                SolicitudPrueba.REALIZADA.equals(estadoSolicitud) ? 1 : 0)), informe.esperas());
        assertEquals(List.of(), informe.cancelaciones());
    }

    private void guardarHueco(String id, String medico, int hora, EstadoHueco estado) {
        var hueco = new HuecoAgenda(id, medico, DIA, LocalTime.of(hora, 0), LocalTime.of(hora, 15));
        hueco.setEstado(estado);
        agendas.guardar(hueco);
    }

    private void guardarSolicitud(String id, Prioridad prioridad) {
        solicitudes.guardar(new SolicitudPrueba(id, PACIENTE, "MED-01", "TAC", "Control ficticio",
                "Preparación CU16", prioridad));
    }

    private void guardarCita(String id, String paciente, String solicitud, String tipo, EstadoCita estado) {
        var cita = solicitud == null ? new Cita(id, paciente, DIA.atTime(8, 0), tipo)
                : new Cita(id, paciente, DIA.atTime(8, 0), tipo, solicitud, "H-" + id);
        cita.setEstado(estado);
        citas.guardar(cita);
    }

    private void guardarRealizacion(String id, String paciente, String cita, String solicitud) {
        realizaciones.insertar(PruebaRealizada.registrar(id, paciente, ModalidadPrueba.TAC, "TAC ficticia",
                DIA.atTime(8, 30), cita, solicitud, "MED-01", "TAC", null));
    }
}

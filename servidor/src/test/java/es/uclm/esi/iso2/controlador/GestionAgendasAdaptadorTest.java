
package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;

import es.uclm.esi.iso2.servicio.GestionAgendasMedicos;

class GestionAgendasAdaptadorTest {

    private static final String MEDICO = "MED-101";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 4);

    private static final LocalTime INICIO =
            LocalTime.of(9, 0);

    private static final LocalTime FIN =
            LocalTime.of(9, 30);

    private ServicioControlado servicio;
    private GestionAgendasAdaptador adaptador;

    @BeforeEach
    void preparar() {

        servicio = new ServicioControlado();

        adaptador = new GestionAgendasAdaptador(servicio);
    }

    // ==================================================
    // CPA01: CONVERSIÓN DE ENTIDAD A DTO
    // ==================================================

    @Test
    void cpa01ConvierteHuecoAgendaADto() {

        HuecoAgenda hueco = crearHueco(
                "H-001",
                INICIO,
                FIN,
                EstadoHueco.DISPONIBLE);

        servicio.huecos = List.of(hueco);

        List<HuecoAgendaDto> resultado =
                adaptador.consultarAgendaDiaria(
                        MEDICO, FECHA);

        assertEquals(1, servicio.consultas);

        assertEquals(MEDICO, servicio.ultimoMedico);
        assertEquals(FECHA, servicio.ultimaFecha);

        assertEquals(1, resultado.size());

        HuecoAgendaDto dto = resultado.get(0);

        assertAll(
                () -> assertEquals("H-001", dto.idHueco()),
                () -> assertEquals(MEDICO, dto.idMedico()),
                () -> assertEquals(FECHA, dto.fecha()),
                () -> assertEquals(INICIO, dto.horaInicio()),
                () -> assertEquals(FIN, dto.horaFin()),
                () -> assertEquals(
                        EstadoHuecoDto.DISPONIBLE,
                        dto.estado())
        );

        assertEquals(0, servicio.habilitaciones);
        assertEquals(0, servicio.bloqueos);
        assertEquals(0, servicio.desbloqueos);
    }

    // ==================================================
    // CPA02: CONSULTA DE AGENDA VACÍA
    // ==================================================

    @Test
    void cpa02ConvierteAgendaVacia() {

        servicio.huecos = List.of();

        List<HuecoAgendaDto> resultado =
                adaptador.consultarAgendaDiaria(
                        MEDICO, FECHA);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        assertEquals(1, servicio.consultas);

        assertEquals(MEDICO, servicio.ultimoMedico);
        assertEquals(FECHA, servicio.ultimaFecha);
    }

    // ==================================================
    // CPA03: CONVERSIÓN DE LOS TRES ESTADOS
    // ==================================================

    @Test
    void cpa03ConvierteTodosLosEstados() {

        HuecoAgenda disponible = crearHueco(
                "H-001",
                LocalTime.of(9, 0),
                LocalTime.of(9, 30),
                EstadoHueco.DISPONIBLE);

        HuecoAgenda ocupado = crearHueco(
                "H-002",
                LocalTime.of(9, 30),
                LocalTime.of(10, 0),
                EstadoHueco.OCUPADO);

        HuecoAgenda bloqueado = crearHueco(
                "H-003",
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                EstadoHueco.BLOQUEADO);

        servicio.huecos = List.of(
                disponible,
                ocupado,
                bloqueado);

        List<HuecoAgendaDto> resultado =
                adaptador.consultarAgendaDiaria(
                        MEDICO, FECHA);

        assertEquals(3, resultado.size());

        assertAll(
                () -> assertEquals(
                        "H-001", resultado.get(0).idHueco()),

                () -> assertEquals(
                        EstadoHuecoDto.DISPONIBLE,
                        resultado.get(0).estado()),

                () -> assertEquals(
                        "H-002", resultado.get(1).idHueco()),

                () -> assertEquals(
                        EstadoHuecoDto.OCUPADO,
                        resultado.get(1).estado()),

                () -> assertEquals(
                        "H-003", resultado.get(2).idHueco()),

                () -> assertEquals(
                        EstadoHuecoDto.BLOQUEADO,
                        resultado.get(2).estado())
        );

        assertEquals(1, servicio.consultas);
    }

    // ==================================================
    // CPA04: DELEGACIÓN DE HABILITACIÓN
    // ==================================================

    @Test
    void cpa04DelegaHabilitacionYConvierteResultado() {

        servicio.huecoHabilitado = crearHueco(
                "H-004",
                INICIO,
                FIN,
                EstadoHueco.DISPONIBLE);

        HuecoAgendaDto resultado =
                adaptador.habilitarHuecoAgenda(
                        MEDICO,
                        FECHA,
                        INICIO,
                        FIN);

        assertEquals(1, servicio.habilitaciones);

        assertAll(
                () -> assertEquals(
                        MEDICO, servicio.ultimoMedico),

                () -> assertEquals(
                        FECHA, servicio.ultimaFecha),

                () -> assertEquals(
                        INICIO, servicio.ultimoInicio),

                () -> assertEquals(
                        FIN, servicio.ultimoFin),

                () -> assertEquals(
                        "H-004", resultado.idHueco()),

                () -> assertEquals(
                        MEDICO, resultado.idMedico()),

                () -> assertEquals(
                        FECHA, resultado.fecha()),

                () -> assertEquals(
                        INICIO, resultado.horaInicio()),

                () -> assertEquals(
                        FIN, resultado.horaFin()),

                () -> assertEquals(
                        EstadoHuecoDto.DISPONIBLE,
                        resultado.estado())
        );

        assertEquals(0, servicio.consultas);
        assertEquals(0, servicio.bloqueos);
        assertEquals(0, servicio.desbloqueos);
    }

    // ==================================================
    // CPA05: DELEGACIÓN DE BLOQUEO
    // ==================================================

    @Test
    void cpa05DelegaBloqueoYDevuelveResultado() {

        servicio.resultadoBloqueo = true;

        boolean resultado =
                adaptador.bloquearHuecoAgenda(
                        "H-001", "Mantenimiento");

        assertTrue(resultado);

        assertEquals(1, servicio.bloqueos);

        assertEquals("H-001", servicio.ultimoHueco);

        assertEquals(
                "Mantenimiento",
                servicio.ultimoMotivo);

        // El adaptador debe conservar también
        // una respuesta negativa del servicio.

        servicio.resultadoBloqueo = false;

        assertFalse(
                adaptador.bloquearHuecoAgenda(
                        "H-002", "Ausencia"));

        assertEquals(2, servicio.bloqueos);
        assertEquals("H-002", servicio.ultimoHueco);
        assertEquals("Ausencia", servicio.ultimoMotivo);

        assertEquals(0, servicio.consultas);
        assertEquals(0, servicio.habilitaciones);
        assertEquals(0, servicio.desbloqueos);
    }

    // ==================================================
    // CPA06: DELEGACIÓN DE DESBLOQUEO
    // ==================================================

    @Test
    void cpa06DelegaDesbloqueoYDevuelveResultado() {

        servicio.resultadoDesbloqueo = true;

        boolean resultado =
                adaptador.desbloquearHuecoAgenda(
                        "H-001");

        assertTrue(resultado);

        assertEquals(1, servicio.desbloqueos);
        assertEquals("H-001", servicio.ultimoHueco);

        servicio.resultadoDesbloqueo = false;

        assertFalse(
                adaptador.desbloquearHuecoAgenda(
                        "H-002"));

        assertEquals(2, servicio.desbloqueos);
        assertEquals("H-002", servicio.ultimoHueco);

        assertEquals(0, servicio.consultas);
        assertEquals(0, servicio.habilitaciones);
        assertEquals(0, servicio.bloqueos);
    }

    // ==================================================
    // CPA07: PROPAGACIÓN DE ERRORES FUNCIONALES
    // ==================================================

    @Test
    void cpa07PropagaExcepcionesDelServicio() {

        IllegalArgumentException errorConsulta =
                new IllegalArgumentException(
                        "Identificador incorrecto");

        IllegalArgumentException errorHabilitacion =
                new IllegalArgumentException(
                        "Solapamiento horario");

        IllegalArgumentException errorBloqueo =
                new IllegalArgumentException(
                        "Hueco ocupado");

        IllegalArgumentException errorDesbloqueo =
                new IllegalArgumentException(
                        "Hueco no bloqueado");

        servicio.errorConsulta = errorConsulta;

        servicio.errorHabilitacion = errorHabilitacion;

        servicio.errorBloqueo = errorBloqueo;

        servicio.errorDesbloqueo = errorDesbloqueo;

        assertAll(

                () -> assertSame(
                        errorConsulta,
                        assertThrows(
                                IllegalArgumentException.class,
                                () -> adaptador.consultarAgendaDiaria(
                                        "", FECHA))),

                () -> assertSame(
                        errorHabilitacion,
                        assertThrows(
                                IllegalArgumentException.class,
                                () -> adaptador.habilitarHuecoAgenda(
                                        MEDICO,
                                        FECHA,
                                        INICIO,
                                        FIN))),

                () -> assertSame(
                        errorBloqueo,
                        assertThrows(
                                IllegalArgumentException.class,
                                () -> adaptador.bloquearHuecoAgenda(
                                        "H-001",
                                        "Mantenimiento"))),

                () -> assertSame(
                        errorDesbloqueo,
                        assertThrows(
                                IllegalArgumentException.class,
                                () -> adaptador.desbloquearHuecoAgenda(
                                        "H-001")))
        );

        assertEquals(1, servicio.consultas);
        assertEquals(1, servicio.habilitaciones);
        assertEquals(1, servicio.bloqueos);
        assertEquals(1, servicio.desbloqueos);
    }

    // ==================================================
    // CPA08: DEPENDENCIA NULA
    // ==================================================

    @Test
    void cpa08RechazaServicioNulo() {

        assertThrows(
                NullPointerException.class,
                () -> new GestionAgendasAdaptador(null));
    }

    // ==================================================
    // MÉTODOS AUXILIARES
    // ==================================================

    private static HuecoAgenda crearHueco(
            String idHueco,
            LocalTime inicio,
            LocalTime fin,
            EstadoHueco estado) {

        HuecoAgenda hueco = new HuecoAgenda(
                idHueco,
                MEDICO,
                FECHA,
                inicio,
                fin);

        hueco.setEstado(estado);

        return hueco;
    }

    // ==================================================
    // DOBLE CONTROLADO DEL SERVICIO DEL SERVIDOR
    // ==================================================

    private static final class ServicioControlado
            implements GestionAgendasMedicos {

        private int consultas;
        private int habilitaciones;
        private int bloqueos;
        private int desbloqueos;

        private String ultimoMedico;
        private LocalDate ultimaFecha;

        private LocalTime ultimoInicio;
        private LocalTime ultimoFin;

        private String ultimoHueco;
        private String ultimoMotivo;

        private List<HuecoAgenda> huecos = List.of();

        private HuecoAgenda huecoHabilitado;

        private boolean resultadoBloqueo = true;
        private boolean resultadoDesbloqueo = true;

        private RuntimeException errorConsulta;
        private RuntimeException errorHabilitacion;
        private RuntimeException errorBloqueo;
        private RuntimeException errorDesbloqueo;

        @Override
        public List<HuecoAgenda> consultarAgendaDiaria(
                String idMedico,
                LocalDate fecha) {

            consultas++;

            ultimoMedico = idMedico;
            ultimaFecha = fecha;

            if (errorConsulta != null) {
                throw errorConsulta;
            }

            return huecos;
        }

        @Override
        public HuecoAgenda habilitarHuecoAgenda(
                String idMedico,
                LocalDate fecha,
                LocalTime horaInicio,
                LocalTime horaFin) {

            habilitaciones++;

            ultimoMedico = idMedico;
            ultimaFecha = fecha;

            ultimoInicio = horaInicio;
            ultimoFin = horaFin;

            if (errorHabilitacion != null) {
                throw errorHabilitacion;
            }

            return huecoHabilitado;
        }

        @Override
        public boolean bloquearHuecoAgenda(
                String idHueco,
                String motivo) {

            bloqueos++;

            ultimoHueco = idHueco;
            ultimoMotivo = motivo;

            if (errorBloqueo != null) {
                throw errorBloqueo;
            }

            return resultadoBloqueo;
        }

        @Override
        public boolean desbloquearHuecoAgenda(
                String idHueco) {

            desbloqueos++;

            ultimoHueco = idHueco;

            if (errorDesbloqueo != null) {
                throw errorDesbloqueo;
            }

            return resultadoDesbloqueo;
        }
    }
}

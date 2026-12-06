package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.GestionHistorialPruebasPaciente;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaRealizadaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.persistencia.LecturaPruebasRealizadas;
import es.uclm.esi.iso2.servicio.GestionHistorialPruebasPacienteService;

class HistorialPruebasPacienteAdaptadorTest {

    private static final String DNI_PACIENTE_1 = "12345678A";
    private static final String DNI_PACIENTE_2 = "87654321B";

    private AtomicReference<Optional<IdentidadPaciente.Principal>> identidadActual;
    private GestionHistorialPruebasPaciente servicio;
    private HistorialPruebasPacienteAdaptador adaptador;

    @BeforeEach
    void setUp() {
        List<PruebaRealizada> datos = List.of(
                new PruebaRealizada("PRU-01", DNI_PACIENTE_1, ModalidadPrueba.TAC,
                        "TAC craneal", LocalDateTime.of(2026, 11, 10, 10, 30), true),
                new PruebaRealizada("PRU-02", DNI_PACIENTE_2, ModalidadPrueba.ECOGRAFIA,
                        "Ecografía abdominal", LocalDateTime.of(2026, 11, 11, 11, 0), false));

        LecturaPruebasRealizadas lectura = new LecturaPruebasRealizadas() {
            @Override
            public Optional<PruebaRealizada> buscarPorId(String idPrueba) {
                return datos.stream().filter(p -> p.getIdPrueba().equals(idPrueba)).findFirst();
            }

            @Override
            public Optional<PruebaRealizada> buscarPorCita(String idCita) {
                return Optional.empty();
            }

            @Override
            public List<PruebaRealizada> consultarPorPaciente(String dniPaciente) {
                return datos.stream().filter(p -> p.getDniPaciente().equals(dniPaciente)).toList();
            }

            @Override
            public List<PruebaRealizada> listarRealizaciones() {
                return datos;
            }
        };

        servicio = new GestionHistorialPruebasPacienteService(lectura);
        identidadActual = new AtomicReference<>(
                Optional.of(new IdentidadPaciente.Principal(DNI_PACIENTE_1, Rol.PACIENTE)));
        adaptador = new HistorialPruebasPacienteAdaptador(servicio, identidadActual::get);
    }

    @Test
    @DisplayName("CP-AD-01: Constructor rechaza dependencias nulas")
    void rechazarDependenciasNulas() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new HistorialPruebasPacienteAdaptador(null, identidadActual::get)),
                () -> assertThrows(NullPointerException.class,
                        () -> new HistorialPruebasPacienteAdaptador(servicio, null)));
    }

    @Test
    @DisplayName("CP-AD-02: Sin sesión autenticada lanza SecurityException en todas las operaciones")
    void rechazarSinSesionAutenticada() {
        identidadActual.set(Optional.empty());

        assertAll(
                () -> assertThrows(SecurityException.class, adaptador::consultarHistorialPruebas),
                () -> assertThrows(SecurityException.class,
                        () -> adaptador.consultarHistorialPorModalidad(ModalidadPruebaDto.TAC)),
                () -> assertThrows(SecurityException.class,
                        () -> adaptador.consultarDetallePrueba("PRU-01")));
    }

    @Test
    @DisplayName("CP-AD-03: Rol distinto de PACIENTE o DNI inválido lanza SecurityException")
    void rechazarRolODniNoAutorizado() {
        identidadActual.set(Optional.of(new IdentidadPaciente.Principal(DNI_PACIENTE_1, Rol.MEDICO)));
        assertThrows(SecurityException.class, adaptador::consultarHistorialPruebas);

        identidadActual.set(Optional.of(new IdentidadPaciente.Principal("   ", Rol.PACIENTE)));
        assertThrows(SecurityException.class, adaptador::consultarHistorialPruebas);

        identidadActual.set(Optional.of(new IdentidadPaciente.Principal(null, Rol.PACIENTE)));
        assertThrows(SecurityException.class, adaptador::consultarHistorialPruebas);
    }

    @Test
    @DisplayName("CP-AD-04: Consultar historial devuelve los DTOs del paciente autenticado")
    void consultarHistorialMapeaADto() {
        List<PruebaRealizadaDto> resultado = adaptador.consultarHistorialPruebas();

        assertAll(
                () -> assertEquals(1, resultado.size()),
                () -> assertEquals("PRU-01", resultado.get(0).idPrueba()),
                () -> assertEquals(DNI_PACIENTE_1, resultado.get(0).dniPaciente()),
                () -> assertEquals(ModalidadPruebaDto.TAC, resultado.get(0).modalidad()),
                () -> assertEquals("TAC craneal", resultado.get(0).descripcion()),
                () -> assertTrue(resultado.get(0).informeDisponible()));
    }

    @Test
    @DisplayName("CP-AD-05: Consultar por modalidad filtra DTOs y rechaza modalidad nula")
    void consultarPorModalidadMapeaYValida() {
        List<PruebaRealizadaDto> tacs = adaptador.consultarHistorialPorModalidad(ModalidadPruebaDto.TAC);
        List<PruebaRealizadaDto> ecos = adaptador.consultarHistorialPorModalidad(ModalidadPruebaDto.ECOGRAFIA);

        assertAll(
                () -> assertEquals(1, tacs.size()),
                () -> assertTrue(ecos.isEmpty()),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.consultarHistorialPorModalidad(null)));
    }

    @Test
    @DisplayName("CP-AD-06: Consultar detalle devuelve Optional con DTO si es propia y vacío si es ajena")
    void consultarDetalleDevuelveOptional() {
        Optional<PruebaRealizadaDto> propia = adaptador.consultarDetallePrueba("PRU-01");
        Optional<PruebaRealizadaDto> ajena = adaptador.consultarDetallePrueba("PRU-02");

        assertAll(
                () -> assertTrue(propia.isPresent()),
                () -> assertEquals("PRU-01", propia.get().idPrueba()),
                () -> assertTrue(ajena.isEmpty()));
    }
}
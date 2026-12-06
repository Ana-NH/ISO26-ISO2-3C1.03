package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.persistencia.LecturaPruebasRealizadas;

class GestionHistorialPruebasPacienteServiceTest {

    private static final String DNI_PACIENTE_1 = "12345678A";
    private static final String DNI_PACIENTE_2 = "87654321B";

    private LecturaPruebasDoble lecturaPruebas;
    private GestionHistorialPruebasPacienteService servicio;

    @BeforeEach
    void setUp() {
        lecturaPruebas = new LecturaPruebasDoble();
        lecturaPruebas.agregar(new PruebaRealizada(
                "PRU-01", DNI_PACIENTE_1, ModalidadPrueba.TAC,
                "TAC craneal", LocalDateTime.of(2026, 11, 10, 10, 30), true));
        lecturaPruebas.agregar(new PruebaRealizada(
                "PRU-02", DNI_PACIENTE_1, ModalidadPrueba.RADIOGRAFIA,
                "Radiografía de tórax", LocalDateTime.of(2026, 11, 12, 9, 15), false));
        lecturaPruebas.agregar(new PruebaRealizada(
                "PRU-03", DNI_PACIENTE_2, ModalidadPrueba.TAC,
                "TAC abdominal", LocalDateTime.of(2026, 11, 14, 16, 0), true));

        servicio = new GestionHistorialPruebasPacienteService(lecturaPruebas);
    }

    @Test
    @DisplayName("CP-SV-01: Constructor rechaza dependencia nula")
    void rechazarDependenciaNula() {
        assertThrows(NullPointerException.class, () -> new GestionHistorialPruebasPacienteService(null));
    }

    @Test
    @DisplayName("CP-SV-02: Consultar historial devuelve solo pruebas del paciente en lista inmutable")
    void consultarHistorialDevuelvePruebasDelPaciente() {
        List<PruebaRealizada> historial = servicio.consultarHistorialPruebas("  " + DNI_PACIENTE_1 + "  ");

        assertAll(
                () -> assertEquals(2, historial.size()),
                () -> assertTrue(historial.stream().allMatch(p -> DNI_PACIENTE_1.equals(p.getDniPaciente()))),
                () -> assertThrows(UnsupportedOperationException.class, () -> historial.add(null)));
    }

    @Test
    @DisplayName("CP-SV-03: Consultar historial de paciente sin pruebas devuelve lista vacía")
    void consultarHistorialSinPruebasDevuelveVacia() {
        List<PruebaRealizada> historial = servicio.consultarHistorialPruebas("99999999Z");
        assertTrue(historial.isEmpty());
    }

    @Test
    @DisplayName("CP-SV-04: Consultar historial rechaza DNI nulo, vacío o en blanco")
    void consultarHistorialRechazaDniInvalido() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarHistorialPruebas(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarHistorialPruebas("")),
                () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarHistorialPruebas("   ")));
    }

    @Test
    @DisplayName("CP-SV-05: Consultar por modalidad filtra correctamente y devuelve vacía si no hay coincidencias")
    void consultarHistorialPorModalidadFiltraCorrectamente() {
        List<PruebaRealizada> tacs = servicio.consultarHistorialPorModalidad(DNI_PACIENTE_1, ModalidadPrueba.TAC);
        List<PruebaRealizada> ecos = servicio.consultarHistorialPorModalidad(DNI_PACIENTE_1, ModalidadPrueba.ECOGRAFIA);

        assertAll(
                () -> assertEquals(1, tacs.size()),
                () -> assertEquals("PRU-01", tacs.get(0).getIdPrueba()),
                () -> assertTrue(ecos.isEmpty()));
    }

    @Test
    @DisplayName("CP-SV-06: Consultar por modalidad rechaza DNI inválido o modalidad nula")
    void consultarPorModalidadRechazaParametrosInvalidos() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarHistorialPorModalidad(null, ModalidadPrueba.TAC)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarHistorialPorModalidad("   ", ModalidadPrueba.TAC)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarHistorialPorModalidad(DNI_PACIENTE_1, null)));
    }

    @Test
    @DisplayName("CP-SV-07: Consultar detalle devuelve la prueba si existe y pertenece al paciente")
    void consultarDetallePruebaPropia() {
        PruebaRealizada detalle = servicio.consultarDetallePrueba(" " + DNI_PACIENTE_1 + " ", " PRU-01 ");

        assertAll(
                () -> assertNotNull(detalle),
                () -> assertEquals("PRU-01", detalle.getIdPrueba()),
                () -> assertEquals(DNI_PACIENTE_1, detalle.getDniPaciente()));
    }

    @Test
    @DisplayName("CP-SV-08: Consultar detalle devuelve null si la prueba pertenece a otro paciente o no existe (D-009)")
    void consultarDetallePruebaAjenaOInexistenteDevuelveNull() {
        assertAll(
                () -> assertNull(servicio.consultarDetallePrueba(DNI_PACIENTE_1, "PRU-03")),
                () -> assertNull(servicio.consultarDetallePrueba(DNI_PACIENTE_1, "PRU-99")));
    }

    @Test
    @DisplayName("CP-SV-09: Consultar detalle rechaza DNI o idPrueba nulos/en blanco")
    void consultarDetalleRechazaParametrosInvalidos() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarDetallePrueba(null, "PRU-01")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarDetallePrueba(" ", "PRU-01")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarDetallePrueba(DNI_PACIENTE_1, null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultarDetallePrueba(DNI_PACIENTE_1, "   ")));
    }

    private static final class LecturaPruebasDoble implements LecturaPruebasRealizadas {

        private final List<PruebaRealizada> pruebas = new ArrayList<>();

        void agregar(PruebaRealizada prueba) {
            pruebas.add(prueba);
        }

        @Override
        public Optional<PruebaRealizada> buscarPorId(String idPrueba) {
            return pruebas.stream()
                    .filter(p -> p.getIdPrueba().equals(idPrueba))
                    .findFirst();
        }

        @Override
        public Optional<PruebaRealizada> buscarPorCita(String idCita) {
            return Optional.empty();
        }

        @Override
        public List<PruebaRealizada> consultarPorPaciente(String dniPaciente) {
            return pruebas.stream()
                    .filter(p -> p.getDniPaciente().equals(dniPaciente))
                    .toList();
        }

        @Override
        public List<PruebaRealizada> listarRealizaciones() {
            return List.copyOf(pruebas);
        }
    }
}
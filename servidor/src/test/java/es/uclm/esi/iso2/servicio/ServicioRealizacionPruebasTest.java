package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

class ServicioRealizacionPruebasTest {
    private final EntornoCu10 entorno = new EntornoCu10();

    @Test
    @DisplayName("CP-C-01 · consulta por fecha, titularidad y datos del DTO")
    void consultaCitasSeleccionables() {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        entorno.preparar("C2", "S2", "H2", OTRO_PACIENTE, OTRO_MEDICO, EstadoCita.CONFIRMADA, FECHA);
        entorno.preparar("C3", "S3", "H3", PACIENTE, MEDICO, EstadoCita.PROGRAMADA, FECHA.plusDays(1));
        var futuro = FECHA.plusHours(1);
        entorno.preparar("C4", "S4", "H4", PACIENTE, MEDICO, EstadoCita.CONFIRMADA, futuro);
        assertEquals(List.of(
                new CitaRealizacionDto(CITA, HUECO, PACIENTE, TIPO, FECHA, EstadoCitaDto.PROGRAMADA),
                new CitaRealizacionDto("C4", "H4", PACIENTE, TIPO, futuro, EstadoCitaDto.CONFIRMADA)),
                contrato().consultarCitas(FECHA.toLocalDate()));
        assertEquals(0, entorno.reloj.lecturas());
    }

    @Test
    @DisplayName("CP-C-02 · agenda vacía e inmodificable")
    void consultaAgendaVacia() {
        var citas = contrato().consultarCitas(FECHA.toLocalDate());
        assertTrue(citas.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> citas.add(null));
    }

    @Test
    @DisplayName("CP-C-03 · fecha nula con sesión válida")
    void rechazaFechaNula() {
        var contrato = contrato();
        entorno.rechazar(IllegalArgumentException.class, () -> contrato.consultarCitas(null));
    }

    @ParameterizedTest(name = "CP-C-04 · {0}")
    @EnumSource(EstadoCita.class)
    void filtraEstados(EstadoCita estado) {
        entorno.base(estado, FECHA);
        boolean seleccionable = estado == EstadoCita.PROGRAMADA || estado == EstadoCita.CONFIRMADA;
        assertEquals(seleccionable ? List.of(CITA) : List.of(), ids(contrato()));
    }

    @ParameterizedTest(name = "CP-C-05 · {0}")
    @MethodSource("incoherencias")
    void omiteCitaIncoherente(Incoherencia variante) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        entorno.preparar("TESTIGO", "ST", "HT", PACIENTE, MEDICO, EstadoCita.CONFIRMADA, FECHA.plusHours(1));
        alterar(variante);
        assertEquals(List.of("TESTIGO"), ids(contrato()));
    }

    static Stream<Incoherencia> incoherencias() {
        return Arrays.stream(Incoherencia.values());
    }

    @Test
    @DisplayName("CP-C-06 · orden temporal, desempate e inmutabilidad")
    void ordenaYDevuelveListaInmodificable() {
        entorno.preparar("C3", "S3", "H3", PACIENTE, MEDICO, EstadoCita.PROGRAMADA, FECHA.plusHours(1));
        entorno.preparar("C2", "S2", "H2", PACIENTE, MEDICO, EstadoCita.PROGRAMADA, FECHA);
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = contrato();
        var citas = contrato.consultarCitas(FECHA.toLocalDate());
        assertEquals(List.of(CITA, "C2", "C3"), citas.stream().map(CitaRealizacionDto::idCita).toList());
        assertThrows(UnsupportedOperationException.class, () -> citas.add(citas.getFirst()));
        assertThrows(UnsupportedOperationException.class, () -> citas.set(0, citas.getLast()));
        assertEquals(citas, contrato.consultarCitas(FECHA.toLocalDate()));
    }

    private record Fila(String id, EstadoCita estado, long nanos, String texto, boolean activo) {
        @Override public String toString() { return id; }
    }

    private static final List<Fila> MATRIZ = List.of(
            new Fila("CP-PW-01", EstadoCita.PROGRAMADA, 0, null, true),
            new Fila("CP-PW-02", EstadoCita.CONFIRMADA, 0, "   ", true),
            new Fila("CP-PW-03", EstadoCita.PROGRAMADA, 0, "Observación sintética", false),
            new Fila("CP-PW-04", EstadoCita.CONFIRMADA, 1, null, false),
            new Fila("CP-PW-05", EstadoCita.PROGRAMADA, 1, "   ", false),
            new Fila("CP-PW-06", EstadoCita.CONFIRMADA, 1, "Observación sintética", true),
            new Fila("CP-PW-07", EstadoCita.PROGRAMADA, Duration.ofDays(1).toNanos(), null, true),
            new Fila("CP-PW-08", EstadoCita.CONFIRMADA, Duration.ofDays(1).toNanos(), "   ", true),
            new Fila("CP-PW-09", EstadoCita.PROGRAMADA, Duration.ofDays(1).toNanos(), "Observación sintética", false));

    static Stream<Fila> matriz() {
        return MATRIZ.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matriz")
    void registraSegunMatrizPairwise(Fila fila) {
        entorno.base(fila.estado(), FECHA);
        if (!fila.activo()) {
            entorno.gestionPacientes.darBajaPaciente(PACIENTE);
        }
        entorno.reloj.fijar(INSTANTE.plusNanos(fila.nanos()));
        var anterior = entorno.estado();
        var seleccionado = contrato().consultarCitas(FECHA.toLocalDate()).getFirst();
        var dto = contrato().registrarRealizacion(new DatosRealizacionPruebaDto(seleccionado.idCita(),
                seleccionado.idHueco(), seleccionado.fechaProgramada(), fila.texto()));
        String incidencia = fila.texto() == null || fila.texto().isBlank() ? null : "Observación sintética";
        entorno.comprobarRegistro(anterior, dto, FECHA.plusNanos(fila.nanos()), incidencia);
        assertEquals(1, entorno.reloj.lecturas());
        assertEquals(1, entorno.consultasCatalogo.get());
    }

    @Test
    @DisplayName("CP-PW-01–09 · proyección independiente de los 37 pares factibles")
    void compruebaParesFactibles() {
        var niveles = List.of(
                List.of(EstadoCita.PROGRAMADA, EstadoCita.CONFIRMADA),
                List.of(0L, 1L, Duration.ofDays(1).toNanos()),
                Arrays.asList(null, "   ", "Observación sintética"),
                List.of(false, true));
        var filas = MATRIZ.stream().map(f -> campos(f.estado(), f.nanos(), f.texto(), f.activo())).toList();
        assertEquals(9, new HashSet<>(filas).size());
        int cubiertos = 0;
        for (int izquierda = 0; izquierda < niveles.size(); izquierda++) {
            for (int derecha = izquierda + 1; derecha < niveles.size(); derecha++) {
                Set<List<Object>> factibles = new HashSet<>();
                for (Object a : niveles.get(izquierda)) {
                    for (Object b : niveles.get(derecha)) {
                        factibles.add(campos(a, b));
                    }
                }
                Set<List<Object>> observados = new HashSet<>();
                for (var fila : filas) {
                    observados.add(campos(fila.get(izquierda), fila.get(derecha)));
                }
                assertEquals(factibles, observados, "Factores " + izquierda + " y " + derecha);
                cubiertos += observados.size();
            }
        }
        assertEquals(37, cubiertos);
    }

    @ParameterizedTest(name = "CP-R-01 · {0}")
    @MethodSource("datosInvalidos")
    void rechazaRegistroInvalido(String variante, DatosRealizacionPruebaDto datos) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = contrato();
        entorno.rechazar(IllegalArgumentException.class, () -> contrato.registrarRealizacion(datos));
        comprobarSinProveedores();
    }

    static Stream<Arguments> datosInvalidos() {
        return Stream.concat(Stream.of(Arguments.of("DTO nulo", null),
                Arguments.of("fecha nula", new DatosRealizacionPruebaDto(CITA, HUECO, null, null))),
                Stream.of(null, "", "   ").flatMap(id -> Stream.of(
                        Arguments.of("cita [" + id + "]", new DatosRealizacionPruebaDto(id, HUECO, FECHA, null)),
                        Arguments.of("hueco [" + id + "]", new DatosRealizacionPruebaDto(CITA, id, FECHA, null)))));
    }

    @ParameterizedTest(name = "CP-R-02 · hueco {0}, fecha {1}")
    @MethodSource("seleccionesObsoletas")
    void rechazaSeleccionObsoleta(String hueco, LocalDateTime fecha) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = contrato();
        entorno.rechazar(IllegalStateException.class,
                () -> contrato.registrarRealizacion(new DatosRealizacionPruebaDto(CITA, hueco, fecha, null)));
        comprobarSinProveedores();
    }

    static Stream<Arguments> seleccionesObsoletas() {
        return Stream.of(Arguments.of("otro", FECHA), Arguments.of(HUECO, FECHA.plusMinutes(1)),
                Arguments.of("otro", FECHA.plusMinutes(1)));
    }

    @ParameterizedTest(name = "CP-R-03 · {0}")
    @EnumSource(value = EstadoCita.class, names = {"CAMBIO_SOLICITADO", "CANCELADA", "REALIZADA"})
    void rechazaEstadosIncompatibles(EstadoCita estado) {
        entorno.base(estado, FECHA);
        entorno.rechazar(IllegalStateException.class, () -> entorno.registrar(null));
        comprobarSinProveedores();
    }

    @ParameterizedTest(name = "CP-R-04 · {0}")
    @EnumSource(value = Incoherencia.class, names = {
            "HEREDADA", "HUECO_AUSENTE", "DISPONIBLE", "BLOQUEADO", "SIN_ASOCIACION", "OTRA_CITA"})
    void rechazaAsignacionIncoherente(Incoherencia variante) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        alterar(variante);
        entorno.rechazar(SecurityException.class, () -> entorno.registrar(null));
        comprobarSinProveedores();
    }

    @ParameterizedTest(name = "CP-R-05 · {0}")
    @EnumSource(value = Incoherencia.class, names = {
            "SOLICITUD_AUSENTE", "PENDIENTE", "REALIZADA", "OTRO_DNI", "OTRO_TIPO", "OTRA_HORA"})
    void rechazaSolicitudOHoraIncoherente(Incoherencia variante) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        alterar(variante);
        entorno.rechazar(IllegalStateException.class, () -> entorno.registrar(null));
        comprobarSinProveedores();
    }

    @Test
    @DisplayName("CP-R-06 · duplicado tras registro válido")
    void rechazaDuplicado() {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = contrato();
        var anterior = entorno.estado();
        var dto = contrato.registrarRealizacion(seleccion());
        entorno.comprobarRegistro(anterior, dto, FECHA, null);
        entorno.rechazar(IllegalStateException.class, () -> contrato.registrarRealizacion(seleccion()));
        assertEquals(dto.idPrueba(), entorno.realizaciones.buscarPorCita(CITA).orElseThrow().getIdPrueba());
        assertEquals(1, entorno.consultasCatalogo.get());
    }

    @Test
    @DisplayName("CP-R-07 · realización previa con cita todavía abierta")
    void rechazaDuplicadoEnCitaAbierta() {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        entorno.realizaciones.insertar(prueba("PREVIA", CITA, PACIENTE));
        entorno.rechazar(IllegalStateException.class, () -> entorno.registrar(null));
        comprobarSinProveedores();
    }

    @ParameterizedTest(name = "CP-I-01 · variante {index}")
    @MethodSource("incidencias")
    void normalizaIncidencias(String texto, String esperado) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var anterior = entorno.estado();
        var dto = contrato().registrarRealizacion(new DatosRealizacionPruebaDto(CITA, HUECO, FECHA, texto));
        entorno.comprobarRegistro(anterior, dto, FECHA, esperado);
    }

    static Stream<Arguments> incidencias() {
        return Stream.of(Arguments.of("", null), Arguments.of("X", "X"),
                Arguments.of("  texto  ", "texto"), Arguments.of("  línea 1\nlínea 2  ", "línea 1\nlínea 2"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalogosInvalidos")
    void rechazaMetadatosInvalidos(String id, es.uclm.esi.iso2.integracion.CatalogoTiposPrueba catalogo) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        entorno.catalogo = catalogo;
        var error = entorno.rechazar(IllegalStateException.class, () -> entorno.registrar(null));
        assertEquals("No se pudieron obtener metadatos válidos del tipo de prueba.", error.getMessage());
        assertNull(error.getCause());
        assertEquals(1, entorno.consultasCatalogo.get());
    }

    static Stream<Arguments> catalogosInvalidos() {
        return Stream.of(
                catalogo("CP-K-01 · ausente", codigo -> Optional.empty()),
                catalogo("CP-K-02 · modalidad nula", codigo -> Optional.of(new TipoPruebaCatalogo(null, DESCRIPCION))),
                catalogo("CP-K-02 · descripción nula", codigo -> Optional.of(new TipoPruebaCatalogo(METADATOS.modalidad(), null))),
                catalogo("CP-K-02 · descripción vacía", codigo -> Optional.of(new TipoPruebaCatalogo(METADATOS.modalidad(), ""))),
                catalogo("CP-K-02 · descripción blanca", codigo -> Optional.of(new TipoPruebaCatalogo(METADATOS.modalidad(), "   "))),
                catalogo("CP-K-03 · respuesta nula", codigo -> null),
                catalogo("CP-K-04 · excepción", codigo -> { throw new IllegalStateException("detalle privado"); }));
    }

    private static Arguments catalogo(String id, es.uclm.esi.iso2.integracion.CatalogoTiposPrueba catalogo) {
        return Arguments.of(id, catalogo);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "CP-T-01, 2026-02-10T10:00, 2026-02-10T08:59:59.999999999Z, 1",
        "CP-T-02, 2026-10-25T02:30, 2026-10-25T04:00:00Z, 0",
        "CP-T-03, 2026-03-29T02:30, 2026-03-29T04:00:00Z, 0"
    })
    void rechazaInstanteNoPermitido(String id, LocalDateTime fecha, String reloj, int lecturas) {
        entorno.base(EstadoCita.PROGRAMADA, fecha);
        entorno.reloj.fijar(Instant.parse(reloj));
        entorno.rechazar(IllegalStateException.class, () -> entorno.registrar(null));
        assertEquals(lecturas, entorno.reloj.lecturas());
        assertEquals(0, entorno.consultasCatalogo.get());
    }

    @ParameterizedTest(name = "{0} · {1}")
    @CsvSource({
        "CP-T-04, 2026-03-29T01:59:59.999999999, 2026-03-29T00:59:59.999999999Z, 2026-03-29T01:59:59.999999999",
        "CP-T-04, 2026-03-29T03:00, 2026-03-29T01:00:00Z, 2026-03-29T03:00",
        "CP-T-05, 2026-10-25T01:59:59.999999999, 2026-10-24T23:59:59.999999999Z, 2026-10-25T01:59:59.999999999",
        "CP-T-05, 2026-10-25T03:00, 2026-10-25T02:00:00Z, 2026-10-25T03:00",
        "CP-T-06, 2026-10-25T01:55, 2026-10-25T01:10:00Z, 2026-10-25T02:10",
        "CP-T-07, 2026-02-10T10:00, 2026-02-10T09:00:00Z, 2026-02-10T10:00"
    })
    void validaInstanteProgramado(String id, LocalDateTime fecha, String reloj, LocalDateTime esperada) {
        entorno.base(EstadoCita.PROGRAMADA, fecha);
        entorno.reloj.fijar(Instant.parse(reloj));
        var anterior = entorno.estado();
        var dto = contrato().registrarRealizacion(new DatosRealizacionPruebaDto(CITA, HUECO, fecha, null));
        entorno.comprobarRegistro(anterior, dto, esperada, null);
        assertEquals(1, entorno.reloj.lecturas());
    }

    private GestionRealizacionPruebas contrato() {
        return entorno.contrato(referencia(entorno.sesiones, DNI_MEDICO), IDENTIDADES);
    }

    private static List<String> ids(GestionRealizacionPruebas contrato) {
        return contrato.consultarCitas(FECHA.toLocalDate()).stream().map(CitaRealizacionDto::idCita).toList();
    }

    private void comprobarSinProveedores() {
        assertEquals(0, entorno.reloj.lecturas());
        assertEquals(0, entorno.consultasCatalogo.get());
    }

    private enum Incoherencia {
        CITA_AUSENTE, HEREDADA, HUECO_AUSENTE, DISPONIBLE, BLOQUEADO, SIN_ASOCIACION, OTRA_CITA,
        SOLICITUD_AUSENTE, PENDIENTE, REALIZADA, OTRO_DNI, OTRO_TIPO, OTRA_HORA
    }

    private void alterar(Incoherencia variante) {
        switch (variante) {
            case CITA_AUSENTE -> entorno.citas.restaurar(CITA, null);
            case HEREDADA -> entorno.guardarCita(CITA, null, null, PACIENTE, EstadoCita.PROGRAMADA, FECHA);
            case HUECO_AUSENTE -> entorno.guardarCita(CITA, SOLICITUD, "ausente", PACIENTE, EstadoCita.PROGRAMADA, FECHA);
            case DISPONIBLE -> entorno.guardarHueco(HUECO, MEDICO, FECHA, EstadoHueco.DISPONIBLE, CITA);
            case BLOQUEADO -> entorno.guardarHueco(HUECO, MEDICO, FECHA, EstadoHueco.BLOQUEADO, CITA);
            case SIN_ASOCIACION -> entorno.guardarHueco(HUECO, MEDICO, FECHA, EstadoHueco.OCUPADO, null);
            case OTRA_CITA -> entorno.guardarHueco(HUECO, MEDICO, FECHA, EstadoHueco.OCUPADO, "otra");
            case SOLICITUD_AUSENTE -> entorno.guardarCita(CITA, "ausente", HUECO, PACIENTE, EstadoCita.PROGRAMADA, FECHA);
            case PENDIENTE -> entorno.guardarSolicitud(SOLICITUD, PACIENTE, TIPO, SolicitudPrueba.PENDIENTE_CITACION);
            case REALIZADA -> entorno.guardarSolicitud(SOLICITUD, PACIENTE, TIPO, SolicitudPrueba.REALIZADA);
            case OTRO_DNI -> entorno.guardarSolicitud(SOLICITUD, OTRO_PACIENTE, TIPO, SolicitudPrueba.CITADA);
            case OTRO_TIPO -> entorno.guardarSolicitud(SOLICITUD, PACIENTE, "TIPO-DISTINTO", SolicitudPrueba.CITADA);
            case OTRA_HORA -> entorno.guardarHueco(HUECO, MEDICO, FECHA.plusMinutes(1), EstadoHueco.OCUPADO, CITA);
        }
    }
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.contratos.Rol.MEDICO;
import static es.uclm.esi.iso2.contratos.Rol.PACIENTE;
import static es.uclm.esi.iso2.modelo.TipoNotificacion.DISPONIBILIDAD_INFORME;
import static es.uclm.esi.iso2.modelo.TipoNotificacion.PREPARACION_PREVIA;
import static es.uclm.esi.iso2.modelo.TipoNotificacion.RECORDATORIO_CITA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.modelo.TipoNotificacion;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble.Clave;

class GestionNotificacionesPacienteServiceTest {

    private static final String DNI_A = "12345678A";
    private static final String DNI_B = "99999999X";
    private static final String DNI_C = "99999999Z";
    private static final Aviso N1 = new Aviso("NOTIF-001", DNI_A, RECORDATORIO_CITA,
            "Recuerde su cita de prueba", LocalDateTime.of(2026, 4, 14, 9, 0), false);
    private static final Aviso N2 = new Aviso("NOTIF-002", DNI_A, PREPARACION_PREVIA,
            "Instrucciones ficticias de preparación", LocalDateTime.of(2026, 4, 13, 18, 30), false);
    private static final Aviso N3 = new Aviso("NOTIF-003", DNI_B, DISPONIBILIDAD_INFORME,
            "Está disponible su informe de prueba", LocalDateTime.of(2026, 4, 12, 12, 15), false);

    private int llamadasIdentidad;
    private Optional<Principal> principal;
    private final IdentidadPaciente identidad = () -> {
        llamadasIdentidad++;
        return principal;
    };
    private AlmacenNotificacionesDoble almacen;
    private GestionNotificacionesPacienteService servicio;

    @BeforeEach
    void prepararServicio() {
        principal = Perfil.A.principal;
        almacen = new AlmacenNotificacionesDoble(List.of(N1.nuevo(), N2.nuevo(), N3.nuevo()));
        servicio = new GestionNotificacionesPacienteService(identidad, almacen);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"CP-S01, TODAS", "CP-S07, PENDIENTES"})
    void consultaAutorizada(String caso, Operacion operacion) {
        // Preparar: titular A y almacén con los tres avisos.

        // Ejecutar
        var resultado = consultar(operacion, DNI_A);

        // Comprobar
        comprobarAvisos(resultado, N1, N2);
        comprobarAccesos(1, List.of(DNI_A), List.of());
        comprobarAvisos(almacen.estado(), N1, N2, N3);
    }

    @Test
    @DisplayName("CP-S13")
    void marcadoAutorizadoAplicaElCambioDelegado() {
        // Preparar
        var clave = N1.clave();

        // Ejecutar
        boolean resultado = servicio.marcarComoLeida(clave.dniPaciente(), clave.idNotificacion());

        // Comprobar
        assertTrue(resultado);
        comprobarAccesos(1, List.of(), List.of(clave));
        comprobarAvisos(almacen.estado(), N1.leido(), N2, N3);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(nullValues = "NULL", textBlock = """
            CP-S02, TODAS, 12345678A, NULL, B, SE
            CP-S03, TODAS, 12345678A, NULL, S, SE
            CP-S04, TODAS, 12345678A, NULL, MED, SE
            CP-S05, TODAS, 12345678A, NULL, ADM, SE
            CP-S06, TODAS, 12345678A, NULL, SYS, SE
            CP-S08, PENDIENTES, 12345678A, NULL, B, SE
            CP-S09, PENDIENTES, 12345678A, NULL, S, SE
            CP-S10, PENDIENTES, 12345678A, NULL, MED, SE
            CP-S11, PENDIENTES, 12345678A, NULL, ADM, SE
            CP-S12, PENDIENTES, 12345678A, NULL, SYS, SE
            CP-S14, MARCAR, 12345678A, NOTIF-001, B, SE
            CP-S15, MARCAR, 12345678A, NOTIF-001, S, SE
            CP-S16, MARCAR, 12345678A, NOTIF-001, MED, SE
            CP-S17, MARCAR, 12345678A, NOTIF-001, ADM, SE
            CP-S18, MARCAR, 12345678A, NOTIF-001, SYS, SE
            CP-S19, MARCAR, NULL, '', S, VD
            CP-S20, MARCAR, '', NULL, A, VD
            CP-S21, MARCAR, ' ', ' ', A, VD
            CP-S22, TODAS, NULL, NULL, A, VD
            CP-S23, TODAS, '', NULL, B, VD
            CP-S24, TODAS, ' ', NULL, B, VD
            CP-S25, MARCAR, NULL, NULL, B, VD
            CP-S26, MARCAR, NULL, ' ', MED, VD
            CP-S27, MARCAR, '', '', MED, VD
            CP-S28, MARCAR, '', ' ', S, VD
            CP-S29, MARCAR, ' ', NULL, S, VD
            CP-S30, MARCAR, ' ', '', ADM, VD
            CP-S31, PENDIENTES, NULL, NULL, ADM, VD
            CP-S32, PENDIENTES, '', NULL, ADM, VD
            CP-S33, PENDIENTES, ' ', NULL, MED, VD
            CP-S34, MARCAR, NULL, NULL, SYS, VD
            CP-S35, MARCAR, '', '', SYS, VD
            CP-S36, MARCAR, ' ', ' ', SYS, VD
            CP-S37, MARCAR, 12345678A, NULL, MED, VI
            CP-S38, MARCAR, 12345678A, '', A, VI
            CP-S39, MARCAR, 12345678A, ' ', B, VI
            CP-S40, MARCAR, NULL, NULL, ADM, VD
            CP-S41, MARCAR, NULL, '', B, VD
            CP-S42, MARCAR, NULL, ' ', ADM, VD
            CP-S43, MARCAR, NULL, NOTIF-001, A, VD
            CP-S44, MARCAR, '', NOTIF-001, A, VD
            CP-S45, MARCAR, ' ', NOTIF-001, A, VD
            """)
    void rechazaEntradasOSesion(String caso, Operacion operacion, String dni, String id,
            Perfil perfil, Rechazo rechazo) {
        // Preparar
        principal = perfil.principal;

        // Ejecutar
        var error = assertThrowsExactly(rechazo.tipo, () -> ejecutar(operacion, dni, id));

        // Comprobar
        assertEquals(rechazo.mensaje, error.getMessage());
        comprobarAccesos(rechazo.llamadasIdentidad, List.of(), List.of());
        comprobarAvisos(almacen.estado(), N1, N2, N3);
    }

    static Stream<Arguments> conjuntosDeConsulta() {
        return Stream.of(
                Arguments.of("CP-F01", Operacion.TODAS, DNI_C, List.of(), List.of()),
                Arguments.of("CP-F02", Operacion.PENDIENTES, DNI_C, List.of(), List.of()),
                Arguments.of("CP-F03", Operacion.TODAS, DNI_A, List.of(), List.of(N1, N2)),
                Arguments.of("CP-F04", Operacion.PENDIENTES, DNI_A, List.of(), List.of(N1, N2)),
                Arguments.of("CP-F05", Operacion.TODAS, DNI_B, List.of(N3.clave()), List.of(N3.leido())),
                Arguments.of("CP-F06", Operacion.PENDIENTES, DNI_B, List.of(N3.clave()), List.of()),
                Arguments.of("CP-F07", Operacion.TODAS, DNI_A, List.of(N1.clave()), List.of(N1.leido(), N2)),
                Arguments.of("CP-F08", Operacion.PENDIENTES, DNI_A, List.of(N1.clave()), List.of(N2)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("conjuntosDeConsulta")
    void consultaConjuntosDelTitular(String caso, Operacion operacion, String dni,
            List<Clave> avisosLeidos, List<Aviso> esperados) {
        // Preparar
        habilitarPaciente(dni);
        var datos = List.of(N1, N2, N3).stream()
                .map(aviso -> (avisosLeidos.contains(aviso.clave()) ? aviso.leido() : aviso).nuevo())
                .toList();
        almacen = new AlmacenNotificacionesDoble(datos);
        servicio = new GestionNotificacionesPacienteService(identidad, almacen);

        // Ejecutar
        var resultado = consultar(operacion, dni);

        // Comprobar
        assertEquals(esperados, capturarAvisos(resultado));
        comprobarAccesos(1, List.of(dni), List.of());
    }

    @Test
    @DisplayName("CP-F09")
    void consultaAlSegundoTitular() {
        // Preparar
        habilitarPaciente(DNI_B);

        // Ejecutar
        var todas = servicio.consultarNotificaciones(DNI_B);
        var pendientes = servicio.consultarNotificacionesNoLeidas(DNI_B);

        // Comprobar
        comprobarAvisos(todas, N3);
        comprobarAvisos(pendientes, N3);
        comprobarAccesos(2, List.of(DNI_B, DNI_B), List.of());
    }

    @Test
    @DisplayName("CP-F10")
    void marcadoRepetidoEsIdempotente() {
        // Preparar
        var antes = capturarAvisos(servicio.consultarNotificacionesNoLeidas(DNI_A));
        var clave = N1.clave();

        // Ejecutar
        boolean primerMarcado = servicio.marcarComoLeida(DNI_A, clave.idNotificacion());
        var todasTrasPrimero = capturarAvisos(servicio.consultarNotificaciones(DNI_A));
        var pendientesTrasPrimero = capturarAvisos(servicio.consultarNotificacionesNoLeidas(DNI_A));
        boolean segundoMarcado = servicio.marcarComoLeida(DNI_A, clave.idNotificacion());
        var todasTrasSegundo = capturarAvisos(servicio.consultarNotificaciones(DNI_A));
        var pendientesTrasSegundo = capturarAvisos(servicio.consultarNotificacionesNoLeidas(DNI_A));

        // Comprobar
        assertEquals(List.of(N1, N2), antes);
        assertTrue(primerMarcado);
        assertTrue(segundoMarcado);
        assertEquals(List.of(N1.leido(), N2), todasTrasPrimero);
        assertEquals(List.of(N1.leido(), N2), todasTrasSegundo);
        assertEquals(List.of(N2), pendientesTrasPrimero);
        assertEquals(List.of(N2), pendientesTrasSegundo);
        comprobarAccesos(7, List.of(DNI_A, DNI_A, DNI_A, DNI_A, DNI_A), List.of(clave, clave));
        comprobarAvisos(almacen.estado(), N1.leido(), N2, N3);
    }

    @Test
    @DisplayName("CP-F11")
    void marcaAvisoDelSegundoTitular() {
        // Preparar
        habilitarPaciente(DNI_B);
        var clave = N3.clave();

        // Ejecutar
        boolean marcado = servicio.marcarComoLeida(DNI_B, clave.idNotificacion());
        var todas = servicio.consultarNotificaciones(DNI_B);
        var pendientes = servicio.consultarNotificacionesNoLeidas(DNI_B);

        // Comprobar
        assertTrue(marcado);
        comprobarAvisos(todas, N3.leido());
        comprobarAvisos(pendientes);
        comprobarAccesos(3, List.of(DNI_B, DNI_B), List.of(clave));
        comprobarAvisos(almacen.estado(), N1, N2, N3.leido());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"CP-F12, NOTIF-003", "CP-F13, NOTIF-INEXISTENTE", "CP-F15, 'NOTIF-001 '"})
    void marcadoSinAvisoPropioDevuelveFalse(String caso, String id) {
        // Preparar
        var clave = new Clave(DNI_A, id);

        // Ejecutar
        boolean marcado = servicio.marcarComoLeida(DNI_A, id);

        // Comprobar
        assertFalse(marcado);
        comprobarAccesos(1, List.of(), List.of(clave));
        comprobarAvisos(almacen.estado(), N1, N2, N3);
    }

    @Test
    @DisplayName("CP-F14")
    void comparaDniLiteralmente() {
        // Preparar
        String dniConEspacio = DNI_A + " ";

        // Ejecutar
        var error = assertThrowsExactly(SecurityException.class,
                () -> servicio.consultarNotificaciones(dniConEspacio));

        // Comprobar
        assertEquals(Rechazo.SE.mensaje, error.getMessage());
        comprobarAccesos(1, List.of(), List.of());
    }

    @Test
    @DisplayName("CP-F16")
    void lasListasDeConsultaNoSePuedenModificar() {
        // Preparar
        var todas = servicio.consultarNotificaciones(DNI_A);
        var pendientes = servicio.consultarNotificacionesNoLeidas(DNI_A);

        // Ejecutar y comprobar
        assertThrowsExactly(UnsupportedOperationException.class, todas::clear);
        assertThrowsExactly(UnsupportedOperationException.class, pendientes::clear);
        comprobarAvisos(todas, N1, N2);
        comprobarAvisos(pendientes, N1, N2);
        comprobarAccesos(2, List.of(DNI_A, DNI_A), List.of());
    }

    @Test
    @DisplayName("CP-F17")
    void modificarCopiaConsultadaNoActualizaElAlmacen() {
        // Preparar
        Notificacion copia = servicio.consultarNotificaciones(DNI_A).getFirst();

        // Ejecutar
        copia.marcarComoLeida();
        var pendientes = servicio.consultarNotificacionesNoLeidas(DNI_A);

        // Comprobar
        comprobarAvisos(List.of(copia), N1.leido());
        comprobarAvisos(pendientes, N1, N2);
        comprobarAccesos(2, List.of(DNI_A, DNI_A), List.of());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(nullValues = "NULL", textBlock = """
            CP-Q01, true, true, NULL
            CP-Q02, false, true, identidadPaciente no puede ser nula
            CP-Q03, true, false, almacen no puede ser nulo
            CP-Q04, false, false, identidadPaciente no puede ser nula
            """)
    void validaLasDependenciasDelConstructor(String caso, boolean conIdentidad, boolean conAlmacen,
            String mensajeEsperado) {
        // Preparar
        var identidadInyectada = conIdentidad ? identidad : null;
        var almacenInyectado = conAlmacen ? almacen : null;

        if (mensajeEsperado == null) {
            // Ejecutar
            var instancia = new GestionNotificacionesPacienteService(identidadInyectada, almacenInyectado);

            // Comprobar
            assertNotNull(instancia);
        } else {
            // Ejecutar
            var error = assertThrowsExactly(NullPointerException.class,
                    () -> new GestionNotificacionesPacienteService(identidadInyectada, almacenInyectado));

            // Comprobar
            assertEquals(mensajeEsperado, error.getMessage());
        }
        comprobarAccesos(0, List.of(), List.of());
    }

    @Test
    @DisplayName("CP-Q05")
    void vuelveAConsultarLaIdentidadEnCadaLlamada() {
        // Preparar: la misma instancia empieza con identidad A.

        // Ejecutar
        var primera = servicio.consultarNotificaciones(DNI_A);
        principal = Optional.empty();
        var error = assertThrowsExactly(SecurityException.class, () -> servicio.consultarNotificaciones(DNI_A));
        habilitarPaciente(DNI_B);
        var tercera = servicio.consultarNotificaciones(DNI_B);

        // Comprobar
        comprobarAvisos(primera, N1, N2);
        assertEquals(Rechazo.SE.mensaje, error.getMessage());
        comprobarAvisos(tercera, N3);
        comprobarAccesos(3, List.of(DNI_A, DNI_B), List.of());
    }

    @ParameterizedTest(name = "{0} ({1})")
    @CsvSource({"CP-Q06, TODAS", "CP-Q06, PENDIENTES"})
    void propagaElFalloDeLectura(String caso, Operacion operacion) {
        // Preparar
        var fallo = new IllegalStateException("Fallo simulado de lectura");
        almacen.fallarLecturaCon(fallo);

        // Ejecutar
        var error = assertThrowsExactly(IllegalStateException.class, () -> consultar(operacion, DNI_A));

        // Comprobar
        assertSame(fallo, error);
        comprobarAccesos(1, List.of(DNI_A), List.of());
    }

    @Test
    @DisplayName("CP-Q07")
    void propagaElFalloDeEscrituraSinReintentar() {
        // Preparar
        var fallo = new IllegalStateException("Fallo simulado de escritura");
        almacen.fallarEscrituraCon(fallo);

        // Ejecutar
        var error = assertThrowsExactly(IllegalStateException.class,
                () -> servicio.marcarComoLeida(DNI_A, N1.id()));

        // Comprobar
        assertSame(fallo, error);
        comprobarAccesos(1, List.of(), List.of(N1.clave()));
        comprobarAvisos(almacen.estado(), N1, N2, N3);
    }

    private void habilitarPaciente(String dni) {
        principal = Optional.of(new Principal(dni, PACIENTE));
    }

    private List<Notificacion> consultar(Operacion operacion, String dni) {
        return switch (operacion) {
            case TODAS -> servicio.consultarNotificaciones(dni);
            case PENDIENTES -> servicio.consultarNotificacionesNoLeidas(dni);
            case MARCAR -> throw new AssertionError("El caso debe usar una operación de consulta");
        };
    }

    private void ejecutar(Operacion operacion, String dni, String id) {
        if (operacion == Operacion.MARCAR) {
            servicio.marcarComoLeida(dni, id);
        } else {
            consultar(operacion, dni);
        }
    }

    private void comprobarAccesos(int identidades, List<String> consultas, List<Clave> actualizaciones) {
        assertEquals(identidades, llamadasIdentidad, "Consultas de identidad");
        assertEquals(consultas, almacen.consultas(), "Consultas del almacén");
        assertEquals(actualizaciones, almacen.actualizaciones(), "Actualizaciones del almacén");
    }

    private static void comprobarAvisos(List<Notificacion> resultado, Aviso... esperados) {
        assertEquals(List.of(esperados), capturarAvisos(resultado));
    }

    private static List<Aviso> capturarAvisos(List<Notificacion> notificaciones) {
        return notificaciones.stream()
                .map(aviso -> new Aviso(aviso.getIdNotificacion(), aviso.getDniPaciente(), aviso.getTipo(),
                        aviso.getMensaje(), aviso.getFechaEnvio(), aviso.isLeida()))
                .toList();
    }

    private enum Operacion {
        TODAS, PENDIENTES, MARCAR
    }

    private enum Perfil {
        A(new Principal(DNI_A, PACIENTE)),
        B(new Principal(DNI_B, PACIENTE)),
        S(null),
        MED(new Principal(DNI_A, MEDICO)),
        ADM(new Principal(DNI_A, ADMINISTRATIVO)),
        SYS(new Principal(DNI_A, ADMINISTRADOR));

        private final Optional<Principal> principal;

        Perfil(Principal principal) {
            this.principal = Optional.ofNullable(principal);
        }
    }

    private enum Rechazo {
        VD(IllegalArgumentException.class, "El dniPaciente no puede ser nulo ni estar en blanco", 0),
        VI(IllegalArgumentException.class, "El idNotificacion no puede ser nulo ni estar en blanco", 0),
        SE(SecurityException.class, "No hay una identidad de paciente autorizada.", 1);

        private final Class<? extends RuntimeException> tipo;
        private final String mensaje;
        private final int llamadasIdentidad;

        Rechazo(Class<? extends RuntimeException> tipo, String mensaje, int llamadasIdentidad) {
            this.tipo = tipo;
            this.mensaje = mensaje;
            this.llamadasIdentidad = llamadasIdentidad;
        }
    }

    private record Aviso(String id, String dni, TipoNotificacion tipo, String mensaje, LocalDateTime fecha,
            boolean leida) {

        private Notificacion nuevo() {
            var aviso = new Notificacion(id, dni, tipo, mensaje, fecha);
            if (leida) {
                aviso.marcarComoLeida();
            }
            return aviso;
        }

        private Aviso leido() {
            return new Aviso(id, dni, tipo, mensaje, fecha, true);
        }

        private Clave clave() {
            return new Clave(dni, id);
        }
    }
}

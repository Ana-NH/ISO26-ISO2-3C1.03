package es.uclm.esi.iso2.modelo;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.OrigenAuditoria.DESCONOCIDO;
import static es.uclm.esi.iso2.contratos.OrigenAuditoria.SISTEMA;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.function.LongUnaryOperator;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.*;

class ModeloAuditoriaCu19Test {
    private static final Instant INSTANTE = Instant.parse("2026-03-20T09:00:00Z");
    private static final OrigenAuditoria ORIGEN_USUARIO = OrigenAuditoria.USUARIO;
    private static final String ACTOR = "M01";
    private static final Rol ROL_ACTOR = Rol.MEDICO;
    private static final String ID_PERMISO = "PACIENTE:CU01_GESTIONAR_CITAS";
    private static final String ID_INFORME = "IN-01";

    // Matriz §7 del catálogo. null indica que el resultado de éxito no admite ID.
    private static final List<FilaOperacion> OPERACIONES = List.of(
            new FilaOperacion(CU00_ABRIR_SESION, SESION, CONFIRMADO, null),
            new FilaOperacion(CU00_CERRAR_SESION, SESION, CONFIRMADO, null),
            new FilaOperacion(CU01_CONSULTAR_CITAS, CITA, NO_APLICA, null),
            new FilaOperacion(CU01_CONFIRMAR_CITA, CITA, CONFIRMADO, null),
            new FilaOperacion(CU01_SOLICITAR_CAMBIO_CITA, CITA, CONFIRMADO, null),
            new FilaOperacion(CU01_CANCELAR_CITA, CITA, CONFIRMADO, null),
            new FilaOperacion(CU18_CONSULTAR_USUARIOS, USUARIO, NO_APLICA, null),
            new FilaOperacion(CU18_CONSULTAR_ROLES, ROLES, NO_APLICA, null),
            new FilaOperacion(CU18_CONSULTAR_CATALOGO, CATALOGO_PERMISOS, NO_APLICA, null),
            new FilaOperacion(CU18_CONSULTAR_PERMISOS_ROL, PERFIL_ROL, NO_APLICA, "PACIENTE"),
            new FilaOperacion(CU18_CAMBIAR_ROL, USUARIO, CONFIRMADO, "P02"),
            new FilaOperacion(CU18_CONCEDER_PERMISO, PERMISO_ROL, CONFIRMADO, ID_PERMISO),
            new FilaOperacion(CU18_RETIRAR_PERMISO, PERMISO_ROL, CONFIRMADO, ID_PERMISO),
            new FilaOperacion(CU07_PRESCRIBIR, PRESCRIPCION, CONFIRMADO, "PLAN-01"),
            new FilaOperacion(CU07_EMITIR_SOLICITUD, SOLICITUD, CONFIRMADO, "SOL-01"),
            new FilaOperacion(CU09_CONSULTAR_PRUEBAS, PRUEBA, NO_APLICA, null),
            new FilaOperacion(CU09_CREAR_INFORME, INFORME, CONFIRMADO, ID_INFORME),
            new FilaOperacion(CU09_CONSULTAR_INFORME, INFORME, NO_APLICA, ID_INFORME),
            new FilaOperacion(CU09_INCORPORAR_IMAGEN, IMAGEN, NO_APLICA, "IM-01"),
            new FilaOperacion(CU09_LISTAR_IMAGENES, PRUEBA, NO_APLICA, null),
            new FilaOperacion(CU09_OBTENER_IMAGEN, IMAGEN, NO_APLICA, "IM-01"),
            new FilaOperacion(CU19_CONSULTAR_EVENTOS, REGISTRO_AUDITORIA, NO_APLICA, null));

    @ParameterizedTest(name = "MO-01 {0} secuencia={2}")
    @MethodSource
    void secuenciaPositiva(String variante, LongUnaryOperator construir, long secuencia, boolean acepta) {
        if (acepta) {
            assertEquals(secuencia, construir.applyAsLong(secuencia));
        } else {
            assertThrows(IllegalArgumentException.class, () -> construir.applyAsLong(secuencia));
        }
    }

    private static Stream<Arguments> secuenciaPositiva() {
        var base = new FilaOperacion(CU19_CONSULTAR_EVENTOS, REGISTRO_AUDITORIA, NO_APLICA, null);
        LongUnaryOperator dto = secuencia -> new EventoAuditoriaDto(secuencia, INSTANTE, base.operacion(),
                ORIGEN_USUARIO, ACTOR, ROL_ACTOR, base.tipo(), null, null, EXITO, NO_APLICA, null).secuencia();
        LongUnaryOperator evento = secuencia -> new EventoAuditoria(secuencia,
                hecho(base, EXITO, NO_APLICA, null, null)).secuencia();
        return LongStream.of(-1, 0, 1, Long.MAX_VALUE).boxed().flatMap(secuencia -> Stream.of(
                Arguments.of("DTO", dto, secuencia, secuencia > 0),
                Arguments.of("Evento", evento, secuencia, secuencia > 0)));
    }

    @ParameterizedTest(name = "MO-02 {0} sin {1}")
    @MethodSource
    void componentesObligatorios(String tipo, String ausente) {
        assertThrows(NullPointerException.class, () -> {
            switch (tipo) {
                case "Hecho" -> new HechoAuditoria(
                        "instante".equals(ausente) ? null : INSTANTE,
                        "operacion".equals(ausente) ? null : CU19_CONSULTAR_EVENTOS,
                        "origen".equals(ausente) ? null : ORIGEN_USUARIO, ACTOR, ROL_ACTOR,
                        "tipo".equals(ausente) ? null : REGISTRO_AUDITORIA, null, null,
                        "resultado".equals(ausente) ? null : EXITO, "certeza".equals(ausente) ? null : NO_APLICA, null);
                case "DTO" -> new EventoAuditoriaDto(1,
                        "instante".equals(ausente) ? null : INSTANTE,
                        "operacion".equals(ausente) ? null : CU19_CONSULTAR_EVENTOS,
                        "origen".equals(ausente) ? null : ORIGEN_USUARIO, ACTOR, ROL_ACTOR,
                        "tipo".equals(ausente) ? null : REGISTRO_AUDITORIA, null, null,
                        "resultado".equals(ausente) ? null : EXITO, "certeza".equals(ausente) ? null : NO_APLICA, null);
                case "Evento" -> new EventoAuditoria(1, null);
                default -> throw new AssertionError(tipo);
            }
        });
    }

    private static Stream<Arguments> componentesObligatorios() {
        return Stream.concat(
                Stream.of("instante", "operacion", "origen", "tipo", "resultado", "certeza")
                        .flatMap(campo -> Stream.of(Arguments.of("Hecho", campo), Arguments.of("DTO", campo))),
                Stream.of(Arguments.of("Evento", "hecho")));
    }

    @ParameterizedTest(name = "MO-03 {0} {1}")
    @MethodSource
    void origenYActor(String tipo, String variante, OrigenAuditoria origen, String idActor, Rol rol,
            boolean emision, Class<? extends RuntimeException> error) {
        var operacion = emision ? CU07_EMITIR_SOLICITUD : CU19_CONSULTAR_EVENTOS;
        var objeto = emision ? SOLICITUD : REGISTRO_AUDITORIA;
        var certeza = emision ? CONFIRMADO : NO_APLICA;
        if ("DTO".equals(tipo)) {
            if (error == null) {
                var dto = new EventoAuditoriaDto(1, INSTANTE, operacion, origen, idActor, rol, objeto,
                        null, null, EXITO, certeza, null);
                assertAll(() -> assertSame(origen, dto.origen()), () -> assertEquals(idActor, dto.idActor()),
                        () -> assertSame(rol, dto.rolActor()));
            } else {
                assertThrows(error, () -> new EventoAuditoriaDto(1, INSTANTE, operacion, origen, idActor, rol, objeto,
                        null, null, EXITO, certeza, null));
            }
        } else if (error == null) {
            var hecho = new HechoAuditoria(INSTANTE, operacion, origen, idActor, rol, objeto, null, null,
                    EXITO, certeza, null);
            assertAll(() -> assertSame(origen, hecho.origen()), () -> assertEquals(idActor, hecho.idActor()),
                    () -> assertSame(rol, hecho.rolActor()));
        } else {
            assertThrows(error, () -> new HechoAuditoria(INSTANTE, operacion, origen, idActor, rol, objeto,
                    null, null, EXITO, certeza, null));
        }
    }

    private static Stream<Arguments> origenYActor() {
        var sinActor = NullPointerException.class;
        var incompatible = IllegalArgumentException.class;
        return Stream.concat(Stream.of("Hecho", "DTO").flatMap(tipo -> Stream.of(
                Arguments.of(tipo, "usuario-acreditado", ORIGEN_USUARIO, ACTOR, ROL_ACTOR, false, null),
                Arguments.of(tipo, "usuario-sin-ID", ORIGEN_USUARIO, null, ROL_ACTOR, false, sinActor),
                Arguments.of(tipo, "usuario-sin-rol", ORIGEN_USUARIO, ACTOR, null, false, sinActor),
                Arguments.of(tipo, "desconocido-sin-par", DESCONOCIDO, null, null, false, null),
                Arguments.of(tipo, "desconocido-con-ID", DESCONOCIDO, ACTOR, null, false, incompatible),
                Arguments.of(tipo, "desconocido-con-rol", DESCONOCIDO, null, ROL_ACTOR, false, incompatible),
                Arguments.of(tipo, "sistema-en-emision", SISTEMA, null, null, true, null),
                Arguments.of(tipo, "sistema-con-ID", SISTEMA, ACTOR, null, true, incompatible),
                Arguments.of(tipo, "sistema-con-rol", SISTEMA, null, ROL_ACTOR, true, incompatible))),
                Stream.of(
                        Arguments.of("Hecho", "emision-como-usuario", ORIGEN_USUARIO, ACTOR, ROL_ACTOR, true,
                                incompatible),
                        Arguments.of("Hecho", "consulta-como-sistema", SISTEMA, null, null, false, incompatible)));
    }

    @ParameterizedTest(name = "MO-04 {0} {1}")
    @MethodSource
    void limitesDelIdentificador(Posicion posicion, String variante, String muestra, boolean acepta) {
        assertEquals(acepta, HechoAuditoria.esIdentificadorInternoValido(muestra));
        if (posicion == Posicion.ACTOR && muestra.isEmpty()) {
            assertFalse(HechoAuditoria.esIdentificadorInternoValido(null));
        }
        if (!acepta) {
            assertThrows(IllegalArgumentException.class, () -> hechoConIdentificador(posicion, muestra));
            return;
        }
        var hecho = hechoConIdentificador(posicion, muestra);
        String conservado = switch (posicion) {
            case ACTOR -> hecho.idActor();
            case OBJETO -> hecho.idObjeto();
            case RELACIONADO -> hecho.idRelacionado();
        };
        assertEquals(muestra, conservado);
    }

    private static HechoAuditoria hechoConIdentificador(Posicion posicion, String muestra) {
        return switch (posicion) {
            case ACTOR -> new HechoAuditoria(INSTANTE, CU19_CONSULTAR_EVENTOS, ORIGEN_USUARIO, muestra, ROL_ACTOR,
                    REGISTRO_AUDITORIA, null, null, EXITO, NO_APLICA, null);
            case OBJETO -> new HechoAuditoria(INSTANTE, CU09_CREAR_INFORME, ORIGEN_USUARIO, ACTOR, ROL_ACTOR,
                    INFORME, muestra, null, EXITO, CONFIRMADO, null);
            case RELACIONADO -> new HechoAuditoria(INSTANTE, CU07_EMITIR_SOLICITUD, SISTEMA, null, null,
                    SOLICITUD, "SOL-01", muestra, EXITO, CONFIRMADO, null);
        };
    }

    private static Stream<Arguments> limitesDelIdentificador() {
        return Arrays.stream(Posicion.values()).flatMap(posicion -> Stream.of(
                Arguments.of(posicion, "longitud-0", "", false),
                Arguments.of(posicion, "longitud-1", "A", true),
                Arguments.of(posicion, "longitud-127", "A".repeat(127), true),
                Arguments.of(posicion, "longitud-128", "A".repeat(128), true),
                Arguments.of(posicion, "longitud-129", "A".repeat(129), false),
                Arguments.of(posicion, "espacio", "A B", false),
                Arguments.of(posicion, "dos-puntos", "A:B", false),
                Arguments.of(posicion, "no-ASCII", "á", false),
                Arguments.of(posicion, "salto-de-linea", "A\n", false),
                Arguments.of(posicion, "alfabeto-permitido", "A0._-", true)));
    }

    @ParameterizedTest(name = "MO-05 {0}/{1}")
    @MethodSource
    void resultadoYCerteza(ResultadoAuditoria resultado, CertezaEfectoAuditoria certeza, boolean acepta) {
        var base = new FilaOperacion(CU19_CONSULTAR_EVENTOS, REGISTRO_AUDITORIA, NO_APLICA, null);
        if (acepta) {
            var hecho = hecho(base, resultado, certeza, null, null);
            assertSame(resultado, hecho.resultado());
            assertSame(certeza, hecho.certeza());
        } else {
            assertThrows(IllegalArgumentException.class, () -> hecho(base, resultado, certeza, null, null));
        }
    }

    private static Stream<Arguments> resultadoYCerteza() {
        return Stream.of(new Compatibilidad(EXITO, List.of(CONFIRMADO, NO_APLICA)),
                        new Compatibilidad(SIN_CAMBIO, List.of(SIN_EFECTO)),
                        new Compatibilidad(RECHAZO, List.of(SIN_EFECTO, NO_APLICA)),
                        new Compatibilidad(FALLO, List.of(SIN_EFECTO, INCIERTO, NO_APLICA)))
                .flatMap(fila -> Stream.of(CONFIRMADO, SIN_EFECTO, INCIERTO, NO_APLICA).map(certeza ->
                        Arguments.of(fila.resultado(), certeza, fila.admitidas().contains(certeza))));
    }

    @ParameterizedTest(name = "MO-06 {0} {1} {2}")
    @MethodSource
    void tipoPorOperacion(String variante, OperacionAuditoria operacion, TipoObjetoAuditoria tipo,
            CertezaEfectoAuditoria certeza, boolean acepta) {
        var fila = new FilaOperacion(operacion, tipo, certeza, null);
        if (acepta) {
            assertSame(tipo, hecho(fila, EXITO, certeza, null, null).tipoObjeto());
        } else {
            assertThrows(IllegalArgumentException.class, () -> hecho(fila, EXITO, certeza, null, null));
        }
    }

    private static Stream<Arguments> tipoPorOperacion() {
        return OPERACIONES.stream().flatMap(fila -> Stream.of(
                Arguments.of("tipo-correcto", fila.operacion(), fila.tipo(), fila.certeza(), true),
                Arguments.of("tipo-ajeno", fila.operacion(), fila.tipo() == SESION ? CITA : SESION,
                        fila.certeza(), false)));
    }

    @ParameterizedTest(name = "MO-07 {0} {1} {2}/{3}")
    @MethodSource
    void metadatosPorResultado(String variante, OperacionAuditoria operacion, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, FilaOperacion fila, String id, boolean acepta) {
        if (acepta) {
            var hecho = hecho(fila, resultado, certeza, id, null);
            assertEquals(id, hecho.idObjeto());
            assertSame(resultado, hecho.resultado());
            assertSame(certeza, hecho.certeza());
        } else {
            assertThrows(IllegalArgumentException.class, () -> hecho(fila, resultado, certeza, id, null));
        }
    }

    private static Stream<Arguments> metadatosPorResultado() {
        var porOperacion = OPERACIONES.stream().flatMap(fila -> {
            var ausente = metadatos("a-sin-ID", fila, EXITO, fila.certeza(), null, true);
            if (fila.idExito() == null) {
                return Stream.of(ausente, metadatos("d-exito-ID-prohibido", fila, EXITO, fila.certeza(), "ID-01", false));
            }
            return Stream.of(ausente, metadatos("b-exito-con-ID", fila, EXITO, fila.certeza(), fila.idExito(), true),
                    metadatos("c-rechazo-con-ID", fila, RECHAZO, SIN_EFECTO, fila.idExito(), false));
        });
        var mutacionesCu18 = OPERACIONES.stream()
                .filter(fila -> List.of(CU18_CAMBIAR_ROL, CU18_CONCEDER_PERMISO, CU18_RETIRAR_PERMISO)
                        .contains(fila.operacion()))
                .flatMap(fila -> Stream.of(metadatos("e-CU18-sin-cambio", fila, SIN_CAMBIO, SIN_EFECTO, fila.idExito(), true),
                        metadatos("e-CU18-fallo", fila, FALLO, INCIERTO, fila.idExito(), false)));
        var informe = new FilaOperacion(CU09_CREAR_INFORME, INFORME, CONFIRMADO, ID_INFORME);
        return Stream.concat(Stream.concat(porOperacion, mutacionesCu18), Stream.of(
                metadatos("f-D-02-informe-equivalente", informe, SIN_CAMBIO, SIN_EFECTO, ID_INFORME, true),
                metadatos("f-D-02-informe-fallido", informe, FALLO, INCIERTO, ID_INFORME, false)));
    }

    private static Arguments metadatos(String variante, FilaOperacion fila, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, String id, boolean acepta) {
        return Arguments.of(variante, fila.operacion(), resultado, certeza, fila, id, acepta);
    }

    @ParameterizedTest(name = "MO-08 {0}")
    @MethodSource
    void relacionYPrivilegios(String variante, FilaOperacion fila, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, String id, String relacionado, boolean acepta) {
        if (acepta) {
            var hecho = hecho(fila, resultado, certeza, id, relacionado);
            assertEquals(id, hecho.idObjeto());
            assertEquals(relacionado, hecho.idRelacionado());
        } else {
            assertThrows(IllegalArgumentException.class, () -> hecho(fila, resultado, certeza, id, relacionado));
        }
    }

    private static Stream<Arguments> relacionYPrivilegios() {
        var emision = new FilaOperacion(CU07_EMITIR_SOLICITUD, SOLICITUD, CONFIRMADO, "SOL-01");
        var consulta = new FilaOperacion(CU19_CONSULTAR_EVENTOS, REGISTRO_AUDITORIA, NO_APLICA, null);
        var alta = new FilaOperacion(CU07_PRESCRIBIR, PRESCRIPCION, CONFIRMADO, "PLAN-01");
        var perfil = new FilaOperacion(CU18_CONSULTAR_PERMISOS_ROL, PERFIL_ROL, NO_APLICA, "PACIENTE");
        var permiso = new FilaOperacion(CU18_CONCEDER_PERMISO, PERMISO_ROL, CONFIRMADO, ID_PERMISO);
        return Stream.of(
                Arguments.of("relacion-emision-exito", emision, EXITO, CONFIRMADO, "SOL-01", "PLAN-01", true),
                Arguments.of("relacion-emision-fallo", emision, FALLO, INCIERTO, null, "PLAN-01", true),
                Arguments.of("relacion-consulta-CU19", consulta, EXITO, NO_APLICA, null, "PLAN-01", false),
                Arguments.of("relacion-alta-CU07", alta, EXITO, CONFIRMADO, "PLAN-01", "PLAN-01", false),
                Arguments.of("perfil-valido", perfil, EXITO, NO_APLICA, "PACIENTE", null, true),
                Arguments.of("perfil-desconocido", perfil, EXITO, NO_APLICA, "VISITANTE", null, false),
                Arguments.of("perfil-minusculas", perfil, EXITO, NO_APLICA, "paciente", null, false),
                Arguments.of("permiso-par-valido", permiso, EXITO, CONFIRMADO, ID_PERMISO, null, true),
                Arguments.of("permiso-rol-invalido", permiso, EXITO, CONFIRMADO, "VISITANTE:CU01_GESTIONAR_CITAS", null, false),
                Arguments.of("permiso-invalido", permiso, EXITO, CONFIRMADO, "PACIENTE:NO_EXISTE", null, false),
                Arguments.of("permiso-sin-separador", permiso, EXITO, CONFIRMADO, "PACIENTECU01_GESTIONAR_CITAS", null, false),
                Arguments.of("permiso-separador-duplicado", permiso, EXITO, CONFIRMADO, "PACIENTE::CU01_GESTIONAR_CITAS",
                        null, false));
    }

    private static HechoAuditoria hecho(FilaOperacion fila, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, String id, String relacionado) {
        if (fila.operacion() == CU07_EMITIR_SOLICITUD) {
            return new HechoAuditoria(INSTANTE, fila.operacion(), SISTEMA, null, null, fila.tipo(),
                    id, relacionado, resultado, certeza, null);
        }
        return new HechoAuditoria(INSTANTE, fila.operacion(), ORIGEN_USUARIO, ACTOR, ROL_ACTOR, fila.tipo(),
                id, relacionado, resultado, certeza, null);
    }

    private enum Posicion { ACTOR, OBJETO, RELACIONADO }

    private record Compatibilidad(ResultadoAuditoria resultado, List<CertezaEfectoAuditoria> admitidas) { }

    private record FilaOperacion(OperacionAuditoria operacion, TipoObjetoAuditoria tipo, CertezaEfectoAuditoria certeza,
            String idExito) { }
}

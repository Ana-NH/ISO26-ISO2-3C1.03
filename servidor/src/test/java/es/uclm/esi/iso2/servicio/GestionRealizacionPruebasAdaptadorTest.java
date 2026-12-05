package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadRealizacion;

class GestionRealizacionPruebasAdaptadorTest {
    private final EntornoCu10 entorno = new EntornoCu10();

    @Test
    @DisplayName("CP-A-01 · admite solo la identidad profesional asignada")
    void admiteSoloSesionMedicaVigente() {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_MEDICO), dni -> {
            assertEquals(DNI_MEDICO, dni);
            return Optional.of(MEDICO);
        });
        assertEquals(CITA, contrato.consultarCitas(FECHA.toLocalDate()).getFirst().idCita());
        var anterior = entorno.estado();
        var dto = contrato.registrarRealizacion(seleccion());
        entorno.comprobarRegistro(anterior, dto, FECHA, null);
        assertEquals(OTRO_MEDICO, entorno.solicitudes.buscarPorId(SOLICITUD).getIdMedico());
    }

    @ParameterizedTest(name = "CP-A-02 · referencia {0} · registro={1}")
    @MethodSource("referenciasInvalidas")
    void rechazaReferenciasInvalidas(String variante, boolean registro) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        String valida = referencia(entorno.sesiones, DNI_MEDICO);
        String referencia = switch (variante) {
            case "nula" -> null;
            case "malformada" -> "x";
            case "desconocida" -> "A".repeat(43).equals(valida) ? "B".repeat(43) : "A".repeat(43);
            case "alterada" -> (valida.startsWith("A") ? "B" : "A") + valida.substring(1);
            default -> throw new AssertionError(variante);
        };
        var llamadas = new AtomicInteger();
        var contrato = entorno.contrato(referencia, dni -> {
            llamadas.incrementAndGet();
            return IDENTIDADES.resolverIdMedicoAutorizado(dni);
        });
        if (registro) {
            entorno.rechazar(SecurityException.class, () -> contrato.registrarRealizacion(null));
        } else {
            entorno.rechazar(SecurityException.class, () -> contrato.consultarCitas(null));
        }
        assertEquals(0, llamadas.get());
        assertEquals(0, entorno.consultasCatalogo.get());
    }

    static Stream<Arguments> referenciasInvalidas() {
        return Stream.of("nula", "malformada", "desconocida", "alterada")
                .flatMap(variante -> operaciones().map(registro -> Arguments.of(variante, registro)));
    }

    @ParameterizedTest(name = "CP-A-03 · vida absoluta={0}, delta={1}, registro={2}")
    @MethodSource("limitesSesion")
    void compruebaLimitesDeSesion(boolean vidaAbsoluta, long delta, boolean registro) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var referencia = referencia(entorno.sesiones, DNI_MEDICO);
        var contrato = entorno.contrato(referencia, IDENTIDADES);
        if (vidaAbsoluta) {
            long paso = INACTIVIDAD.dividedBy(2).toNanos();
            for (long tiempo = paso; tiempo < VIDA.toNanos(); tiempo += paso) {
                entorno.nanos.set(tiempo);
                assertTrue(entorno.sesiones.admitirMedico(referencia).isPresent());
            }
        }
        entorno.nanos.set((vidaAbsoluta ? VIDA : INACTIVIDAD).toNanos() + delta);
        if (delta < 0 && registro) {
            assertNotNull(contrato.registrarRealizacion(seleccion()));
        } else if (delta < 0) {
            assertEquals(1, contrato.consultarCitas(FECHA.toLocalDate()).size());
        } else {
            denegar(contrato, registro);
        }
    }

    static Stream<Arguments> limitesSesion() {
        return operaciones().flatMap(vida -> Stream.of(-1L, 0L, 1L)
                .flatMap(delta -> operaciones().map(registro -> Arguments.of(vida, delta, registro))));
    }

    @ParameterizedTest(name = "CP-A-04 · sesión revocada · registro={0}")
    @ValueSource(booleans = {false, true})
    void rechazaSesionRevocada(boolean registro) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        String referencia = referencia(entorno.sesiones, DNI_MEDICO);
        var contrato = entorno.contrato(referencia, IDENTIDADES);
        entorno.sesiones.cerrarSesion(referencia);
        denegar(contrato, registro);
    }

    @ParameterizedTest(name = "CP-A-05 · DNI {0} · registro={1}")
    @MethodSource("rolesAjenos")
    void rechazaOtrosRoles(String dni, boolean registro) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        denegar(entorno.contrato(referencia(entorno.sesiones, dni), IDENTIDADES), registro);
    }

    static Stream<Arguments> rolesAjenos() {
        return Stream.of(PACIENTE, "ADM", "ROOT")
                .flatMap(dni -> operaciones().map(registro -> Arguments.of(dni, registro)));
    }

    @ParameterizedTest(name = "CP-A-06 · identidad {0} · registro={1}")
    @MethodSource("identidadesInvalidas")
    void rechazaIdentidadNoVerificable(String variante, boolean registro) {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        ResolutorIdentidadRealizacion resolutor = dni -> switch (variante) {
            case "ausente" -> Optional.empty();
            case "vacia" -> Optional.of("");
            case "blanca" -> Optional.of("   ");
            case "nula" -> null;
            case "fallo" -> throw new IllegalStateException("detalle privado");
            default -> throw new AssertionError(variante);
        };
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_MEDICO), resolutor);
        var error = denegar(contrato, registro);
        assertEquals("Se requiere una identidad médica autorizada.", error.getMessage());
        assertNull(error.getCause());
        assertEquals(0, entorno.consultasCatalogo.get());
    }

    static Stream<Arguments> identidadesInvalidas() {
        return Stream.of("ausente", "vacia", "blanca", "nula", "fallo")
                .flatMap(variante -> operaciones().map(registro -> Arguments.of(variante, registro)));
    }

    @Test
    @DisplayName("CP-A-07 · rechazo equivalente para cita ajena e inexistente")
    void equiparaCitaAjenaEInexistente() {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_OTRO_MEDICO), IDENTIDADES);
        var mensajes = List.of(CITA, "inexistente").stream().map(id -> entorno.rechazar(SecurityException.class,
                () -> contrato.registrarRealizacion(new es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto(
                        id, HUECO, FECHA, null))).getMessage()).toList();
        assertEquals(List.of("La cita no es accesible.", "La cita no es accesible."), mensajes);
        assertEquals(0, entorno.consultasCatalogo.get());
    }

    @Test
    @DisplayName("CP-A-08 · el solicitante no accede a la cita de otra agenda")
    void rechazaCitaDelSolicitanteNoAsignado() {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_OTRO_MEDICO), IDENTIDADES);
        assertEquals(List.of(), contrato.consultarCitas(FECHA.toLocalDate()));
        denegar(contrato, true);
    }

    private SecurityException denegar(GestionRealizacionPruebas contrato, boolean registro) {
        return entorno.rechazar(SecurityException.class, () -> {
            if (registro) {
                contrato.registrarRealizacion(seleccion());
            } else {
                contrato.consultarCitas(FECHA.toLocalDate());
            }
        });
    }

    private static Stream<Boolean> operaciones() {
        return Stream.of(false, true);
    }
}

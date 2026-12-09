package es.uclm.esi.iso2.integracion.cu02;

import static es.uclm.esi.iso2.integracion.cu02.EntornoNotificacionesCu02.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoNotificacionDto;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble.Clave;

class NotificacionesPacienteAdaptadorIntegracionTest {

    @Test
    @DisplayName("INT03")
    void conservaIdempotenciaYDevuelveInstantaneas() {
        var entorno = new EntornoNotificacionesCu02();
        var contrato = entorno.abrirPaciente(A);
        var anterior = contrato.consultarNotificaciones();
        assertEquals(List.of(A1.dto(), A2.dto(), A3.dto()), anterior);

        assertTrue(contrato.marcarComoLeida("NOTIF-001"));
        assertTrue(contrato.marcarComoLeida("NOTIF-001"));

        var todas = contrato.consultarNotificaciones();
        assertEquals(List.of(A1.leido().dto(), A2.dto(), A3.dto()), todas);
        assertEquals(List.of(A2.dto()), contrato.consultarNotificacionesNoLeidas());
        assertFalse(anterior.getFirst().leida());
        assertEquals(A1.dto(), anterior.getFirst());
        assertThrows(UnsupportedOperationException.class, todas::clear);
        assertEquals(List.of(A1.clave(), A1.clave()), entorno.actualizaciones());
        assertEquals(List.of(A1.leido(), A2, A3, B1), entorno.estado());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"INT04, NOTIF-004", "INT05, NOTIF-INEXISTENTE"})
    void rechazaAvisosAjenosOInexistentes(String caso, String id) {
        var entorno = new EntornoNotificacionesCu02();
        var contrato = entorno.abrirPaciente(A);

        assertFalse(contrato.marcarComoLeida(id));

        assertEquals(List.of(new Clave(A, id)), entorno.actualizaciones());
        assertTrue(entorno.consultas().isEmpty());
        assertEquals(AVISOS_BASE, entorno.estado());
    }

    static Stream<Arguments> identificadoresInvalidos() {
        return Stream.of(
                Arguments.of("INT06", (String) null),
                Arguments.of("INT07", ""),
                Arguments.of("INT08", " "));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("identificadoresInvalidos")
    void rechazaIdentificadoresInvalidos(String caso, String id) {
        var entorno = new EntornoNotificacionesCu02();
        var contrato = entorno.abrirPaciente(A);

        assertThrows(IllegalArgumentException.class, () -> contrato.marcarComoLeida(id));

        assertTrue(entorno.consultas().isEmpty());
        assertTrue(entorno.actualizaciones().isEmpty());
        assertEquals(AVISOS_BASE, entorno.estado());
    }

    @Test
    @DisplayName("INT09")
    void aislaAvisosConElMismoIdentificador() {
        var avisoDeB = new Aviso(B, new NotificacionDto(A1.dto().idNotificacion(),
                TipoNotificacionDto.DISPONIBILIDAD_INFORME, "Otro aviso exclusivo de B",
                LocalDateTime.of(2026, 4, 16, 11, 45), false));
        var entorno = new EntornoNotificacionesCu02(List.of(A1, A2, A3, B1, avisoDeB));
        var contratoA = entorno.abrirPaciente(A);
        var contratoB = entorno.abrirPaciente(B);

        assertEquals(List.of(A1.dto(), A2.dto(), A3.dto()), contratoA.consultarNotificaciones());
        assertEquals(List.of(B1.dto(), avisoDeB.dto()), contratoB.consultarNotificaciones());
        assertTrue(contratoA.marcarComoLeida(A1.dto().idNotificacion()));
        assertEquals(List.of(B1.dto(), avisoDeB.dto()), contratoB.consultarNotificaciones());

        assertEquals(List.of(A, B, B), entorno.consultas());
        assertEquals(List.of(A1.clave()), entorno.actualizaciones());
        assertEquals(List.of(A1.leido(), A2, A3, B1, avisoDeB), entorno.estado());
    }

    @Test
    @DisplayName("INT17")
    void exigeRolPacienteEnElServidor() {
        var entorno = new EntornoNotificacionesCu02();
        var sesion = entorno.sesiones.abrirSesion("87654321B", "medico123").orElseThrow();
        assertEquals(Rol.MEDICO, sesion.rol());
        var contrato = entorno.enlazar(sesion.referencia());

        assertThrows(SecurityException.class, contrato::consultarNotificaciones);

        assertTrue(entorno.consultas().isEmpty());
        assertTrue(entorno.actualizaciones().isEmpty());
    }
}

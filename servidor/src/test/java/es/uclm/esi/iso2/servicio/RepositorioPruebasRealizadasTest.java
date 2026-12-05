package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.persistencia.LecturaPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;

class RepositorioPruebasRealizadasTest {
    @Test
    @DisplayName("CP-P-01 · lectura por ID, cita y paciente")
    void recuperaRealizacionPorSusReferencias() {
        var entorno = new EntornoCu10();
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        entorno.realizaciones.insertar(prueba("AJENA", "C2", OTRO_PACIENTE));
        var registro = entorno.registrar("Nota sintética");
        LecturaPruebasRealizadas lectura = entorno.realizaciones;
        var esperado = camposRealizacion(registro);
        assertEquals(esperado, camposRealizacion(lectura.buscarPorId(registro.getIdPrueba()).orElseThrow()));
        assertEquals(esperado, camposRealizacion(lectura.buscarPorCita(CITA).orElseThrow()));
        var historial = lectura.consultarPorPaciente(PACIENTE);
        assertEquals(List.of(esperado), historial.stream().map(EntornoCu10::camposRealizacion).toList());
        assertTrue(lectura.buscarPorId("ausente").isEmpty());
        assertTrue(lectura.buscarPorCita("ausente").isEmpty());
        assertTrue(lectura.consultarPorPaciente("ausente").isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> historial.add(registro));
    }

    @ParameterizedTest(name = "CP-P-02 · duplicado por cita={0}")
    @ValueSource(booleans = {true, false})
    void impideDuplicadosPorIdYPorCita(boolean porCita) {
        var repositorio = new RepositorioPruebasRealizadas();
        var original = prueba("ORIGINAL", CITA, PACIENTE);
        repositorio.insertar(original);
        var duplicado = prueba(porCita ? "DISTINTO" : "ORIGINAL", porCita ? CITA : "C2", OTRO_PACIENTE);
        assertThrowsExactly(IllegalStateException.class, () -> repositorio.insertar(duplicado));
        assertEquals(camposRealizacion(original), camposRealizacion(repositorio.buscarPorId("ORIGINAL").orElseThrow()));
        assertEquals(camposRealizacion(original), camposRealizacion(repositorio.buscarPorCita(CITA).orElseThrow()));
        assertTrue(repositorio.buscarPorCita("C2").isEmpty());
        assertTrue(repositorio.buscarPorId("DISTINTO").isEmpty());
        assertTrue(repositorio.consultarPorPaciente(OTRO_PACIENTE).isEmpty());
    }
}

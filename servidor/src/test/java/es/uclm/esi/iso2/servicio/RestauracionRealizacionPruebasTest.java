package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.servicio.EntornoCu10.Punto;

class RestauracionRealizacionPruebasTest {
    private record Paso(Punto punto, boolean despues) { }

    @ParameterizedTest(name = "{0} · {1}, después={2}")
    @CsvSource({
        "CP-F-01, CITA, false", "CP-F-02, CITA, true",
        "CP-F-03, SOLICITUD, false", "CP-F-04, SOLICITUD, true",
        "CP-F-05, REALIZACION, false", "CP-F-06, REALIZACION, true"
    })
    void restauraYPermiteReintentar(String id, Punto puntoFallo, boolean despuesDelCambio) {
        var entorno = new EntornoCu10();
        entorno.base(EstadoCita.CONFIRMADA, FECHA);
        var testigo = prueba("TESTIGO", "C2", OTRO_PACIENTE);
        entorno.realizaciones.insertar(testigo);
        var antes = entorno.estado();
        var pasos = new ArrayList<Paso>();
        var idFallido = new AtomicReference<String>();
        var inyectado = new IllegalStateException("Fallo único de escritura");
        entorno.intervencion = (punto, despues) -> {
            pasos.add(new Paso(punto, despues));
            if (punto == puntoFallo && despues == despuesDelCambio) {
                entorno.intervencion = (p, d) -> { };
                if (punto == Punto.REALIZACION && despues) {
                    idFallido.set(entorno.realizaciones.buscarPorCita(CITA).orElseThrow().getIdPrueba());
                }
                throw inyectado;
            }
        };
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_MEDICO), IDENTIDADES);
        var fallo = assertThrowsExactly(IllegalStateException.class, () -> contrato.registrarRealizacion(seleccion()));
        assertSame(inyectado, fallo.getCause());
        var orden = List.of(new Paso(Punto.CITA, false), new Paso(Punto.CITA, true),
                new Paso(Punto.SOLICITUD, false), new Paso(Punto.SOLICITUD, true),
                new Paso(Punto.REALIZACION, false), new Paso(Punto.REALIZACION, true));
        assertEquals(orden.subList(0, orden.indexOf(new Paso(puntoFallo, despuesDelCambio)) + 1), pasos);
        assertEquals(antes, entorno.estado());
        assertTrue(entorno.realizaciones.consultarPorPaciente(PACIENTE).isEmpty());
        if (puntoFallo == Punto.REALIZACION && despuesDelCambio) {
            assertNotNull(idFallido.get());
            assertTrue(entorno.realizaciones.buscarPorId(idFallido.get()).isEmpty());
        }
        comprobarTestigo(entorno, camposRealizacion(testigo));

        entorno.reloj.fijar(INSTANTE);
        var reintento = contrato.registrarRealizacion(seleccion());
        entorno.comprobarRegistro(antes, reintento, FECHA, null);
        comprobarTestigo(entorno, camposRealizacion(testigo));
    }

    private static void comprobarTestigo(EntornoCu10 entorno, List<Object> esperado) {
        assertEquals(esperado, camposRealizacion(entorno.realizaciones.buscarPorId("TESTIGO").orElseThrow()));
        assertEquals(esperado, camposRealizacion(entorno.realizaciones.buscarPorCita("C2").orElseThrow()));
    }
}

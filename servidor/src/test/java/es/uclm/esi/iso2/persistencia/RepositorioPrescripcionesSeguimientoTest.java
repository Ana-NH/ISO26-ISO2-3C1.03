package es.uclm.esi.iso2.persistencia;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.plan;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class RepositorioPrescripcionesSeguimientoTest {
    private final RepositorioPrescripcionesSeguimiento repositorio = new RepositorioPrescripcionesSeguimiento();
    private final es.uclm.esi.iso2.modelo.PrescripcionSeguimiento primero = plan("PRE-001");
    private final es.uclm.esi.iso2.modelo.PrescripcionSeguimiento segundo = plan("PRE-002");

    @Test
    void cp21_consultaEnOrden() {
        assertTrue(repositorio.consultarTodas().isEmpty());
        assertNull(repositorio.buscarPorId("PRE-001"));
        assertFalse(repositorio.existePorId("PRE-001"));
        repositorio.guardar(primero);
        repositorio.guardar(segundo);
        assertSame(primero, repositorio.buscarPorId("PRE-001"));
        assertSame(segundo, repositorio.buscarPorId("PRE-002"));
        assertTrue(repositorio.existePorId("PRE-001"));
        assertTrue(repositorio.existePorId("PRE-002"));
        assertEquals(List.of(primero, segundo), repositorio.consultarTodas());
    }

    @Test
    void cp22_rechazaNuloYDuplicado() {
        repositorio.guardar(primero);
        assertThrows(IllegalArgumentException.class, () -> repositorio.guardar(null));
        assertThrows(IllegalArgumentException.class, () -> repositorio.guardar(plan("PRE-001")));
        assertEquals(List.of(primero), repositorio.consultarTodas());
    }

    @Test
    void cp23_instantaneaInmodificable() {
        repositorio.guardar(primero);
        var instantanea = repositorio.consultarTodas();
        assertThrows(UnsupportedOperationException.class, () -> instantanea.add(segundo));
        repositorio.guardar(segundo);
        assertEquals(List.of(primero), instantanea);
        assertEquals(List.of(primero, segundo), repositorio.consultarTodas());
    }
}

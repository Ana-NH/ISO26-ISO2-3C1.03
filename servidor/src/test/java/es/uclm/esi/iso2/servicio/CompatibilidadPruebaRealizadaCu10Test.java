package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;

class CompatibilidadPruebaRealizadaCu10Test {
    @ParameterizedTest(name = "CP-P-03 · constructor histórico, informe={0}")
    @ValueSource(booleans = {false, true})
    void conservaConstructorHistoricoEIgualdad(boolean informe) {
        var original = new PruebaRealizada("HISTORICA", PACIENTE, ModalidadPrueba.TAC, DESCRIPCION, FECHA, informe);
        var mismoId = new PruebaRealizada("HISTORICA", OTRO_PACIENTE, ModalidadPrueba.ECOGRAFIA,
                "Otra descripción", FECHA.plusDays(1), !informe);
        var distintoId = new PruebaRealizada("DISTINTA", PACIENTE, ModalidadPrueba.TAC, DESCRIPCION, FECHA, informe);
        assertEquals(campos("HISTORICA", PACIENTE, ModalidadPrueba.TAC, DESCRIPCION, FECHA, informe,
                null, null, null, null, null), camposRealizacion(original));
        assertEquals(original, mismoId);
        assertEquals(original.hashCode(), mismoId.hashCode());
        assertNotEquals(original, distintoId);
    }
}

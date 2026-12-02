package es.uclm.esi.iso2.cliente.configuracion;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AplicacionClienteTest {

    @Test
    void cpc45RechazaAutenticacionNula() {
        assertThrows(NullPointerException.class, () -> new AplicacionCliente(null));
    }
}

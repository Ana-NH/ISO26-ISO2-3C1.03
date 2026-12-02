package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.contratos.Rol;

class SesionUsuarioTest {

    @ParameterizedTest(name = "CPC30 - {0}")
    @EnumSource(Rol.class)
    void cpc30ConservaElRol(Rol rol) {
        assertEquals(rol, new SesionUsuario(rol).rol());
    }

    @Test
    void cpc31RechazaRolNulo() {
        assertThrows(NullPointerException.class, () -> new SesionUsuario(null));
    }
}

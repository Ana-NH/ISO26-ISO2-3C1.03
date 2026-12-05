package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class ServicioSesionesMedicoTest {
    @Test
    void cp45_admiteYRenuevaActividad() {
        var nanos = new AtomicLong();
        var sesiones = sesiones(nanos);
        var referencia = sesiones.abrirSesion(DNI_MEDICO, CLAVE).orElseThrow().referencia();
        nanos.set(INACTIVIDAD.toNanos() - 1);
        assertEquals(Optional.of(DNI_MEDICO), sesiones.admitirMedico(referencia));
        nanos.set(INACTIVIDAD.toNanos());
        assertEquals(Optional.of(DNI_MEDICO), sesiones.admitirMedico(referencia));
    }
}

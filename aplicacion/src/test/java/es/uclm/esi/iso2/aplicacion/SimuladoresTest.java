package es.uclm.esi.iso2.aplicacion;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;
import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstandarInteroperabilidad;
import es.uclm.esi.iso2.modelo.TipoSistemaHospitalario;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble;

class SimuladoresTest {
    @Test
    void simulacionSinLlamadasExternas() {
        var doble = new IntegracionHospitalariaDoble();
        var config = new ConfiguracionIntegracion("RIS", TipoSistemaHospitalario.RIS_PACS,
                EstandarInteroperabilidad.DICOM, "https://ris.example.test");
        doble.verificarConexion(config);
        doble.sincronizarDatos(config, "SINT-01");
        assertEquals(1, doble.getVerificaciones());
        assertEquals(1, doble.getSincronizaciones());
        assertSame(config, doble.getUltimaConfiguracionVerificada());
        assertSame(config, doble.getUltimaConfiguracionSincronizada());
        assertEquals("SINT-01", doble.getUltimaReferenciaDatos());
        doble.reiniciarInteracciones();
        assertEquals(0, doble.getVerificaciones());
    }

    @Test
    void avisosAusentesYFallos() {
        var avisos = new AlmacenNotificacionesDoble(List.of());
        assertFalse(avisos.actualizarPorPacienteYId(Datos.PACIENTE, "ausente", n -> fail()));
        avisos.fallarLecturaCon(new IllegalStateException());
        avisos.fallarEscrituraCon(new IllegalStateException());
        assertThrows(IllegalStateException.class, () -> avisos.consultarPorPaciente(Datos.PACIENTE));
        assertThrows(IllegalStateException.class,
                () -> avisos.actualizarPorPacienteYId(Datos.PACIENTE, "N-1", n -> fail()));
        assertTrue(avisos.estado().isEmpty());
    }
}

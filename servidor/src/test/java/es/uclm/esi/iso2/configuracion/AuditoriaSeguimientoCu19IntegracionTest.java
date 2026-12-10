package es.uclm.esi.iso2.configuracion;

import static es.uclm.esi.iso2.configuracion.FixtureClinicaCu19.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.EXITO;
import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.CONFIRMADO;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.*;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;

class AuditoriaSeguimientoCu19IntegracionTest {
    @Test @DisplayName("O-14") void operacion14() { prescribir(false); }
    @Test @DisplayName("O-15") void operacion15() { prescribir(true); }

    private void prescribir(boolean inmediata) {
        try (var f = new FixtureClinicaCu19(false)) {
            long base = f.registro.corte();
            var dto = f.seguimiento().prescribirSeguimientoPeriodico(datos(PACIENTE, inmediata ? HOY : HOY.plusDays(1)));
            String plan = dto.idPrescripcion();
            assertNotNull(plan);
            var alta = hecho(CU07_PRESCRIBIR, 21, Rol.MEDICO, PRESCRIPCION, plan, null, EXITO, CONFIRMADO, null);
            if (inmediata) {
                String solicitud = "SOL-SEG-" + plan + "-1";
                assertEquals(List.of(solicitud), f.pendientes().stream().map(SolicitudPendienteDto::idSolicitud).toList());
                assertEquals(MEDICO, f.pendientes().getFirst().idMedicoSolicitante());
                f.registro.comprobar(base, hecho(CU07_EMITIR_SOLICITUD, null, null, SOLICITUD,
                        solicitud, plan, EXITO, CONFIRMADO, null), alta);
            } else {
                assertTrue(f.pendientes().isEmpty());
                f.registro.comprobar(base, alta);
            }
        }
    }
}

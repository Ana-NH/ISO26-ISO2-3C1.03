package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.integracion.cu07.EntornoServicioCu07;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

class ServicioSolicitudesMedicoSeguimientoTest {
    private final EntornoServicioCu07 entorno = new EntornoServicioCu07();

    @Test
    void cp37_rechazaColisionDeOrigen() {
        var plan = entorno.registrar(HOY);
        String id = idSolicitud(plan.getIdPrescripcion(), 1);
        var original = entorno.solicitudes.buscarPorId(id);
        assertThrows(IllegalArgumentException.class, () -> entorno.medico.registrarORecuperarSolicitud(
                id, PACIENTE, MEDICO, TIPO, INDICACION, "Otra justificación", Prioridad.ORDINARIO));
        assertEquals(1, entorno.solicitudes.consultarPorMedico(MEDICO).size());
        comprobarIguales(original, entorno.solicitudes.buscarPorId(id));
    }

    @Test
    void cp38_recuperaSinCatalogoYReintentaAltaNueva() {
        var plan = entorno.registrar(HOY);
        String primero = idSolicitud(plan.getIdPrescripcion(), 1);
        String segundo = idSolicitud(plan.getIdPrescripcion(), 2);
        var original = entorno.solicitudes.buscarPorId(primero);
        entorno.tipoDisponible.set(false);
        comprobarIguales(original, emitir(primero));
        entorno.reloj.fijar(LocalDate.of(2027, 2, 28));
        assertThrows(IllegalArgumentException.class, () -> emitir(segundo));
        entorno.servicio.procesarOcurrenciasPendientes();
        assertNull(entorno.solicitudes.buscarPorId(segundo));
        entorno.tipoDisponible.set(true);
        entorno.servicio.procesarOcurrenciasPendientes();
        assertNotNull(entorno.solicitudes.buscarPorId(segundo));
        assertEquals(2, entorno.solicitudes.consultarPorMedico(MEDICO).size());
        comprobarIguales(original, entorno.solicitudes.buscarPorId(primero));
    }

    private SolicitudPrueba emitir(String id) {
        return entorno.medico.registrarORecuperarSolicitud(id, PACIENTE, MEDICO, TIPO,
                INDICACION, JUSTIFICACION, Prioridad.ORDINARIO);
    }

    private static void comprobarIguales(SolicitudPrueba original, SolicitudPrueba actual) {
        assertEquals(datos(original), datos(actual));
    }

    private static List<Object> datos(SolicitudPrueba solicitud) {
        return List.of(solicitud.getIdSolicitud(), solicitud.getDniPaciente(), solicitud.getIdMedico(),
                solicitud.getCodigoTipoPrueba(), solicitud.getIndicacionClinica(), solicitud.getJustificacion(),
                solicitud.getPrioridad(), solicitud.getFechaSolicitud(), solicitud.getEstado());
    }
}

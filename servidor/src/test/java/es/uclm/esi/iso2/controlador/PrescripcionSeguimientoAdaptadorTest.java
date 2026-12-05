package es.uclm.esi.iso2.controlador;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.contratos.DatosPrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.cu07.EntornoServicioCu07;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

class PrescripcionSeguimientoAdaptadorTest {
    private final EntornoServicioCu07 entorno = new EntornoServicioCu07();
    private final IdentidadMedico identidadValida = () -> Optional.of(MEDICO);

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void cp41_dependenciasODtoNulo(int entrada) {
        if (entrada == 2) {
            var adaptador = new PrescripcionSeguimientoAdaptador(entorno.servicio, identidadValida);
            assertThrows(IllegalArgumentException.class, () -> adaptador.prescribirSeguimientoPeriodico(null));
        } else {
            assertThrows(NullPointerException.class, () -> new PrescripcionSeguimientoAdaptador(
                    entrada == 0 ? null : entorno.servicio, entrada == 1 ? null : identidadValida));
        }
        comprobarSinAltas();
    }

    static Stream<Arguments> identidadesDenegadas() {
        return Stream.of(
                Arguments.of("ausente", (IdentidadMedico) Optional::empty),
                Arguments.of("vacía", (IdentidadMedico) () -> Optional.of("")),
                Arguments.of("blanca", (IdentidadMedico) () -> Optional.of("   ")),
                Arguments.of("denegada", (IdentidadMedico) () -> {
                    throw new IllegalStateException("Identidad no autorizada");
                }));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("identidadesDenegadas")
    void cp42_identidadDenegada(String escenario, IdentidadMedico identidad) {
        var adaptador = new PrescripcionSeguimientoAdaptador(entorno.servicio, identidad);
        assertThrows(SecurityException.class, () -> adaptador.prescribirSeguimientoPeriodico(datos(HOY)), escenario);
        comprobarSinAltas();
    }

    @Test
    void cp43_registraConIdentidadVerificada() {
        var adaptador = new PrescripcionSeguimientoAdaptador(entorno.servicio, identidadValida);
        var resultado = adaptador.prescribirSeguimientoPeriodico(datos(HOY));
        assertNotNull(entorno.planes.buscarPorId(resultado.idPrescripcion()));
        assertEquals(1, entorno.solicitudes.consultarPendientes().size());
        var solicitud = entorno.solicitudes.buscarPorId(idSolicitud(resultado.idPrescripcion(), 1));
        assertNotNull(solicitud);
        assertEquals(List.of(PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION, Prioridad.ORDINARIO,
                        SolicitudPrueba.PENDIENTE_CITACION),
                List.of(solicitud.getDniPaciente(), solicitud.getIdMedico(), solicitud.getCodigoTipoPrueba(),
                        solicitud.getIndicacionClinica(), solicitud.getJustificacion(),
                        solicitud.getPrioridad(), solicitud.getEstado()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void cp44_enumNuloValidadoPorDominio(boolean prioridadNula) {
        var adaptador = new PrescripcionSeguimientoAdaptador(entorno.servicio, identidadValida);
        var datos = new DatosPrescripcionSeguimientoDto(PACIENTE, TIPO, INDICACION, JUSTIFICACION,
                prioridadNula ? null : PrioridadDto.ORDINARIO, HOY, 1,
                prioridadNula ? UnidadPeriodicidadDto.MESES : null, 3);
        assertThrows(IllegalArgumentException.class, () -> adaptador.prescribirSeguimientoPeriodico(datos));
        comprobarSinAltas();
    }

    private void comprobarSinAltas() {
        assertTrue(entorno.planes.consultarTodas().isEmpty());
        assertTrue(entorno.solicitudes.consultarPendientes().isEmpty());
    }
}

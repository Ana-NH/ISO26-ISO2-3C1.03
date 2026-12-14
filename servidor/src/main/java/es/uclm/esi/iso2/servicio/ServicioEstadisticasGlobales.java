package es.uclm.esi.iso2.servicio;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;

/**
 * Servicio real del servidor para generar estadísticas
 * globales y reportes de uso del sistema (CU21 / RF21).
 */
public final class ServicioEstadisticasGlobales {

    private final OperacionesCitas operaciones;
    private final RepositorioPruebasRealizadas realizaciones;

    public ServicioEstadisticasGlobales(
            OperacionesCitas operaciones,
            RepositorioPruebasRealizadas realizaciones) {

        this.operaciones = Objects.requireNonNull(operaciones);
        this.realizaciones = Objects.requireNonNull(realizaciones);
    }

    public EstadisticasGlobalesDto generarEstadisticas() {

        Datos datos = operaciones.coordinarRealizacion(
                realizaciones,
                () -> new Datos(
                        operaciones.solicitudes().listarSolicitudes(),
                        operaciones.citas().listarCitas(),
                        operaciones.agendas().listarHuecos(),
                        realizaciones.listarRealizaciones()
                )
        );

        long totalSolicitudes = datos.solicitudes().size();

        long solicitudesPendientes = contarSolicitudes(
                datos.solicitudes(),
                SolicitudPrueba.PENDIENTE_CITACION
        );

        long solicitudesCitadas = contarSolicitudes(
                datos.solicitudes(),
                SolicitudPrueba.CITADA
        );

        long solicitudesRealizadas = contarSolicitudes(
                datos.solicitudes(),
                SolicitudPrueba.REALIZADA
        );

        long totalCitas = datos.citas().size();

        long citasCanceladas = datos.citas().stream()
                .filter(cita ->
                        cita.getEstado() == EstadoCita.CANCELADA)
                .count();

        long totalPruebasRealizadas =
                datos.pruebasRealizadas().size();

        long huecosDisponibles = contarHuecos(
                datos.huecos(),
                EstadoHueco.DISPONIBLE
        );

        long huecosOcupados = contarHuecos(
                datos.huecos(),
                EstadoHueco.OCUPADO
        );

        long huecosBloqueados = contarHuecos(
                datos.huecos(),
                EstadoHueco.BLOQUEADO
        );

        double porcentajeOcupacion = calcularPorcentaje(
                huecosOcupados,
                huecosDisponibles + huecosOcupados
        );

        double tasaCancelacion = calcularPorcentaje(
                citasCanceladas,
                totalCitas
        );

        Map<String, Long> solicitudesPorPrioridad =
                datos.solicitudes().stream()
                        .collect(groupingBy(
                                solicitud ->
                                        solicitud.getPrioridad().name(),
                                TreeMap::new,
                                counting()
                        ));

        Map<String, Long> pruebasPorTipo =
                datos.pruebasRealizadas().stream()
                        .collect(groupingBy(
                                ServicioEstadisticasGlobales::resolverTipoPrueba,
                                TreeMap::new,
                                counting()
                        ));

        return new EstadisticasGlobalesDto(
                totalSolicitudes,
                solicitudesPendientes,
                solicitudesCitadas,
                solicitudesRealizadas,
                totalCitas,
                citasCanceladas,
                totalPruebasRealizadas,
                huecosDisponibles,
                huecosOcupados,
                huecosBloqueados,
                porcentajeOcupacion,
                tasaCancelacion,
                solicitudesPorPrioridad,
                pruebasPorTipo
        );
    }

    private static long contarSolicitudes(
            List<SolicitudPrueba> solicitudes,
            String estado) {

        return solicitudes.stream()
                .filter(solicitud ->
                        estado.equals(solicitud.getEstado()))
                .count();
    }

    private static long contarHuecos(
            List<HuecoAgenda> huecos,
            EstadoHueco estado) {

        return huecos.stream()
                .filter(hueco -> hueco.getEstado() == estado)
                .count();
    }

    private static double calcularPorcentaje(
            long cantidad,
            long total) {

        if (total == 0) {
            return 0.0;
        }

        return cantidad * 100.0 / total;
    }

    private static String resolverTipoPrueba(
            PruebaRealizada prueba) {

        String codigo = prueba.getCodigoTipoPrueba();

        if (codigo == null || codigo.isBlank()) {
            return "MODALIDAD:" + prueba.getModalidad().name();
        }

        return codigo;
    }

    private record Datos(
            List<SolicitudPrueba> solicitudes,
            List<Cita> citas,
            List<HuecoAgenda> huecos,
            List<PruebaRealizada> pruebasRealizadas) {
    }
}
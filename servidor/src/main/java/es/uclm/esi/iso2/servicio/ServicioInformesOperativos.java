package es.uclm.esi.iso2.servicio;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toSet;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;

public final class ServicioInformesOperativos {
    private final OperacionesCitas operaciones;
    private final RepositorioPruebasRealizadas realizaciones;

    public ServicioInformesOperativos(OperacionesCitas operaciones, RepositorioPruebasRealizadas realizaciones) {
        this.operaciones = Objects.requireNonNull(operaciones);
        this.realizaciones = Objects.requireNonNull(realizaciones);
    }

    public Informe generarInforme() {
        var datos = operaciones.coordinarRealizacion(realizaciones, () -> new Datos(
                operaciones.agendas().listarHuecos(), operaciones.citas().listarCitas(),
                operaciones.solicitudes().listarSolicitudes(), realizaciones.listarRealizaciones()));
        return new Informe(ocupacion(datos.huecos()), esperas(datos), cancelaciones(datos.citas()));
    }

    private static List<Ocupacion> ocupacion(List<HuecoAgenda> huecos) {
        return huecos.stream().collect(groupingBy(HuecoAgenda::getIdMedico, TreeMap::new,
                groupingBy(HuecoAgenda::getEstado, counting()))).entrySet().stream()
                .map(entrada -> new Ocupacion(entrada.getKey(),
                        entrada.getValue().getOrDefault(EstadoHueco.DISPONIBLE, 0L),
                        entrada.getValue().getOrDefault(EstadoHueco.OCUPADO, 0L),
                        entrada.getValue().getOrDefault(EstadoHueco.BLOQUEADO, 0L)))
                .toList();
    }

    private static List<Espera> esperas(Datos datos) {
        Set<VinculoSolicitud> fechasProgramadas = datos.citas().stream()
                .filter(cita -> cita.getIdSolicitud() != null && cita.getFecha() != null)
                .map(cita -> new VinculoSolicitud(cita.getIdSolicitud(), cita.getDniPaciente()))
                .collect(toSet());
        Set<VinculoSolicitud> fechasRealizacion = datos.realizaciones().stream()
                .filter(prueba -> prueba.getIdSolicitud() != null && prueba.getFechaRealizacion() != null)
                .map(prueba -> new VinculoSolicitud(prueba.getIdSolicitud(), prueba.getDniPaciente()))
                .collect(toSet());
        var solicitudesPorPrioridad = datos.solicitudes().stream()
                .collect(groupingBy(SolicitudPrueba::getPrioridad, TreeMap::new, Collectors.toList()));
        return solicitudesPorPrioridad.entrySet().stream()
                .map(entrada -> new Espera(entrada.getKey(), entrada.getValue().size(),
                        entrada.getValue().stream().filter(solicitud -> solicitud.getFechaSolicitud() != null).count(),
                        contarConFecha(entrada.getValue(), fechasProgramadas),
                        contarConFecha(entrada.getValue(), fechasRealizacion)))
                .toList();
    }

    private static long contarConFecha(List<SolicitudPrueba> solicitudes, Set<VinculoSolicitud> conFecha) {
        return solicitudes.stream()
                .map(solicitud -> new VinculoSolicitud(solicitud.getIdSolicitud(), solicitud.getDniPaciente()))
                .filter(conFecha::contains)
                .count();
    }

    private static List<Cancelacion> cancelaciones(List<Cita> citas) {
        return citas.stream().filter(cita -> cita.getEstado() == EstadoCita.CANCELADA)
                .collect(groupingBy(Cita::getTipoPrueba, TreeMap::new, counting())).entrySet().stream()
                .map(entrada -> new Cancelacion(entrada.getKey(), entrada.getValue()))
                .toList();
    }

    private record Datos(List<HuecoAgenda> huecos, List<Cita> citas, List<SolicitudPrueba> solicitudes,
            List<PruebaRealizada> realizaciones) {
    }

    private record VinculoSolicitud(String idSolicitud, String dniPaciente) {
    }

    public record Informe(List<Ocupacion> ocupacion, List<Espera> esperas, List<Cancelacion> cancelaciones) {
    }

    public record Ocupacion(String idMedico, long disponibles, long ocupados, long bloqueados) {
    }

    public record Espera(Prioridad prioridad, long solicitudes, long conFechaSolicitud,
            long conFechaProgramada, long conFechaRealizacion) {
    }

    public record Cancelacion(String tipoPrueba, long canceladas) {
    }
}

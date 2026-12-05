package es.uclm.esi.iso2.controlador;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.CitaRealizacionDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.contratos.RegistroRealizacionDto;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadRealizacion;
import es.uclm.esi.iso2.servicio.ServicioRealizacionPruebas;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

public final class GestionRealizacionPruebasAdaptador implements GestionRealizacionPruebas {
    private final ServicioRealizacionPruebas servicio;
    private final ServicioSesiones sesiones;
    private final ResolutorIdentidadRealizacion resolutor;
    private final String referenciaSesion;

    public GestionRealizacionPruebasAdaptador(ServicioRealizacionPruebas servicio, ServicioSesiones sesiones,
            ResolutorIdentidadRealizacion resolutor, String referenciaSesion) {
        this.servicio = Objects.requireNonNull(servicio);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.resolutor = Objects.requireNonNull(resolutor);
        this.referenciaSesion = referenciaSesion;
    }

    @Override
    public List<CitaRealizacionDto> consultarCitas(LocalDate fecha) {
        String idMedico = exigirIdentidadMedica();
        return servicio.consultarCitas(idMedico, fecha).stream()
                .map(cita -> new CitaRealizacionDto(cita.getIdCita(), cita.getIdHueco(), cita.getDniPaciente(),
                        cita.getTipoPrueba(), cita.getFecha(), EstadoCitaDto.valueOf(cita.getEstado().name())))
                .toList();
    }

    @Override
    public RegistroRealizacionDto registrarRealizacion(DatosRealizacionPruebaDto datos) {
        String idMedico = exigirIdentidadMedica();
        if (datos == null) {
            throw new IllegalArgumentException("Los datos del registro son obligatorios.");
        }
        var prueba = servicio.registrarRealizacion(idMedico, datos.idCita(), datos.idHuecoObservado(),
                datos.fechaProgramadaObservada(), datos.descripcionIncidencias());
        return new RegistroRealizacionDto(prueba.getIdPrueba(), prueba.getFechaRealizacion());
    }

    private String exigirIdentidadMedica() {
        String dni = sesiones.admitirMedico(referenciaSesion)
                .orElseThrow(() -> new SecurityException("Se requiere una identidad médica autorizada."));
        Optional<String> identidad;
        try {
            identidad = resolutor.resolverIdMedicoAutorizado(dni);
        } catch (RuntimeException fallo) {
            throw new SecurityException("Se requiere una identidad médica autorizada.");
        }
        if (identidad == null) {
            throw new SecurityException("Se requiere una identidad médica autorizada.");
        }
        return identidad.filter(id -> !id.isBlank())
                .orElseThrow(() -> new SecurityException("Se requiere una identidad médica autorizada."));
    }
}

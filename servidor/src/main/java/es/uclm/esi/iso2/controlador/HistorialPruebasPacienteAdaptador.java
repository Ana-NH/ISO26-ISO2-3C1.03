package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.GestionHistorialPruebasPaciente;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaRealizadaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;

/**
 * Adaptador entre el contrato compartido con el cliente y el servicio real de CU03 en el servidor.
 */
public final class HistorialPruebasPacienteAdaptador implements HistorialPruebasPaciente {

    private final GestionHistorialPruebasPaciente servicio;
    private final IdentidadPaciente identidadPaciente;

    public HistorialPruebasPacienteAdaptador(
            GestionHistorialPruebasPaciente servicio,
            IdentidadPaciente identidadPaciente) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.identidadPaciente = Objects.requireNonNull(identidadPaciente, "identidadPaciente no puede ser nulo");
    }

    @Override
    public List<PruebaRealizadaDto> consultarHistorialPruebas() {
        String dniPaciente = resolverDniPacienteAutorizado();
        return servicio.consultarHistorialPruebas(dniPaciente).stream()
                .map(HistorialPruebasPacienteAdaptador::aDto)
                .toList();
    }

    @Override
    public List<PruebaRealizadaDto> consultarHistorialPorModalidad(ModalidadPruebaDto modalidad) {
        String dniPaciente = resolverDniPacienteAutorizado();
        ModalidadPrueba modalidadDominio = aModalidadDominio(modalidad);
        return servicio.consultarHistorialPorModalidad(dniPaciente, modalidadDominio).stream()
                .map(HistorialPruebasPacienteAdaptador::aDto)
                .toList();
    }

    @Override
    public Optional<PruebaRealizadaDto> consultarDetallePrueba(String idPrueba) {
        String dniPaciente = resolverDniPacienteAutorizado();
        return Optional.ofNullable(servicio.consultarDetallePrueba(dniPaciente, idPrueba))
                .map(HistorialPruebasPacienteAdaptador::aDto);
    }

    private String resolverDniPacienteAutorizado() {
        IdentidadPaciente.Principal principal = identidadPaciente.identidadActual()
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada de paciente."));
        if (principal.rol() != Rol.PACIENTE) {
            throw new SecurityException("Acceso denegado: solo el rol PACIENTE puede consultar su historial.");
        }
        if (principal.dni() == null || principal.dni().isBlank()) {
            throw new SecurityException("La identidad del paciente no contiene un DNI válido.");
        }
        return principal.dni().strip();
    }

    private static ModalidadPrueba aModalidadDominio(ModalidadPruebaDto modalidad) {
        if (modalidad == null) {
            throw new IllegalArgumentException("La modalidad no puede ser nula");
        }
        return ModalidadPrueba.valueOf(modalidad.name());
    }

    private static PruebaRealizadaDto aDto(PruebaRealizada prueba) {
        return new PruebaRealizadaDto(
                prueba.getIdPrueba(),
                prueba.getDniPaciente(),
                ModalidadPruebaDto.valueOf(prueba.getModalidad().name()),
                prueba.getDescripcion(),
                prueba.getFechaRealizacion(),
                prueba.isInformeDisponible());
    }
}
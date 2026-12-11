package es.uclm.esi.iso2.configuracion;

import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.*;
import es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19;
import es.uclm.esi.iso2.servicio.DicomSinteticoCu19;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

final class FixtureClinicaCu19 implements AutoCloseable {
    static final LocalDate HOY = LocalDate.of(2026, 3, 20);
    static final String PACIENTE = "P-SINT-CU19";
    static final String OTRO = "P-TESTIGO-CU19";
    static final String MEDICO = "MED-SINT-CU19";
    static final String TIPO = "TIPO-SINT-CU19";
    static final String REFERENCIA_DICOM = "DICOM-SINT-CU19";
    static final DatosInformeMedicoDto INFORME = new DatosInformeMedicoDto("hallazgo-sintetico", "conclusion-sintetica");
    final Registro registro = new Registro();
    final Reloj relojClinico = new Reloj();
    final Reloj relojAuditoria = new Reloj();
    final DicomSinteticoCu19 dicom = new DicomSinteticoCu19();
    final ComposicionCitasAdministrativas.ConAuditoria montaje;
    ComposicionCitasAdministrativas administrativa;
    String medico;
    String prueba;
    CitaDto cita;
    CitaDto citaAjena;
    byte[] bytes;

    FixtureClinicaCu19(boolean h1) {
        this(h1, proveedor(), directorio(), Duration.ofMillis(20));
    }

    FixtureClinicaCu19(boolean h1, ProveedorSSO sso, DirectorioMedicoCu09 directorio, Duration frecuencia) {
        montaje = ComposicionCitasAdministrativas.enMemoriaConAuditoria(sso, semilla(), directorio,
                FixtureClinicaCu19::tipo, dicom.catalogo, ref -> dicom.origen.abrir(ref), relojClinico,
                relojAuditoria, frecuencia, registro, (admin, prescripciones, realizaciones, sesiones) -> {
                    administrativa = admin;
                    alta(PACIENTE);
                    alta(OTRO);
                    medico = ApoyoAuditoriaCu19.abrir(sesiones, "m01");
                    if (h1) {
                        var prescribir = prescripciones.apply(medico);
                        var primera = asignar(prescribir, PACIENTE, LocalTime.of(8, 0));
                        var realizar = realizaciones.apply(medico);
                        var seleccion = realizar.consultarCitas(HOY).stream()
                                .filter(fila -> fila.idCita().equals(primera.idCita())).findFirst().orElseThrow();
                        prueba = realizar.registrarRealizacion(new DatosRealizacionPruebaDto(seleccion.idCita(),
                                seleccion.idHueco(), primera.fecha(), null)).idPrueba();
                        cita = asignar(prescribir, PACIENTE, LocalTime.of(10, 0));
                        citaAjena = asignar(prescribir, OTRO, LocalTime.of(11, 0));
                        bytes = dicom.registrar(prueba, REFERENCIA_DICOM, DicomSinteticoCu19.UID_IMAGEN);
                    }
                });
    }

    private void alta(String dni) {
        administrativa.pacientes().darAltaPaciente(dni, new DatosPacienteDto("Paciente", "Sintético",
                LocalDate.of(1990, 1, 1), "600000001", "cu19@example.test"));
    }

    private CitaDto asignar(GestionSeguimientoPeriodico prescribir, String dni, LocalTime inicio) {
        var plan = prescribir.prescribirSeguimientoPeriodico(datos(dni, HOY));
        var pendientes = administrativa.citas().consultarSolicitudesPendientes(dni);
        assertEquals(List.of("SOL-SEG-" + plan.idPrescripcion() + "-1"),
                pendientes.stream().map(SolicitudPendienteDto::idSolicitud).toList());
        var hueco = administrativa.agendas().habilitarHuecoAgenda(MEDICO, HOY, inicio, inicio.plusMinutes(15));
        return administrativa.citas().asignarCita(pendientes.getFirst().idSolicitud(), hueco.idHueco());
    }

    static DatosPrescripcionSeguimientoDto datos(String dni, LocalDate fecha) {
        return new DatosPrescripcionSeguimientoDto(dni, TIPO, "indicacion-sintetica", "justificacion-sintetica",
                PrioridadDto.ORDINARIO, fecha, 1, UnidadPeriodicidadDto.DIAS, 1);
    }

    static Optional<TipoPruebaCatalogo> tipo(String codigo) {
        return TIPO.equals(codigo) ? Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.TAC, "TAC sintético"))
                : Optional.empty();
    }

    static SemillaSeguridad semilla() {
        return new SemillaSeguridad(List.of(
                new Identidad(id(1), "Cuenta A01", "a01", true, true, ADMINISTRADOR, null, null, false),
                new Identidad(id(2), "Cuenta A02", "a02", true, true, ADMINISTRADOR, null, null, false),
                new Identidad(id(11), "Cuenta P01", "p01", true, true, Rol.PACIENTE, PACIENTE, null, false),
                new Identidad(id(12), "Cuenta P02", "p02", true, true, Rol.PACIENTE, OTRO, "MED-TESTIGO-CU19", false),
                new Identidad(id(21), "Cuenta M01", "m01", true, true, Rol.MEDICO, null, MEDICO, true)));
    }

    static DirectorioMedicoCu09 directorio() {
        return new DirectorioMedicoCu09(Map.of("m01", MEDICO, "p02", "MED-TESTIGO-CU19"));
    }

    static ProveedorSSO proveedor() {
        return (login, clave) -> !CLAVE.equals(clave) ? null : switch (login) {
            case "a01", "a02" -> ADMINISTRADOR;
            case "p01", "p02" -> Rol.PACIENTE;
            case "m01" -> Rol.MEDICO;
            default -> null;
        };
    }

    String abrir(String login) { return ApoyoAuditoriaCu19.abrir(montaje.sesiones(), login); }
    GestionInformesImagenes informes() { return montaje.informesImagenes(medico); }
    GestionSeguimientoPeriodico seguimiento() { return montaje.seguimientoPeriodico(medico); }
    List<SolicitudPendienteDto> pendientes() { return administrativa.citas().consultarSolicitudesPendientes(PACIENTE); }
    List<CitaDto> citas() { return administrativa.citas().consultarCitasPorPaciente(PACIENTE); }
    CitaDto citaActual() { return citas().stream().filter(c -> c.idCita().equals(cita.idCita())).findFirst().orElseThrow(); }
    @Override public void close() { montaje.close(); }
}

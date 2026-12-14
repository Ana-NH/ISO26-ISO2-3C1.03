package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.PrioridadDto.ORDINARIO;
import static es.uclm.esi.iso2.contratos.PrioridadDto.PREFERENTE;
import static es.uclm.esi.iso2.contratos.PrioridadDto.URGENTE;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.contratos.Rol.MEDICO;
import static es.uclm.esi.iso2.servicio.SesionesCu16Prueba.MEDICO_AGENDA;
import static es.uclm.esi.iso2.servicio.SesionesCu16Prueba.abrir;
import static es.uclm.esi.iso2.servicio.SesionesCu16Prueba.semilla;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.ResumenCancelacionesDto;
import es.uclm.esi.iso2.contratos.ResumenOcupacionAgendaDto;
import es.uclm.esi.iso2.contratos.ResumenTiemposEsperaDto;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;

class GestionInformesOperativosCu16IntegracionTest {
    private static final String PACIENTE = "PAC-CU16-01";
    private static final String OTRO_MEDICO = "MED-002";
    private static final LocalDate DIA = LocalDate.of(2030, 4, 16);
    private static final FiltroInformeOperativoDto FILTRO = new FiltroInformeOperativoDto();
    private static final Map<String, TipoPruebaCatalogo> TIPOS = Map.of(
            "RADIOGRAFIA", new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografía ficticia"),
            "ECO", new TipoPruebaCatalogo(ModalidadPrueba.ECOGRAFIA, "Ecografía ficticia"));

    private final ComposicionCitasAdministrativas.ConInformesOperativos montaje =
            ComposicionCitasAdministrativas.enMemoriaConInformesOperativos(
                    () -> Optional.of(MEDICO_AGENDA), TIPOS::containsKey, new ProveedorSSOMock(), semilla());
    private final ComposicionCitasAdministrativas administrativa = montaje.administrativa();

    @Test
    void cp06DevuelveAgendaVaciaAunqueExistanSolicitudes() {
        // Preparar
        altaPaciente();
        solicitar("RADIOGRAFIA", ORDINARIO);
        var fachada = montaje.informesOperativos(abrir(montaje.sesiones(), ADMINISTRATIVO));

        // Ejecutar
        var informe = fachada.generarInforme(FILTRO);

        // Comprobar
        assertTrue(informe.ocupacion().porMedico().isEmpty());
        assertEquals(List.of(new DetalleEsperaPrioridadDto(ORDINARIO, 1, 1, 0, 0)),
                informe.tiemposEspera().porPrioridad());
        assertTrue(informe.cancelaciones().porTipoPrueba().isEmpty());
    }

    @Test
    void cp07a10y14ProyectaLosDatosDelFlujoCompartido() {
        // Preparar
        altaPaciente();
        var fachada = montaje.informesOperativos(abrir(montaje.sesiones(), ADMINISTRATIVO));
        var citaRealizada = administrativa.citas().asignarCita(solicitar("RADIOGRAFIA", URGENTE),
                habilitar(MEDICO_AGENDA, 8));
        var citaCancelada = administrativa.citas().asignarCita(solicitar("RADIOGRAFIA", URGENTE),
                habilitar(MEDICO_AGENDA, 9));
        administrativa.citas().asignarCita(solicitar("ECO", PREFERENTE), habilitar(OTRO_MEDICO, 8));
        solicitar("ECO", ORDINARIO);
        administrativa.agendas().bloquearHuecoAgenda(habilitar(MEDICO_AGENDA, 10), "Mantenimiento ficticio");
        var reloj = Clock.fixed(Instant.parse("2030-04-16T06:30:00Z"), ZoneId.of("Europe/Madrid"));
        var realizacion = montaje.conRealizacionPruebas(
                login -> SesionesCu16Prueba.esLoginMedico(login) ? Optional.of(MEDICO_AGENDA) : Optional.empty(),
                codigo -> Optional.ofNullable(TIPOS.get(codigo)), reloj)
                .realizacionPruebas(abrir(montaje.sesiones(), MEDICO));

        // Ejecutar
        var antes = fachada.generarInforme(FILTRO);
        realizacion.registrarRealizacion(new DatosRealizacionPruebaDto(
                citaRealizada.idCita(), citaRealizada.idHueco(), citaRealizada.fecha(), null));
        administrativa.citas().cancelarCita(citaCancelada.idCita());
        var despues = fachada.generarInforme(FILTRO);

        // Comprobar
        assertTrue(antes.cancelaciones().porTipoPrueba().isEmpty());
        assertEquals(List.of(new DetalleOcupacionMedicoDto(MEDICO_AGENDA, 0, 2, 1),
                new DetalleOcupacionMedicoDto(OTRO_MEDICO, 0, 1, 0)), antes.ocupacion().porMedico());
        assertEquals(new InformeOperativoDto(
                new ResumenOcupacionAgendaDto(List.of(new DetalleOcupacionMedicoDto(MEDICO_AGENDA, 1, 1, 1),
                        new DetalleOcupacionMedicoDto(OTRO_MEDICO, 0, 1, 0))),
                new ResumenTiemposEsperaDto(List.of(new DetalleEsperaPrioridadDto(URGENTE, 2, 2, 2, 1),
                        new DetalleEsperaPrioridadDto(PREFERENTE, 1, 1, 1, 0),
                        new DetalleEsperaPrioridadDto(ORDINARIO, 1, 1, 0, 0))),
                new ResumenCancelacionesDto(List.of(new DetalleCancelacionTipoPruebaDto("RADIOGRAFIA", 1)))),
                despues);
        assertEquals(EstadoCitaDto.CANCELADA, administrativa.citas().consultarCitasPorPaciente(PACIENTE).stream()
                .filter(cita -> cita.idCita().equals(citaCancelada.idCita())).findFirst().orElseThrow().estado());
        assertTrue(administrativa.citas().consultarSolicitudesPendientes(PACIENTE).stream()
                .anyMatch(solicitud -> solicitud.idSolicitud().equals(citaCancelada.idSolicitud())));
    }

    private void altaPaciente() {
        administrativa.pacientes().darAltaPaciente(PACIENTE, new DatosPacienteDto(
                "Paciente", "De prueba", LocalDate.of(1990, 2, 3), "600000001", "cu16@example.test"));
    }

    private String solicitar(String tipo, PrioridadDto prioridad) {
        return administrativa.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                PACIENTE, tipo, "Indicación ficticia", "Justificación de prueba CU16", prioridad)).idSolicitud();
    }

    private String habilitar(String medico, int hora) {
        return administrativa.agendas().habilitarHuecoAgenda(medico, DIA, LocalTime.of(hora, 0),
                LocalTime.of(hora, 15)).idHueco();
    }
}

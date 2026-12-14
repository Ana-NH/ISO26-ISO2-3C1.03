package es.uclm.esi.iso2.integracion.cu21;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

/**
 * Lanzador gráfico para las comprobaciones manuales del CU21.
 */
public final class DemoEstadisticasGlobalesCu21 {

    private static final String USO =
            "Uso: DemoEstadisticasGlobalesCu21 "
                    + "<poblado|vacio|vacio-parcial>";

    private static final String MEDICO = "MED-001";

    private static final String PACIENTE = "PAC-CU21-DEMO";

    private static final LocalDate DIA =
            LocalDate.of(2030, 4, 16);

    private static final Map<String, TipoPruebaCatalogo> TIPOS =
            Map.of(
                    "RADIOGRAFIA",
                    new TipoPruebaCatalogo(
                            ModalidadPrueba.RADIOGRAFIA,
                            "Radiografía de prueba"),

                    "ECO",
                    new TipoPruebaCatalogo(
                            ModalidadPrueba.ECOGRAFIA,
                            "Ecografía de prueba"));

    private DemoEstadisticasGlobalesCu21() {
    }

    public static void main(String[] args) {

        if (args.length != 1) {
            throw new IllegalArgumentException(USO);
        }

        preparar(args[0]).iniciar();
    }

    private static AplicacionCliente preparar(String modo) {

        var servidor = ComposicionCitasAdministrativas
                .enMemoriaConEstadisticasGlobales(
                        () -> Optional.of(MEDICO),
                        TIPOS::containsKey,
                        new ProveedorSSOMock(),
                        semilla());

        switch (modo) {

            case "poblado" ->
                    prepararDatos(servidor);

            case "vacio" -> {
                // Repositorios sin datos.
            }

            case "vacio-parcial" -> {
                var administrativa =
                        servidor.administrativa();

                altaPaciente(administrativa);

                solicitar(administrativa,
                        "ECO", PrioridadDto.ORDINARIO);
            }

            default ->
                    throw new IllegalArgumentException(USO);
        }

        return AplicacionCliente.conEstadisticasGlobales(
                servidor.sesiones(),
                servidor::estadisticasGlobales);
    }

    private static void prepararDatos(
            ComposicionCitasAdministrativas
                    .ConEstadisticasGlobales servidor) {

        var administrativa = servidor.administrativa();

        altaPaciente(administrativa);

        var realizada = administrativa.citas().asignarCita(
                solicitar(administrativa,
                        "RADIOGRAFIA",
                        PrioridadDto.URGENTE),
                habilitar(administrativa, MEDICO, 8));

        var cancelada = administrativa.citas().asignarCita(
                solicitar(administrativa,
                        "RADIOGRAFIA",
                        PrioridadDto.URGENTE),
                habilitar(administrativa, MEDICO, 9));

        administrativa.citas().asignarCita(
                solicitar(administrativa,
                        "ECO",
                        PrioridadDto.PREFERENTE),
                habilitar(administrativa, "MED-002", 8));

        solicitar(administrativa,
                "ECO", PrioridadDto.ORDINARIO);

        administrativa.agendas().bloquearHuecoAgenda(
                habilitar(administrativa, MEDICO, 10),
                "Mantenimiento de prueba");

        var reloj = Clock.fixed(
                Instant.parse("2030-04-16T06:30:00Z"),
                ZoneId.of("Europe/Madrid"));

        var referenciaMedica = servidor.sesiones()
                .abrirSesion("87654321B", "medico123")
                .orElseThrow()
                .referencia();

        try {

            servidor.conRealizacionPruebas(
                    login -> "87654321B".equals(login)
                            ? Optional.of(MEDICO)
                            : Optional.empty(),

                    codigo -> Optional.ofNullable(
                            TIPOS.get(codigo)),

                    reloj)

                    .realizacionPruebas(referenciaMedica)

                    .registrarRealizacion(
                            new DatosRealizacionPruebaDto(
                                    realizada.idCita(),
                                    realizada.idHueco(),
                                    realizada.fecha(),
                                    null));

        } finally {

            servidor.sesiones()
                    .cerrarSesion(referenciaMedica);
        }

        administrativa.citas()
                .cancelarCita(cancelada.idCita());
    }

    private static void altaPaciente(
            ComposicionCitasAdministrativas administrativa) {

        administrativa.pacientes().darAltaPaciente(
                PACIENTE,
                new DatosPacienteDto(
                        "Paciente",
                        "De prueba",
                        LocalDate.of(1990, 2, 3),
                        "600000001",
                        "cu21@example.test"));
    }

    private static String solicitar(
            ComposicionCitasAdministrativas administrativa,
            String tipo,
            PrioridadDto prioridad) {

        return administrativa.solicitudes()
                .solicitarPruebaDiagnostica(
                        new DatosSolicitudPruebaDto(
                                PACIENTE,
                                tipo,
                                "Indicación ficticia",
                                "Justificación CU21",
                                prioridad))
                .idSolicitud();
    }

    private static String habilitar(
            ComposicionCitasAdministrativas administrativa,
            String medico,
            int hora) {

        return administrativa.agendas()
                .habilitarHuecoAgenda(
                        medico,
                        DIA,
                        LocalTime.of(hora, 0),
                        LocalTime.of(hora, 15))
                .idHueco();
    }

    private static SemillaSeguridad semilla() {

        return new SemillaSeguridad(
                List.of(Rol.values())
                        .stream()
                        .map(rol -> {

                            String login = switch (rol) {
                                case PACIENTE -> "12345678A";
                                case MEDICO -> "87654321B";
                                case ADMINISTRATIVO -> "11223344C";
                                case ADMINISTRADOR -> "44332211D";
                            };

                            return new Identidad(
                                    new UUID(
                                            0,
                                            rol.ordinal() + 1)
                                            .toString(),

                                    "Identidad de prueba " + rol,

                                    login,
                                    true,
                                    true,
                                    rol,

                                    rol == Rol.PACIENTE
                                            ? login : null,

                                    rol == Rol.MEDICO
                                            ? MEDICO : null,

                                    rol == Rol.ADMINISTRATIVO);
                        })
                        .toList());
    }
}
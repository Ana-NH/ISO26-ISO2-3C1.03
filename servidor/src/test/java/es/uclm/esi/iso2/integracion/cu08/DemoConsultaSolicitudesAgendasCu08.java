package es.uclm.esi.iso2.integracion.cu08;

import java.awt.GraphicsEnvironment;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Demostración gráfica del CU08.
 *
 * Utiliza la aplicación común del cliente y los servicios
 * reales del servidor con datos sintéticos.
 */
public final class DemoConsultaSolicitudesAgendasCu08 {

    private static final String CLAVE = "clave-ficticia";

    private static final String DNI_M1 = "87654321B";
    private static final String DNI_M2 = "22222222J";

    private static final String MEDICO_1 = "MED-101";
    private static final String MEDICO_2 = "MED-202";

    private static final String ADMINISTRATIVO = "11111111H";
    private static final String PACIENTE = "12345678Z";

    private static final String TIPO = "RX-DEMO";

    private static final LocalDate FECHA =
            LocalDate.of(2028, 2, 29);

    private DemoConsultaSolicitudesAgendasCu08() {
    }

    public static void main(String[] args) {

        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException(
                    "La demostración del CU08 requiere "
                    + "un entorno gráfico.");
        }

        // Autenticación externa simulada.

        var sesiones = new ServicioSesiones(
                new AutenticacionSSOService(
                        DemoConsultaSolicitudesAgendasCu08
                                ::autenticar));

        String referenciaM1 =
                sesiones.abrirSesion(DNI_M1, CLAVE)
                        .orElseThrow().referencia();

        String referenciaM2 =
                sesiones.abrirSesion(DNI_M2, CLAVE)
                        .orElseThrow().referencia();

        var medicoSolicitante =
                new AtomicReference<>(referenciaM1);

        // Servicios y repositorios reales compartidos.

        var flujo = ComposicionCitasAdministrativas
                .enMemoriaConCitasPaciente(
                        () -> sesiones
                                .admitirMedico(
                                        medicoSolicitante.get())
                                .flatMap(
                                    DemoConsultaSolicitudesAgendasCu08
                                        ::resolverMedico),
                        TIPO::equals,
                        sesiones);

        var administrativa = flujo.administrativa();

        administrativa.pacientes().darAltaPaciente(
                PACIENTE,
                new DatosPacienteDto(
                        "Ana",
                        "Paciente demo",
                        LocalDate.of(1990, 1, 1),
                        "600000001",
                        "ana@example.test"));

        // Solicitudes del primer médico.

        medicoSolicitante.set(referenciaM1);

        var solicitudPendiente =
                crearSolicitud(administrativa);

        var solicitudCitada =
                crearSolicitud(administrativa);

        // Huecos del primer médico.

        var huecoDisponible1 =
                administrativa.agendas()
                        .habilitarHuecoAgenda(
                                MEDICO_1,
                                FECHA,
                                LocalTime.of(9, 0),
                                LocalTime.of(9, 30));

        var huecoOcupado =
                administrativa.agendas()
                        .habilitarHuecoAgenda(
                                MEDICO_1,
                                FECHA,
                                LocalTime.of(10, 0),
                                LocalTime.of(10, 30));

        var huecoBloqueado =
                administrativa.agendas()
                        .habilitarHuecoAgenda(
                                MEDICO_1,
                                FECHA,
                                LocalTime.of(11, 0),
                                LocalTime.of(11, 30));

        var huecoDisponible2 =
                administrativa.agendas()
                        .habilitarHuecoAgenda(
                                MEDICO_1,
                                FECHA,
                                LocalTime.of(12, 0),
                                LocalTime.of(12, 30));

        // CU13: asignación de una cita real.

        administrativa.citas().asignarCita(
                solicitudCitada.idSolicitud(),
                huecoOcupado.idHueco());

        // CU14: bloqueo de un hueco real.

        if (!administrativa.agendas()
                .bloquearHuecoAgenda(
                        huecoBloqueado.idHueco(),
                        "Mantenimiento")) {

            throw new IllegalStateException(
                    "No se pudo preparar el hueco bloqueado.");
        }

        // Solicitud y agenda del segundo médico.

        medicoSolicitante.set(referenciaM2);

        var solicitudOtroMedico =
                crearSolicitud(administrativa);

        var huecoOtroMedico =
                administrativa.agendas()
                        .habilitarHuecoAgenda(
                                MEDICO_2,
                                FECHA,
                                LocalTime.of(15, 0),
                                LocalTime.of(15, 30));

        // Resolver externo de identidad profesional.

        ResolutorIdentidadConsulta resolutor =
                new ResolutorIdentidadConsulta() {

                    @Override
                    public Optional<String>
                            resolverIdMedicoSolicitudes(
                                    String dniAutenticado) {

                        return resolverMedico(dniAutenticado);
                    }

                    @Override
                    public Optional<String>
                            resolverIdMedicoAgenda(
                                    String dniAutenticado) {

                        return resolverMedico(dniAutenticado);
                    }
                };

        var cu08 = flujo
                .conConsultaSolicitudesAgendas(resolutor);

        // Cerrar las sesiones utilizadas para preparar datos.

        sesiones.cerrarSesion(referenciaM1);
        sesiones.cerrarSesion(referenciaM2);

        // Información para comprobar los recorridos manuales.

        System.out.println(
                "========================================");

        System.out.println(
                "DEMOSTRACION GRAFICA CU08");

        System.out.println(
                "========================================");

        System.out.println("Fecha de agenda: " + FECHA);

        System.out.println("Clave: " + CLAVE);

        System.out.println("\nMEDICO 1: " + DNI_M1);

        System.out.println(
                "Solicitud pendiente: "
                + solicitudPendiente.idSolicitud());

        System.out.println(
                "Solicitud citada: "
                + solicitudCitada.idSolicitud());

        System.out.println(
                "Hueco disponible 09:00: "
                + huecoDisponible1.idHueco());

        System.out.println(
                "Hueco disponible 12:00: "
                + huecoDisponible2.idHueco());

        System.out.println(
                "Hueco ocupado 10:00 (no debe aparecer): "
                + huecoOcupado.idHueco());

        System.out.println(
                "Hueco bloqueado 11:00 (no debe aparecer): "
                + huecoBloqueado.idHueco());

        System.out.println("\nMEDICO 2: " + DNI_M2);

        System.out.println(
                "Solicitud propia: "
                + solicitudOtroMedico.idSolicitud());

        System.out.println(
                "Hueco disponible 15:00: "
                + huecoOtroMedico.idHueco());

        System.out.println(
                "\nADMINISTRATIVO: " + ADMINISTRATIVO);

        System.out.println(
                "PACIENTE: " + PACIENTE);

        System.out.println(
                "Estos roles no deben acceder al CU08.");

        // Lanzar la aplicación común del cliente.

        AplicacionCliente.conCitasPaciente(
                sesiones,
                flujo::citasPaciente,
                administrativa.citas(),
                administrativa.solicitudes(),
                administrativa.pacientes(),
                administrativa.agendas(),
                null,
                null,
                flujo::listasEspera,
                null,
                null,
                null,
                cu08::consultaSolicitudesAgendas)
                .iniciar();
    }

    private static SolicitudPruebaDto crearSolicitud(
            ComposicionCitasAdministrativas servidor) {

        return servidor.solicitudes()
                .solicitarPruebaDiagnostica(
                        new DatosSolicitudPruebaDto(
                                PACIENTE,
                                TIPO,
                                "Indicación sintética",
                                "Solicitud de demostración",
                                PrioridadDto.ORDINARIO));
    }

    private static Rol autenticar(
            String dni, String clave) {

        if (!CLAVE.equals(clave)) {
            return null;
        }

        return switch (dni) {
            case DNI_M1, DNI_M2 -> Rol.MEDICO;
            case ADMINISTRATIVO -> Rol.ADMINISTRATIVO;
            case PACIENTE -> Rol.PACIENTE;
            default -> null;
        };
    }

    private static Optional<String> resolverMedico(
            String dni) {

        return switch (dni) {
            case DNI_M1 -> Optional.of(MEDICO_1);
            case DNI_M2 -> Optional.of(MEDICO_2);
            default -> Optional.empty();
        };
    }
}
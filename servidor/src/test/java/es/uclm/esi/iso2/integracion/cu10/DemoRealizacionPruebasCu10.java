package es.uclm.esi.iso2.integracion.cu10;

import java.awt.GraphicsEnvironment;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Scanner;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Lanzador gráfico de los recorridos MAN-01 a MAN-05 de CU10. */
public final class DemoRealizacionPruebasCu10 {
    private static final String CLAVE = "clave-ficticia";
    private static final String DNI_M1 = "87654321B";
    private static final String DNI_M2 = "22222222J";
    private static final String ADMIN = "11111111H";
    private static final String MEDICO_1 = "MED-101";
    private static final String MEDICO_2 = "MED-202";
    private static final String PACIENTE_1 = "12345678Z";
    private static final String PACIENTE_2 = "33333333P";
    private static final String PACIENTE_3 = "44444444A";
    private static final String TIPO_LITERAL = "<html><b>RX-DEMO</b></html>";
    private static final String TIPO = "RX-DEMO";
    private static final LocalDate DIA = LocalDate.of(2028, 2, 29);
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private DemoRealizacionPruebasCu10() {
    }

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("La demostración de CU10 requiere un entorno gráfico.");
        }

        Clock reloj = Clock.fixed(DIA.atTime(12, 0).atZone(MADRID).toInstant(), MADRID);
        var sesiones = new ServicioSesiones(new AutenticacionSSOService(DemoRealizacionPruebasCu10::autenticar));
        CatalogoTiposPrueba catalogo = codigo -> TIPO.equals(codigo) || TIPO_LITERAL.equals(codigo)
                ? Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Prueba sintética de demostración"))
                : Optional.empty();
        var flujo = ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                () -> Optional.of(MEDICO_1), codigo -> catalogo.buscarPorCodigo(codigo).isPresent(), sesiones);
        var administrativa = flujo.administrativa();
        var realizacion = flujo.conRealizacionPruebas(DemoRealizacionPruebasCu10::resolverMedico, catalogo, reloj);

        altaPaciente(administrativa, PACIENTE_1, "Ana", "600000001", "ana@example.test");
        altaPaciente(administrativa, PACIENTE_2, "Luis", "600000002", "luis@example.test");
        altaPaciente(administrativa, PACIENTE_3, "Eva", "600000003", "eva@example.test");
        var c1 = crearCita(administrativa, PACIENTE_1, MEDICO_1, TIPO_LITERAL, LocalTime.of(9, 0));
        var c2 = crearCita(administrativa, PACIENTE_2, MEDICO_1, TIPO, LocalTime.of(10, 0));
        var c3 = crearCita(administrativa, PACIENTE_3, MEDICO_2, TIPO, LocalTime.of(9, 30));
        var sesionPaciente = sesiones.abrirSesion(PACIENTE_2, CLAVE).orElseThrow();
        try {
            if (!flujo.citasPaciente(sesionPaciente.referencia()).confirmarCita(c2.idCita())) {
                throw new IllegalStateException("No se pudo preparar C2 como confirmada.");
            }
        } finally {
            sesiones.cerrarSesion(sesionPaciente.referencia());
        }
        var destino = administrativa.agendas().habilitarHuecoAgenda(
                MEDICO_1, DIA, LocalTime.of(11, 0), LocalTime.of(11, 30));

        System.out.printf("CU10 | Consultar %s | Reloj de registro: 12:00 Europe/Madrid%n", DIA);
        imprimirCita("C1", c1, "PROGRAMADA");
        imprimirCita("C2", c2, "CONFIRMADA");
        imprimirCita("C3", c3, "PROGRAMADA");
        System.out.println("MAN-04: seleccione C1 en CU10 y pulse Intro en esta consola para moverla a las 11:00.");
        habilitarReprogramacion(administrativa, c1.idCita(), destino.idHueco());
        AplicacionCliente.conCitasPaciente(sesiones, flujo::citasPaciente, administrativa.citas(),
                administrativa.solicitudes(), administrativa.pacientes(), administrativa.agendas(),
                null, null, flujo::listasEspera, null, realizacion::realizacionPruebas).iniciar();
    }

    private static void altaPaciente(ComposicionCitasAdministrativas servidor, String dni, String nombre,
            String telefono, String correo) {
        servidor.pacientes().darAltaPaciente(dni, new DatosPacienteDto(
                nombre, "Paciente demo", LocalDate.of(1990, 1, 1), telefono, correo));
    }

    private static CitaDto crearCita(ComposicionCitasAdministrativas servidor, String paciente,
            String medico, String tipo, LocalTime hora) {
        var solicitud = servidor.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                paciente, tipo, "Indicación sintética", "Solicitud de demostración", PrioridadDto.ORDINARIO));
        var hueco = servidor.agendas().habilitarHuecoAgenda(medico, DIA, hora, hora.plusMinutes(30));
        return servidor.citas().asignarCita(solicitud.idSolicitud(), hueco.idHueco());
    }

    private static Rol autenticar(String dni, String clave) {
        if (!CLAVE.equals(clave)) {
            return null;
        }
        return switch (dni) {
            case DNI_M1, DNI_M2 -> Rol.MEDICO;
            case ADMIN -> Rol.ADMINISTRATIVO;
            case PACIENTE_2 -> Rol.PACIENTE;
            default -> null;
        };
    }

    private static Optional<String> resolverMedico(String dni) {
        return switch (dni) {
            case DNI_M1 -> Optional.of(MEDICO_1);
            case DNI_M2 -> Optional.of(MEDICO_2);
            default -> Optional.empty();
        };
    }

    private static void imprimirCita(String etiqueta, CitaDto cita, String estado) {
        System.out.printf("%s | %s | %s | %s | %s%n",
                etiqueta, cita.idCita(), cita.dniPaciente(), cita.fecha().toLocalTime(), estado);
    }

    private static void habilitarReprogramacion(ComposicionCitasAdministrativas servidor, String cita, String hueco) {
        Thread.ofPlatform().daemon().name("cu10-demo-cu13").start(() -> {
            var entrada = new Scanner(System.in);
            if (entrada.hasNextLine() && entrada.nextLine().isBlank()) {
                try {
                    var reprogramada = servidor.citas().reprogramarCita(cita, hueco);
                    System.out.printf("CU13: %s reprogramada a las %s.%n", cita, reprogramada.fecha().toLocalTime());
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    System.err.println("CU13: no se pudo reprogramar C1. Reinicie la demostración.");
                }
            }
        });
    }
}

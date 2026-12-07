package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

final class EntornoCitasPaciente {

    static final LocalDate FECHA = LocalDate.of(2020, 1, 15);
    static final String P = "P";
    static final String OTRO = "Q";
    static final String S = "S";
    static final String H = "H";
    static final String D = "D";
    static final String MOTIVO = "Preferencia de mañana";

    final RepositorioPacientes pacientes = new RepositorioPacientes();
    final Escritura escritura = new Escritura();
    final RepositorioCitas citas = new RepositorioCitas() {
        @Override
        public synchronized void guardar(Cita cita) {
            escritura.ejecutar("cita", () -> super.guardar(cita));
        }
    };
    final RepositorioSolicitudesEnMemoria solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, "RX"::equals) {
        @Override
        public synchronized void actualizar(SolicitudPrueba solicitud) {
            escritura.ejecutar("solicitud", () -> super.actualizar(solicitud));
        }
    };
    final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos() {
        @Override
        public synchronized void guardar(HuecoAgenda hueco) {
            escritura.ejecutar(hueco.getIdHueco(), () -> super.guardar(hueco));
        }
    };
    final OperacionesCitas operaciones = new OperacionesCitas(citas, solicitudes, agendas);
    final GestionCitasPacienteService paciente = new GestionCitasPacienteService(operaciones);
    final GestionCitasAdministrativoImpl administrativo = new GestionCitasAdministrativoImpl(operaciones, pacientes);

    EntornoCitasPaciente() {
        pacientes.guardar(new Paciente(P, "Ana", "Paciente", FECHA.minusYears(30), "1", "correo"));
        pacientes.guardar(new Paciente(OTRO, "Eva", "Paciente", FECHA.minusYears(30), "1", "correo"));
        solicitudes.guardar(solicitud(P));
        agendas.guardar(new HuecoAgenda(H, "M", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        agendas.guardar(new HuecoAgenda(D, "M", FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30)));
        citas.guardar(new Cita("testigo", "T", FECHA.atStartOfDay(), "RX"));
    }

    Cita prepararCita(String dni, EstadoCita estado, boolean vinculada) {
        Cita cita;
        if (vinculada) {
            if (!P.equals(dni)) {
                solicitudes.actualizar(solicitud(dni));
            }
            cita = administrativo.asignarCita(S, H);
        } else {
            cita = new Cita("C", dni, FECHA.atStartOfDay(), "RX");
        }
        if (estado == EstadoCita.CAMBIO_SOLICITADO) {
            cita.registrarSolicitudCambio(MOTIVO);
        } else {
            cita.setEstado(estado);
        }
        citas.guardar(cita);
        return cita;
    }

    private static SolicitudPrueba solicitud(String dni) {
        return new SolicitudPrueba(S, dni, "M", "RX", "Indicación", "Justificación", Prioridad.ORDINARIO);
    }

    List<Object> instantanea(String id) {
        return List.of(campos(citas.buscarPorId(id)), campos(citas.buscarPorId("testigo")),
                campos(solicitudes.buscarPorId(S)), campos(agendas.buscarPorId(H)), campos(agendas.buscarPorId(D)));
    }

    static List<Object> campos(Cita cita) {
        if (cita == null) {
            return List.of();
        }
        return Arrays.asList(cita.getIdCita(), cita.getDniPaciente(), cita.getFecha(), cita.getTipoPrueba(),
                cita.getEstado(), cita.getIdSolicitud(), cita.getIdHueco(), cita.getMotivoCambioPendiente());
    }

    private static List<Object> campos(SolicitudPrueba solicitud) {
        return Arrays.asList(solicitud.getIdSolicitud(), solicitud.getDniPaciente(), solicitud.getIdMedico(),
                solicitud.getCodigoTipoPrueba(), solicitud.getIndicacionClinica(), solicitud.getJustificacion(),
                solicitud.getPrioridad(), solicitud.getFechaSolicitud(), solicitud.getEstado());
    }

    private static List<Object> campos(HuecoAgenda hueco) {
        return Arrays.asList(hueco.getIdHueco(), hueco.getIdMedico(), hueco.getFecha(), hueco.getHoraInicio(),
                hueco.getHoraFin(), hueco.getEstado(), hueco.getIdCitaAsociada());
    }

    boolean huecoLibre(String id) {
        HuecoAgenda hueco = agendas.buscarPorId(id);
        return hueco.getEstado() == EstadoHueco.DISPONIBLE && hueco.getIdCitaAsociada() == null;
    }

    static final class Escritura {
        int llamadas;
        String punto;
        boolean despues;
        Runnable pausaEnCita;

        void fallar(String punto, boolean despues) {
            this.punto = punto;
            this.despues = despues;
        }

        void ejecutar(String destino, Runnable guardar) {
            llamadas++;
            boolean falla = destino.equals(punto);
            if (falla && !despues) {
                throw fallo();
            }
            guardar.run();
            if (falla) {
                throw fallo();
            }
            if ("cita".equals(destino) && pausaEnCita != null) {
                Runnable pausa = pausaEnCita;
                pausaEnCita = null;
                pausa.run();
            }
        }

        private IllegalArgumentException fallo() {
            punto = null;
            return new IllegalArgumentException("Fallo de escritura inyectado");
        }
    }
}

package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

class ServicioEstadisticasMedicoTest {

    private RepositorioPacientes repositorioPacientes;
    private RepositorioSolicitudesEnMemoria repositorioSolicitudes;
    private RepositorioCitas repositorioCitas;
    private RepositorioPruebasRealizadas repositorioPruebasRealizadas;
    private RepositorioPrescripcionesSeguimiento repositorioPrescripciones;
    private CatalogoTiposPrueba catalogo;
    private ServicioEstadisticasMedico servicio;

    @BeforeEach
    void configurar() {
        repositorioPacientes = new RepositorioPacientes();
        repositorioPacientes.guardar(new Paciente(
                "11111111A", "Paciente", "Uno", LocalDate.of(1985, 3, 15), "600000011", "p1@uclm.es"));
        repositorioPacientes.guardar(new Paciente(
                "22222222B", "Paciente", "Dos", LocalDate.of(1990, 7, 20), "600000022", "p2@uclm.es"));
        repositorioPacientes.guardar(new Paciente(
                "33333333C", "Paciente", "Tres", LocalDate.of(1978, 11, 5), "600000033", "p3@uclm.es"));
        repositorioPacientes.guardar(new Paciente(
                "44444444D", "Paciente", "Cuatro", LocalDate.of(1995, 1, 28), "600000044", "p4@uclm.es"));
        repositorioPacientes.guardar(new Paciente(
                "55555555E", "Paciente", "Cinco", LocalDate.of(1982, 9, 12), "600000055", "p5@uclm.es"));

        repositorioSolicitudes = new RepositorioSolicitudesEnMemoria(repositorioPacientes, codigo -> true);
        repositorioCitas = new RepositorioCitas();
        repositorioPruebasRealizadas = new RepositorioPruebasRealizadas();
        repositorioPrescripciones = new RepositorioPrescripcionesSeguimiento();
        catalogo = codigo -> switch (codigo) {
            case "RX-TORAX" -> Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografia torax"));
            case "TAC-CRANEO" -> Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.TAC, "TAC craneal"));
            default -> Optional.empty();
        };
        servicio = new ServicioEstadisticasMedico(
                repositorioSolicitudes,
                repositorioCitas,
                repositorioPruebasRealizadas,
                repositorioPrescripciones,
                catalogo);
    }

    @Test
    void constructorRechazaDependenciasNulas() {
        assertThrows(NullPointerException.class, () -> new ServicioEstadisticasMedico(
                null, repositorioCitas, repositorioPruebasRealizadas, repositorioPrescripciones, catalogo));
        assertThrows(NullPointerException.class, () -> new ServicioEstadisticasMedico(
                repositorioSolicitudes, null, repositorioPruebasRealizadas, repositorioPrescripciones, catalogo));
        assertThrows(NullPointerException.class, () -> new ServicioEstadisticasMedico(
                repositorioSolicitudes, repositorioCitas, null, repositorioPrescripciones, catalogo));
        assertThrows(NullPointerException.class, () -> new ServicioEstadisticasMedico(
                repositorioSolicitudes, repositorioCitas, repositorioPruebasRealizadas, null, catalogo));
        assertThrows(NullPointerException.class, () -> new ServicioEstadisticasMedico(
                repositorioSolicitudes, repositorioCitas, repositorioPruebasRealizadas, repositorioPrescripciones, null));
    }

    @Test
    void calcularEstadisticasValidaParametros() {
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularEstadisticas(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto(null, null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto("   ", null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto(
                        "MED-01",
                        LocalDate.of(2026, 12, 20),
                        LocalDate.of(2026, 12, 10),
                        null,
                        null)));
    }

    @Test
    void calcularEstadisticasSinDatosDevuelveCeros() {
        EstadisticasSolicitudesMedicoDto resultado = servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto("MED-VACIO", null, null, null, null));

        assertEquals("MED-VACIO", resultado.idMedico());
        assertEquals(0, resultado.totalSolicitudes());
        assertEquals(0, resultado.totalSolicitudesCitadas());
        assertEquals(0, resultado.totalSolicitudesRealizadas());
        assertEquals(0, resultado.totalSolicitudesPendientes());
        assertEquals(0, resultado.totalSolicitudesCanceladas());
        assertEquals(0.0, resultado.mediaGlobalDiasHastaCita());
        assertEquals(0.0, resultado.mediaGlobalDiasHastaRealizacion());
        assertTrue(resultado.desgloseTiemposPorPrioridad().isEmpty());
        assertTrue(resultado.desgloseUsoRecursos().isEmpty());
        assertEquals(0, resultado.totalPrescripcionesSeguimiento());
        assertEquals(0, resultado.seguimientosCumplidos());
        assertEquals(0.0, resultado.porcentajeAdherenciaSeguimiento());
    }

    @Test
    void calcularEstadisticasCompletasTiemposRecursosYAdherencia() {
        // 1. Solicitud realizada (Urgente, RX-TORAX)
        SolicitudPrueba s1 = new SolicitudPrueba(
                "SOL-1", "11111111A", "MED-01", "RX-TORAX", "Dolor toracico", "Descartar neumonia", Prioridad.URGENTE);
        s1.setEstado(SolicitudPrueba.REALIZADA);
        repositorioSolicitudes.guardar(s1);

        LocalDateTime hoy = s1.getFechaSolicitud();
        Cita c1 = new Cita("CITA-1", "11111111A", hoy.plusDays(2), "RX-TORAX", "SOL-1", "H-1");
        c1.setEstado(EstadoCita.REALIZADA);
        repositorioCitas.guardar(c1);

        repositorioPruebasRealizadas.insertar(PruebaRealizada.registrar(
                "PRU-1", "11111111A", ModalidadPrueba.RADIOGRAFIA, "RX realizada",
                hoy.plusDays(4), "CITA-1", "SOL-1", "MED-01", "RX-TORAX", null));

        // 2. Solicitud citada (Preferente, TAC-CRANEO)
        SolicitudPrueba s2 = new SolicitudPrueba(
                "SOL-2", "22222222B", "MED-01", "TAC-CRANEO", "Cefalea", "Estudio neurologico", Prioridad.PREFERENTE);
        s2.setEstado(SolicitudPrueba.CITADA);
        repositorioSolicitudes.guardar(s2);

        Cita c2 = new Cita("CITA-2", "22222222B", s2.getFechaSolicitud().plusDays(6), "TAC-CRANEO", "SOL-2", "H-2");
        repositorioCitas.guardar(c2);

        // 3. Solicitud pendiente (Ordinario, ECO-ABD -> inferido ECOGRAFIA)
        SolicitudPrueba s3 = new SolicitudPrueba(
                "SOL-3", "33333333C", "MED-01", "ECO-ABD", "Molestia", "Revision", Prioridad.ORDINARIO);
        repositorioSolicitudes.guardar(s3);

        // 4. Solicitud con cita cancelada (Ordinario, RM-COL -> inferido RESONANCIA_MAGNETICA)
        SolicitudPrueba s4 = new SolicitudPrueba(
                "SOL-4", "44444444D", "MED-01", "RM-COL", "Lumbalgia", "Control", Prioridad.ORDINARIO);
        repositorioSolicitudes.guardar(s4);

        Cita c4 = new Cita("CITA-4", "44444444D", s4.getFechaSolicitud().plusDays(5), "RM-COL", "SOL-4", "H-4");
        c4.setEstado(EstadoCita.CANCELADA);
        repositorioCitas.guardar(c4);

        // 5. Solicitud de otro medico (no debe contaminar)
        SolicitudPrueba sOtro = new SolicitudPrueba(
                "SOL-OTRO", "55555555E", "MED-99", "MAM-BIL", "Control", "Cribado", Prioridad.ORDINARIO);
        repositorioSolicitudes.guardar(sOtro);

        // Prescripciones de seguimiento para MED-01 (1 cumplida, 1 pendiente)
        LocalDate inicioSeguimiento = hoy.toLocalDate().minusDays(1);
        repositorioPrescripciones.guardar(new PrescripcionSeguimiento(
                "PRESC-1", "11111111A", "MED-01", "RX-TORAX", "Control evolutivo", "Seguimiento",
                Prioridad.URGENTE, inicioSeguimiento, 15, UnidadPeriodicidad.DIAS, 1));
        repositorioPrescripciones.guardar(new PrescripcionSeguimiento(
                "PRESC-2", "22222222B", "MED-01", "TAC-CRANEO", "Control craneal", "Seguimiento",
                Prioridad.PREFERENTE, inicioSeguimiento, 1, UnidadPeriodicidad.MESES, 2));

        EstadisticasSolicitudesMedicoDto dto = servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto("MED-01", null, null, null, null));

        assertEquals(4, dto.totalSolicitudes());
        assertEquals(2, dto.totalSolicitudesCitadas());
        assertEquals(1, dto.totalSolicitudesRealizadas());
        assertEquals(1, dto.totalSolicitudesPendientes());
        assertEquals(1, dto.totalSolicitudesCanceladas());
        assertEquals(4.0, dto.mediaGlobalDiasHastaCita());
        assertEquals(4.0, dto.mediaGlobalDiasHastaRealizacion());
        assertEquals(3, dto.desgloseTiemposPorPrioridad().size());
        assertEquals(4, dto.desgloseUsoRecursos().size());
        assertEquals(2, dto.totalPrescripcionesSeguimiento());
        assertEquals(1, dto.seguimientosCumplidos());
        assertEquals(50.0, dto.porcentajeAdherenciaSeguimiento());
    }

    @Test
    void filtrarPorModalidadPrioridadYFechasFuncionaCorrectamente() {
        SolicitudPrueba s1 = new SolicitudPrueba(
                "SOL-F1", "11111111A", "MED-01", "MAM-01", "Cribado", "Revision anual", Prioridad.PREFERENTE);
        repositorioSolicitudes.guardar(s1);

        LocalDate fechaSol = s1.getFechaSolicitud().toLocalDate();

        EstadisticasSolicitudesMedicoDto coincidente = servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto(
                        "MED-01",
                        fechaSol.minusDays(1),
                        fechaSol.plusDays(1),
                        ModalidadPruebaDto.MAMOGRAFIA,
                        PrioridadDto.PREFERENTE));
        assertEquals(1, coincidente.totalSolicitudes());
        assertEquals(ModalidadPruebaDto.MAMOGRAFIA, coincidente.desgloseUsoRecursos().get(0).modalidad());

        EstadisticasSolicitudesMedicoDto fueraDeFecha = servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto(
                        "MED-01",
                        fechaSol.plusDays(2),
                        fechaSol.plusDays(5),
                        null,
                        null));
        assertEquals(0, fueraDeFecha.totalSolicitudes());

        EstadisticasSolicitudesMedicoDto otraModalidad = servicio.calcularEstadisticas(
                new FiltroEstadisticasMedicoDto(
                        "MED-01",
                        null,
                        null,
                        ModalidadPruebaDto.TAC,
                        null));
        assertEquals(0, otraModalidad.totalSolicitudes());
    }

    @Test
    void dtoGarantizaInmutabilidadDeColecciones() {
        EstadisticasSolicitudesMedicoDto dtoNulo = new EstadisticasSolicitudesMedicoDto(
                "MED-01", 0, 0, 0, 0, 0, 0.0, 0.0, null, null, 0, 0, 0.0);
        assertNotNull(dtoNulo.desgloseTiemposPorPrioridad());
        assertNotNull(dtoNulo.desgloseUsoRecursos());

        List<es.uclm.esi.iso2.contratos.DetalleTiempoEsperaMedicoDto> mutable = new ArrayList<>();
        EstadisticasSolicitudesMedicoDto dtoCopia = new EstadisticasSolicitudesMedicoDto(
                "MED-01", 0, 0, 0, 0, 0, 0.0, 0.0, mutable, List.of(), 0, 0, 0.0);
        assertThrows(UnsupportedOperationException.class, () -> dtoCopia.desgloseTiemposPorPrioridad().add(null));
    }
}
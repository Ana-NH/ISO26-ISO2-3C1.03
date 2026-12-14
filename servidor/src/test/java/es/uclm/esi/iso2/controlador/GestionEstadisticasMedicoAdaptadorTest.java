package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class GestionEstadisticasMedicoAdaptadorTest {

    private ServicioSesiones servicioSesiones;
    private RepositorioPacientes repositorioPacientes;
    private RepositorioSolicitudesEnMemoria repositorioSolicitudes;
    private GestionEstadisticasMedicoAdaptador adaptador;

    @BeforeEach
    void configurar() {
        servicioSesiones = new ServicioSesiones((dni, pass) -> switch (dni) {
            case "12345678M" -> Rol.MEDICO;
            case "99999999X" -> Rol.MEDICO;
            case "11111111P" -> Rol.PACIENTE;
            default -> null;
        });

        repositorioPacientes = new RepositorioPacientes();
        repositorioPacientes.guardar(new Paciente(
                "11111111P", "Paciente", "Prueba", LocalDate.of(1990, 5, 10), "600000001", "paciente1@uclm.es"));

        repositorioSolicitudes = new RepositorioSolicitudesEnMemoria(repositorioPacientes, codigo -> true);
        ServicioEstadisticasMedico servicio = new ServicioEstadisticasMedico(
                repositorioSolicitudes,
                new RepositorioCitas(),
                new RepositorioPruebasRealizadas(),
                new RepositorioPrescripcionesSeguimiento(),
                codigo -> Optional.empty());

        ResolutorIdentidadProfesional resolutor = dni -> "12345678M".equals(dni)
                ? Optional.of("MED-01")
                : Optional.empty();

        adaptador = new GestionEstadisticasMedicoAdaptador(servicio, servicioSesiones, resolutor);
    }

    @Test
    void constructorRechazaDependenciasNulas() {
        ServicioEstadisticasMedico servicio = new ServicioEstadisticasMedico(
                repositorioSolicitudes,
                new RepositorioCitas(),
                new RepositorioPruebasRealizadas(),
                new RepositorioPrescripcionesSeguimiento(),
                codigo -> Optional.empty());
        ResolutorIdentidadProfesional resolutor = dni -> Optional.of("MED-01");

        assertThrows(NullPointerException.class, () -> new GestionEstadisticasMedicoAdaptador(
                null, servicioSesiones, resolutor));
        assertThrows(NullPointerException.class, () -> new GestionEstadisticasMedicoAdaptador(
                servicio, null, resolutor));
        assertThrows(NullPointerException.class, () -> new GestionEstadisticasMedicoAdaptador(
                servicio, servicioSesiones, null));
    }

    @Test
    void rechazaFiltroNulo() {
        SesionAutenticadaDto sesion = servicioSesiones.abrirSesion("12345678M", "clave").orElseThrow();
        assertThrows(IllegalArgumentException.class,
                () -> adaptador.consultarEstadisticasMedico(sesion.referencia(), null));
    }

    @Test
    void rechazaSesionInvalidaORolNoMedico() {
        FiltroEstadisticasMedicoDto filtro = new FiltroEstadisticasMedicoDto("MED-01", null, null, null, null);

        assertThrows(SecurityException.class,
                () -> adaptador.consultarEstadisticasMedico("token-invalido", filtro));

        SesionAutenticadaDto sesionPaciente = servicioSesiones.abrirSesion("11111111P", "clave").orElseThrow();
        assertThrows(SecurityException.class,
                () -> adaptador.consultarEstadisticasMedico(sesionPaciente.referencia(), filtro));
    }

    @Test
    void rechazaMedicoSinIdentidadProfesionalAutorizada() {
        SesionAutenticadaDto sesionSinPerfil = servicioSesiones.abrirSesion("99999999X", "clave").orElseThrow();
        FiltroEstadisticasMedicoDto filtro = new FiltroEstadisticasMedicoDto(null, null, null, null, null);

        assertThrows(SecurityException.class,
                () -> adaptador.consultarEstadisticasMedico(sesionSinPerfil.referencia(), filtro));
    }

    @Test
    void rechazaConsultaDeOtroMedico() {
        SesionAutenticadaDto sesionMedico = servicioSesiones.abrirSesion("12345678M", "clave").orElseThrow();
        FiltroEstadisticasMedicoDto filtroAjeno = new FiltroEstadisticasMedicoDto("MED-02", null, null, null, null);

        assertThrows(SecurityException.class,
                () -> adaptador.consultarEstadisticasMedico(sesionMedico.referencia(), filtroAjeno));
    }

    @Test
    void permiteConsultaAutorizadaConIdExplicitoOImplicito() {
        repositorioSolicitudes.guardar(new SolicitudPrueba(
                "SOL-10", "11111111P", "MED-01", "RX-01", "Tos persistente", "Valoracion", Prioridad.ORDINARIO));

        SesionAutenticadaDto sesionMedico = servicioSesiones.abrirSesion("12345678M", "clave").orElseThrow();

        EstadisticasSolicitudesMedicoDto resExplicito = adaptador.consultarEstadisticasMedico(
                sesionMedico.referencia(),
                new FiltroEstadisticasMedicoDto("MED-01", null, null, null, null));
        assertNotNull(resExplicito);
        assertEquals("MED-01", resExplicito.idMedico());
        assertEquals(1, resExplicito.totalSolicitudes());

        EstadisticasSolicitudesMedicoDto resImplicito = adaptador.consultarEstadisticasMedico(
                sesionMedico.referencia(),
                new FiltroEstadisticasMedicoDto(null, null, null, null, null));
        assertEquals("MED-01", resImplicito.idMedico());
        assertEquals(1, resImplicito.totalSolicitudes());
    }
}
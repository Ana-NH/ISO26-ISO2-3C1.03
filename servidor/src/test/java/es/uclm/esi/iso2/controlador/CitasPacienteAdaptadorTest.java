package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;

class CitasPacienteAdaptadorTest {

    static Stream<Optional<Principal>> identidadesDenegadas() {
        return Stream.of(Optional.empty(), Optional.of(new Principal("P", Rol.ADMINISTRATIVO)),
                Optional.of(new Principal("P", Rol.ADMINISTRADOR)), Optional.of(new Principal("P", Rol.MEDICO)),
                Optional.of(new Principal("P", null)), Optional.of(new Principal(null, Rol.PACIENTE)),
                Optional.of(new Principal(" ", Rol.PACIENTE)));
    }

    @ParameterizedTest
    @MethodSource("identidadesDenegadas")
    void deniegaAntesDeDelegarOValidarArgumentos(Optional<Principal> principal) {
        var servicio = new ServicioEspia();
        var adaptador = new CitasPacienteAdaptador(servicio, () -> principal);
        comprobarDenegacion(adaptador);
        assertNull(servicio.dni);
    }

    @Test
    void delegaConLaIdentidadDelContextoYProyectaSoloLosCamposPermitidos() {
        var servicio = new ServicioEspia();
        var principal = new AtomicReference<>(Optional.of(new Principal("P", Rol.PACIENTE)));
        var adaptador = new CitasPacienteAdaptador(servicio, principal::get);
        var fecha = LocalDateTime.of(2026, 1, 1, 9, 0);
        servicio.cita = new Cita("C", "P", fecha, "RX", "S", "H");
        servicio.cita.registrarSolicitudCambio("Motivo privado");
        assertEquals(List.of(new CitaPacienteDto("C", fecha, "RX", EstadoCitaDto.CAMBIO_SOLICITADO)),
                adaptador.consultarCitas());
        assertEquals("P", servicio.dni);

        principal.set(Optional.of(new Principal("Q", Rol.PACIENTE)));
        assertTrue(adaptador.confirmarCita("C"));
        assertEquals("Q", servicio.dni);
        assertEquals("C", servicio.id);
        assertFalse(adaptador.solicitarCambioCita("C", "Preferencia"));
        assertEquals("Preferencia", servicio.motivo);
        assertFalse(adaptador.cancelarCita("C"));
        principal.set(Optional.empty());
        comprobarDenegacion(adaptador);
    }

    private static void comprobarDenegacion(CitasPacienteAdaptador adaptador) {
        assertAll(
                () -> assertThrows(SecurityException.class, adaptador::consultarCitas),
                () -> assertThrows(SecurityException.class, () -> adaptador.confirmarCita(null)),
                () -> assertThrows(SecurityException.class, () -> adaptador.solicitarCambioCita(null, null)),
                () -> assertThrows(SecurityException.class, () -> adaptador.cancelarCita(null)));
    }

    private static final class ServicioEspia implements GestionCitasPaciente {
        private Cita cita;
        private String dni;
        private String id;
        private String motivo;

        @Override public List<Cita> consultarCitas(String dniPaciente) {
            dni = dniPaciente;
            return List.of(cita);
        }

        @Override public boolean confirmarCita(String dniPaciente, String idCita) {
            dni = dniPaciente;
            id = idCita;
            return true;
        }

        @Override public boolean solicitarCambioCita(String dniPaciente, String idCita, String motivoCambio) {
            dni = dniPaciente;
            id = idCita;
            motivo = motivoCambio;
            return false;
        }

        @Override public boolean cancelarCita(String dniPaciente, String idCita) {
            dni = dniPaciente;
            id = idCita;
            return false;
        }
    }
}

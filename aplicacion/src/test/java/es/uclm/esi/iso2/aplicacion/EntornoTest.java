package es.uclm.esi.iso2.aplicacion;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.ZoneId;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.contratos.DatosIncorporacionImagenDto;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.DatosPrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.ErrorAccesoCitas;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;

class EntornoTest {
    private final Entorno entorno = Entorno.crear();
    private final AplicacionCliente.Servicios s = entorno.servicios();
    private final LocalDate hoy = LocalDate.now(ZoneId.of("Europe/Madrid"));

    @AfterEach
    void cerrar() {
        entorno.close();
    }

    private String abrir(Rol rol, String dni, String clave) {
        var sesion = s.sesiones().abrirSesion(dni, clave).orElseThrow();
        assertEquals(rol, sesion.rol());
        return sesion.referencia();
    }

    @Test
    void recorreFlujoClinicoEntreRoles() {
        assertTrue(s.sesiones().abrirSesion("00000000Z", "incorrecta").isEmpty());
        assertTrue(s.sesiones().abrirSesion(Datos.PACIENTE, "incorrecta").isEmpty());
        String medico = abrir(Rol.MEDICO, Datos.LOGIN_MEDICO, "medico123");
        assertThrows(IllegalStateException.class, () -> s.sesiones().abrirSesion("otro", "otro"));
        var solicitud = s.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                Datos.PACIENTE, "TAC", "Control", "Seguimiento", PrioridadDto.URGENTE));
        var consultas = s.vincularConsulta().apply(medico);
        assertTrue(consultas.consultarSolicitudes().contains(solicitud));
        assertFalse(consultas.consultarAgendaDisponible(hoy.plusDays(2)).isEmpty());
        s.vincularSeguimiento().apply(medico).prescribirSeguimientoPeriodico(
                new DatosPrescripcionSeguimientoDto(Datos.PACIENTE, "ECO", "Control", "Seguimiento",
                        PrioridadDto.ORDINARIO, hoy.plusDays(1), 1, UnidadPeriodicidadDto.MESES, 3));
        assertNotNull(s.vincularEstadisticas().apply(medico).consultarEstadisticasMedico(medico,
                new FiltroEstadisticasMedicoDto(Datos.MEDICO, null, null, null, null)));
        assertThrows(SecurityException.class, s.gestionParametros()::obtenerTodosLosParametros);
        s.sesiones().cerrarSesion(medico);

        String administrativo = abrir(Rol.ADMINISTRATIVO, "11223344C", "administrativo123");
        assertTrue(s.gestionPacientes().consultarPaciente(Datos.PACIENTE).isPresent());
        assertFalse(s.vincularListasEspera().apply(administrativo).consultarListaEspera().isEmpty());
        var dia = hoy.plusDays(2);
        assertFalse(s.gestionAgendas().consultarAgendaDiaria(Datos.MEDICO, dia).isEmpty());
        var hueco = s.gestionCitas().consultarHuecosDisponibles(Datos.MEDICO, dia).getFirst();
        var cita = s.gestionCitas().asignarCita(solicitud.idSolicitud(), hueco.idHueco());
        assertNotNull(s.vincularInformesOperativos().apply(administrativo)
                .generarInforme(new FiltroInformeOperativoDto()));
        s.sesiones().cerrarSesion(administrativo);

        var paciente = abrir(Rol.PACIENTE, Datos.PACIENTE, "paciente123");
        var citas = s.vincularCitas().apply(paciente);
        assertTrue(citas.consultarCitas().stream().anyMatch(c -> c.idCita().equals(cita.idCita())));
        assertEquals(1, s.vincularConsultaSeguimiento().apply(paciente).consultarSeguimientos().size());
        assertEquals(1, s.historial().consultarHistorialPruebas().size());
        var avisos = s.vincularNotificaciones().apply(paciente);
        assertTrue(avisos.marcarComoLeida(avisos.consultarNotificaciones().getFirst().idNotificacion()));
        assertTrue(avisos.consultarNotificacionesNoLeidas().isEmpty());
        var incidencias = s.vincularIncidenciasEncuestas().apply(paciente);
        incidencias.registrarIncidencia("Demora de prueba");
        assertEquals(1, incidencias.consultarIncidencias().size());
        assertThrows(SecurityException.class, s.vincularEstadisticasGlobales().apply(paciente)::generarEstadisticas);
        s.sesiones().cerrarSesion(paciente);
        assertThrows(ErrorAccesoCitas.class, citas::consultarCitas);
        assertNotEquals(paciente, abrir(Rol.PACIENTE, Datos.PACIENTE, "paciente123"));
    }

    @Test
    void imagenInformeYAuditoria() throws Exception {
        var medico = abrir(Rol.MEDICO, Datos.LOGIN_MEDICO, "medico123");
        var informes = s.vincularInformes().apply(medico);
        assertNotNull(s.vincularRealizacion().apply(medico).consultarCitas(hoy.minusDays(1)));
        var id = informes.consultarPruebas().getFirst().idPrueba();
        informes.crearInforme(id, new DatosInformeMedicoDto("Control sintético", "Sin cambios"));
        assertTrue(informes.consultarInforme(id).isPresent());
        informes.incorporarImagen(id, new DatosIncorporacionImagenDto("IMAGEN1"));
        assertEquals(1, informes.listarImagenes(id).size());
        assertTrue(ImageIO.getImageReadersByFormatName("DICOM").hasNext());
        s.sesiones().cerrarSesion(medico);
        var admin = abrir(Rol.ADMINISTRADOR, "44332211D", "administrador123");
        assertNotNull(s.gestionParametros().obtenerTodosLosParametros());
        assertNotNull(s.gestionIntegraciones().consultarIntegraciones(Rol.ADMINISTRADOR));
        var roles = s.vincularRolesPermisos().apply(admin);
        assertEquals(4, roles.consultarUsuarios().size());
        assertTrue(roles.consultarPermisosRol(Rol.PACIENTE).permisos().contains(PermisoFuncional.CU01_CONSULTAR_CITAS));
        assertFalse(s.vincularAuditoria().apply(admin).consultarEventos().isEmpty());
        assertNotNull(s.vincularEstadisticasGlobales().apply(admin).generarEstadisticas());
    }

    @Test
    void realizarActualizaHistorial() {
        var administrativo = abrir(Rol.ADMINISTRATIVO, "11223344C", "administrativo123");
        var pendientes = s.gestionCitas().consultarSolicitudesPendientes(Datos.PACIENTE);
        var ayer = hoy.minusDays(1);
        var hueco = s.gestionCitas().consultarHuecosDisponibles(Datos.MEDICO, ayer).getFirst();
        var cita = s.gestionCitas().asignarCita(pendientes.getFirst().idSolicitud(), hueco.idHueco());
        s.sesiones().cerrarSesion(administrativo);
        var medico = abrir(Rol.MEDICO, Datos.LOGIN_MEDICO, "medico123");
        var realizada = s.vincularRealizacion().apply(medico).registrarRealizacion(
                new DatosRealizacionPruebaDto(cita.idCita(), hueco.idHueco(), ayer.atTime(12, 0), null));
        assertEquals(2, s.vincularInformes().apply(medico).consultarPruebas().size());
        s.sesiones().cerrarSesion(medico);
        abrir(Rol.PACIENTE, Datos.PACIENTE, "paciente123");
        assertTrue(s.historial().consultarDetallePrueba(realizada.idPrueba()).isPresent());
    }

    @Test
    void revocaPermisoEnServidor() {
        var admin = abrir(Rol.ADMINISTRADOR, "44332211D", "administrador123");
        var roles = s.vincularRolesPermisos().apply(admin);
        var perfil = roles.consultarPermisosRol(Rol.PACIENTE);
        roles.retirarPermiso(Rol.PACIENTE, PermisoFuncional.CU01_GESTIONAR_CITAS, perfil.revision());
        s.sesiones().cerrarSesion(admin);
        var paciente = abrir(Rol.PACIENTE, Datos.PACIENTE, "paciente123");
        var citas = s.vincularCitas().apply(paciente);
        var id = citas.consultarCitas().getFirst().idCita();
        assertThrows(ErrorAccesoCitas.class, () -> citas.confirmarCita(id));
    }

    @Test
    void cicloDeVida() {
        assertNotNull(AplicacionCliente.completa(s));
        assertThrows(NullPointerException.class, () -> AplicacionCliente.completa(null));
        entorno.programador().iniciar();
        entorno.close();
        assertThrows(IllegalStateException.class, entorno.programador()::iniciar);
    }
}

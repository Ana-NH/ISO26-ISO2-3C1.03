package es.uclm.esi.iso2.configuracion;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.persistencia.*;
import es.uclm.esi.iso2.servicio.*;

class AuditoriaOperacionesProtegidasCu19Test {
    private static final PermisoFuncional GESTION = PermisoFuncional.CU01_GESTIONAR_CITAS;
    private static final String PAR = "PACIENTE:CU01_GESTIONAR_CITAS";

    @Test @DisplayName("O-01")
    void operacion01() {
        try (var f = new FixtureClinicaCu19(false)) {
            long base = f.registro.corte();
            var ref = f.abrir("a01");
            f.registro.comprobar(base, hecho(CU00_ABRIR_SESION, 1, Rol.ADMINISTRADOR, SESION,
                    null, null, EXITO, CONFIRMADO, null));
            assertEquals(4, f.montaje.rolesPermisos(ref).consultarRoles().size());
        }
    }

    @Test @DisplayName("O-02")
    void operacion02() {
        try (var f = new FixtureClinicaCu19(false)) {
            var ref = f.abrir("a01");
            long base = f.registro.corte();
            f.montaje.sesiones().cerrarSesion(ref);
            f.registro.comprobar(base, hecho(CU00_CERRAR_SESION, 1, Rol.ADMINISTRADOR, SESION,
                    null, null, EXITO, CONFIRMADO, null));
            assertEquals(CodigoErrorAuditoria.ACCESO_DENEGADO,
                    assertThrows(ErrorAuditoria.class, f.montaje.auditoria(ref)::consultarEventos).codigo());
        }
    }

    @ParameterizedTest(name = "O-03 con-cita={0}") @ValueSource(booleans = {true, false})
    void operacion03(boolean conCita) {
        try (var f = new FixtureClinicaCu19(conCita)) {
            var citas = f.montaje.citasPaciente(f.abrir("p01"));
            var antes = f.citas();
            long base = f.registro.corte();
            var vista = citas.consultarCitas();
            assertEquals(antes.stream().map(CitaDto::idCita).toList(), vista.stream().map(CitaPacienteDto::idCita).toList());
            if (conCita) assertTrue(vista.stream().anyMatch(c -> c.idCita().equals(f.cita.idCita())));
            else assertTrue(vista.isEmpty());
            assertEquals(antes, f.citas());
            f.registro.comprobar(base, cita(CU01_CONSULTAR_CITAS, 11, Rol.PACIENTE, EXITO, NO_APLICA, null));
        }
    }

    @Test @DisplayName("O-04") void operacion04() { comprobarMutacion(Mutacion.CONFIRMAR); }
    @Test @DisplayName("O-05") void operacion05() { comprobarMutacion(Mutacion.CAMBIO); }
    @Test @DisplayName("O-06") void operacion06() { comprobarMutacion(Mutacion.CANCELAR); }

    private void comprobarMutacion(Mutacion mutacion) {
        try (var f = new FixtureClinicaCu19(true)) {
            var contrato = f.montaje.citasPaciente(f.abrir("p01"));
            long base = f.registro.corte();
            assertTrue(mutacion.ejecutar(contrato, f.cita.idCita()));
            assertEquals(mutacion.estado, f.citaActual().estado());
            if (mutacion == Mutacion.CANCELAR) {
                assertTrue(f.pendientes().stream().anyMatch(s -> s.idSolicitud().equals(f.cita.idSolicitud())));
                assertTrue(f.administrativa.citas().consultarHuecosDisponibles(FixtureClinicaCu19.MEDICO,
                        FixtureClinicaCu19.HOY).stream().anyMatch(h -> h.idHueco().equals(f.cita.idHueco())));
            }
            f.registro.comprobar(base, cita(mutacion.operacion, 11, Rol.PACIENTE, EXITO, CONFIRMADO, null));
        }
    }

    @Test @DisplayName("O-07")
    void operacion07() {
        consultaRoles(CU18_CONSULTAR_USUARIOS, USUARIO, null, roles -> {
            var usuarios = roles.consultarUsuarios();
            assertEquals(Set.of(id(1), id(2), id(11), id(12), id(21)),
                    Set.copyOf(usuarios.stream().map(UsuarioAutenticableDto::idUsuario).toList()));
            assertEquals(List.of(Rol.ADMINISTRADOR, Rol.ADMINISTRADOR, Rol.PACIENTE, Rol.PACIENTE, Rol.MEDICO),
                    usuarios.stream().map(UsuarioAutenticableDto::rol).toList());
        });
    }

    @Test @DisplayName("O-08")
    void operacion08() {
        consultaRoles(CU18_CONSULTAR_ROLES, ROLES, null, r -> assertEquals(
                List.of(Rol.PACIENTE, Rol.MEDICO, Rol.ADMINISTRATIVO, Rol.ADMINISTRADOR), r.consultarRoles()));
    }

    @Test @DisplayName("O-09")
    void operacion09() {
        consultaRoles(CU18_CONSULTAR_CATALOGO, CATALOGO_PERMISOS, null, r -> {
            var catalogo = r.consultarCatalogoPermisos();
            assertEquals(27, catalogo.size());
            assertEquals(Set.of(PermisoFuncional.CU01_CONSULTAR_CITAS, GESTION, PermisoFuncional.CU18_CONSULTAR,
                    PermisoFuncional.CU18_GESTIONAR, PermisoFuncional.CU19_AUDITAR_ACCESOS),
                    Set.copyOf(catalogo.stream().filter(PermisoDto::aplicado).map(PermisoDto::permiso).toList()));
        });
    }

    @Test @DisplayName("O-10")
    void operacion10() {
        consultaRoles(CU18_CONSULTAR_PERMISOS_ROL, PERFIL_ROL, "PACIENTE", r -> {
            var perfil = r.consultarPermisosRol(Rol.PACIENTE);
            assertEquals(0, perfil.revision());
            assertEquals(Rol.PACIENTE, perfil.rol());
            assertTrue(perfil.permisos().contains(GESTION));
        });
    }

    private void consultaRoles(OperacionAuditoria operacion, TipoObjetoAuditoria tipo, String objeto,
            java.util.function.Consumer<GestionRolesPermisos> comprobar) {
        try (var f = new FixtureClinicaCu19(false)) {
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            var inicial = roles.consultarPermisosRol(Rol.PACIENTE);
            long base = f.registro.corte();
            comprobar.accept(roles);
            f.registro.comprobar(base, hecho(operacion, 1, Rol.ADMINISTRADOR, tipo, objeto, null, EXITO, NO_APLICA, null));
            assertEquals(inicial, roles.consultarPermisosRol(Rol.PACIENTE));
        }
    }

    @Test @DisplayName("O-11")
    void operacion11() {
        try (var f = new FixtureClinicaCu19(false)) {
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            var objetivo = f.abrir("p02");
            long base = f.registro.corte();
            var cambio = roles.cambiarRolUsuario(id(12), Rol.MEDICO, 0);
            assertEquals(EstadoModificacion.CAMBIO_APLICADO, cambio.estado());
            assertEquals(id(12), cambio.usuario().idUsuario());
            assertEquals(1, cambio.usuario().revision());
            assertEquals(Rol.MEDICO, cambio.usuario().rol());
            f.registro.comprobar(base, hecho(CU18_CAMBIAR_ROL, 1, Rol.ADMINISTRADOR, USUARIO,
                    id(12), null, EXITO, CONFIRMADO, null));
            revocada(f, objetivo);
        }
    }

    @Test @DisplayName("O-12") void operacion12() { comprobarPermiso(true); }
    @Test @DisplayName("O-13") void operacion13() { comprobarPermiso(false); }

    private void comprobarPermiso(boolean conceder) {
        try (var f = new FixtureClinicaCu19(false)) {
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            if (conceder) roles.retirarPermiso(Rol.PACIENTE, GESTION, 0);
            var ref = f.abrir("p01");
            long revision = conceder ? 1 : 0;
            long base = f.registro.corte();
            var cambio = conceder ? roles.concederPermiso(Rol.PACIENTE, GESTION, revision)
                    : roles.retirarPermiso(Rol.PACIENTE, GESTION, revision);
            assertEquals(EstadoModificacion.CAMBIO_APLICADO, cambio.estado());
            assertEquals(revision + 1, cambio.perfil().revision());
            assertEquals(conceder, cambio.perfil().permisos().contains(GESTION));
            f.registro.comprobar(base, hecho(conceder ? CU18_CONCEDER_PERMISO : CU18_RETIRAR_PERMISO,
                    1, Rol.ADMINISTRADOR, PERMISO_ROL, PAR, null, EXITO, CONFIRMADO, null));
            assertEquals(cambio.perfil(), roles.consultarPermisosRol(Rol.PACIENTE));
            revocada(f, ref);
        }
    }

    private static void revocada(FixtureClinicaCu19 f, String ref) {
        assertEquals(CodigoErrorAccesoCitas.SESION_INVALIDA,
                assertThrows(ErrorAccesoCitas.class, f.montaje.citasPaciente(ref)::consultarCitas).codigo());
    }

    private static es.uclm.esi.iso2.modelo.HechoAuditoria cita(OperacionAuditoria op, int cuenta, Rol rol,
            ResultadoAuditoria resultado, CertezaEfectoAuditoria certeza, MotivoAuditoria motivo) {
        return hecho(op, cuenta, rol, CITA, null, null, resultado, certeza, motivo);
    }


    @ParameterizedTest(name = "S-01/{0}") @ValueSource(strings = {"clave", "login", "averia"})
    void rechazoOAveriaSso(String variante) {
        comprobarAperturaRechazada(variante);
    }

    @ParameterizedTest(name = "S-02 caducada={0}") @ValueSource(booleans = {false, true})
    void cierresSinSesionVigente(boolean caducada) {
        comprobarCierreSinSesionVigente(caducada);
    }

    @ParameterizedTest(name = "S-03 {0} propia-cancelada={1}")
    @CsvSource({"CONFIRMAR,false","CONFIRMAR,true","CAMBIO,false","CAMBIO,true","CANCELAR,false","CANCELAR,true"})
    void citasFalseYSinTitularidad(Mutacion mutacion, boolean propiaCancelada) {
        try (var f = new FixtureClinicaCu19(true)) {
            var sujeto = f.montaje.citasPaciente(f.abrir("p01"));
            if (propiaCancelada) assertTrue(sujeto.cancelarCita(f.cita.idCita()));
            var antes = estadoClinico(f);
            long base = f.registro.corte();
            assertFalse(mutacion.ejecutar(sujeto, propiaCancelada ? f.cita.idCita() : f.citaAjena.idCita()));
            assertEquals(antes, estadoClinico(f));
            f.registro.comprobar(base, cita(mutacion.operacion, 11, Rol.PACIENTE, SIN_CAMBIO, SIN_EFECTO,
                    MotivoAuditoria.CAUSA_NO_DETERMINADA));
        }
    }

    private static List<?> estadoClinico(FixtureClinicaCu19 f) {
        return List.of(f.citas(), f.administrativa.citas().consultarCitasPorPaciente(FixtureClinicaCu19.OTRO),
                f.pendientes(), f.administrativa.citas().consultarSolicitudesPendientes(FixtureClinicaCu19.OTRO),
                f.administrativa.agendas().consultarAgendaDiaria(FixtureClinicaCu19.MEDICO, FixtureClinicaCu19.HOY));
    }

    @ParameterizedTest(name = "S-04/{0}") @ValueSource(strings = {"rol", "lectura", "gestion"})
    void denegarCitasPorRolOPermiso(String variante) {
        try (var f = new FixtureClinicaCu19(true)) {
            boolean medico = "rol".equals(variante);
            boolean gestion = "gestion".equals(variante);
            if (!medico) f.montaje.rolesPermisos(f.abrir("a01")).retirarPermiso(Rol.PACIENTE,
                    gestion ? GESTION : PermisoFuncional.CU01_CONSULTAR_CITAS, 0);
            var contrato = f.montaje.citasPaciente(medico ? f.medico : f.abrir("p01"));
            var antes = estadoClinico(f);
            long base = f.registro.corte();
            var fallo = assertThrows(ErrorAccesoCitas.class, () -> {
                if (gestion) contrato.confirmarCita(f.cita.idCita()); else contrato.consultarCitas();
            });
            assertEquals(CodigoErrorAccesoCitas.ACCESO_DENEGADO, fallo.codigo());
            assertEquals(antes, estadoClinico(f));
            f.registro.comprobar(base, cita(gestion ? CU01_CONFIRMAR_CITA : CU01_CONSULTAR_CITAS, medico ? 21 : 11,
                    medico ? Rol.MEDICO : Rol.PACIENTE, RECHAZO, gestion ? SIN_EFECTO : NO_APLICA,
                    MotivoAuditoria.ACCESO_DENEGADO));
            comprobarDenegacionCitasSinRenovacion(medico, gestion);
        }
    }

    @ParameterizedTest(name = "S-05/{0}") @ValueSource(strings = {"confirmar", "cambio", "perfil"})
    void entradasInvalidas(String variante) {
        try (var f = new FixtureClinicaCu19(true)) {
            var contrato = f.montaje.citasPaciente(f.abrir("p01"));
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            long base = f.registro.corte();
            var antes = estadoClinico(f);
            if ("perfil".equals(variante)) {
                assertEquals(CodigoErrorRolesPermisos.ENTRADA_INVALIDA,
                        assertThrows(ErrorRolesPermisos.class, () -> roles.consultarPermisosRol(null)).codigo());
                f.registro.comprobar(base, hecho(CU18_CONSULTAR_PERMISOS_ROL, 1, Rol.ADMINISTRADOR, PERFIL_ROL,
                        null, null, RECHAZO, NO_APLICA, MotivoAuditoria.ENTRADA_INVALIDA));
            } else {
                boolean confirmar = "confirmar".equals(variante);
                assertThrows(IllegalArgumentException.class, () -> {
                    if (confirmar) contrato.confirmarCita(null); else contrato.solicitarCambioCita(f.cita.idCita(), " ");
                });
                f.registro.comprobar(base, cita(confirmar ? CU01_CONFIRMAR_CITA : CU01_SOLICITAR_CAMBIO_CITA,
                        11, Rol.PACIENTE, RECHAZO, SIN_EFECTO, MotivoAuditoria.ENTRADA_INVALIDA));
            }
            assertEquals(antes, estadoClinico(f));
        }
    }

    @Test @DisplayName("S-06")
    void citaFalloEscritura() {
        var pacientes = new RepositorioPacientes();
        new GestionPacientesAdministrativoImpl(pacientes).darAltaPaciente(FixtureClinicaCu19.PACIENTE, "Paciente", "Sintético",
                LocalDate.of(1990, 1, 1), "600000001", "cu19@example.test");
        var solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, tipo -> true);
        var citas = new RepositorioCitas();
        class Agendas extends RepositorioAgendasMedicos {
            boolean armar;
            int escrituras;
            @Override public synchronized void guardar(es.uclm.esi.iso2.modelo.HuecoAgenda hueco) {
                super.guardar(hueco);
                escrituras++;
                if (armar) { armar = false; throw new IllegalStateException("fallo tras escritura de agenda"); }
            }
        }
        var agendas = new Agendas();
        var operaciones = new OperacionesCitas(citas, solicitudes, agendas);
        var admin = new GestionCitasAdministrativoImpl(operaciones, pacientes);
        var solicitud = new ServicioSolicitudesMedico(solicitudes).solicitarPruebaDiagnostica(
                FixtureClinicaCu19.PACIENTE, FixtureClinicaCu19.MEDICO, FixtureClinicaCu19.TIPO,
                "indicación", "justificación", es.uclm.esi.iso2.modelo.Prioridad.ORDINARIO);
        var hueco = new GestionAgendasMedicosImpl(agendas).habilitarHuecoAgenda(FixtureClinicaCu19.MEDICO,
                FixtureClinicaCu19.HOY, LocalTime.of(10, 0), LocalTime.of(10, 15));
        var asignada = admin.asignarCita(solicitud.getIdSolicitud(), hueco.getIdHueco());
        var registro = new Registro();
        var protegido = ComposicionSeguridad.ensamblarConAuditoria(FixtureClinicaCu19.proveedor(),
                FixtureClinicaCu19.semilla(), new GestionCitasPacienteService(operaciones),
                new ServicioAuditoria(registro), new Reloj(), (seguridad, sesiones) -> seguridad);
        var ref = abrir(protegido.sesiones(), "p01");
        var listado = admin.consultarCitasPorPaciente(FixtureClinicaCu19.PACIENTE);
        var estadoSolicitud = solicitudes.buscarPorId(solicitud.getIdSolicitud()).getEstado();
        var estadoAgenda = agendas.buscarPorId(hueco.getIdHueco()).getEstado();
        int escrituras = agendas.escrituras;
        long base = registro.corte();
        agendas.armar = true;
        assertThrows(IllegalStateException.class, () -> protegido.citasPaciente(ref).cancelarCita(asignada.getIdCita()));
        assertEquals(listado, admin.consultarCitasPorPaciente(FixtureClinicaCu19.PACIENTE));
        assertEquals(estadoSolicitud, solicitudes.buscarPorId(solicitud.getIdSolicitud()).getEstado());
        assertEquals(estadoAgenda, agendas.buscarPorId(hueco.getIdHueco()).getEstado());
        assertEquals(escrituras + 1, agendas.escrituras);
        registro.comprobar(base, cita(CU01_CANCELAR_CITA, 11, Rol.PACIENTE, FALLO, INCIERTO, MotivoAuditoria.FALLO_TECNICO));
    }

    @ParameterizedTest(name = "S-07/{0}") @ValueSource(strings = {"rol", "conceder", "retirar"})
    void sinCambioEnPrivilegios(String variante) {
        try (var f = new FixtureClinicaCu19(false)) {
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            boolean rol = "rol".equals(variante);
            boolean retirar = "retirar".equals(variante);
            if (rol) roles.cambiarRolUsuario(id(12), Rol.MEDICO, 0);
            if (retirar) roles.retirarPermiso(Rol.PACIENTE, GESTION, 0);
            var usuario = roles.consultarUsuarios().stream().filter(u -> u.idUsuario().equals(id(12))).findFirst().orElseThrow();
            var perfil = roles.consultarPermisosRol(Rol.PACIENTE);
            var testigo = f.abrir("p01");
            long base = f.registro.corte();
            if (rol) {
                var cambio = roles.cambiarRolUsuario(id(12), Rol.MEDICO, 0);
                assertEquals(EstadoModificacion.SIN_CAMBIO, cambio.estado());
                assertEquals(usuario, cambio.usuario());
            } else {
                var cambio = retirar ? roles.retirarPermiso(Rol.PACIENTE, GESTION, perfil.revision())
                        : roles.concederPermiso(Rol.PACIENTE, GESTION, perfil.revision());
                assertEquals(EstadoModificacion.SIN_CAMBIO, cambio.estado());
                assertEquals(perfil, cambio.perfil());
            }
            f.registro.comprobar(base, hecho(rol ? CU18_CAMBIAR_ROL : retirar ? CU18_RETIRAR_PERMISO : CU18_CONCEDER_PERMISO,
                    1, Rol.ADMINISTRADOR, rol ? USUARIO : PERMISO_ROL, rol ? id(12) : PAR, null, SIN_CAMBIO, SIN_EFECTO, null));
            assertTrue(f.montaje.citasPaciente(testigo).consultarCitas().isEmpty());
        }
    }

    @ParameterizedTest(name = "S-08/{0}") @ValueSource(strings = {"revision", "propio", "fijo", "pendiente", "desconocido"})
    void precedenciaCu18(String variante) {
        try (var f = new FixtureClinicaCu19(false)) {
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            if ("revision".equals(variante)) roles.cambiarRolUsuario(id(12), Rol.MEDICO, 0);
            var usuarios = roles.consultarUsuarios();
            var perfil = roles.consultarPermisosRol(Rol.PACIENTE);
            var testigo = f.abrir("p01");
            long base = f.registro.corte();
            var error = assertThrows(ErrorRolesPermisos.class, () -> {
                switch (variante) {
                    case "revision" -> roles.cambiarRolUsuario(id(12), Rol.PACIENTE, 0);
                    case "propio" -> roles.cambiarRolUsuario(id(1), Rol.ADMINISTRADOR, 0);
                    case "fijo" -> roles.retirarPermiso(Rol.ADMINISTRADOR, PermisoFuncional.CU19_AUDITAR_ACCESOS, 0);
                    case "pendiente" -> roles.concederPermiso(Rol.PACIENTE, PermisoFuncional.CU05_CONSULTAR_SEGUIMIENTOS, 0);
                    case "desconocido" -> roles.cambiarRolUsuario(id(99), Rol.PACIENTE, 0);
                    default -> throw new AssertionError(variante);
                }
            });
            var codigo = switch (variante) {
                case "revision" -> CodigoErrorRolesPermisos.CONFLICTO;
                case "desconocido" -> CodigoErrorRolesPermisos.USUARIO_NO_ENCONTRADO;
                default -> CodigoErrorRolesPermisos.CAMBIO_NO_PERMITIDO;
            };
            assertEquals(codigo, error.codigo());
            var op = switch (variante) {
                case "fijo" -> CU18_RETIRAR_PERMISO; case "pendiente" -> CU18_CONCEDER_PERMISO;
                default -> CU18_CAMBIAR_ROL;
            };
            var motivo = switch (variante) {
                case "revision" -> MotivoAuditoria.CONFLICTO;
                case "desconocido" -> MotivoAuditoria.OBJETIVO_NO_DISPONIBLE;
                default -> MotivoAuditoria.REGLA_DE_NEGOCIO;
            };
            f.registro.comprobar(base, hecho(op, 1, Rol.ADMINISTRADOR, op == CU18_CAMBIAR_ROL ? USUARIO : PERMISO_ROL,
                    null, null, RECHAZO, SIN_EFECTO, motivo));
            assertEquals(usuarios, roles.consultarUsuarios());
            assertEquals(perfil, roles.consultarPermisosRol(Rol.PACIENTE));
            assertTrue(f.montaje.citasPaciente(testigo).consultarCitas().isEmpty());
        }
    }
    enum Mutacion {
        CONFIRMAR(CU01_CONFIRMAR_CITA, EstadoCitaDto.CONFIRMADA, CitasPaciente::confirmarCita),
        CAMBIO(CU01_SOLICITAR_CAMBIO_CITA, EstadoCitaDto.CAMBIO_SOLICITADO,
                (c, id) -> c.solicitarCambioCita(id, "motivo-sintetico-CU19")),
        CANCELAR(CU01_CANCELAR_CITA, EstadoCitaDto.CANCELADA, CitasPaciente::cancelarCita);

        final OperacionAuditoria operacion;
        final EstadoCitaDto estado;
        final java.util.function.BiPredicate<CitasPaciente, String> llamada;

        Mutacion(OperacionAuditoria operacion, EstadoCitaDto estado,
                java.util.function.BiPredicate<CitasPaciente, String> llamada) {
            this.operacion = operacion;
            this.estado = estado;
            this.llamada = llamada;
        }

        boolean ejecutar(CitasPaciente citas, String id) { return llamada.test(citas, id); }
    }
}

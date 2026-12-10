package es.uclm.esi.iso2.configuracion;

import static es.uclm.esi.iso2.configuracion.FixtureClinicaCu19.*;
import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.time.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.*;
import es.uclm.esi.iso2.persistencia.*;
import es.uclm.esi.iso2.servicio.*;

class MontajeAuditadoCu19IntegracionTest {
    private static es.uclm.esi.iso2.modelo.HechoAuditoria consulta() {
        return hecho(CU19_CONSULTAR_EVENTOS, 1, Rol.ADMINISTRADOR, TipoObjetoAuditoria.REGISTRO_AUDITORIA,
                null, null, EXITO, NO_APLICA, null);
    }

    @Test @DisplayName("O-22")
    void operacion22() {
        try (var f = new FixtureClinicaCu19(true)) {
            var a = f.abrir("a01");
            var p = f.abrir("p01");
            long base = f.registro.corte();
            assertFalse(f.montaje.citasPaciente(p).consultarCitas().isEmpty());
            var primera = f.montaje.auditoria(a).consultarEventos();
            assertEquals(base + 1, primera.size());
            var cita = primera.getLast();
            assertEquals(CU01_CONSULTAR_CITAS, cita.operacion());
            assertEquals(id(11), cita.idActor());
            assertThrows(UnsupportedOperationException.class, () -> primera.add(null));
            var segunda = f.montaje.auditoria(a).consultarEventos();
            assertEquals(primera, segunda.subList(0, primera.size()));
            assertEquals(CU19_CONSULTAR_EVENTOS, segunda.getLast().operacion());
            f.registro.comprobar(base, hecho(CU01_CONSULTAR_CITAS, 11, Rol.PACIENTE, TipoObjetoAuditoria.CITA,
                    null, null, EXITO, NO_APLICA, null), consulta(), consulta());
        }
    }

    @ParameterizedTest(name = "H-01 auditado={0}") @ValueSource(booleans = {false, true})
    void catalogoYRutas(boolean auditado) throws ReflectiveOperationException {
        try (var f = new FixtureClinicaCu19(false)) {
            var seguridad = auditado ? (ComposicionSeguridad) campo(f.montaje, "seguridad") : historica();
            var ref = abrir(seguridad.sesiones(), "a01");
            var r = seguridad.rolesPermisos(ref);
            var catalogo = r.consultarCatalogoPermisos();
            assertEquals(27, catalogo.size());
            var aplicados = catalogo.stream().filter(PermisoDto::aplicado).map(c -> c.permiso().name()).collect(Collectors.toSet());
            var esperados = new HashSet<>(Set.of("CU01_CONSULTAR_CITAS", "CU01_GESTIONAR_CITAS", "CU18_CONSULTAR", "CU18_GESTIONAR"));
            if (auditado) esperados.add("CU19_AUDITAR_ACCESOS");
            assertEquals(esperados, aplicados);
            assertEquals(auditado ? 22 : 23, catalogo.stream().filter(c -> !c.aplicado()).count());
            assertFalse(r.consultarPermisosRol(Rol.ADMINISTRADOR).editable());
            assertTrue(r.consultarPermisosRol(Rol.ADMINISTRADOR).permisos().containsAll(Set.of(
                    PermisoFuncional.CU18_CONSULTAR, PermisoFuncional.CU18_GESTIONAR)));
            var despacho = campo(campo(seguridad, "roles"), "despacho");
            var metodo = despacho.getClass().getDeclaredMethod("cobertura");
            assertTrue(metodo.trySetAccessible());
            var rutas = ((Set<?>) metodo.invoke(despacho)).stream().map(Object::toString).collect(Collectors.toSet());
            var rutasEsperadas = new HashSet<>(Set.of("CONSULTAR_CITAS", "CONFIRMAR_CITA", "SOLICITAR_CAMBIO_CITA",
                    "CANCELAR_CITA", "CONSULTAR_USUARIOS", "CONSULTAR_ROLES", "CONSULTAR_CATALOGO",
                    "CONSULTAR_PERMISOS_ROL", "CAMBIAR_ROL", "CONCEDER_PERMISO", "RETIRAR_PERMISO"));
            if (auditado) {
                rutasEsperadas.add("CONSULTAR_AUDITORIA");
                assertFalse(seguridad.auditoria(ref).consultarEventos().isEmpty());
            } else assertThrows(IllegalStateException.class, () -> seguridad.auditoria(ref));
            assertEquals(rutasEsperadas, rutas);
        }
    }

    private static Object campo(Object instancia, String nombre) throws ReflectiveOperationException {
        Field campo = instancia.getClass().getDeclaredField(nombre);
        assertTrue(campo.trySetAccessible());
        return campo.get(instancia);
    }

    private static ComposicionSeguridad historica() {
        var solicitudes = new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), codigo -> false);
        var citas = new GestionCitasPacienteService(new OperacionesCitas(new RepositorioCitas(),
                solicitudes, new RepositorioAgendasMedicos()));
        return ComposicionSeguridad.enMemoria(proveedor(), semilla(), citas);
    }

    @Test @DisplayName("H-02")
    void autoridadYFlujoUnicos() {
        try (var f = new FixtureClinicaCu19(true)) {
            assertEquals(f.prueba, f.informes().consultarPruebas().getFirst().idPrueba());
            assertTrue(f.montaje.citasPaciente(f.abrir("p01")).consultarCitas().stream()
                    .anyMatch(cita -> cita.idCita().equals(f.cita.idCita())));
            var roles = f.montaje.rolesPermisos(f.abrir("a01"));
            assertEquals(EstadoModificacion.CAMBIO_APLICADO,
                    roles.cambiarRolUsuario(id(21), Rol.ADMINISTRATIVO, 0).estado());
            var pendientes = f.pendientes();
            long base = f.registro.corte();
            assertThrows(SecurityException.class, () -> f.seguimiento().prescribirSeguimientoPeriodico(datos(PACIENTE, HOY)));
            assertEquals(CodigoErrorInformesImagenes.ACCESO_DENEGADO,
                    assertThrows(ErrorInformesImagenes.class, () -> f.informes().crearInforme(f.prueba, INFORME)).codigo());
            assertEquals(pendientes, f.pendientes());
            f.registro.comprobar(base,
                    hecho(CU07_PRESCRIBIR, null, null, TipoObjetoAuditoria.PRESCRIPCION, null, null,
                            RECHAZO, SIN_EFECTO, MotivoAuditoria.ACCESO_DENEGADO),
                    hecho(CU09_CREAR_INFORME, null, null, TipoObjetoAuditoria.INFORME, null, null,
                            RECHAZO, SIN_EFECTO, MotivoAuditoria.ACCESO_DENEGADO));
        }
    }

    @ParameterizedTest(name = "H-03/{0}") @ValueSource(strings = {"seguridad", "seguimiento", "informes"})
    void historiaSinInstrumentacion(String variante) throws ReflectiveOperationException {
        var centinela = new Registro();
        var sesiones = new ServicioSesiones(new AutenticacionSSOService(proveedor()));
        var ref = abrir(sesiones, "m01");
        var reloj = new Reloj();
        switch (variante) {
            case "seguridad" -> {
                var seguridad = historica();
                var a = abrir(seguridad.sesiones(), "a01");
                assertEquals(4, seguridad.rolesPermisos(a).consultarRoles().size());
                assertNull(campo(campo(seguridad, "roles"), "auditoria"));
            }
            case "seguimiento" -> {
                try (var flujo = ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(
                        Optional::empty, TIPO::equals, sesiones, directorio()::resolverIdMedicoAutorizado,
                        reloj, Duration.ofSeconds(1))) {
                    var contrato = flujo.seguimientoPeriodico(ref);
                    var admin = flujo.citasConSesiones().administrativa();
                    admin.pacientes().darAltaPaciente(PACIENTE, new DatosPacienteDto("Paciente", "Sintético",
                            LocalDate.of(1990, 1, 1), "600000001", "cu19@example.test"));
                    assertNotNull(contrato.prescribirSeguimientoPeriodico(datos(PACIENTE, HOY.plusDays(1))));
                    assertNull(campo(contrato, "auditoria"));
                }
            }
            case "informes" -> {
                var dicom = new DicomSinteticoCu19();
                var flujo = ComposicionCitasAdministrativas.enMemoriaConInformesImagenes(sesiones,
                        directorio(), FixtureClinicaCu19::tipo, reloj, dicom.catalogo, dicom.origen);
                var contrato = flujo.informesImagenes(ref);
                assertTrue(contrato.consultarPruebas().isEmpty());
                assertNull(campo(contrato, "auditoria"));
            }
            default -> throw new AssertionError(variante);
        }
        centinela.comprobar(0);
    }

    @ParameterizedTest(name = "H-04/{0}") @ValueSource(strings = {"valido", "medico-ausente", "otro-incoherente"})
    void semillaYDirectorio(String variante) {
        var directorio = switch (variante) {
            case "valido" -> directorio();
            case "medico-ausente" -> new DirectorioMedicoCu09(Map.of("p02", "MED-TESTIGO-CU19"));
            case "otro-incoherente" -> new DirectorioMedicoCu09(Map.of("p02", "OTRA", "m01", MEDICO));
            default -> throw new AssertionError(variante);
        };
        var preparado = new java.util.concurrent.atomic.AtomicBoolean();
        var registro = new Registro();
        var dicom = new DicomSinteticoCu19();
        java.util.function.Supplier<ComposicionCitasAdministrativas.ConAuditoria> crear = () ->
                ComposicionCitasAdministrativas.enMemoriaConAuditoria(proveedor(), semilla(), directorio,
                        FixtureClinicaCu19::tipo, dicom.catalogo, dicom.origen, new Reloj(), new Reloj(),
                        Duration.ofSeconds(1), registro, (a, p, r, s) -> preparado.set(true));
        if ("valido".equals(variante)) {
            try (var montaje = crear.get()) { assertTrue(preparado.get()); }
        } else {
            assertThrows(IllegalArgumentException.class, crear::get);
            assertFalse(preparado.get());
        }
        registro.comprobar(0);
    }

    @Test @DisplayName("H-05")
    void arranqueYCierre() {
        try (var f = new FixtureClinicaCu19(true)) {
            var plan = f.seguimiento().prescribirSeguimientoPeriodico(datos(PACIENTE, HOY.plusDays(1))).idPrescripcion();
            f.relojClinico.ahora.set(INSTANTE.plus(Duration.ofDays(1)));
            assertTrue(f.pendientes().isEmpty());
            long base = f.registro.corte();
            var emitida = new CountDownLatch(1);
            f.registro.publicado = evento -> emitida.countDown();
            f.montaje.iniciar();
            f.montaje.iniciar();
            esperar(emitida);
            f.montaje.close();
            f.montaje.close();
            assertThrows(IllegalStateException.class, f.montaje::iniciar);
            var id = "SOL-SEG-" + plan + "-1";
            assertEquals(List.of(id), f.pendientes().stream().map(SolicitudPendienteDto::idSolicitud).toList());
            f.registro.comprobar(base, hecho(CU07_EMITIR_SOLICITUD, null, null, TipoObjetoAuditoria.SOLICITUD,
                    id, plan, EXITO, CONFIRMADO, null));
        }
    }

    @Test @DisplayName("H-06")
    void sinCamposSensibles() {
        try (var f = new FixtureClinicaCu19(true)) {
            var admin = f.abrir("a01");
            long base = f.registro.corte();
            var p = f.abrir("p01");
            assertTrue(f.montaje.citasPaciente(p).solicitarCambioCita(f.cita.idCita(), "motivo-libre-sensible"));
            var informe = f.informes().crearInforme(f.prueba, INFORME);
            var imagen = AuditoriaInformesCu19IntegracionTest.incorporar(f);
            assertEquals(CodigoErrorInformesImagenes.ACCESO_DENEGADO, assertThrows(ErrorInformesImagenes.class,
                    () -> f.informes().obtenerImagen(f.prueba, "id-argumento-falso")).codigo());
            var dto = f.montaje.auditoria(admin).consultarEventos().stream().filter(e -> e.secuencia() > base).toList();
            assertEquals(List.of(CU00_ABRIR_SESION, CU01_SOLICITAR_CAMBIO_CITA, CU09_CREAR_INFORME,
                    CU09_INCORPORAR_IMAGEN, CU09_OBTENER_IMAGEN), dto.stream().map(EventoAuditoriaDto::operacion).toList());
            for (String centinela : List.of("p01", CLAVE, PACIENTE, p, huella(p), "motivo-libre-sensible",
                    INFORME.hallazgos(), INFORME.conclusiones(), REFERENCIA_DICOM, DicomSinteticoCu19.UID_IMAGEN,
                    "id-argumento-falso", Base64.getEncoder().encodeToString(f.bytes))) {
                assertFalse(dto.toString().contains(centinela), "dato sensible incorporado al DTO");
            }
            assertEquals(informe.idInforme(), dto.get(2).idObjeto());
            assertEquals(imagen.idImagen(), dto.get(3).idObjeto());
            assertNull(dto.getLast().idObjeto());
        }
    }

    private static String huella(String referencia) {
        try {
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(referencia.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new AssertionError(ex);
        }
    }
}

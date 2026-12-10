package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.controlador.GestionInformesImagenesAdaptador;
import es.uclm.esi.iso2.integracion.*;
import es.uclm.esi.iso2.modelo.InformeMedico;
import es.uclm.esi.iso2.persistencia.*;

class AuditoriaInformesCu19Test {
    static final DatosInformeMedicoDto DATOS = new DatosInformeMedicoDto("hallazgo", "conclusión");
    static final String REF = "DICOM-CU19";

    static final class Entorno {
        final EntornoCu10 cu10 = new EntornoCu10();
        final DicomSinteticoCu19 dicom = new DicomSinteticoCu19();
        final MontajeAuditoriaCu19 seguridad;
        final Registro registro;
        final String prueba;
        final String ref;
        final ServicioInformesImagenes servicio;
        final Informes informes = new Informes();
        final RepositorioImagenesMedicas imagenes = new RepositorioImagenesMedicas();
        final DirectorioMedicoCu09 directorio = new DirectorioMedicoCu09(Map.of(
                "m01", EntornoCu10.MEDICO, "m02", EntornoCu10.OTRO_MEDICO,
                "m03", "MED-AJENO-CU19"));
        final byte[] bytes;

        Entorno(String idFijo) {
            var cuentas = new ArrayList<>(MontajeCu18.semilla().identidades());
            cuentas.removeIf(identidad -> "m01".equals(identidad.loginCanonico()));
            cuentas.add(MontajeCu18.identidad(21, "m01", Rol.MEDICO, true, true, null, EntornoCu10.MEDICO, false));
            cuentas.add(MontajeCu18.identidad(23, "m03", Rol.MEDICO, true, true, null, "MED-AJENO-CU19", false));
            var proveedor = MontajeAuditoriaCu19.proveedor();
            seguridad = new MontajeAuditoriaCu19(true, true, FixtureCu18.dominioVacio(),
                    (login, clave) -> "m03".equals(login) && CLAVE.equals(clave) ? Rol.MEDICO
                            : proveedor.autenticar(login, clave), new SemillaSeguridad(cuentas));
            registro = seguridad.registro;
            ref = seguridad.abrir("m01");
            cu10.base(EstadoCita.CONFIRMADA, EntornoCu10.FECHA);
            prueba = cu10.registrar(null).getIdPrueba();
            bytes = dicom.registrar(prueba, REF, DicomSinteticoCu19.UID_IMAGEN);
            var ids = new AtomicInteger();
            servicio = new ServicioInformesImagenes(cu10.solicitudes, cu10.realizaciones, directorio, dicom.catalogo,
                    clave -> dicom.origen.abrir(clave), new ValidadorDicomDcm4che(), new Reloj(), System::nanoTime,
                    () -> idFijo == null ? "OBJ-CU19-" + ids.incrementAndGet() : idFijo, informes, imagenes);
        }

        GestionInformesImagenes actor(String referencia) {
            return new GestionInformesImagenesAdaptador(servicio, seguridad.sesiones, directorio,
                    referencia, seguridad.auditoria, seguridad.relojAuditoria);
        }
        GestionInformesImagenes medico() { return actor(ref); }
        InformeMedicoDto crear() { return medico().crearInforme(prueba, DATOS); }
        ImagenMedicaDto incorporar(String referencia) {
            return medico().incorporarImagen(prueba, new DatosIncorporacionImagenDto(referencia));
        }
        String otraPrueba() {
            var fecha = EntornoCu10.FECHA.minusHours(1);
            cu10.preparar("C2", "S2", "H2", EntornoCu10.OTRO_PACIENTE, EntornoCu10.MEDICO, EstadoCita.CONFIRMADA, fecha);
            return cu10.servicio.registrarRealizacion(EntornoCu10.MEDICO, "C2", "H2", fecha, null).getIdPrueba();
        }
    }

    static final class Informes extends RepositorioInformesMedicos {
        boolean fallarLectura;
        boolean fallarPublicacion;
        int publicaciones;
        @Override public synchronized Optional<InformeMedico> buscar(String prueba) {
            if (fallarLectura) throw new IllegalStateException("lectura de informe");
            return super.buscar(prueba);
        }
        @Override protected void antesDePublicar() {
            publicaciones++;
            if (fallarPublicacion) throw new IllegalStateException("publicación de informe");
        }
    }

    static es.uclm.esi.iso2.modelo.HechoAuditoria acceso(OperacionAuditoria operacion, int cuenta, Rol rol,
            TipoObjetoAuditoria tipo, String objeto, ResultadoAuditoria resultado, CertezaEfectoAuditoria certeza,
            MotivoAuditoria motivo) {
        return hecho(operacion, cuenta, rol, tipo, objeto, null, resultado, certeza, motivo);
    }

    static es.uclm.esi.iso2.modelo.HechoAuditoria acceso(OperacionAuditoria operacion,
            TipoObjetoAuditoria tipo, String objeto, ResultadoAuditoria resultado, CertezaEfectoAuditoria certeza,
            MotivoAuditoria motivo) {
        return acceso(operacion, 21, Rol.MEDICO, tipo, objeto, resultado, certeza, motivo);
    }

    private static void error(CodigoErrorInformesImagenes codigo, Runnable llamada) {
        assertEquals(codigo, assertThrows(ErrorInformesImagenes.class, llamada::run).codigo());
    }

    @Test @DisplayName("IM-01")
    void incorporacionResueltaDosVeces() {
        var e = new Entorno(null);
        long base = e.registro.corte();
        var imagen = e.incorporar(REF);
        assertEquals(imagen, e.incorporar(REF));
        assertEquals(1, e.imagenes.listar(e.prueba).size());
        var esperado = acceso(CU09_INCORPORAR_IMAGEN, IMAGEN, imagen.idImagen(), EXITO, NO_APLICA, null);
        e.registro.comprobar(base, esperado, esperado);
    }

    @ParameterizedTest(name = "IM-02/{0}")
    @ValueSource(strings = {"conflicto", "texto", "selector", "ajena", "imagen-ajena", "paciente"})
    void rechazosClinicos(String variante) {
        var e = new Entorno(null);
        Runnable accion;
        CodigoErrorInformesImagenes codigo;
        OperacionAuditoria op;
        TipoObjetoAuditoria tipo;
        switch (variante) {
            case "conflicto" -> {
                e.crear();
                accion = () -> e.medico().crearInforme(e.prueba, new DatosInformeMedicoDto("distinto", "distinto"));
                codigo = CONFLICTO; op = CU09_CREAR_INFORME; tipo = INFORME;
            }
            case "texto" -> {
                accion = () -> e.medico().crearInforme(e.prueba, new DatosInformeMedicoDto(" ", "conclusión"));
                codigo = ENTRADA_INVALIDA; op = CU09_CREAR_INFORME; tipo = INFORME;
            }
            case "selector" -> {
                accion = () -> e.incorporar(" ");
                codigo = ENTRADA_INVALIDA; op = CU09_INCORPORAR_IMAGEN; tipo = IMAGEN;
            }
            case "ajena" -> {
                var quien = e.actor(e.seguridad.abrir("m03"));
                accion = () -> quien.consultarInforme(e.prueba);
                codigo = ACCESO_DENEGADO; op = CU09_CONSULTAR_INFORME; tipo = INFORME;
            }
            case "imagen-ajena" -> {
                var imagen = e.incorporar(REF);
                var otra = e.otraPrueba();
                accion = () -> e.medico().obtenerImagen(otra, imagen.idImagen());
                codigo = ACCESO_DENEGADO; op = CU09_OBTENER_IMAGEN; tipo = IMAGEN;
            }
            case "paciente" -> {
                var quien = e.actor(e.seguridad.abrir("p01"));
                accion = quien::consultarPruebas;
                codigo = ACCESO_DENEGADO; op = CU09_CONSULTAR_PRUEBAS; tipo = PRUEBA;
            }
            default -> throw new AssertionError(variante);
        }
        var inicial = e.informes.buscar(e.prueba);
        var imagenes = e.imagenes.listar(e.prueba);
        long base = e.registro.corte();
        error(codigo, accion);
        assertEquals(inicial, e.informes.buscar(e.prueba));
        assertEquals(imagenes, e.imagenes.listar(e.prueba));
        int cuenta = "paciente".equals(variante) ? 11 : "ajena".equals(variante) ? 23 : 21;
        e.registro.comprobar(base, acceso(op, cuenta, cuenta == 11 ? Rol.PACIENTE : Rol.MEDICO, tipo, null,
                RECHAZO, op == CU09_CREAR_INFORME || op == CU09_INCORPORAR_IMAGEN ? SIN_EFECTO : NO_APLICA,
                MotivoAuditoria.valueOf(codigo.name())));
    }

    @ParameterizedTest(name = "IM-03/{0}") @ValueSource(strings = {"saturado", "bytes", "origen"})
    void limiteORoturaDelOrigen(String variante) {
        var e = new Entorno(null);
        if ("saturado".equals(variante)) {
            assertTimeout(Duration.ofSeconds(15), () -> comprobarSaturacion(e));
        } else {
            e.dicom.origen = clave -> {
                if ("origen".equals(variante)) throw new IOException("origen sintético no disponible");
                return new OrigenImagenesDicom.Entrada(DicomSinteticoCu19.PROVEEDOR,
                        new ByteArrayInputStream(new byte[8 * 1024 * 1024 + 1]));
            };
            long base = e.registro.corte();
            boolean bytes = "bytes".equals(variante);
            error(bytes ? LIMITE_SUPERADO : ORIGEN_NO_DISPONIBLE, () -> e.incorporar(REF));
            e.registro.comprobar(base, acceso(CU09_INCORPORAR_IMAGEN, IMAGEN, null, bytes ? RECHAZO : FALLO,
                    SIN_EFECTO, bytes ? MotivoAuditoria.LIMITE_SUPERADO : MotivoAuditoria.DEPENDENCIA_NO_DISPONIBLE));
            assertTrue(e.imagenes.listar(e.prueba).isEmpty());
        }
    }

    private void comprobarSaturacion(Entorno e) throws Exception {
        e.dicom.registrar(e.prueba, "SEGUNDA", "2.25.1904");
        e.dicom.registrar(e.prueba, "TERCERA", "2.25.1905");
        var original = e.dicom.origen;
        var dentro = new CountDownLatch(2);
        var salir = new CountDownLatch(1);
        e.dicom.origen = clave -> { dentro.countDown(); esperar(salir); return original.abrir(clave); };
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            var a = ejecutor.submit(() -> e.incorporar(REF));
            var b = ejecutor.submit(() -> e.incorporar("SEGUNDA"));
            esperar(dentro);
            long base = e.registro.corte();
            error(LIMITE_SUPERADO, () -> e.incorporar("TERCERA"));
            e.registro.comprobar(base, acceso(CU09_INCORPORAR_IMAGEN, IMAGEN, null, RECHAZO,
                    SIN_EFECTO, MotivoAuditoria.LIMITE_SUPERADO));
            assertTrue(e.imagenes.listar(e.prueba).isEmpty());
            salir.countDown();
            assertNotEquals(a.get(5, TimeUnit.SECONDS).idImagen(), b.get(5, TimeUnit.SECONDS).idImagen());
        } finally {
            salir.countDown();
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @ParameterizedTest(name = "IM-04/{0}") @ValueSource(strings = {"lectura", "publicacion", "admision"})
    void falloTecnicoObservable(String variante) {
        var e = new Entorno(null);
        boolean lectura = "lectura".equals(variante);
        boolean admision = "admision".equals(variante);
        e.informes.fallarLectura = lectura;
        e.informes.fallarPublicacion = "publicacion".equals(variante);
        if (admision) e.seguridad.relojSesion.fallar.set(true);
        long base = e.registro.corte();
        error(admision ? ACCESO_DENEGADO : FALLO_PERSISTENCIA,
                lectura ? () -> e.medico().consultarInforme(e.prueba) : e::crear);
        e.informes.fallarLectura = false;
        assertTrue(e.informes.buscar(e.prueba).isEmpty());
        assertEquals("publicacion".equals(variante) ? 1 : 0, e.informes.publicaciones);
        e.registro.comprobar(base, acceso(lectura ? CU09_CONSULTAR_INFORME : CU09_CREAR_INFORME,
                INFORME, null, FALLO, lectura ? NO_APLICA : admision ? SIN_EFECTO : INCIERTO, MotivoAuditoria.FALLO_TECNICO));
    }

    @ParameterizedTest(name = "IM-05 fallo-reloj={0}") @ValueSource(booleans = {false, true})
    void readmisionEntreHilos(boolean tecnico) {
        assertTimeout(Duration.ofSeconds(15), () -> {
            var e = new Entorno(null);
            var entrar = new CountDownLatch(1);
            var salir = new CountDownLatch(1);
            var original = e.dicom.origen;
            e.dicom.origen = clave -> { entrar.countDown(); esperar(salir); return original.abrir(clave); };
            var ejecutor = Executors.newSingleThreadExecutor();
            try {
                var pendiente = ejecutor.submit(() -> e.incorporar(REF));
                esperar(entrar);
                if (tecnico) e.seguridad.relojSesion.fallar.set(true);
                else e.seguridad.sesiones.cerrarSesion(e.ref);
                long base = e.registro.corte();
                salir.countDown();
                var causa = assertThrows(ExecutionException.class, () -> pendiente.get(5, TimeUnit.SECONDS)).getCause();
                assertEquals(ACCESO_DENEGADO, assertInstanceOf(ErrorInformesImagenes.class, causa).codigo());
                e.registro.comprobar(base, acceso(CU09_INCORPORAR_IMAGEN, IMAGEN, null, tecnico ? FALLO : RECHAZO,
                        SIN_EFECTO, tecnico ? MotivoAuditoria.FALLO_TECNICO : MotivoAuditoria.ACCESO_DENEGADO));
                assertTrue(e.imagenes.listar(e.prueba).isEmpty());
            } finally {
                salir.countDown();
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
            }
        });
    }

    @ParameterizedTest(name = "IM-06 D-01 {0} valido={1}")
    @CsvSource({"crear,true","crear,false","consultar,true","consultar,false",
        "incorporar,true","incorporar,false","obtener,true","obtener,false"})
    void identificadoresOpcionalesCu09(String variante, boolean valido) {
        boolean informe = Set.of("crear", "consultar").contains(variante);
        String id = valido ? informe ? "IN-01" : "IM-01" : "ID invalido";
        var e = new Entorno(id);
        if ("consultar".equals(variante)) e.crear();
        if ("obtener".equals(variante)) e.incorporar(REF);
        var previo = e.seguridad.auditoria.estado();
        long base = e.registro.corte();
        OperacionAuditoria op;
        switch (variante) {
            case "crear" -> { assertEquals(id, e.crear().idInforme()); op = CU09_CREAR_INFORME; }
            case "consultar" -> {
                assertEquals(id, e.medico().consultarInforme(e.prueba).orElseThrow().idInforme());
                op = CU09_CONSULTAR_INFORME;
            }
            case "incorporar" -> { assertEquals(id, e.incorporar(REF).idImagen()); op = CU09_INCORPORAR_IMAGEN; }
            case "obtener" -> {
                var dto = e.medico().obtenerImagen(e.prueba, id);
                assertEquals(id, dto.imagen().idImagen());
                assertEquals(e.prueba, dto.imagen().idPrueba());
                assertArrayEquals(e.bytes, dto.contenido());
                op = CU09_OBTENER_IMAGEN;
            }
            default -> throw new AssertionError(variante);
        }
        assertEquals(id, informe ? e.informes.buscar(e.prueba).orElseThrow().id()
                : e.imagenes.buscar(e.prueba, id).orElseThrow().id());
        e.registro.comprobar(base, acceso(op, informe ? INFORME : IMAGEN, valido ? id : null, EXITO,
                op == CU09_CREAR_INFORME ? CONFIRMADO : NO_APLICA, null));
        assertEquals(new EstadoAuditoria(0, 0), previo);
        assertEquals(previo, e.seguridad.auditoria.estado());
    }

    @ParameterizedTest(name = "IM-07 D-02 pendiente de ratificacion/{0}")
    @ValueSource(strings = {"equivalente", "incompatible", "concurrente"})
    void decisionCreacionInforme(String variante) {
        var e = new Entorno(null);
        long base = e.registro.corte();
        InformeMedicoDto primero;
        if ("concurrente".equals(variante)) {
            primero = assertTimeout(Duration.ofSeconds(15), () -> crearEnParalelo(e));
        } else {
            primero = e.crear();
            if ("incompatible".equals(variante)) {
                error(CONFLICTO, () -> e.medico().crearInforme(e.prueba, new DatosInformeMedicoDto("otro", "otro")));
            } else assertEquals(primero, e.crear());
        }
        assertEquals(1, e.informes.publicaciones);
        assertEquals(primero.idInforme(), e.informes.buscar(e.prueba).orElseThrow().id());
        var confirmado = acceso(CU09_CREAR_INFORME, INFORME, primero.idInforme(), EXITO, CONFIRMADO, null);
        var sinCambio = acceso(CU09_CREAR_INFORME, INFORME, primero.idInforme(), SIN_CAMBIO, SIN_EFECTO, null);
        if ("concurrente".equals(variante)) {
            var hechos = e.registro.despues(base);
            assertEquals(2, hechos.size());
            assertEquals(Set.of(confirmado, sinCambio), Set.copyOf(hechos));
        } else {
            e.registro.comprobar(base, confirmado, "incompatible".equals(variante)
                    ? acceso(CU09_CREAR_INFORME, INFORME, null, RECHAZO, SIN_EFECTO, MotivoAuditoria.CONFLICTO) : sinCambio);
        }
    }

    private static InformeMedicoDto crearEnParalelo(Entorno e) throws Exception {
        var arranque = new CyclicBarrier(2);
        Callable<InformeMedicoDto> crear = () -> { arranque.await(5, TimeUnit.SECONDS); return e.crear(); };
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            var a = ejecutor.submit(crear);
            var b = ejecutor.submit(crear);
            var primero = a.get(5, TimeUnit.SECONDS);
            assertEquals(primero, b.get(5, TimeUnit.SECONDS));
            return primero;
        } finally {
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
}

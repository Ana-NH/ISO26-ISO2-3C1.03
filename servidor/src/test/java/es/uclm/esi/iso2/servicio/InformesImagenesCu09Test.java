package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.*;
import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.controlador.GestionInformesImagenesAdaptador;
import es.uclm.esi.iso2.integracion.*;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioImagenesMedicas;
import es.uclm.esi.iso2.persistencia.RepositorioInformesMedicos;

final class InformesImagenesCu09Test {
    private static final String AJENO = "MED-303";
    private static final String DNI_AJENO = "DNI-M3";
    private static final String PACIENTE_DICOM = "SINT-CU09";
    private static final String PROVEEDOR = "PACS-SINTETICO";
    private static final String ESTUDIO = "2.25.101";
    private static final String SERIE = "2.25.102";
    private static final String INSTANCIA = "2.25.103";
    private static final DatosInformeMedicoDto INFORME = new DatosInformeMedicoDto("Hallazgo", "Conclusión");
    private static final Set<List<String>> PW_A = new HashSet<>();
    private static final Set<List<String>> PW_R = new HashSet<>();
    private static final Set<List<String>> PW_D = new HashSet<>();

    @FunctionalInterface
    private interface FlujoSintetico {
        InputStream abrir(String referencia) throws IOException;
    }

    private static final class Entorno {
        final EntornoCu10 cu10 = new EntornoCu10();
        final DirectorioMedicoCu09 directorio = new DirectorioMedicoCu09(Map.of(
                DNI_MEDICO, MEDICO, DNI_OTRO_MEDICO, OTRO_MEDICO, DNI_AJENO, AJENO));
        final CatalogoImagenesSinteticas catalogo = new CatalogoImagenesSinteticas(Map.of());
        final Map<String, byte[]> contenido = new java.util.concurrent.ConcurrentHashMap<>();
        final AtomicInteger llamadas = new AtomicInteger();
        final AtomicLong nanosOrigen = new AtomicLong();
        final PruebaRealizada prueba;
        final String id;
        final String sesion;
        final String solicitante;
        final String ajeno;
        final ServicioSesiones sesiones;
        FlujoSintetico origen = clave -> new ByteArrayInputStream(contenido.get(clave));
        String proveedor = PROVEEDOR;
        ServicioInformesImagenes servicio;

        Entorno() {
            cu10.base(EstadoCita.CONFIRMADA, FECHA);
            prueba = cu10.registrar(null);
            id = prueba.getIdPrueba();
            sesiones = new ServicioSesiones((dni, clave) ->
                    DNI_AJENO.equals(dni) && "prueba".equals(clave) ? Rol.MEDICO : SSO.autenticar(dni, clave),
                    Clock.fixed(INSTANTE, MADRID), cu10.nanos::get, new java.security.SecureRandom(),
                    INACTIVIDAD, VIDA);
            sesion = referencia(sesiones, DNI_MEDICO);
            solicitante = referencia(sesiones, DNI_OTRO_MEDICO);
            ajeno = referencia(sesiones, DNI_AJENO);
            configurar(new RepositorioInformesMedicos(), new RepositorioImagenesMedicas());
        }

        void configurar(RepositorioInformesMedicos informes, RepositorioImagenesMedicas imagenes) {
            var ids = new AtomicInteger();
            servicio = new ServicioInformesImagenes(cu10.solicitudes, cu10.realizaciones, directorio, catalogo,
                    this::abrir, new ValidadorDicomDcm4che(), Clock.fixed(INSTANTE, MADRID),
                    nanosOrigen::get, () -> "CU09-" + ids.incrementAndGet(), informes, imagenes);
        }

        OrigenImagenesDicom.Entrada abrir(String clave) throws IOException {
            llamadas.incrementAndGet();
            return new OrigenImagenesDicom.Entrada(proveedor, origen.abrir(clave));
        }

        GestionInformesImagenes actor(String ref) {
            return new GestionInformesImagenesAdaptador(servicio, sesiones, directorio, ref);
        }

        GestionInformesImagenes medico() { return actor(sesion); }

        void registrar(String referencia, String uid, byte[] bytes) {
            registrar(id, referencia, uid, bytes);
        }

        void registrar(String pruebaId, String referencia, String uid, byte[] bytes) {
            catalogo.registrar(referencia,
                    new CatalogoImagenesSinteticas.Vinculo(pruebaId, PROVEEDOR, PACIENTE_DICOM, ESTUDIO, SERIE, uid));
            contenido.put(referencia, bytes);
        }

        ImagenMedicaDto incorporar(String referencia) {
            return medico().incorporarImagen(id, new DatosIncorporacionImagenDto(referencia));
        }

        void cambiarSolicitud(String medico, String paciente, String tipo, String estado) {
            var solicitud = new SolicitudPrueba(SOLICITUD, paciente, medico, tipo, "Indicación", "Justificación",
                    es.uclm.esi.iso2.modelo.Prioridad.ORDINARIO);
            solicitud.setEstado(estado);
            cu10.solicitudes.actualizar(solicitud);
        }

        PruebaRealizada otraPrueba(String cita, String solicitud, String hueco) {
            cu10.preparar(cita, solicitud, hueco, OTRO_PACIENTE, MEDICO, EstadoCita.CONFIRMADA,
                    FECHA.minusHours(1));
            return cu10.servicio.registrarRealizacion(MEDICO, cita, hueco, FECHA.minusHours(1), null);
        }
    }

    private static Attributes datos(String uid, int filas, int columnas) {
        var ds = new Attributes();
        ds.setString(Tag.SOPClassUID, VR.UI, UID.SecondaryCaptureImageStorage);
        ds.setString(Tag.SOPInstanceUID, VR.UI, uid);
        ds.setString(Tag.StudyInstanceUID, VR.UI, ESTUDIO);
        ds.setString(Tag.SeriesInstanceUID, VR.UI, SERIE);
        ds.setString(Tag.PatientID, VR.LO, PACIENTE_DICOM);
        ds.setString(Tag.PhotometricInterpretation, VR.CS, "MONOCHROME2");
        ds.setInt(Tag.Rows, VR.US, filas);
        ds.setInt(Tag.Columns, VR.US, columnas);
        ds.setInt(Tag.SamplesPerPixel, VR.US, 1);
        ds.setInt(Tag.BitsAllocated, VR.US, 8);
        ds.setInt(Tag.BitsStored, VR.US, 8);
        ds.setInt(Tag.HighBit, VR.US, 7);
        ds.setInt(Tag.PixelRepresentation, VR.US, 0);
        ds.setBytes(Tag.PixelData, VR.OB, new byte[Math.max(1, filas * columnas)]);
        return ds;
    }

    private static byte[] escribir(Attributes datos, String sintaxis) throws IOException {
        return escribir(datos, sintaxis, datos.createFileMetaInformation(sintaxis));
    }

    private static byte[] escribir(Attributes datos, String sintaxis, Attributes meta) throws IOException {
        var salida = new ByteArrayOutputStream();
        try (var dicom = new DicomOutputStream(salida, sintaxis)) {
            dicom.writeDataset(meta, datos);
        }
        return salida.toByteArray();
    }

    private static byte[] dicom(String uid) throws IOException {
        var datos = datos(uid, 2, 2);
        datos.setBytes(Tag.PixelData, VR.OB, new byte[] {0, 64, (byte) 128, (byte) 255});
        return escribir(datos, UID.ExplicitVRLittleEndian);
    }

    private static byte[] dicomTamano(String uid, int tamano) throws IOException {
        var datos = datos(uid, 2, 2);
        datos.setBytes(Tag.DataSetTrailingPadding, VR.OB, new byte[0]);
        int base = escribir(datos, UID.ExplicitVRLittleEndian).length;
        datos.setBytes(Tag.DataSetTrailingPadding, VR.OB, new byte[tamano - base]);
        var objeto = escribir(datos, UID.ExplicitVRLittleEndian);
        assertEquals(tamano, objeto.length);
        return objeto;
    }

    private static ErrorInformesImagenes error(CodigoErrorInformesImagenes codigo, Executable operacion) {
        var error = assertThrows(ErrorInformesImagenes.class, operacion);
        assertEquals(codigo, error.codigo());
        assertNull(error.getCause());
        return error;
    }

    private static void denegarTodas(GestionInformesImagenes actor, String id) {
        List<Executable> operaciones = List.of(actor::consultarPruebas, () -> actor.crearInforme(id, INFORME),
                () -> actor.consultarInforme(id), () -> actor.incorporarImagen(id, new DatosIncorporacionImagenDto("x")),
                () -> actor.listarImagenes(id), () -> actor.obtenerImagen(id, "X"));
        operaciones.forEach(op -> assertEquals("Acceso denegado.", error(ACCESO_DENEGADO, op).getMessage()));
    }

    @ParameterizedTest(name = "A01/A02 sesión {0}")
    @ValueSource(strings = {"ausente", "alterada", "expirada", "revocada", PACIENTE, "ADM", "ROOT"})
    void rechazaSesionesYRoles(String variante) {
        var e = new Entorno();
        String referencia = switch (variante) {
            case "ausente" -> null;
            case "alterada" -> e.sesion + "X";
            case "expirada" -> {
                e.cu10.nanos.addAndGet(INACTIVIDAD.toNanos());
                yield e.sesion;
            }
            case "revocada" -> {
                e.sesiones.cerrarSesion(e.sesion);
                yield e.sesion;
            }
            default -> referencia(e.sesiones, variante);
        };
        denegarTodas(e.actor(referencia), e.id);
        assertEquals(0, e.llamadas.get());
    }

    @ParameterizedTest(name = "A03/A04 identidad {0}")
    @ValueSource(strings = {"vacia", "nula", "blanca", "error", "otro espacio"})
    void deniegaIdentidadNoAcreditada(String tipo) {
        var e = new Entorno();
        var adaptador = new GestionInformesImagenesAdaptador(e.servicio, e.sesiones, dni -> switch (tipo) {
            case "vacia" -> Optional.empty();
            case "nula" -> null;
            case "blanca" -> Optional.of(" ");
            case "error" -> throw new IllegalStateException("dato interno");
            default -> Optional.of("OTRO/" + MEDICO);
        }, e.sesion);
        denegarTodas(adaptador, e.id);
        assertEquals(0, e.llamadas.get());
    }

    @Test
    void A04_noAceptaLaMismaClaveEmitidaParaOtroDni() {
        var e = new Entorno();
        var resolutorAjeno = new GestionInformesImagenesAdaptador(e.servicio, e.sesiones,
                dni -> Optional.of(MEDICO), e.ajeno);
        denegarTodas(resolutorAjeno, e.id);
    }

    @ParameterizedTest(name = "A05/A06/B03 incoherencia {0}")
    @ValueSource(strings = {"estado", "paciente", "tipo", "solicitante", "solicitud ausente"})
    void excluyeRegistrosIncoherentes(String tipo) {
        var e = new Entorno();
        assertTrue(e.medico().consultarPruebas().getFirst().puedeCrear());
        String objetivo = e.id;
        if (tipo.equals("solicitud ausente")) {
            objetivo = "HUERFANA";
            e.cu10.realizaciones.insertar(PruebaRealizada.registrar(objetivo, PACIENTE,
                    es.uclm.esi.iso2.ModalidadPrueba.TAC, "Sintética", FECHA,
                    "C-2", "S-AUSENTE", MEDICO, TIPO, null));
        } else {
            e.cambiarSolicitud(tipo.equals("solicitante") ? "EXTERNO" : OTRO_MEDICO,
                    tipo.equals("paciente") ? OTRO_PACIENTE : PACIENTE, tipo.equals("tipo") ? "OTRO-TIPO" : TIPO,
                    tipo.equals("estado") ? SolicitudPrueba.CITADA : SolicitudPrueba.REALIZADA);
        }
        String id = objetivo;
        assertTrue(e.medico().consultarPruebas().stream().noneMatch(p -> id.equals(p.idPrueba())));
        String mensaje = error(ACCESO_DENEGADO, () -> e.medico().consultarInforme(id)).getMessage();
        assertEquals(mensaje, error(ACCESO_DENEGADO, () -> e.medico().consultarInforme("inexistente")).getMessage());
        error(ACCESO_DENEGADO, () -> e.medico().crearInforme(id, INFORME));
    }

    @Test
    void B01_B02_E02_listadoInmutableSinRegistrosHistoricosIncompletos() {
        var e = new Entorno();
        var p2 = e.otraPrueba("C2", "S2", "H2");
        var historica = new PruebaRealizada("LEGADO", PACIENTE, es.uclm.esi.iso2.ModalidadPrueba.TAC,
                "Histórica", FECHA, true) {
            @Override public String getIdCita() { return "C-LEGADO"; }
        };
        e.cu10.realizaciones.insertar(historica);
        e.medico().crearInforme(e.id, INFORME);
        var listado = e.medico().consultarPruebas();
        assertEquals(List.of(p2.getIdPrueba(), e.id),
                listado.stream().map(PruebaParaInformeDto::idPrueba).toList());
        assertEquals(List.of(e.id), listado.stream().filter(PruebaParaInformeDto::informeDisponible)
                .map(PruebaParaInformeDto::idPrueba).toList());
        assertTrue(e.actor(e.ajeno).consultarPruebas().isEmpty());
        assertThrows(UnsupportedOperationException.class, listado::clear);
        error(ACCESO_DENEGADO, () -> e.medico().consultarInforme("LEGADO"));
        assertTrue(historica.isInformeDisponible());
    }

    @Test
    void E02_unIndicadorHistoricoAcreditadoNoCreaUnInforme() {
        var e = new Entorno();
        var vinculada = new PruebaRealizada("LEGADO-ACREDITADO", PACIENTE,
                es.uclm.esi.iso2.ModalidadPrueba.TAC, "Histórica", FECHA, true) {
            @Override public String getIdCita() { return "C-LEGADO"; }
            @Override public String getIdSolicitud() { return SOLICITUD; }
            @Override public String getIdMedico() { return MEDICO; }
            @Override public String getCodigoTipoPrueba() { return TIPO; }
        };
        e.cu10.realizaciones.insertar(vinculada);
        assertTrue(e.medico().consultarInforme(vinculada.getIdPrueba()).isEmpty());
        assertFalse(e.medico().consultarPruebas().stream()
                .filter(p -> p.idPrueba().equals(vinculada.getIdPrueba())).findFirst().orElseThrow().informeDisponible());
        assertTrue(vinculada.isInformeDisponible());
    }

    @Test
    void B01_desempataPorIdentificadorEnOrdenAscendente() {
        var e = new Entorno();
        for (String id : List.of("EMPATE-Z", "EMPATE-A")) {
            e.cu10.realizaciones.insertar(PruebaRealizada.registrar(id, PACIENTE, e.prueba.getModalidad(),
                    "Sintética", e.prueba.getFechaRealizacion(), id, SOLICITUD, MEDICO, TIPO, null));
        }
        assertEquals(List.of("EMPATE-A", "EMPATE-Z", e.id),
                e.medico().consultarPruebas().stream().map(PruebaParaInformeDto::idPrueba).toList());
    }

    @Test
    void B04_D02_L02_falloPersisteEstadoAnteriorYTraduceLectura() {
        var e = new Entorno();
        e.configurar(new RepositorioInformesMedicos() {
            @Override protected void antesDePublicar() { throw new IllegalStateException("dato interno"); }
        }, new RepositorioImagenesMedicas());
        error(FALLO_PERSISTENCIA, () -> e.medico().crearInforme(e.id, INFORME));
        assertTrue(e.medico().consultarInforme(e.id).isEmpty());
        assertFalse(e.medico().consultarPruebas().getFirst().informeDisponible());
        e.otraPrueba("C2", "S2", "H2");
        var lecturas = new AtomicInteger();
        e.configurar(new RepositorioInformesMedicos() {
            @Override public Optional<es.uclm.esi.iso2.modelo.InformeMedico> buscar(String id) {
                if (lecturas.incrementAndGet() > 1) {
                    throw new IllegalStateException("dato interno");
                }
                return super.buscar(id);
            }
        }, new RepositorioImagenesMedicas());
        error(FALLO_PERSISTENCIA, () -> e.medico().consultarPruebas());
        assertEquals(2, lecturas.get());
        error(FALLO_PERSISTENCIA, () -> e.medico().consultarInforme(e.id));
    }

    @Test
    void C01_D01_E01_K01_normalizacionIdentidadDisponibilidadYReintentos() {
        var e = new Entorno();
        assertTrue(e.medico().consultarInforme(e.id).isEmpty());
        assertFalse(e.medico().consultarPruebas().getFirst().informeDisponible());
        var entrada = new DatosInformeMedicoDto("  A\r\nB\rC  ", " Conclusión ");
        var creado = e.medico().crearInforme(e.id, entrada);
        assertAll(() -> assertEquals("A\nB\nC", creado.hallazgos()),
                () -> assertEquals(INSTANTE, creado.fechaCreacion()), () -> assertEquals(MEDICO, creado.idAutor()),
                () -> assertTrue(e.medico().consultarPruebas().getFirst().informeDisponible()),
                () -> assertFalse(e.prueba.isInformeDisponible()),
                () -> assertEquals(creado, e.actor(e.solicitante).consultarInforme(e.id).orElseThrow()),
                () -> assertEquals(creado, e.medico().crearInforme(e.id,
                        new DatosInformeMedicoDto("A\nB\nC", "Conclusión"))),
                () -> assertFalse(creado.toString().contains("Conclusión")));
        error(CONFLICTO, () -> e.medico().crearInforme(e.id, INFORME));
        error(ACCESO_DENEGADO, () -> e.actor(e.ajeno).consultarInforme(e.id));
        assertEquals(creado, e.medico().consultarInforme(e.id).orElseThrow());
    }

    static Stream<String> textosInvalidos() { return Stream.of(null, "", " \t\r", "\uD800"); }

    @ParameterizedTest(name = "C02 valor inválido {index}")
    @MethodSource("textosInvalidos")
    void rechazaTextoInvalidoEnAmbosCampos(String texto) {
        var e = new Entorno();
        error(ENTRADA_INVALIDA, () -> e.medico().crearInforme(e.id, new DatosInformeMedicoDto(texto, "C")));
        error(ENTRADA_INVALIDA, () -> e.medico().crearInforme(e.id, new DatosInformeMedicoDto("H", texto)));
        assertTrue(e.medico().consultarInforme(e.id).isEmpty());
    }

    @ParameterizedTest(name = "C03 longitud por campo {0}")
    @ValueSource(ints = {1, 4095, 4096, 4097})
    void limitesPorPuntoDeCodigo(int longitud) {
        String campo = "😀".repeat(longitud);
        for (var datos : List.of(new DatosInformeMedicoDto(campo, "C"), new DatosInformeMedicoDto("H", campo))) {
            var e = new Entorno();
            if (longitud > 4096) {
                error(ENTRADA_INVALIDA, () -> e.medico().crearInforme(e.id, datos));
                assertTrue(e.medico().consultarInforme(e.id).isEmpty());
            } else {
                var informe = e.medico().crearInforme(e.id, datos);
                assertEquals(datos.hallazgos(), informe.hallazgos());
                assertEquals(datos.conclusiones(), informe.conclusiones());
            }
        }
    }

    @Test
    void C04_precedenciaSesionYDatosAusentes() {
        var e = new Entorno();
        error(ACCESO_DENEGADO, () -> e.actor(null).crearInforme(e.id, null));
        error(ENTRADA_INVALIDA, () -> e.medico().crearInforme(e.id, null));
    }

    @ParameterizedTest(name = "PW-A-{0}")
    @CsvSource({"01,R,L,0","02,R,Q,1","03,R,C,0","04,S,L,1","05,S,Q,0","06,S,C,1",
        "07,B,L,0","08,B,Q,1","09,B,C,0","10,X,L,1","11,X,Q,0","12,X,C,1"})
    void pairwiseAcceso(String fila, String vinculo, String operacion, String estado) {
        var e = new Entorno();
        boolean presente = estado.equals("1");
        if (vinculo.equals("B")) {
            e.cambiarSolicitud(MEDICO, PACIENTE, TIPO, SolicitudPrueba.REALIZADA);
        }
        var original = presente ? e.medico().crearInforme(e.id, INFORME) : null;
        var actor = e.actor(switch (vinculo) {
            case "S" -> e.solicitante;
            case "X" -> e.ajeno;
            default -> e.sesion;
        });
        switch (operacion) {
            case "L" -> {
                var lista = actor.consultarPruebas();
                if (vinculo.equals("X")) {
                    assertTrue(lista.isEmpty());
                } else {
                    assertEquals(1, lista.size());
                    assertEquals(presente, lista.getFirst().informeDisponible());
                    assertEquals(!vinculo.equals("S"), lista.getFirst().puedeCrear());
                    assertTrue(lista.getFirst().puedeConsultar());
                }
            }
            case "Q" -> {
                if (vinculo.equals("X")) {
                    error(ACCESO_DENEGADO, () -> actor.consultarInforme(e.id));
                } else {
                    assertEquals(Optional.ofNullable(original), actor.consultarInforme(e.id));
                }
            }
            default -> {
                if (vinculo.equals("S") || vinculo.equals("X")) {
                    error(ACCESO_DENEGADO, () -> actor.crearInforme(e.id, INFORME));
                } else {
                    var alta = actor.crearInforme(e.id, INFORME);
                    assertEquals(presente ? original : alta, e.medico().consultarInforme(e.id).orElseThrow());
                }
            }
        }
        PW_A.add(List.of(vinculo, operacion, estado));
    }

    @ParameterizedTest(name = "PW-R-{0}")
    @CsvSource({"01,1,1,L","02,1,4096,E","03,4096,1,E","04,4096,4096,L"})
    void pairwiseInforme(String fila, int h, int c, String extremos) {
        var e = new Entorno();
        String borde = extremos.equals("E") ? " \r\n " : "";
        var creado = e.medico().crearInforme(e.id,
                new DatosInformeMedicoDto(borde + "h".repeat(h) + borde, borde + "c".repeat(c) + borde));
        assertEquals("h".repeat(h), creado.hallazgos());
        assertEquals("c".repeat(c), creado.conclusiones());
        assertTrue(e.medico().consultarPruebas().getFirst().informeDisponible());
        PW_R.add(List.of(Integer.toString(h), Integer.toString(c), extremos));
    }

    @ParameterizedTest(name = "PW-D-{0}")
    @CsvSource({"01,1,1,A","02,1,2048,U","03,2048,1,U","04,2048,2048,A"})
    void pairwiseDicom(String fila, int filas, int columnas, String cuadros) throws IOException {
        var e = new Entorno();
        var ds = datos(INSTANCIA, filas, columnas);
        if (cuadros.equals("U")) {
            ds.setString(Tag.NumberOfFrames, VR.IS, "1");
        }
        var bytes = escribir(ds, UID.ExplicitVRLittleEndian);
        e.registrar("origen", INSTANCIA, bytes);
        var imagen = e.incorporar("origen");
        assertArrayEquals(bytes, e.medico().obtenerImagen(e.id, imagen.idImagen()).contenido());
        PW_D.add(List.of(Integer.toString(filas), Integer.toString(columnas), cuadros));
    }

    @AfterAll
    static void comprobarMatricesEjecutadas() {
        verificarPares(PW_A, List.of("R", "S", "B", "X"), List.of("L", "Q", "C"), List.of("0", "1"), 12);
        verificarPares(PW_R, List.of("1", "4096"), List.of("1", "4096"), List.of("L", "E"), 4);
        verificarPares(PW_D, List.of("1", "2048"), List.of("1", "2048"), List.of("A", "U"), 4);
    }

    private static void verificarPares(Set<List<String>> observadas, List<String> a, List<String> b,
            List<String> c, int filas) {
        assertEquals(filas, observadas.size());
        var niveles = List.of(a, b, c);
        for (int i = 0; i < niveles.size(); i++) {
            for (int j = i + 1; j < niveles.size(); j++) {
                var esperados = new HashSet<List<String>>();
                for (String x : niveles.get(i)) {
                    for (String y : niveles.get(j)) {
                        esperados.add(List.of(x, y));
                    }
                }
                var pares = new HashSet<List<String>>();
                for (var fila : observadas) {
                    pares.add(List.of(fila.get(i), fila.get(j)));
                }
                assertEquals(esperados, pares);
            }
        }
    }

    @Test
    void F01_F02_G01_G02_G03_O02_incorporaYRecuperaBytesSinteticos() throws IOException {
        var e = new Entorno();
        byte[] bytes = dicom(INSTANCIA);
        e.registrar("origen", INSTANCIA, bytes);
        var solicitante = e.actor(e.solicitante);
        error(ACCESO_DENEGADO, () -> solicitante.incorporarImagen(e.id, new DatosIncorporacionImagenDto("origen")));
        assertEquals(0, e.llamadas.get());
        assertTrue(solicitante.listarImagenes(e.id).isEmpty());
        var imagen = e.incorporar("origen");
        String uid2 = "2.25.104";
        e.registrar("otro", uid2, dicom(uid2));
        var otra = e.incorporar("otro");
        byte[] original = bytes.clone();
        bytes[0] = 100;
        e.origen = ref -> { throw new IOException("fuera de servicio"); };
        var lista = solicitante.listarImagenes(e.id);
        assertEquals(List.of(imagen, otra), lista);
        assertThrows(UnsupportedOperationException.class, lista::clear);
        var contenido = solicitante.obtenerImagen(e.id, imagen.idImagen());
        assertEquals("application/dicom", contenido.tipoMedio());
        assertArrayEquals(original, contenido.contenido());
        var copia = contenido.contenido();
        copia[0] = 90;
        assertArrayEquals(original, contenido.contenido());
        try (var dicom = new DicomInputStream(new ByteArrayInputStream(contenido.contenido()))) {
            assertArrayEquals(new byte[] {0, 64, (byte) 128, (byte) 255}, dicom.readDataset().getBytes(Tag.PixelData));
        }
        assertEquals(2, e.llamadas.get());
        error(ACCESO_DENEGADO, () -> e.actor(e.ajeno).obtenerImagen(e.id, imagen.idImagen()));
        error(ACCESO_DENEGADO, () -> solicitante.obtenerImagen(e.id, "inexistente"));
        var p2 = e.otraPrueba("C2", "S2", "H2");
        error(ACCESO_DENEGADO, () -> solicitante.obtenerImagen(p2.getIdPrueba(), imagen.idImagen()));
        assertTrue(e.medico().consultarInforme(e.id).isEmpty());
    }

    @ParameterizedTest(name = "H01–H05/I01 DICOM inválido {0}")
    @ValueSource(strings = {"sin meta", "meta larga", "meta corta", "truncado", "cola truncada", "desajuste", "sop", "implicito", "big endian", "comprimido",
        "monocromo", "rgb", "uids", "uid largo", "uid componente", "instancia ausente", "serie ausente",
        "muestras", "bits asignados", "bits guardados", "bit alto", "signo", "cuadros", "cuadro cero", "cuadro invalido",
        "sin pixeles", "ow", "fragmentos", "pixeles cortos", "pixeles sobrantes", "relleno", "filas cero",
        "columnas grandes", "filas grandes"})
    void rechazaDicomFueraDelPerfil(String variante) throws IOException {
        var e = new Entorno();
        var ds = datos(INSTANCIA, 2, 2);
        String sintaxis = UID.ExplicitVRLittleEndian;
        Consumer<Attributes> cambio = switch (variante) {
            case "sop" -> d -> d.setString(Tag.SOPClassUID, VR.UI, UID.CTImageStorage);
            case "monocromo" -> d -> d.setString(Tag.PhotometricInterpretation, VR.CS, "MONOCHROME1");
            case "rgb" -> d -> d.setString(Tag.PhotometricInterpretation, VR.CS, "RGB");
            case "uids" -> d -> d.remove(Tag.StudyInstanceUID);
            case "uid largo" -> d -> d.setString(Tag.StudyInstanceUID, VR.UI, "2." + "1".repeat(64));
            case "uid componente" -> d -> d.setString(Tag.SeriesInstanceUID, VR.UI, "2.025.1");
            case "instancia ausente" -> d -> d.remove(Tag.SOPInstanceUID);
            case "serie ausente" -> d -> d.remove(Tag.SeriesInstanceUID);
            case "muestras" -> d -> d.setInt(Tag.SamplesPerPixel, VR.US, 3);
            case "bits asignados" -> d -> d.setInt(Tag.BitsAllocated, VR.US, 16);
            case "bits guardados" -> d -> d.setInt(Tag.BitsStored, VR.US, 7);
            case "bit alto" -> d -> d.setInt(Tag.HighBit, VR.US, 6);
            case "signo" -> d -> d.setInt(Tag.PixelRepresentation, VR.US, 1);
            case "cuadros" -> d -> d.setString(Tag.NumberOfFrames, VR.IS, "2");
            case "cuadro cero" -> d -> d.setString(Tag.NumberOfFrames, VR.IS, "0");
            case "cuadro invalido" -> d -> d.setString(Tag.NumberOfFrames, VR.IS, "X");
            case "sin pixeles" -> d -> d.remove(Tag.PixelData);
            case "ow" -> d -> d.setBytes(Tag.PixelData, VR.OW, new byte[4]);
            case "fragmentos" -> d -> d.newFragments(Tag.PixelData, VR.OB, 2).add(new byte[4]);
            case "pixeles cortos" -> d -> d.setBytes(Tag.PixelData, VR.OB, new byte[2]);
            case "pixeles sobrantes" -> d -> d.setBytes(Tag.PixelData, VR.OB, new byte[6]);
            case "relleno" -> d -> {
                d.setInt(Tag.Rows, VR.US, 1);
                d.setInt(Tag.Columns, VR.US, 1);
                d.setBytes(Tag.PixelData, VR.OB, new byte[] {0, 1});
            };
            case "filas cero" -> d -> d.setInt(Tag.Rows, VR.US, 0);
            case "columnas grandes" -> d -> d.setInt(Tag.Columns, VR.US, 2049);
            case "filas grandes" -> d -> d.setInt(Tag.Rows, VR.US, 2049);
            default -> d -> { };
        };
        cambio.accept(ds);
        if (variante.equals("implicito")) {
            sintaxis = UID.ImplicitVRLittleEndian;
        } else if (variante.equals("big endian")) {
            sintaxis = UID.ExplicitVRBigEndian;
        }
        var meta = datos(INSTANCIA, 2, 2).createFileMetaInformation(sintaxis);
        if (variante.equals("meta corta")) {
            meta.setString(Tag.SourceApplicationEntityTitle, VR.AE, "SC");
        }
        if (variante.equals("desajuste")) {
            meta.setString(Tag.MediaStorageSOPInstanceUID, VR.UI, "2.25.104");
        }
        if (variante.equals("sop")) {
            meta.setString(Tag.MediaStorageSOPClassUID, VR.UI, UID.CTImageStorage);
        }
        byte[] bytes = escribir(ds, variante.equals("sin meta") ? sintaxis : UID.ExplicitVRLittleEndian,
                variante.equals("sin meta") ? null : meta);
        if (variante.equals("comprimido")) {
            bytes = escribir(ds, UID.JPEGBaseline8Bit);
        }
        if (variante.equals("truncado")) {
            bytes = Arrays.copyOf(bytes, bytes.length - 1);
        } else if (variante.equals("cola truncada")) {
            bytes = Arrays.copyOf(bytes, bytes.length + 1);
        } else if (variante.equals("meta larga") || variante.equals("meta corta")) {
            // Part 10: el valor UL del primer atributo de metainformación empieza tras el prefijo y su cabecera.
            int desplazamiento = 128 + 4 + 8;
            var longitud = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            int ajuste = variante.equals("meta larga") ? 2 : -10;
            longitud.putInt(desplazamiento, longitud.getInt(desplazamiento) + ajuste);
        }
        e.registrar("origen", INSTANCIA, bytes);
        error(ENTRADA_INVALIDA, () -> e.incorporar("origen"));
        assertTrue(e.medico().listarImagenes(e.id).isEmpty());
    }

    @ParameterizedTest(name = "J02 procedencia alterada {0}")
    @ValueSource(ints = {Tag.PatientID, Tag.StudyInstanceUID, Tag.SeriesInstanceUID, Tag.SOPInstanceUID})
    void deniegaProcedenciaAlterada(int tag) throws IOException {
        var e = new Entorno();
        var ds = datos(INSTANCIA, 2, 2);
        ds.setString(tag, tag == Tag.PatientID ? VR.LO : VR.UI, "2.25.999");
        e.registrar("origen", INSTANCIA, escribir(ds, UID.ExplicitVRLittleEndian));
        error(ACCESO_DENEGADO, () -> e.incorporar("origen"));
        assertTrue(e.medico().listarImagenes(e.id).isEmpty());
    }

    @Test
    void J02_proveedorDistintoNoPuedeSustituirAlAcreditado() throws IOException {
        var e = new Entorno();
        e.registrar("origen", INSTANCIA, dicom(INSTANCIA));
        e.proveedor = "PACS-AJENO";
        var cierres = new AtomicInteger();
        e.origen = ref -> new InputStream() {
            @Override public int read() {
                fail("No debe leer contenido de otro proveedor");
                return -1;
            }
            @Override public void close() {
                cierres.incrementAndGet();
            }
        };
        error(ACCESO_DENEGADO, () -> e.incorporar("origen"));
        assertEquals(1, cierres.get());
        assertTrue(e.medico().listarImagenes(e.id).isEmpty());
    }

    @Test
    void J01_referenciaOpacaYAutorizada() throws IOException {
        var e = new Entorno();
        for (String referencia : List.of("", "../imagen", "https://hospital.example", "x".repeat(129))) {
            error(ENTRADA_INVALIDA, () -> e.incorporar(referencia));
        }
        e.registrar("ajena", "reservada", INSTANCIA, dicom(INSTANCIA));
        assertEquals(error(ACCESO_DENEGADO, () -> e.incorporar("ausente")).getMessage(),
                error(ACCESO_DENEGADO, () -> e.incorporar("reservada")).getMessage());
        assertEquals(0, e.llamadas.get());
        e.registrar("a", INSTANCIA, dicom(INSTANCIA));
        e.registrar("x".repeat(128), INSTANCIA, dicom(INSTANCIA));
        assertEquals(e.incorporar("a"), e.incorporar("x".repeat(128)));
    }

    @Test
    void K02_K03_duplicadosEIdentidadPorPrueba() throws IOException {
        var e = new Entorno();
        var p2 = e.otraPrueba("C2", "S2", "H2");
        byte[] bytes = dicom(INSTANCIA);
        e.registrar("uno", INSTANCIA, bytes);
        e.registrar("alias", INSTANCIA, bytes);
        e.registrar("distinto", INSTANCIA, escribir(datos(INSTANCIA, 2, 2), UID.ExplicitVRLittleEndian));
        e.registrar(p2.getIdPrueba(), "otra", INSTANCIA, bytes);
        var imagen = e.incorporar("uno");
        assertEquals(imagen, e.incorporar("uno"));
        assertEquals(1, e.llamadas.get());
        assertEquals(imagen, e.incorporar("alias"));
        error(CONFLICTO, () -> e.incorporar("distinto"));
        error(ACCESO_DENEGADO, () -> e.medico().incorporarImagen(p2.getIdPrueba(), new DatosIncorporacionImagenDto("otra")));
        assertEquals(List.of(imagen), e.medico().listarImagenes(e.id));
        assertTrue(e.medico().listarImagenes(p2.getIdPrueba()).isEmpty());
    }

    @ParameterizedTest(name = "I02 tamaño {0}")
    @ValueSource(ints = {8388606, 8388608, 8388609})
    void limitaLecturaCompleta(int longitud) throws IOException {
        var e = new Entorno();
        int max = RepositorioImagenesMedicas.MAX_BYTES_OBJETO;
        e.registrar("objeto", INSTANCIA, longitud <= max ? dicomTamano(INSTANCIA, longitud) : new byte[longitud]);
        if (longitud > max) {
            error(LIMITE_SUPERADO, () -> e.incorporar("objeto"));
            assertTrue(e.medico().listarImagenes(e.id).isEmpty());
        } else {
            assertEquals(longitud, e.incorporar("objeto").tamanoBytes());
        }
    }

    @Test
    void I04_limitaImagenesYAliasesSinCobrarDosVeces() throws IOException {
        var e = new Entorno();
        for (int i = 0; i < 17; i++) {
            String uid = "2.25." + (200 + i);
            e.registrar("imagen" + i, uid, dicom(uid));
        }
        for (int i = 0; i < 16; i++) {
            e.incorporar("imagen" + i);
        }
        error(LIMITE_SUPERADO, () -> e.incorporar("imagen16"));
        for (int i = 0; i < 17; i++) {
            e.registrar("alias" + i, "2.25.200", dicom("2.25.200"));
        }
        for (int i = 0; i < 16; i++) {
            assertEquals(e.incorporar("imagen0"), e.incorporar("alias" + i));
        }
        error(LIMITE_SUPERADO, () -> e.incorporar("alias16"));
        assertEquals(16, e.medico().listarImagenes(e.id).size());
        assertEquals(e.incorporar("imagen0"), e.incorporar("alias0"));
    }

    @ParameterizedTest(name = "I03/M03 diferencia bajo límite {0} bytes")
    @ValueSource(ints = {0, 2})
    void cuotaExactaConDosAltasConcurrentes(int diferencia) throws Exception {
        var e = new Entorno();
        int max = RepositorioImagenesMedicas.MAX_BYTES_OBJETO;
        int resto = 1024;
        int candidato = resto - diferencia;
        for (int i = 0; i < 8; i++) {
            String uid = "2.25." + (400 + i);
            String ref = "base" + i;
            e.registrar(ref, uid, dicomTamano(uid, i == 7 ? max - resto : max));
            e.incorporar(ref);
            e.contenido.remove(ref);
        }
        e.registrar("excede", "2.25.411", dicomTamano("2.25.411", resto + 2));
        error(LIMITE_SUPERADO, () -> e.incorporar("excede"));
        e.registrar("exacta", "2.25.412", dicomTamano("2.25.412", candidato));
        e.registrar("alternativa", "2.25.413", dicomTamano("2.25.413", candidato));
        var entraron = new CountDownLatch(2);
        e.origen = ref -> {
            entraron.countDown();
            esperar(entraron);
            return new ByteArrayInputStream(e.contenido.get(ref));
        };
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var uno = executor.submit(() -> e.incorporar("exacta"));
            var dos = executor.submit(() -> e.incorporar("alternativa"));
            int superaron = 0;
            for (var resultado : List.of(uno, dos)) {
                try {
                    assertEquals(candidato, resultado.get(3, TimeUnit.SECONDS).tamanoBytes());
                } catch (java.util.concurrent.ExecutionException fallo) {
                    assertEquals(LIMITE_SUPERADO,
                            assertInstanceOf(ErrorInformesImagenes.class, fallo.getCause()).codigo());
                    superaron++;
                }
            }
            assertEquals(1, superaron);
        }
        assertEquals(64L * 1024 * 1024 - diferencia, e.medico().listarImagenes(e.id).stream()
                .mapToLong(ImagenMedicaDto::tamanoBytes).sum());
    }

    @ParameterizedTest(name = "L01 plazo {0} ns")
    @ValueSource(longs = {4999999999L, 5000000000L, 5000000001L})
    void compruebaPlazoDeLecturaYCierraFlujo(long nanos) throws IOException {
        var e = new Entorno();
        e.registrar("imagen", INSTANCIA, dicom(INSTANCIA));
        var cierres = new AtomicInteger();
        e.origen = ref -> new ByteArrayInputStream(e.contenido.get(ref)) {
            @Override public synchronized int read(byte[] destino, int inicio, int longitud) {
                int resultado = super.read(destino, inicio, longitud);
                e.nanosOrigen.set(nanos);
                return resultado;
            }

            @Override public void close() {
                cierres.incrementAndGet();
            }
        };
        if (nanos >= 5000000000L) {
            error(ORIGEN_NO_DISPONIBLE, () -> e.incorporar("imagen"));
            assertTrue(e.medico().listarImagenes(e.id).isEmpty());
        } else {
            assertNotNull(e.incorporar("imagen"));
        }
        assertEquals(1, cierres.get());
    }

    @Test
    void L01_L03_erroresExternosYPersistenciaSinPublicacion() throws IOException {
        var e = new Entorno();
        e.registrar("imagen", INSTANCIA, dicom(INSTANCIA));
        e.origen = ref -> { throw new IOException("detalle que no debe filtrarse"); };
        error(ORIGEN_NO_DISPONIBLE, () -> e.incorporar("imagen"));
        assertTrue(e.medico().listarImagenes(e.id).isEmpty());
        var cierres = new AtomicInteger();
        e.origen = ref -> new InputStream() {
            @Override public int read() throws IOException { throw new IOException("lectura interrumpida"); }
            @Override public void close() { cierres.incrementAndGet(); }
        };
        error(ORIGEN_NO_DISPONIBLE, () -> e.incorporar("imagen"));
        assertEquals(1, cierres.get());
        e.origen = ref -> new ByteArrayInputStream(e.contenido.get(ref));
        e.configurar(new RepositorioInformesMedicos(), new RepositorioImagenesMedicas() {
            @Override protected void antesDePublicar() { throw new IllegalStateException("fallo inyectado"); }
        });
        error(FALLO_PERSISTENCIA, () -> e.incorporar("imagen"));
        assertTrue(e.medico().listarImagenes(e.id).isEmpty());
    }

    @Test
    void L03_falloDeAliasYLecturaConservanImagenPublicada() throws IOException {
        var e = new Entorno();
        e.registrar("imagen", INSTANCIA, dicom(INSTANCIA));
        e.registrar("alias", INSTANCIA, dicom(INSTANCIA));
        var fallo = new java.util.concurrent.atomic.AtomicBoolean();
        e.configurar(new RepositorioInformesMedicos(), new RepositorioImagenesMedicas() {
            @Override protected void antesDePublicar() {
                if (fallo.get()) {
                    throw new IllegalStateException("fallo de publicación");
                }
            }

            @Override public synchronized Optional<es.uclm.esi.iso2.modelo.ImagenMedica> buscar(
                    String idPrueba, String idImagen) {
                if (fallo.get()) {
                    throw new IllegalStateException("fallo de lectura");
                }
                return super.buscar(idPrueba, idImagen);
            }
        });
        var original = e.incorporar("imagen");
        fallo.set(true);
        error(FALLO_PERSISTENCIA, () -> e.incorporar("alias"));
        assertEquals(2, e.llamadas.get());
        error(FALLO_PERSISTENCIA, () -> e.medico().obtenerImagen(e.id, original.idImagen()));
        assertEquals(2, e.llamadas.get());
        assertEquals(List.of(original), e.medico().listarImagenes(e.id));
        fallo.set(false);
        assertEquals(original, e.incorporar("alias"));
        assertEquals(3, e.llamadas.get());
    }

    @ParameterizedTest(name = "M01 informe concurrente equivalente={0}")
    @ValueSource(booleans = {true, false})
    void informesConcurrentes(boolean equivalente) throws Exception {
        var e = new Entorno();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var salida = new CountDownLatch(1);
            var primero = executor.submit(() -> {
                esperar(salida);
                return e.medico().crearInforme(e.id, INFORME);
            });
            var segundo = executor.submit(() -> {
                esperar(salida);
                var datos = equivalente ? INFORME : new DatosInformeMedicoDto("Otro", "Texto");
                return e.medico().crearInforme(e.id, datos);
            });
            salida.countDown();
            var resultados = List.of(primero, segundo);
            var ids = new HashSet<String>();
            int conflictos = 0;
            for (var resultado : resultados) {
                try {
                    ids.add(resultado.get(3, TimeUnit.SECONDS).idInforme());
                } catch (java.util.concurrent.ExecutionException fallo) {
                    assertEquals(CONFLICTO, assertInstanceOf(ErrorInformesImagenes.class, fallo.getCause()).codigo());
                    conflictos++;
                }
            }
            assertEquals(1, ids.size());
            assertEquals(equivalente ? 0 : 1, conflictos);
            assertTrue(e.medico().consultarPruebas().getFirst().informeDisponible());
        }
    }

    @ParameterizedTest(name = "I05/M02/M04 altas simultáneas equivalentes={0}")
    @ValueSource(booleans = {true, false})
    void incorporaSimultaneamenteSinBloquearConsultas(boolean equivalente) throws Exception {
        var e = new Entorno();
        byte[] objeto = dicom(INSTANCIA);
        byte[] otro = equivalente ? objeto : escribir(datos(INSTANCIA, 2, 2), UID.ExplicitVRLittleEndian);
        e.registrar("imagen", INSTANCIA, objeto);
        e.registrar("tercero", INSTANCIA, objeto);
        var entraron = new CountDownLatch(2);
        var liberar = new CountDownLatch(1);
        var llamadas = new AtomicInteger();
        e.origen = ref -> {
            int turno = llamadas.incrementAndGet();
            entraron.countDown();
            esperar(liberar);
            return new ByteArrayInputStream(turno == 1 ? objeto : otro);
        };
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var uno = executor.submit(() -> e.incorporar("imagen"));
            var dos = executor.submit(() -> e.incorporar("imagen"));
            try {
                esperar(entraron);
                var consulta = executor.submit(() -> e.medico().consultarPruebas());
                assertEquals(1, consulta.get(2, TimeUnit.SECONDS).size());
                assertEquals(1, e.cu10.realizaciones.listarRealizaciones().size());
                assertTrue(e.medico().listarImagenes(e.id).isEmpty());
                error(LIMITE_SUPERADO, () -> e.incorporar("tercero"));
                assertEquals(2, llamadas.get());
            } finally {
                liberar.countDown();
            }
            int conflictos = 0;
            for (var resultado : List.of(uno, dos)) {
                try {
                    assertNotNull(resultado.get(3, TimeUnit.SECONDS));
                } catch (java.util.concurrent.ExecutionException fallo) {
                    assertEquals(CONFLICTO, assertInstanceOf(ErrorInformesImagenes.class, fallo.getCause()).codigo());
                    conflictos++;
                }
            }
            assertEquals(equivalente ? 0 : 1, conflictos);
            assertEquals(1, e.medico().listarImagenes(e.id).size());
        }
    }

    @ParameterizedTest(name = "N01 segunda admisión {0}")
    @ValueSource(strings = {"revocar", "expirar", "cambiar"})
    void readmiteDespuesDelProveedor(String evento) throws Exception {
        var e = new Entorno();
        e.registrar("imagen", INSTANCIA, dicom(INSTANCIA));
        var cambio = new java.util.concurrent.atomic.AtomicBoolean();
        var espera = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        e.origen = ref -> {
            espera.countDown();
            esperar(liberar);
            return new ByteArrayInputStream(e.contenido.get(ref));
        };
        var actor = new GestionInformesImagenesAdaptador(e.servicio, e.sesiones, dni ->
                cambio.get() ? Optional.of(OTRO_MEDICO) : e.directorio.resolverIdMedicoAutorizado(dni), e.sesion);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futuro = executor.submit(() -> error(ACCESO_DENEGADO,
                    () -> actor.incorporarImagen(e.id, new DatosIncorporacionImagenDto("imagen"))));
            try {
                esperar(espera);
                switch (evento) {
                    case "revocar" -> e.sesiones.cerrarSesion(e.sesion);
                    case "expirar" -> e.cu10.nanos.addAndGet(INACTIVIDAD.toNanos());
                    default -> cambio.set(true);
                }
            } finally {
                liberar.countDown();
            }
            assertNotNull(futuro.get(3, TimeUnit.SECONDS));
        }
        var vigente = e.actor(referencia(e.sesiones, DNI_OTRO_MEDICO));
        assertTrue(vigente.listarImagenes(e.id).isEmpty());
    }

    @Test
    void N02_revocacionTrasAdmisionSoloAfectaLlamadasPosteriores() throws IOException {
        var e = new Entorno();
        e.registrar("imagen", INSTANCIA, dicom(INSTANCIA));
        e.configurar(new RepositorioInformesMedicos(), new RepositorioImagenesMedicas() {
            @Override protected void antesDePublicar() {
                e.sesiones.cerrarSesion(e.sesion);
            }
        });
        assertNotNull(e.incorporar("imagen"));
        error(ACCESO_DENEGADO, () -> e.medico().listarImagenes(e.id));
        assertEquals(1, e.actor(e.solicitante).listarImagenes(e.id).size());
    }

    @Test
    void O01_flujoRealCu00Cu06Cu10Cu09() {
        var e = new Entorno();
        var entorno = ComposicionCitasAdministrativas.enMemoriaConInformesImagenes(e.sesiones, e.directorio,
                EntornoCu10::tipo, Clock.fixed(INSTANTE, MADRID), e.catalogo, e::abrir);
        var admin = entorno.administrativa();
        admin.pacientes().darAltaPaciente(PACIENTE,
                new DatosPacienteDto("Nombre", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "cu09@example.test"));
        var solicitante = entorno.solicitudes(e.solicitante).solicitarPruebaDiagnostica(
                new DatosSolicitudPruebaDto(PACIENTE, TIPO, "Indicación", "Justificación", PrioridadDto.ORDINARIO));
        var hueco = admin.agendas().habilitarHuecoAgenda(MEDICO, FECHA.toLocalDate(),
                FECHA.toLocalTime(), FECHA.toLocalTime().plusMinutes(15));
        var cita = admin.citas().asignarCita(solicitante.idSolicitud(), hueco.idHueco());
        var registro = entorno.realizacionPruebas(e.sesion).registrarRealizacion(
                new DatosRealizacionPruebaDto(cita.idCita(), hueco.idHueco(), FECHA, null));
        var realizacion = entorno.informesImagenes(e.sesion);
        var consulta = entorno.informesImagenes(e.solicitante);
        assertEquals(registro.idPrueba(), realizacion.consultarPruebas().getFirst().idPrueba());
        assertFalse(consulta.consultarPruebas().getFirst().puedeCrear());
        var informe = realizacion.crearInforme(registro.idPrueba(), INFORME);
        assertEquals(informe, consulta.consultarInforme(registro.idPrueba()).orElseThrow());
        assertTrue(consulta.consultarPruebas().getFirst().informeDisponible());
    }

    private static void esperar(CountDownLatch barrera) {
        try {
            assertTrue(barrera.await(3, TimeUnit.SECONDS), "No se alcanzó la barrera");
        } catch (InterruptedException fallo) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(fallo);
        }
    }
}

package es.uclm.esi.iso2.integracion.cu16;

import static es.uclm.esi.iso2.contratos.EstadoModificacion.CAMBIO_APLICADO;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU16_GENERAR_INFORMES;
import static es.uclm.esi.iso2.contratos.PrioridadDto.ORDINARIO;
import static es.uclm.esi.iso2.contratos.PrioridadDto.PREFERENTE;
import static es.uclm.esi.iso2.contratos.PrioridadDto.URGENTE;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.ABRIR;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.DENEGADO;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.ERROR;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.FILTRO;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.MEDICO_AGENDA;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.abrir;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.edt;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.semilla;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.ResumenCancelacionesDto;
import es.uclm.esi.iso2.contratos.ResumenOcupacionAgendaDto;
import es.uclm.esi.iso2.contratos.ResumenTiemposEsperaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.Cliente;
import es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.Estado;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ComposicionSeguridad;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteService;
import es.uclm.esi.iso2.servicio.OperacionesCitas;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos;

@Timeout(25)
class Cu16InformesOperativosSwingIntegracionTest {
    private static final String ACTUALIZAR = "Actualizar";
    private static final String DETALLE_REPOSITORIO = "Fallo de prueba al leer los huecos";
    private static final List<List<List<Object>>> SIN_FILAS = List.of(List.of(), List.of(), List.of());
    private static final InformeOperativoDto HUECO_LIBRE =
            informe(List.of(new DetalleOcupacionMedicoDto(MEDICO_AGENDA, 1, 0, 0)), List.of(), List.of());
    private static final Estado UN_HUECO = new Estado(
            List.of(List.of(List.of(MEDICO_AGENDA, 1L, 0L, 0L)), List.of(), List.of()),
            List.of(false, true, true), " ", true);

    @Test
    @DisplayName("CPC53 — tres bloques del servidor y ceros en Swing")
    void presentaLosTresBloquesRealesYConservaLosCeros() throws Exception {
        var entorno = new EntornoInformesCu16();
        entorno.prepararTresBloques();
        var ui = entorno.cliente.montar();
        ui.iniciar(ADMINISTRATIVO);

        assertTrue(ui.opcionVisible());
        ui.consultar(ABRIR, " ", true);

        comprobarConsulta(entorno.cliente, informe(
                List.of(new DetalleOcupacionMedicoDto(MEDICO_AGENDA, 1, 1, 1),
                        new DetalleOcupacionMedicoDto("MED-002", 0, 1, 0)),
                List.of(new DetalleEsperaPrioridadDto(URGENTE, 2, 2, 2, 1),
                        new DetalleEsperaPrioridadDto(PREFERENTE, 1, 1, 1, 0),
                        new DetalleEsperaPrioridadDto(ORDINARIO, 1, 1, 0, 0)),
                List.of(new DetalleCancelacionTipoPruebaDto("RADIOGRAFIA", 1))));
        assertEquals(new Estado(List.of(
                List.of(List.of(MEDICO_AGENDA, 1L, 1L, 1L), List.of("MED-002", 0L, 1L, 0L)),
                List.of(List.of(URGENTE, 2L, 2L, 2L, 1L), List.of(PREFERENTE, 1L, 1L, 1L, 0L),
                        List.of(ORDINARIO, 1L, 1L, 0L, 0L)),
                List.of(List.of("RADIOGRAFIA", 1L))), List.of(false, false, false), " ", true), ui.estado());
        assertTrue(ui.actualizoTresTablasEnEdt());
        assertEquals(List.of(entorno.cliente.emitida.get().referencia()), List.copyOf(entorno.cliente.vinculos));
        assertTrue(entorno.cliente.consultas.isEmpty());
    }

    @ParameterizedTest(name = "CPC54 — con solicitud pendiente: {0}")
    @ValueSource(booleans = {false, true})
    void distingueLasListasVaciasDelInformeReal(boolean pendiente) throws Exception {
        var entorno = new EntornoInformesCu16();
        if (pendiente) {
            entorno.prepararSolicitudPendiente();
        }
        var ui = entorno.cliente.montar();
        ui.iniciar(ADMINISTRATIVO);

        ui.consultar(ABRIR, " ", true);

        var esperas = pendiente ? List.of(new DetalleEsperaPrioridadDto(ORDINARIO, 1, 1, 0, 0))
                : List.<DetalleEsperaPrioridadDto>of();
        comprobarConsulta(entorno.cliente, informe(List.of(), esperas, List.of()));
        var filas = pendiente ? List.<List<List<Object>>>of(
                List.of(), List.of(List.of(ORDINARIO, 1L, 1L, 0L, 0L)), List.of()) : SIN_FILAS;
        assertEquals(new Estado(filas, List.of(true, !pendiente, true), " ", true), ui.estado());
        assertTrue(ui.actualizoTresTablasEnEdt());
    }

    @Test
    @DisplayName("CPC55 — retirada del permiso real")
    void muestraLaDenegacionRealAlRetirarElPermiso() throws Exception {
        var entorno = new EntornoInformesCu16();
        entorno.prepararTresBloques();
        var ui = entorno.cliente.montar();
        ui.iniciar(ADMINISTRATIVO);
        ui.consultar(ABRIR, " ", true);
        assertNull(entorno.cliente.siguienteConsulta().fallo());
        assertTrue(ui.estado().filas().stream().noneMatch(List::isEmpty));
        var referenciaAdmin = abrir(entorno.servidor.sesiones(), ADMINISTRADOR).referencia();
        var roles = entorno.servidor.rolesPermisos(referenciaAdmin);
        var perfil = roles.consultarPermisosRol(ADMINISTRATIVO);

        var retirada = roles.retirarPermiso(ADMINISTRATIVO, CU16_GENERAR_INFORMES, perfil.revision());
        assertEquals(CAMBIO_APLICADO, retirada.estado());
        assertFalse(retirada.perfil().permisos().contains(CU16_GENERAR_INFORMES));
        ui.consultar(ACTUALIZAR, DENEGADO, false);

        var consulta = entorno.cliente.siguienteConsulta();
        assertEquals(entorno.cliente.emitida.get().referencia(), consulta.referencia());
        assertEquals(FILTRO, consulta.filtro());
        assertFalse(consulta.enEdt());
        assertInstanceOf(SecurityException.class, consulta.fallo());
        assertNull(consulta.resultado());
        assertEquals(sinResultado(DENEGADO, false), ui.estado());
        assertTrue(ui.actualizoTresTablasEnEdt());
        entorno.servidor.sesiones().cerrarSesion(referenciaAdmin);
    }

    @Test
    @DisplayName("CPC56 — fallo técnico de lectura y reintento real")
    void permiteReintentarTrasUnFalloDelRepositorio() throws Exception {
        var agendas = new AgendasConFalloDeLectura();
        var operaciones = new OperacionesCitas(new RepositorioCitas(),
                new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "ECO"::equals), agendas);
        var servidor = ComposicionSeguridad.ensamblarConInformesOperativos(new ProveedorSSOMock(), semilla(),
                new GestionCitasPacienteService(operaciones),
                new ServicioInformesOperativos(operaciones, new RepositorioPruebasRealizadas()),
                (composicion, sesiones) -> composicion);
        new GestionAgendasMedicosImpl(agendas).habilitarHuecoAgenda(
                MEDICO_AGENDA, LocalDate.of(2030, 4, 16), LocalTime.of(8, 0), LocalTime.of(8, 15));
        var cliente = new Cliente(servidor.sesiones(), servidor::informesOperativos);
        var ui = cliente.montar();
        ui.iniciar(ADMINISTRATIVO);

        ui.consultar(ABRIR, ERROR, true);

        var fallo = cliente.siguienteConsulta();
        assertEquals(FILTRO, fallo.filtro());
        assertFalse(fallo.enEdt());
        assertEquals(DETALLE_REPOSITORIO, assertInstanceOf(IllegalStateException.class, fallo.fallo()).getMessage());
        assertNull(fallo.resultado());
        assertEquals(sinResultado(ERROR, true), ui.estado());

        ui.consultar(ACTUALIZAR, " ", true);

        comprobarConsulta(cliente, HUECO_LIBRE);
        assertEquals(UN_HUECO, ui.estado());
        assertTrue(ui.actualizoTresTablasEnEdt());
    }

    @ParameterizedTest(name = "CPC57 — rol excluido: {0}")
    @EnumSource(value = Rol.class, names = "ADMINISTRATIVO", mode = EnumSource.Mode.EXCLUDE)
    void deniegaLaRutaRealYLaEntradaDesdeOtrosRoles(Rol rol) throws Exception {
        var entorno = new EntornoInformesCu16();
        var ui = entorno.cliente.montar();
        ui.iniciar(rol);

        assertFalse(ui.opcionVisible());
        ui.intentarEntradaOculta();
        var referencia = entorno.cliente.emitida.get().referencia();

        assertFalse(ui.informeVisible());
        assertTrue(edt(() -> ui.areaVisible(rol)));
        assertTrue(entorno.cliente.vinculos.isEmpty());
        assertTrue(entorno.cliente.consultas.isEmpty());
        assertThrows(SecurityException.class, () -> entorno.servidor.informesOperativos(referencia).generarInforme(FILTRO));
    }

    @Test
    @DisplayName("CPC58 — volver, cerrar sesión y reentrar con otra referencia")
    void vuelveYRevocaLaFachadaAlCerrarSesion() throws Exception {
        var entorno = new EntornoInformesCu16();
        entorno.prepararHuecoLibre();
        var ui = entorno.cliente.montar();
        ui.iniciar(ADMINISTRATIVO);
        var primera = entorno.cliente.emitida.get().referencia();
        var fachadaAnterior = entorno.servidor.informesOperativos(primera);
        ui.consultar(ABRIR, " ", true);
        comprobarConsulta(entorno.cliente, HUECO_LIBRE);

        ui.pulsar("Volver");
        assertTrue(edt(() -> ui.areaVisible(ADMINISTRATIVO)));
        assertFalse(ui.informeVisible());
        assertEquals(sinResultado(" ", false), ui.estado());
        assertTrue(entorno.cliente.cierres.isEmpty());
        ui.consultar(ABRIR, " ", true);
        comprobarConsulta(entorno.cliente, HUECO_LIBRE);
        assertEquals(List.of(primera), List.copyOf(entorno.cliente.vinculos));

        ui.pulsar("Cerrar sesión");
        ui.esperarInicioHabilitado();
        assertFalse(ui.opcionVisible());
        assertFalse(ui.informeVisible());
        assertEquals(sinResultado(" ", false), ui.estado());
        assertEquals(primera, entorno.cliente.cierres.poll(5, TimeUnit.SECONDS));
        assertThrows(SecurityException.class, () -> fachadaAnterior.generarInforme(FILTRO));

        ui.iniciar(ADMINISTRATIVO);
        var segunda = entorno.cliente.emitida.get().referencia();
        assertNotEquals(primera, segunda);
        ui.consultar(ABRIR, " ", true);
        comprobarConsulta(entorno.cliente, HUECO_LIBRE);
        assertEquals(UN_HUECO, ui.estado());
        assertEquals(List.of(primera, segunda), List.copyOf(entorno.cliente.vinculos));
        assertTrue(entorno.cliente.cierres.isEmpty());
        assertTrue(entorno.cliente.consultas.isEmpty());
        assertTrue(ui.actualizoTresTablasEnEdt());
    }

    private static void comprobarConsulta(Cliente cliente, InformeOperativoDto esperado) throws InterruptedException {
        var consulta = cliente.siguienteConsulta();
        assertNull(consulta.fallo());
        assertEquals(cliente.emitida.get().referencia(), consulta.referencia());
        assertEquals(FILTRO, consulta.filtro());
        assertFalse(consulta.enEdt());
        assertEquals(esperado, consulta.resultado());
    }

    private static InformeOperativoDto informe(List<DetalleOcupacionMedicoDto> ocupacion,
            List<DetalleEsperaPrioridadDto> espera, List<DetalleCancelacionTipoPruebaDto> cancelaciones) {
        return new InformeOperativoDto(new ResumenOcupacionAgendaDto(ocupacion), new ResumenTiemposEsperaDto(espera),
                new ResumenCancelacionesDto(cancelaciones));
    }

    private static Estado sinResultado(String mensaje, boolean actualizar) {
        return new Estado(SIN_FILAS, List.of(false, false, false), mensaje, actualizar);
    }

    private static final class AgendasConFalloDeLectura extends RepositorioAgendasMedicos {
        private final AtomicBoolean fallar = new AtomicBoolean(true);

        @Override
        public synchronized List<HuecoAgenda> listarHuecos() {
            if (fallar.getAndSet(false)) {
                throw new IllegalStateException(DETALLE_REPOSITORIO);
            }
            return super.listarHuecos();
        }
    }
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.EstadoModificacion.CAMBIO_APLICADO;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU16_GENERAR_INFORMES;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.servicio.SesionesCu16Prueba.abrir;
import static es.uclm.esi.iso2.servicio.SesionesCu16Prueba.semilla;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.persistencia.LecturasCu16Observadas;

class GestionInformesOperativosCu16SeguridadTest {
    private static final FiltroInformeOperativoDto FILTRO = new FiltroInformeOperativoDto();
    private static final List<String> UNA_CONSULTA = List.of("agendas", "citas", "solicitudes", "realizaciones");
    private final LecturasCu16Observadas repositorios = new LecturasCu16Observadas();
    private final OperacionesCitas operaciones =
            new OperacionesCitas(repositorios.citas, repositorios.solicitudes, repositorios.agendas);
    private final GestionCitasPacienteService citasPaciente = new GestionCitasPacienteService(operaciones);
    private final ProveedorSSOMock sso = new ProveedorSSOMock();
    private final ComposicionSeguridad seguridad = ComposicionSeguridad.ensamblarConInformesOperativos(
            sso, semilla(), citasPaciente, new ServicioInformesOperativos(operaciones, repositorios.realizaciones),
            (composicion, sesiones) -> composicion);

    @Test
    void cp01AdmiteAdministrativoConPermiso() {
        // Preparar
        var referencia = abrir(seguridad.sesiones(), ADMINISTRATIVO);
        var fachada = seguridad.informesOperativos(referencia);

        // Ejecutar
        var informe = fachada.generarInforme(FILTRO);

        // Comprobar
        assertTrue(informe.ocupacion().porMedico().isEmpty());
        assertEquals(UNA_CONSULTA, repositorios.lecturas());
    }

    @Test
    void cp02ReevaluaPermisoAlRetirarYConceder() {
        // Preparar
        var roles = seguridad.rolesPermisos(abrir(seguridad.sesiones(), ADMINISTRADOR));
        var entrada = roles.consultarCatalogoPermisos().stream()
                .filter(permiso -> permiso.permiso() == CU16_GENERAR_INFORMES).findFirst().orElseThrow();
        assertEquals(Set.of(ADMINISTRATIVO), entrada.rolesElegibles());
        assertTrue(entrada.aplicado());
        var perfilInicial = roles.consultarPermisosRol(ADMINISTRATIVO);
        var fachadaInicial = seguridad.informesOperativos(abrir(seguridad.sesiones(), ADMINISTRATIVO));

        // Ejecutar y comprobar
        var retirada = roles.retirarPermiso(ADMINISTRATIVO, CU16_GENERAR_INFORMES, perfilInicial.revision());
        assertEquals(CAMBIO_APLICADO, retirada.estado());
        assertFalse(retirada.perfil().permisos().contains(CU16_GENERAR_INFORMES));
        assertThrows(SecurityException.class, () -> fachadaInicial.generarInforme(FILTRO));
        var fachadaSinPermiso = seguridad.informesOperativos(abrir(seguridad.sesiones(), ADMINISTRATIVO));
        assertThrows(SecurityException.class, () -> fachadaSinPermiso.generarInforme(FILTRO));
        assertTrue(repositorios.lecturas().isEmpty());

        var concesion = roles.concederPermiso(ADMINISTRATIVO, CU16_GENERAR_INFORMES, retirada.perfil().revision());
        assertEquals(CAMBIO_APLICADO, concesion.estado());
        assertTrue(concesion.perfil().permisos().contains(CU16_GENERAR_INFORMES));
        var fachadaConPermiso = seguridad.informesOperativos(abrir(seguridad.sesiones(), ADMINISTRATIVO));
        fachadaConPermiso.generarInforme(FILTRO);
        assertEquals(UNA_CONSULTA, repositorios.lecturas());
    }

    @ParameterizedTest(name = "CP-03 {0}")
    @EnumSource(value = Rol.class, names = "ADMINISTRATIVO", mode = EnumSource.Mode.EXCLUDE)
    void cp03DeniegaOtrosRoles(Rol rol) {
        // Preparar
        var fachada = seguridad.informesOperativos(abrir(seguridad.sesiones(), rol));

        // Ejecutar y comprobar
        assertThrows(SecurityException.class, () -> fachada.generarInforme(FILTRO));
        assertTrue(repositorios.lecturas().isEmpty());
    }

    @Test
    void cp04DeniegaSesionCerradaAunqueLaFachadaYaExistiera() {
        // Preparar
        var referencia = abrir(seguridad.sesiones(), ADMINISTRATIVO);
        var fachada = seguridad.informesOperativos(referencia);
        seguridad.sesiones().cerrarSesion(referencia);

        // Ejecutar y comprobar
        assertThrows(SecurityException.class, () -> fachada.generarInforme(FILTRO));
        assertTrue(repositorios.lecturas().isEmpty());
    }

    @ParameterizedTest(name = "CP-04 referencia inválida {0}")
    @NullAndEmptySource
    @ValueSource(strings = "referencia-desconocida")
    void cp04DeniegaReferenciasInvalidas(String referencia) {
        // Preparar
        var fachada = seguridad.informesOperativos(referencia);

        // Ejecutar y comprobar
        assertThrows(SecurityException.class, () -> fachada.generarInforme(FILTRO));
        assertTrue(repositorios.lecturas().isEmpty());
    }

    @ParameterizedTest(name = "CP-13 sesión válida={0}, filtro presente={1}")
    @CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void cp13FiltroYSesion(boolean sesionValida, boolean filtroPresente) {
        // Preparar
        String referencia = sesionValida ? abrir(seguridad.sesiones(), ADMINISTRATIVO) : "referencia-desconocida";
        var fachada = seguridad.informesOperativos(referencia);
        var filtro = filtroPresente ? FILTRO : null;

        // Ejecutar y comprobar
        if (!filtroPresente) {
            assertThrows(NullPointerException.class, () -> fachada.generarInforme(filtro));
            assertTrue(repositorios.lecturas().isEmpty());
        } else if (!sesionValida) {
            assertThrows(SecurityException.class, () -> fachada.generarInforme(filtro));
            assertTrue(repositorios.lecturas().isEmpty());
        } else {
            fachada.generarInforme(filtro);
            assertEquals(UNA_CONSULTA, repositorios.lecturas());
        }
    }

    @Test
    void regresionMontajeHistoricoSinCu16() {
        // Preparar
        var historico = ComposicionSeguridad.enMemoria(sso, semilla(), citasPaciente);
        var referencia = abrir(historico.sesiones(), ADMINISTRATIVO);
        var roles = historico.rolesPermisos(abrir(historico.sesiones(), ADMINISTRADOR));

        // Ejecutar
        var perfil = roles.consultarPermisosRol(ADMINISTRATIVO);
        var catalogo = roles.consultarCatalogoPermisos();

        // Comprobar
        assertThrows(IllegalStateException.class, () -> historico.informesOperativos(referencia));
        assertFalse(perfil.permisos().contains(CU16_GENERAR_INFORMES));
        assertFalse(catalogo.stream().anyMatch(permiso -> permiso.permiso() == CU16_GENERAR_INFORMES));
        assertTrue(repositorios.lecturas().isEmpty());
    }
}

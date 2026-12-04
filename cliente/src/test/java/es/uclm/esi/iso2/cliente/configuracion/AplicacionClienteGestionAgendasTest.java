
package es.uclm.esi.iso2.cliente.configuracion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;

import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.Rol;

class AplicacionClienteGestionAgendasTest {

    private AutenticacionSSO autenticacion;
    private GestionAgendas gestionAgendas;
    private GestionPacientes gestionPacientes;
    private GestionParametrosSistema gestionParametros;
    private SolicitudPruebaDiagnostica solicitudes;
    private GestionIntegraciones gestionIntegraciones;

    @BeforeEach
    void preparar() {

        autenticacion =
                dependencia(AutenticacionSSO.class);

        gestionAgendas =
                dependencia(GestionAgendas.class);

        gestionPacientes =
                dependencia(GestionPacientes.class);

        gestionParametros =
                dependencia(GestionParametrosSistema.class);

        solicitudes =
                dependencia(SolicitudPruebaDiagnostica.class);

        gestionIntegraciones =
                dependencia(GestionIntegraciones.class);
    }

    // ==================================================
    // CPF01: COMPOSICIÓN CU00 Y CU14
    // ==================================================

    @Test
    void cpf01ComponeAutenticacionYGestionAgendas()
            throws Exception {

        enEdt(() -> {

            AplicacionCliente aplicacion =
                    AplicacionCliente.conGestionAgendas(
                            autenticacion,
                            gestionAgendas);

            NavegadorAplicacion navegador =
                    aplicacion.crearNavegador();

            assertNotNull(navegador);

            assertNotNull(navegador.getPanelPrincipal());

            assertEquals(1, buscarComponentes(
                    navegador.getPanelPrincipal(),
                    VistaInicioSesion.class).size());

            assertEquals(1, buscarComponentes(
                    navegador.getPanelPrincipal(),
                    VistaGestionAgendas.class).size());

            assertEquals(1L,
                    contarBotones(
                            navegador,
                            "Gestionar agendas"));

            VistaInicioSesion inicio =
                    buscarComponentes(
                            navegador.getPanelPrincipal(),
                            VistaInicioSesion.class).get(0);

            assertTrue(inicio.isVisible());

            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRATIVO);

            JButton botonAgendas = buscarBoton(
                    navegador, "Gestionar agendas");

            botonAgendas.doClick(0);

            // Mostrar el área administrativa directamente
            // no equivale a disponer de una sesión válida.

            VistaGestionAgendas vista =
                    buscarComponentes(
                            navegador.getPanelPrincipal(),
                            VistaGestionAgendas.class).get(0);

            assertFalse(visibleEnNavegador(
                    navegador, vista));
        });
    }

    // ==================================================
    // CPF02: COMPOSICIÓN DE LOS SEIS CASOS DE USO
    // ==================================================

    @Test
    void cpf02ComponeTodosLosCasosDeUso()
            throws Exception {

        enEdt(() -> {

            AplicacionCliente aplicacion =
                    AplicacionCliente.conGestionAgendas(
                            autenticacion,
                            gestionPacientes,
                            gestionParametros,
                            solicitudes,
                            gestionIntegraciones,
                            gestionAgendas);

            NavegadorAplicacion navegador =
                    aplicacion.crearNavegador();

            assertNotNull(navegador);

            assertEquals(1, buscarComponentes(
                    navegador.getPanelPrincipal(),
                    VistaInicioSesion.class).size());

            assertEquals(1, buscarComponentes(
                    navegador.getPanelPrincipal(),
                    VistaGestionAgendas.class).size());

            assertEquals(1L, contarBotones(
                    navegador, "Gestionar pacientes"));

            assertEquals(1L, contarBotones(
                    navegador, "Gestionar agendas"));

            assertEquals(1L, contarBotones(
                    navegador, "Configurar parámetros"));

            assertEquals(1L, contarBotones(
                    navegador, "Solicitar prueba diagnóstica"));

            assertEquals(1L, contarBotones(
                    navegador, "Gestionar integraciones"));

            // Área administrativa: CU12 y CU14.

            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRATIVO);

            comprobarVisibilidad(
                    navegador, "Gestionar pacientes", true);

            comprobarVisibilidad(
                    navegador, "Gestionar agendas", true);

            comprobarVisibilidad(
                    navegador, "Configurar parámetros", false);

            comprobarVisibilidad(
                    navegador, "Gestionar integraciones", false);

            comprobarVisibilidad(
                    navegador, "Solicitar prueba diagnóstica", false);

            // Área del médico: CU06.

            navegador.mostrarVistaSegunRol(Rol.MEDICO);

            comprobarVisibilidad(
                    navegador, "Solicitar prueba diagnóstica", true);

            comprobarVisibilidad(
                    navegador, "Gestionar agendas", false);

            comprobarVisibilidad(
                    navegador, "Gestionar pacientes", false);

            comprobarVisibilidad(
                    navegador, "Configurar parámetros", false);

            comprobarVisibilidad(
                    navegador, "Gestionar integraciones", false);

            // Área del administrador: CU17 y CU20.

            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRADOR);

            comprobarVisibilidad(
                    navegador, "Configurar parámetros", true);

            comprobarVisibilidad(
                    navegador, "Gestionar integraciones", true);

            comprobarVisibilidad(
                    navegador, "Gestionar agendas", false);

            comprobarVisibilidad(
                    navegador, "Gestionar pacientes", false);

            comprobarVisibilidad(
                    navegador, "Solicitar prueba diagnóstica", false);

            // Área del paciente.

            navegador.mostrarVistaSegunRol(
                    Rol.PACIENTE);

            comprobarVisibilidad(
                    navegador, "Gestionar agendas", false);

            comprobarVisibilidad(
                    navegador, "Gestionar pacientes", false);

            comprobarVisibilidad(
                    navegador, "Configurar parámetros", false);

            comprobarVisibilidad(
                    navegador, "Gestionar integraciones", false);

            comprobarVisibilidad(
                    navegador, "Solicitar prueba diagnóstica", false);

            // Regreso a la pantalla común de autenticación.

            navegador.mostrarInicioSesion();

            VistaInicioSesion inicio =
                    buscarComponentes(
                            navegador.getPanelPrincipal(),
                            VistaInicioSesion.class).get(0);

            assertTrue(inicio.isVisible());
        });
    }

    // ==================================================
    // CPF03: AUTENTICACIÓN NULA
    // ==================================================

    @Test
    void cpf03RechazaAutenticacionNula() {

        assertThrows(
                NullPointerException.class,
                () -> AplicacionCliente.conGestionAgendas(
                        null,
                        gestionAgendas));
    }

    // ==================================================
    // CPF04: CONTRATO DE AGENDAS NULO
    // ==================================================

    @Test
    void cpf04RechazaGestionAgendasNula() {

        assertThrows(
                NullPointerException.class,
                () -> AplicacionCliente.conGestionAgendas(
                        autenticacion,
                        null));
    }

    // ==================================================
    // CPF05: DEPENDENCIAS NULAS EN COMPOSICIÓN COMPLETA
    // ==================================================

    @Test
    void cpf05RechazaDependenciasNulasComposicionCompleta() {

        assertAll(

                () -> assertThrows(
                        NullPointerException.class,
                        () -> AplicacionCliente.conGestionAgendas(
                                null,
                                gestionPacientes,
                                gestionParametros,
                                solicitudes,
                                gestionIntegraciones,
                                gestionAgendas)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> AplicacionCliente.conGestionAgendas(
                                autenticacion,
                                null,
                                gestionParametros,
                                solicitudes,
                                gestionIntegraciones,
                                gestionAgendas)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> AplicacionCliente.conGestionAgendas(
                                autenticacion,
                                gestionPacientes,
                                null,
                                solicitudes,
                                gestionIntegraciones,
                                gestionAgendas)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> AplicacionCliente.conGestionAgendas(
                                autenticacion,
                                gestionPacientes,
                                gestionParametros,
                                null,
                                gestionIntegraciones,
                                gestionAgendas)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> AplicacionCliente.conGestionAgendas(
                                autenticacion,
                                gestionPacientes,
                                gestionParametros,
                                solicitudes,
                                null,
                                gestionAgendas)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> AplicacionCliente.conGestionAgendas(
                                autenticacion,
                                gestionPacientes,
                                gestionParametros,
                                solicitudes,
                                gestionIntegraciones,
                                null))
        );
    }

    // ==================================================
    // CPF06: COMPATIBILIDAD SIN CU14
    // ==================================================

    @Test
    void cpf06NoRegistraAgendasSinDependencia()
            throws Exception {

        enEdt(() -> {

            // Composición original de CU00.

            AplicacionCliente aplicacion =
                    new AplicacionCliente(autenticacion);

            NavegadorAplicacion navegador =
                    aplicacion.crearNavegador();

            assertNotNull(navegador);

            assertEquals(0L, contarBotones(
                    navegador, "Gestionar agendas"));

            assertTrue(buscarComponentes(
                    navegador.getPanelPrincipal(),
                    VistaGestionAgendas.class).isEmpty());

            // Composición anterior con los otros CU.

            AplicacionCliente aplicacionAnterior =
                    AplicacionCliente.conGestionIntegraciones(
                            autenticacion,
                            gestionPacientes,
                            gestionParametros,
                            solicitudes,
                            gestionIntegraciones);

            NavegadorAplicacion navegadorAnterior =
                    aplicacionAnterior.crearNavegador();

            assertEquals(0L, contarBotones(
                    navegadorAnterior, "Gestionar agendas"));

            assertTrue(buscarComponentes(
                    navegadorAnterior.getPanelPrincipal(),
                    VistaGestionAgendas.class).isEmpty());

            assertEquals(1L, contarBotones(
                    navegadorAnterior, "Gestionar pacientes"));

            assertEquals(1L, contarBotones(
                    navegadorAnterior, "Configurar parámetros"));

            assertEquals(1L, contarBotones(
                    navegadorAnterior,
                    "Solicitar prueba diagnóstica"));

            assertEquals(1L, contarBotones(
                    navegadorAnterior,
                    "Gestionar integraciones"));
        });
    }

    // ==================================================
    // MÉTODOS AUXILIARES
    // ==================================================

    private static void comprobarVisibilidad(
            NavegadorAplicacion navegador,
            String texto,
            boolean esperado) {

        JButton boton = buscarBoton(navegador, texto);

        assertEquals(
                esperado,
                visibleEnNavegador(navegador, boton),
                "Visibilidad incorrecta del botón: " + texto);
    }

    private static JButton buscarBoton(
            NavegadorAplicacion navegador,
            String texto) {

        return buscarComponentes(
                navegador.getPanelPrincipal(),
                JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "No se encontró el botón: "
                                        + texto));
    }

    private static long contarBotones(
            NavegadorAplicacion navegador,
            String texto) {

        return buscarComponentes(
                navegador.getPanelPrincipal(),
                JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .count();
    }

    private static boolean visibleEnNavegador(
            NavegadorAplicacion navegador,
            Component componente) {

        Component actual = componente;

        while (actual != null) {

            if (!actual.isVisible()) {
                return false;
            }

            if (actual == navegador.getPanelPrincipal()) {
                return true;
            }

            actual = actual.getParent();
        }

        return false;
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Container contenedor,
                    Class<T> tipo) {

        List<T> resultado = new ArrayList<>();

        for (Component componente :
                contenedor.getComponents()) {

            if (tipo.isInstance(componente)) {

                resultado.add(tipo.cast(componente));
            }

            if (componente instanceof Container hijo) {

                resultado.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return resultado;
    }

    private static void enEdt(Runnable accion)
            throws Exception {

        SwingUtilities.invokeAndWait(accion);
    }

    // ==================================================
    // DOBLES DE PRUEBA PARA LA COMPOSICIÓN
    // ==================================================

    private static <T> T dependencia(Class<T> contrato) {

        Object doble = Proxy.newProxyInstance(
                contrato.getClassLoader(),
                new Class<?>[] { contrato },

                (proxy, metodo, argumentos) -> {

                    if (metodo.getDeclaringClass()
                            == Object.class) {

                        return switch (metodo.getName()) {

                            case "toString" ->
                                    "Doble de "
                                            + contrato.getSimpleName();

                            case "hashCode" ->
                                    System.identityHashCode(proxy);

                            case "equals" ->
                                    proxy == argumentos[0];

                            default ->
                                    throw new UnsupportedOperationException(
                                            metodo.getName());
                        };
                    }

                    throw new AssertionError(
                            "Invocación inesperada al contrato "
                                    + contrato.getSimpleName()
                                    + ": "
                                    + metodo.getName());
                });

        return contrato.cast(doble);
    }
}

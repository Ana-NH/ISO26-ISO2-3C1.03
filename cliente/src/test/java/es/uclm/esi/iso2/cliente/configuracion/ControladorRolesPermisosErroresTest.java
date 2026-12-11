package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import es.uclm.esi.iso2.contratos.*;

class ControladorRolesPermisosErroresTest {
    static Stream<Arguments> errores() throws IOException { return filas("E"); }

    @ParameterizedTest(name = "{0}")
    @MethodSource("errores")
    void respuesta(String id, String objetivo, String respuesta, String seguimiento, String revision) {
        boolean perfil = objetivo.equals("perfil");
        long anterior = revision.equals("cero") ? 0 : 2;
        String accion = perfil ? "Conceder permiso" : "Cambiar rol";
        try (var e = new EntornoCu18()) {
            preparar(e, perfil, anterior);
            var lecturas = new AtomicInteger();
            e.servicio.leerUsuarios = () -> reconsulta(lecturas, seguimiento,
                    () -> respuesta.equals("ausente") ? List.of()
                            : List.of(usuario(ID, "Cuenta de prueba", MEDICO, true, anterior + 1)));
            e.servicio.leerPerfil = rol -> reconsulta(lecturas, seguimiento, () -> perfil(rol, anterior + 1, C));

            boolean sinCambio = respuesta.equals("sinCambio");
            long nueva = sinCambio ? anterior : anterior + 1;
            var estado = sinCambio ? SIN_CAMBIO : CAMBIO_APLICADO;
            e.servicio.cambiar = orden -> resultado(respuesta, () -> new ResultadoRolUsuarioDto(estado,
                    usuario(ID, "Cuenta de prueba", MEDICO, true, nueva)));
            e.servicio.editar = orden -> resultado(respuesta,
                    () -> new ResultadoPermisosRolDto(estado, perfil(PACIENTE, nueva, C)));
            e.click(accion);
            String esperado = switch (respuesta) {
                case "aplicado" -> perfil ? "Permiso actualizado" : "Rol actualizado";
                case "sinCambio" -> "No se han revocado sesiones";
                case "acceso" -> "No se puede acceder";
                case "entrada" -> "La selección ya no es válida";
                case "ausente" -> "El usuario ya no está disponible";
                case "prohibido" -> "El servidor no permite este cambio";
                case "conflicto" -> "Los datos han cambiado";
                case "persistencia" -> "No se pudo guardar";
                case "incierto" -> "Resultado sin confirmar";
                default -> throw new AssertionError(respuesta);
            };
            esperar(() -> e.mensaje(esperado));
            if (respuesta.equals("aplicado") && !seguimiento.equals("NA")) {
                e.click("Actualizar");
            }
            if (!seguimiento.equals("NA")) {
                esperar(() -> lecturas.get() == 1 && boton(e.vista, "Actualizar").isEnabled());
                assertEquals(seguimiento.equals("lecturaFalla"), leerEdt(() -> e.mensaje("No se pudo actualizar")));
            } else {
                assertEquals(0, lecturas.get(), id);
            }
            assertTrue(leerEdt(() -> e.mensaje(esperado)));
            if (respuesta.equals("acceso")) {
                edt(() -> {
                    assertEquals(0, e.tabla().getRowCount());
                    assertFalse(boton(e.vista, "Actualizar").isEnabled());
                    assertNotNull(e.sesion.get());
                });
            }
            if (respuesta.equals("aplicado") || sinCambio) {
                edt(() -> assertEquals(perfil ? "Concedido" : "Médico", e.tabla().getValueAt(0, perfil ? 1 : 2)));
            }
            if (List.of("entrada", "ausente", "prohibido", "conflicto", "persistencia", "incierto").contains(respuesta)) {
                assertFalse(e.habilitado(accion));
                e.click(accion);
            }
            assertEquals(List.of(perfil ? new Cambio(null, PACIENTE, C, anterior, true)
                    : new Cambio(ID, MEDICO, null, anterior, false)), e.servicio.escrituras);
        }
    }

    private static <T> T reconsulta(AtomicInteger lecturas, String seguimiento, Supplier<T> lectura) {
        lecturas.incrementAndGet();
        if (seguimiento.equals("lecturaFalla")) {
            throw new IllegalStateException("Fallo de refresco");
        }
        return lectura.get();
    }

    private static <T> T resultado(String respuesta, Supplier<T> exito) {
        return switch (respuesta) {
            case "aplicado", "sinCambio" -> exito.get();
            case "acceso" -> throw new ErrorRolesPermisos(ACCESO_DENEGADO);
            case "entrada" -> throw new ErrorRolesPermisos(ENTRADA_INVALIDA);
            case "ausente" -> throw new ErrorRolesPermisos(USUARIO_NO_ENCONTRADO);
            case "prohibido" -> throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO);
            case "conflicto" -> throw new ErrorRolesPermisos(CONFLICTO);
            case "persistencia" -> throw new ErrorRolesPermisos(FALLO_PERSISTENCIA);
            case "incierto" -> throw new IllegalStateException("Sin respuesta");
            default -> throw new AssertionError(respuesta);
        };
    }

    private static void preparar(EntornoCu18 e, boolean perfil, long revision) {
        e.servicio.usuarios = List.of(usuario(ID, "Cuenta de prueba", PACIENTE, true, revision));
        e.servicio.leerPerfil = rol -> perfil(rol, revision);
        e.cargar();
        if (perfil) {
            e.cargarPerfil(PACIENTE);
            e.seleccionarFila(0);
        } else {
            e.seleccionarUsuario(MEDICO);
        }
    }

    @Test
    @DisplayName("ERR-01")
    void reconciliarSinAtribuirLaEscritura() {
        var instantaneas = List.of(List.of(usuario(ID, "Cuenta", PACIENTE, true, 0)),
                List.of(usuario(ID, "Cuenta", MEDICO, true, 1)),
                List.of(usuario(ID, "Cuenta", ADMINISTRATIVO, true, 1)), List.<UsuarioAutenticableDto>of());
        var avisos = List.of("sigue siendo la misma", "coincide con el solicitado",
                "difiere del solicitado", "ya no figura");
        for (int i = 0; i < instantaneas.size(); i++) {
            var lectura = instantaneas.get(i);
            String aviso = avisos.get(i);
            try (var e = new EntornoCu18()) {
                preparar(e, false, 0);
                e.servicio.cambiar = orden -> { throw new IllegalStateException("Respuesta perdida"); };
                e.servicio.leerUsuarios = () -> lectura;
                e.click("Cambiar rol");
                esperar(() -> e.mensaje("Resultado sin confirmar") && e.mensaje(aviso));
                assertEquals(1, e.servicio.escrituras.size());
            }
        }
    }

    @Test
    @DisplayName("ERR-02")
    void denegacionTrasConfirmar() {
        try (var e = new EntornoCu18()) {
            preparar(e, false, 0);
            e.click("Cambiar rol");
            esperar(() -> e.mensaje("Rol actualizado"));
            e.servicio.leerUsuarios = () -> { throw new ErrorRolesPermisos(ACCESO_DENEGADO); };
            e.click("Actualizar");
            esperar(() -> e.mensaje("No se puede acceder") && e.mensaje("Rol actualizado"));
            edt(() -> assertEquals(0, e.tabla().getRowCount()));
            assertNotNull(e.sesion.get());
            assertEquals(1, e.servicio.escrituras.size());
        }
    }

    @Test
    @DisplayName("ERR-03")
    void propuestaRechazada() {
        try (var e = new EntornoCu18()) {
            preparar(e, false, 0);
            e.servicio.cambiar = orden -> { throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO); };
            e.click("Cambiar rol");
            esperar(() -> e.mensaje("no permite"));
            e.click("Cambiar rol");
            assertEquals(1, e.servicio.escrituras.size());
            edt(() -> e.combo().setSelectedItem(ADMINISTRATIVO));
            assertTrue(e.habilitado("Cambiar rol"));
            e.aceptar = () -> false;
            e.click("Cambiar rol");
            edt(() -> assertEquals(2, e.confirmaciones.size()));
            assertEquals(1, e.servicio.escrituras.size());
        }
    }
}

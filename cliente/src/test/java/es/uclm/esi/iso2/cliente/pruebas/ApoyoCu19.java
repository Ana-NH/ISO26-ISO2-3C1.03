package es.uclm.esi.iso2.cliente.pruebas;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import javax.swing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import es.uclm.esi.iso2.contratos.*;

public final class ApoyoCu19 {
    private ApoyoCu19() { }

    public interface CasoIdentificado {
        @BeforeEach
        default void identificarCaso(TestInfo info) {
            System.out.println("CU19 " + info.getDisplayName());
        }
    }

    public static final EventoAuditoriaDto A = new EventoAuditoriaDto(40, Instant.parse("2026-03-20T09:00:00.123456789Z"),
            OperacionAuditoria.CU09_CREAR_INFORME, OrigenAuditoria.USUARIO, "ACT-CU19-7", Rol.MEDICO,
            TipoObjetoAuditoria.INFORME, "INF-CU19-8", "REL-CU19-9", ResultadoAuditoria.SIN_CAMBIO,
            CertezaEfectoAuditoria.SIN_EFECTO, MotivoAuditoria.CAUSA_NO_DETERMINADA);
    public static final EventoAuditoriaDto B = new EventoAuditoriaDto(3, Instant.parse("2026-03-20T08:59:00Z"),
            OperacionAuditoria.CU07_EMITIR_SOLICITUD, OrigenAuditoria.SISTEMA, null, null,
            TipoObjetoAuditoria.SOLICITUD, null, "PLAN-CU19-2", ResultadoAuditoria.FALLO,
            CertezaEfectoAuditoria.INCIERTO, MotivoAuditoria.FALLO_TECNICO);

    public static <T> T edt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        try {
            return tarea.get(5, TimeUnit.SECONDS);
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof Error error) throw error;
            if (ex.getCause() instanceof Exception fallo) throw fallo;
            throw ex;
        }
    }

    public static void edt(Runnable accion) throws Exception {
        edt(() -> { accion.run(); return null; });
    }

    public static void esperar(CountDownLatch puerta) throws InterruptedException {
        assertTrue(puerta.await(5, TimeUnit.SECONDS), "No se alcanzó la fase esperada");
    }

    public static <T extends Component> List<T> componentes(Component nodo, Class<T> tipo) {
        var encontrados = new ArrayList<T>();
        if (tipo.isInstance(nodo)) encontrados.add(tipo.cast(nodo));
        if (nodo instanceof Container contenedor) {
            for (var hijo : contenedor.getComponents()) encontrados.addAll(componentes(hijo, tipo));
        }
        return encontrados;
    }

    public static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText()))
                .findFirst().orElseThrow(() -> new AssertionError("Falta botón " + texto));
    }

    public static Object campo(Object fuente, String nombre) {
        try {
            Field campo = fuente.getClass().getDeclaredField(nombre);
            assertTrue(campo.trySetAccessible());
            return campo.get(fuente);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}

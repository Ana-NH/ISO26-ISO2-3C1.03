package es.uclm.esi.iso2.integracion.cu19;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import javax.swing.JFrame;

public final class DemoAuditoriaCu19 {
    private DemoAuditoriaCu19() { }

    public static void main(String[] args) {
        boolean retener = args.length == 1 && "--retener".equals(args[0]);
        if (args.length != 0 && !retener) {
            throw new IllegalArgumentException("Uso: DemoAuditoriaCu19 [--retener]");
        }

        var entorno = new EntornoAuditoriaClienteCu19();
        var retencion = new EntornoAuditoriaClienteCu19.Retencion();
        try {
            String observador = entorno.abrirObservador();
            entorno.servidor.rolesPermisos(observador).consultarRoles();
            entorno.servidor.sesiones().cerrarSesion(observador);

            if (retener) {
                entorno.retenerSiguiente.set(retencion);
            }
            Thread consola = retener ? esperarLiberacion(retencion) : null;
            Toolkit.getDefaultToolkit().addAWTEventListener(evento -> {
                if (evento instanceof WindowEvent ventana && ventana.getID() == WindowEvent.WINDOW_CLOSED
                        && ventana.getWindow() instanceof JFrame marco
                        && "Sistema de Radiodiagnóstico".equals(marco.getTitle())) {
                    entorno.close();
                    if (consola != null && retencion.retenida.getCount() != 0) {
                        consola.interrupt();
                    }
                }
            }, AWTEvent.WINDOW_EVENT_MASK);
            Runtime.getRuntime().addShutdownHook(new Thread(retencion::close, "cu19-liberar-al-salir"));
            entorno.aplicar().iniciar();
        } catch (RuntimeException | Error fallo) {
            retencion.close();
            entorno.close();
            throw fallo;
        }
    }

    private static Thread esperarLiberacion(EntornoAuditoriaClienteCu19.Retencion retencion) {
        var consola = new Thread(() -> {
            try {
                if (retencion.retenida.await(10, TimeUnit.MINUTES)) {
                    System.out.println("Consulta retenida. Cierre la ventana y pulse Intro para liberar la respuesta.");
                    new BufferedReader(new InputStreamReader(System.in)).readLine();
                    retencion.close();
                    if (retencion.finFisico.await(5, TimeUnit.SECONDS)) {
                        System.out.println("La llamada retenida ha terminado.");
                    }
                }
            } catch (InterruptedException interrupcion) {
                Thread.currentThread().interrupt();
            } catch (IOException fallo) {
                System.err.println("No se pudo leer Intro. Se liberará la consulta.");
            } finally {
                retencion.close();
            }
        }, "cu19-control-de-retencion");
        consola.setDaemon(false);
        consola.start();
        return consola;
    }
}

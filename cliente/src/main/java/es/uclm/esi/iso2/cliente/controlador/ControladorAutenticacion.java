package es.uclm.esi.iso2.cliente.controlador;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.Rol;

public class ControladorAutenticacion {

    private static final String ERROR_CAMPOS_OBLIGATORIOS =
            "Introduzca el DNI y la contraseña.";
    private static final String ERROR_CREDENCIALES =
            "No se ha podido iniciar sesión. Compruebe sus credenciales.";
    private static final String ERROR_TECNICO =
            "No se ha podido completar el inicio de sesión. Inténtelo más tarde.";

    private final AutenticacionSSO autenticacion;
    private final VistaInicioSesion vista;
    private final NavegadorAplicacion navegador;

    private boolean autenticacionEnCurso;
    private boolean iniciado;
    private SesionUsuario sesionActual;

    public ControladorAutenticacion(
            AutenticacionSSO autenticacion,
            VistaInicioSesion vista,
            NavegadorAplicacion navegador) {
        this.autenticacion = Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        this.vista = Objects.requireNonNull(vista, "vista no puede ser nula");
        this.navegador = Objects.requireNonNull(navegador, "navegador no puede ser nulo");
    }

    public void iniciar() {
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.agregarListenerInicioSesion(evento -> solicitarAutenticacion());
        navegador.mostrarInicioSesion();
    }

    public Optional<SesionUsuario> getSesionActual() {
        return Optional.ofNullable(sesionActual);
    }

    private void solicitarAutenticacion() {
        if (autenticacionEnCurso) {
            vista.limpiarContrasena();
            return;
        }

        String dni = vista.getDniIntroducido();
        char[] contrasena = vista.getContrasenaIntroducida();
        if (dni == null || dni.isBlank() || esBlanca(contrasena)) {
            limpiarArray(contrasena);
            vista.limpiarContrasena();
            vista.mostrarErrorValidacion(ERROR_CAMPOS_OBLIGATORIOS);
            return;
        }

        vista.limpiarMensaje();
        vista.limpiarContrasena();
        vista.establecerAutenticacionEnCurso(true);
        autenticacionEnCurso = true;

        new SwingWorker<Rol, Void>() {
            @Override
            protected Rol doInBackground() {
                try {
                    return autenticacion.autenticar(dni, new String(contrasena));
                } finally {
                    Arrays.fill(contrasena, '\0');
                }
            }

            @Override
            protected void done() {
                try {
                    procesarResultado(get());
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    vista.mostrarErrorTecnico(ERROR_TECNICO);
                } catch (ExecutionException excepcion) {
                    if (excepcion.getCause() instanceof IllegalArgumentException) {
                        vista.mostrarErrorValidacion(ERROR_CAMPOS_OBLIGATORIOS);
                    } else {
                        vista.mostrarErrorTecnico(ERROR_TECNICO);
                    }
                } finally {
                    finalizarAutenticacion();
                }
            }
        }.execute();
    }

    private void procesarResultado(Rol rol) {
        if (rol == null) {
            vista.mostrarErrorAutenticacion(ERROR_CREDENCIALES);
            return;
        }

        if (!navegador.mostrarVistaSegunRol(rol)) {
            vista.mostrarErrorTecnico(ERROR_TECNICO);
            navegador.mostrarInicioSesion();
            return;
        }

        sesionActual = new SesionUsuario(rol);
        vista.limpiarMensaje();
    }

    private void finalizarAutenticacion() {
        autenticacionEnCurso = false;
        vista.establecerAutenticacionEnCurso(false);
    }

    private static boolean esBlanca(char[] valor) {
        if (valor == null || valor.length == 0) {
            return true;
        }
        for (char caracter : valor) {
            if (!Character.isWhitespace(caracter)) {
                return false;
            }
        }
        return true;
    }

    private static void limpiarArray(char[] valor) {
        if (valor != null) {
            Arrays.fill(valor, '\0');
        }
    }
}

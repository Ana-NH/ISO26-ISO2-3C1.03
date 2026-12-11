package es.uclm.esi.iso2.cliente.controlador;

import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoRolesPermisos;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaRolesPermisos;
import es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos;
import es.uclm.esi.iso2.contratos.ErrorRolesPermisos;
import es.uclm.esi.iso2.contratos.EstadoModificacion;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina la tarjeta CU18 en el EDT y ejecuta sus llamadas fuera del EDT. */
public final class ControladorRolesPermisos {
    private enum Recurso {
        USUARIOS("usuarios"), ROLES("roles"), CATALOGO("catálogo"), PERFIL("perfil");

        private final String nombre;

        Recurso(String nombre) {
            this.nombre = nombre;
        }
    }

    private record Activacion(SesionUsuario sesion, GestionRolesPermisos servicio) { }
    private record CambioRol(String usuario, Rol destino) { }
    private record CambioPermiso(Rol rol, PermisoFuncional permiso, boolean conceder) { }

    private final VistaRolesPermisos vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionRolesPermisos>> proveedor;
    private final Map<Recurso, Object> lecturas = new EnumMap<>(Recurso.class);
    private final Map<Recurso, String> erroresLectura = new EnumMap<>(Recurso.class);
    private final Set<SesionUsuario> escrituras = Collections.newSetFromMap(new IdentityHashMap<>());
    private EstadoRolesPermisos estado = new EstadoRolesPermisos();
    private Activacion activa;
    private boolean confirmando;
    private boolean consultaPermisosIniciada;
    private CambioRol rolRechazado;
    private CambioPermiso permisoRechazado;
    private String resultado = " ";
    private boolean resultadoConfirmado;

    public ControladorRolesPermisos(VistaRolesPermisos vista, Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionRolesPermisos>> proveedor) {
        this.vista = vista;
        this.sesionActual = sesionActual;
        this.proveedor = proveedor;
        vista.alSeleccionarUsuario(() -> {
            rolRechazado = null;
            estado.seleccionarUsuario(vista.usuarioSeleccionado());
            presentar();
        });
        vista.alSeleccionarDestino(() -> {
            rolRechazado = null;
            estado.seleccionarDestino(vista.rolDestino());
            presentar();
        });
        vista.alSeleccionarPermiso(() -> {
            permisoRechazado = null;
            estado.seleccionarPermiso(vista.permisoSeleccionado());
            presentar();
        });
        vista.alSeleccionarRol(this::seleccionarRol);
        vista.alAbrirPestana(this::abrirPermisos);
        vista.alActualizarUsuarios(evento -> actualizarUsuarios());
        vista.alActualizarPermisos(evento -> actualizarPermisos());
        vista.alCambiarRol(evento -> cambiarRol());
        vista.alConceder(evento -> editarPermiso(true));
        vista.alRetirar(evento -> editarPermiso(false));
        presentar();
    }

    public boolean disponible() {
        return sesionActual.get().filter(sesion -> sesion.rol() == Rol.ADMINISTRADOR)
                .flatMap(proveedor).isPresent();
    }

    public void activar() {
        limpiar();
        sesionActual.get().filter(sesion -> sesion.rol() == Rol.ADMINISTRADOR).ifPresent(
                sesion -> proveedor.apply(sesion).ifPresent(servicio -> activa = new Activacion(sesion, servicio)));
        cargarEntrada();
        presentar();
    }

    public void desactivar() {
        limpiar();
        presentar();
    }

    private void limpiar() {
        activa = null;
        estado = new EstadoRolesPermisos();
        lecturas.clear();
        erroresLectura.clear();
        consultaPermisosIniciada = false;
        rolRechazado = null;
        permisoRechazado = null;
        confirmando = false;
        resultado = " ";
        resultadoConfirmado = false;
    }

    private boolean vigente(Activacion contexto) {
        return contexto != null && activa == contexto && sesionActual.get().orElse(null) == contexto.sesion();
    }

    private boolean escribiendo() {
        return activa != null && escrituras.contains(activa.sesion());
    }

    private boolean puedeConsultar() {
        return vigente(activa) && !escribiendo() && !confirmando;
    }

    private boolean puedeEditar() {
        return puedeConsultar() && lecturas.isEmpty();
    }

    private void cargarEntrada() {
        if (puedeConsultar()) {
            actualizarUsuarios();
            abrirPermisos();
        }
    }

    private void actualizarUsuarios() {
        if (puedeConsultar()) {
            rolRechazado = null;
            consultarUsuarios(() -> { });
            consultarRoles();
        }
    }

    private void abrirPermisos() {
        if (vista.muestraPermisos() && !consultaPermisosIniciada && puedeConsultar()) {
            consultaPermisosIniciada = true;
            consultarCatalogo();
        }
    }

    private void actualizarPermisos() {
        if (puedeConsultar()) {
            consultaPermisosIniciada = true;
            consultarRoles();
            permisoRechazado = null;
            consultarCatalogo();
            consultarPerfil(() -> { });
        }
    }

    private void seleccionarRol() {
        if (puedeConsultar()) {
            permisoRechazado = null;
            estado.seleccionarRol(vista.rolSeleccionado());
            consultarPerfil(() -> { });
            presentar();
        }
    }

    private void consultarUsuarios(Runnable trasLectura) {
        leer(Recurso.USUARIOS, activa.servicio()::consultarUsuarios, datos -> {
            estado.cargarUsuarios(datos);
            trasLectura.run();
        });
    }

    private void consultarRoles() {
        leer(Recurso.ROLES, activa.servicio()::consultarRoles, datos -> {
            Rol anterior = estado.rol();
            estado.cargarRoles(datos);
            if (anterior != estado.rol()) {
                lecturas.remove(Recurso.PERFIL);
                erroresLectura.remove(Recurso.PERFIL);
            }
        });
    }

    private void consultarCatalogo() {
        leer(Recurso.CATALOGO, activa.servicio()::consultarCatalogoPermisos, estado::cargarCatalogo);
    }

    private void consultarPerfil(Runnable trasLectura) {
        estado.cargarPerfil(null);
        Rol rol = estado.rol();
        if (rol == null) {
            lecturas.remove(Recurso.PERFIL);
            erroresLectura.remove(Recurso.PERFIL);
        } else {
            var servicio = activa.servicio();
            leer(Recurso.PERFIL, () -> servicio.consultarPermisosRol(rol), datos -> {
                if (datos.rol() == rol) {
                    estado.cargarPerfil(datos);
                    trasLectura.run();
                } else {
                    erroresLectura.put(Recurso.PERFIL, "El perfil recibido no corresponde al rol elegido.");
                }
            });
        }
    }

    private <T> void leer(Recurso recurso, Supplier<T> consulta, Consumer<T> publicar) {
        var contexto = activa;
        var solicitud = new Object();
        lecturas.put(recurso, solicitud);
        erroresLectura.remove(recurso);
        ejecutar(consulta, (datos, fallo) -> {
            if (!vigente(contexto) || !lecturas.remove(recurso, solicitud)) {
                return;
            }
            if (codigo(fallo) == CodigoErrorRolesPermisos.ACCESO_DENEGADO) {
                denegar();
            } else if (fallo != null) {
                erroresLectura.put(recurso, "No se pudo actualizar: " + recurso.nombre + ".");
            } else {
                publicar.accept(datos);
            }
            presentar();
        });
        presentar();
    }

    private void cambiarRol() {
        if (!puedeEditar() || !cambioRolPermitido()) {
            return;
        }
        var contexto = activa;
        var usuario = estado.usuario();
        Rol destino = estado.destino();
        var propuesta = new CambioRol(usuario.idUsuario(), destino);
        String idVisible = estado.identificadorVisible(usuario);
        String objetivo = usuario.etiqueta() + (idVisible.isEmpty() ? "" : "\nIdentificador: " + idVisible);
        confirmar(contexto, "Confirmar cambio de rol", objetivo + "\n"
                + VistaRolesPermisos.nombreRol(usuario.rol()) + " → " + VistaRolesPermisos.nombreRol(destino)
                + "\nEl cambio efectivo revocará las sesiones de la cuenta.", () -> {
                    if (estado.usuario() == usuario && estado.destino() == destino && cambioRolPermitido()) {
                        escribir(Recurso.USUARIOS, () -> contexto.servicio().cambiarRolUsuario(
                                usuario.idUsuario(), destino, usuario.revision()), respuesta -> {
                                    estado.actualizarUsuario(respuesta.usuario());
                                    informar(respuesta.estado(), "Rol actualizado. Se han revocado las sesiones de la cuenta.");
                                }, () -> rolRechazado = propuesta, () -> estado.usuarios().stream()
                                        .filter(fila -> fila.idUsuario().equals(usuario.idUsuario())).findFirst()
                                        .map(fila -> describirObservacion(fila.revision(), usuario.revision(),
                                                fila.rol() == destino))
                                        .orElse("La cuenta ya no figura en la consulta."));
                    }
                });
    }

    private void editarPermiso(boolean conceder) {
        if (!puedeEditar() || !edicionPermisoPermitida(conceder)) {
            return;
        }
        var contexto = activa;
        var perfil = estado.perfil();
        var permiso = estado.permiso().permiso();
        var propuesta = new CambioPermiso(perfil.rol(), permiso, conceder);
        String accion = conceder ? "Conceder" : "Retirar";
        confirmar(contexto, accion + " permiso", accion + " «" + VistaRolesPermisos.nombrePermiso(permiso)
                + "» para " + VistaRolesPermisos.nombreRol(perfil.rol())
                + ".\nEl cambio efectivo revocará las sesiones del rol.", () -> {
                    if (estado.perfil() == perfil && edicionPermisoPermitida(conceder)
                            && estado.permiso().permiso() == permiso) {
                        var servicio = contexto.servicio();
                        escribir(Recurso.PERFIL, () -> conceder
                                ? servicio.concederPermiso(perfil.rol(), permiso, perfil.revision())
                                : servicio.retirarPermiso(perfil.rol(), permiso, perfil.revision()), respuesta -> {
                                    estado.cargarPerfil(respuesta.perfil());
                                    informar(respuesta.estado(), "Permiso actualizado. Se han revocado las sesiones del rol.");
                                }, () -> permisoRechazado = propuesta, () -> describirObservacion(
                                        estado.perfil().revision(), perfil.revision(),
                                        estado.perfil().permisos().contains(permiso) == conceder));
                    }
                });
    }

    private void confirmar(Activacion contexto, String titulo, String contenido, Runnable ejecutarCambio) {
        confirmando = true;
        presentar();
        boolean aceptado;
        try {
            aceptado = vista.confirmar(titulo, contenido);
        } finally {
            if (vigente(contexto)) {
                confirmando = false;
                presentar();
            }
        }
        if (aceptado && vigente(contexto) && puedeEditar()) {
            ejecutarCambio.run();
        }
    }

    private <T> void escribir(Recurso recurso, Supplier<T> cambio, Consumer<T> publicar,
            Runnable registrarRechazo, Supplier<String> observacion) {
        var contexto = activa;
        escrituras.add(contexto.sesion());
        resultadoConfirmado = false;
        resultado = "Guardando cambio…";
        ejecutar(cambio, (datos, fallo) -> {
            escrituras.remove(contexto.sesion());
            if (vigente(contexto)) {
                if (fallo == null) {
                    publicar.accept(datos);
                } else {
                    resolverError(recurso, fallo, registrarRechazo, observacion);
                }
                abrirPermisos();
                presentar();
            } else if (vigente(activa) && activa.sesion() == contexto.sesion()) {
                cargarEntrada();
                presentar();
            }
        });
        presentar();
    }

    private void resolverError(Recurso objetivo, Throwable fallo, Runnable registrarRechazo,
            Supplier<String> observacion) {
        var codigo = codigo(fallo);
        if (codigo == null) {
            resultado = "Resultado sin confirmar. Se consultarán los datos actuales.";
            reconciliar(objetivo, () -> resultado = "Resultado sin confirmar. " + observacion.get());
            return;
        }
        switch (codigo) {
            case ACCESO_DENEGADO -> denegar();
            case ENTRADA_INVALIDA -> {
                invalidarSeleccion(objetivo);
                resultado = "La selección ya no es válida. Revisa los datos.";
                erroresLectura.put(objetivo, "Actualiza los datos antes de modificar.");
            }
            case USUARIO_NO_ENCONTRADO -> {
                resultado = "El usuario ya no está disponible.";
                reconciliar(objetivo, () -> { });
            }
            case CAMBIO_NO_PERMITIDO -> {
                resultado = "El servidor no permite este cambio.";
                registrarRechazo.run();
            }
            case CONFLICTO -> {
                resultado = "Los datos han cambiado. Revisa el estado antes de decidir.";
                reconciliar(objetivo, () -> { });
            }
            case FALLO_PERSISTENCIA -> {
                invalidarSeleccion(objetivo);
                resultado = "No se pudo guardar el cambio. Actualiza los datos antes de volver a intentarlo.";
                erroresLectura.put(objetivo, "Actualiza los datos antes de modificar.");
            }
        }
    }

    private void invalidarSeleccion(Recurso objetivo) {
        if (objetivo == Recurso.USUARIOS) {
            estado.seleccionarUsuario(null);
        } else {
            estado.seleccionarPermiso(null);
            estado.cargarPerfil(null);
        }
    }

    private void reconciliar(Recurso objetivo, Runnable trasLectura) {
        invalidarSeleccion(objetivo);
        if (objetivo == Recurso.USUARIOS) {
            consultarUsuarios(trasLectura);
        } else {
            consultarPerfil(trasLectura);
        }
    }

    private static String describirObservacion(long revisionActual, long revisionEsperada, boolean coincide) {
        if (revisionActual == revisionEsperada) {
            return "La revisión consultada sigue siendo la misma.";
        }
        return coincide ? "La revisión cambió y el valor actual coincide con el solicitado."
                : "La revisión cambió y el valor actual difiere del solicitado.";
    }

    private void denegar() {
        String confirmado = resultadoConfirmado ? resultado + "\n" : "";
        limpiar();
        resultado = confirmado + "No se puede acceder a la gestión de roles y permisos con la sesión actual.";
    }

    private void informar(EstadoModificacion modificacion, String aplicado) {
        resultadoConfirmado = true;
        resultado = modificacion == EstadoModificacion.CAMBIO_APLICADO ? aplicado
                : "El valor ya estaba aplicado. No se han revocado sesiones.";
    }

    private boolean cambioRolPermitido() {
        return !erroresLectura.containsKey(Recurso.USUARIOS) && !erroresLectura.containsKey(Recurso.ROLES)
                && estado.puedeCambiarRol()
                && !new CambioRol(estado.usuario().idUsuario(), estado.destino()).equals(rolRechazado);
    }

    private boolean edicionPermisoPermitida(boolean conceder) {
        return !erroresLectura.containsKey(Recurso.PERFIL) && !erroresLectura.containsKey(Recurso.CATALOGO)
                && !erroresLectura.containsKey(Recurso.ROLES) && estado.puedeEditarPermiso(conceder)
                && !new CambioPermiso(estado.rol(), estado.permiso().permiso(), conceder).equals(permisoRechazado);
    }

    private void presentar() {
        vista.mostrar(estado);
        boolean consultar = puedeConsultar();
        boolean editar = puedeEditar();
        vista.actualizarControles(consultar && !lecturas.containsKey(Recurso.USUARIOS),
                consultar && !lecturas.containsKey(Recurso.CATALOGO) && !lecturas.containsKey(Recurso.PERFIL),
                consultar && !estado.roles().isEmpty(), consultar && !estado.usuarios().isEmpty(),
                editar && cambioRolPermitido(), editar && edicionPermisoPermitida(true),
                editar && edicionPermisoPermitida(false));
        vista.mostrarMensajes(mensaje(estado.usuarios().isEmpty() && activa != null
                        ? "No hay usuarios para mostrar." : " ", Recurso.USUARIOS, Recurso.ROLES),
                mensaje(estado.rol() == null && activa != null ? "Selecciona un rol." : " ",
                        Recurso.ROLES, Recurso.CATALOGO, Recurso.PERFIL), resultado);
    }

    private String mensaje(String enReposo, Recurso... recursos) {
        var resumen = new StringBuilder();
        for (Recurso recurso : recursos) {
            if (lecturas.containsKey(recurso)) {
                resumen.append("Cargando ").append(recurso.nombre).append("… ");
            } else if (erroresLectura.containsKey(recurso)) {
                resumen.append(erroresLectura.get(recurso)).append(' ');
            }
        }
        if (escribiendo() && resultado.isBlank()) {
            return "Esperando a que finalice el cambio anterior…";
        }
        return resumen.isEmpty() ? enReposo : resumen.toString();
    }

    private static CodigoErrorRolesPermisos codigo(Throwable fallo) {
        return fallo instanceof ErrorRolesPermisos error ? error.codigo() : null;
    }

    @FunctionalInterface
    private interface Finalizacion<T> {
        void terminar(T datos, Throwable fallo);
    }

    private static <T> void ejecutar(Supplier<T> llamada, Finalizacion<T> finalizacion) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return llamada.get();
            }

            @Override
            protected void done() {
                T datos = null;
                Throwable fallo = null;
                try {
                    datos = get();
                } catch (InterruptedException interrupcion) {
                    Thread.currentThread().interrupt();
                    fallo = interrupcion;
                } catch (ExecutionException error) {
                    fallo = error.getCause();
                }
                finalizacion.terminar(datos, fallo);
            }
        }.execute();
    }
}

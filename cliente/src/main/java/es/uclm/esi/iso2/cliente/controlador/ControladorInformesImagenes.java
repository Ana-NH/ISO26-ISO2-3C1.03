package es.uclm.esi.iso2.cliente.controlador;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.DecodificadorImagenDicom;
import es.uclm.esi.iso2.cliente.modelo.EstadoInformesImagenes;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaInformesImagenes;
import es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.DatosIncorporacionImagenDto;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.ImagenMedicaDto;
import es.uclm.esi.iso2.contratos.InformeMedicoDto;
import es.uclm.esi.iso2.contratos.PruebaParaInformeDto;
import es.uclm.esi.iso2.contratos.Rol;

public final class ControladorInformesImagenes {
    private final VistaInformesImagenes vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionInformesImagenes>> contratoDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final DecodificadorImagenDicom decodificador;
    private final Supplier<DatosInformeMedicoDto> solicitarInforme;
    private final Consumer<SwingWorker<?, ?>> ejecutarWorker;
    private final EstadoInformesImagenes estado = new EstadoInformesImagenes();
    private final IdentityHashMap<SesionUsuario, Object> escrituras = new IdentityHashMap<>();
    private SesionUsuario sesion;
    private GestionInformesImagenes contrato;
    private long activacion;
    private long seleccion;
    private long seleccionImagen;
    private boolean lecturaEnCurso;
    private SesionUsuario sesionRecuperacion;
    private final java.util.Set<String> recuperacionesPendientes = new java.util.HashSet<>();
    private boolean dialogoAbierto;
    private Runnable lecturaPendiente;

    public ControladorInformesImagenes(VistaInformesImagenes vista, Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionInformesImagenes>> contratoDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, DecodificadorImagenDicom decodificador) {
        this(vista, sesionActual, contratoDe, accesoTerminado, decodificador, vista::solicitarInforme);
    }

    ControladorInformesImagenes(VistaInformesImagenes vista, Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionInformesImagenes>> contratoDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, DecodificadorImagenDicom decodificador,
            Supplier<DatosInformeMedicoDto> solicitarInforme) {
        this(vista, sesionActual, contratoDe, accesoTerminado, decodificador, solicitarInforme, SwingWorker::execute);
    }

    ControladorInformesImagenes(VistaInformesImagenes vista, Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionInformesImagenes>> contratoDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, DecodificadorImagenDicom decodificador,
            Supplier<DatosInformeMedicoDto> solicitarInforme, Consumer<SwingWorker<?, ?>> ejecutarWorker) {
        this.vista = vista;
        this.sesionActual = sesionActual;
        this.contratoDe = contratoDe;
        this.accesoTerminado = accesoTerminado;
        this.decodificador = decodificador;
        this.solicitarInforme = solicitarInforme;
        this.ejecutarWorker = ejecutarWorker;
        vista.alSeleccionarPrueba(this::seleccionar);
        vista.alSeleccionarImagen(this::seleccionarImagen);
        vista.alActualizar(() -> listar(idPrueba(), "", false));
        vista.alCrear(this::crear);
        vista.alIncorporar(this::incorporar);
        vista.alVer(this::ver);
    }

    public void activar() {
        desactivar();
        sesion = sesionActual.get().filter(usuario -> usuario.rol() == Rol.MEDICO).orElse(null);
        if (sesionRecuperacion != sesion) {
            recuperacionesPendientes.clear();
            sesionRecuperacion = sesion;
        }
        contrato = sesion == null ? null : contratoDe.apply(sesion).orElse(null);
        if (contrato == null) {
            sesion = null;
            return;
        }
        if (escrituraPendiente(sesion)) {
            vista.mostrarEstado("Esperando a que termine la operación anterior.");
            habilitar();
        } else {
            listar(null, "", false);
        }
    }

    public void desactivar() {
        activacion++;
        if (sesionRecuperacion != sesionActual.get().orElse(null)) {
            recuperacionesPendientes.clear();
            sesionRecuperacion = null;
        }
        sesion = null;
        contrato = null;
        lecturaPendiente = null;
        limpiar();
        vista.mostrarEstado("");
        habilitar();
    }

    private void limpiar() {
        seleccion++;
        estado.limpiar();
        vista.mostrarPruebas(List.of(), null);
        limpiarDetalle();
    }

    private void limpiarDetalle() {
        seleccionImagen++;
        vista.cerrarDialogo();
        vista.mostrarInforme(null);
        vista.mostrarImagenes(List.of());
        vista.limpiarReferencia();
        vista.mostrarRaster(null);
    }

    private void listar(String preferida, String aviso, boolean confirmada) {
        if (sesion == null) {
            return;
        }
        long token = ++seleccion;
        Contexto contexto = contexto();
        limpiarDetalle();
        estado.seleccionar(null);
        estado.establecerPruebas(List.of());
        vista.mostrarPruebas(List.of(), null);
        vista.mostrarEstado(aviso.isEmpty() ? "Consultando pruebas…" : aviso);
        leer(() -> trabajoLectura(contexto.contrato()::consultarPruebas, (filas, error) -> {
            if (!vigente(contexto) || seleccion != token) {
                return;
            }
            if (denegado(error)) {
                desactivar();
                accesoTerminado.accept(contexto.sesion(), confirmada);
            } else if (error != null) {
                limpiar();
                vista.mostrarEstado(confirmada ? "Operación guardada. No se pudo actualizar la vista."
                        : mensaje(error, false));
            } else {
                estado.establecerPruebas(filas);
                vista.mostrarPruebas(filas, preferida);
                int indice = filas.stream().map(PruebaParaInformeDto::idPrueba).toList().indexOf(
                        preferida == null ? "" : preferida);
                if (indice >= 0) {
                    seleccionar(indice, aviso);
                } else {
                    vista.mostrarEstado(aviso.isEmpty() && filas.isEmpty() ? "No hay pruebas accesibles." : aviso);
                }
            }
        }));
    }

    private void seleccionar(int fila) {
        seleccionar(fila, "");
    }

    private void seleccionar(int fila, String aviso) {
        if (sesion == null || fila >= estado.pruebas().size()) {
            return;
        }
        long token = ++seleccion;
        Contexto contexto = contexto();
        var prueba = fila < 0 ? null : estado.pruebas().get(fila);
        estado.seleccionar(prueba);
        limpiarDetalle();
        vista.mostrarEstado(aviso);
        if (prueba != null && prueba.puedeConsultar()) {
            leer(() -> trabajoLectura(() -> leerDetalle(contexto.contrato(), prueba.idPrueba()), (detalle, error) -> {
                if (!vigente(contexto) || seleccion != token) {
                    return;
                }
                if (denegado(error)) {
                    recuperarAcceso(false);
                } else if (error != null) {
                    vista.mostrarEstado(mensaje(error, false));
                } else {
                    presentarDetalle(detalle, aviso);
                }
            }));
        } else {
            lecturaPendiente = null;
            habilitar();
        }
    }

    private static Detalle leerDetalle(GestionInformesImagenes contrato, String id) {
        Optional<InformeMedicoDto> informe = Optional.empty();
        List<ImagenMedicaDto> imagenes = List.of();
        RuntimeException falloInforme = null;
        RuntimeException falloImagenes = null;
        try {
            informe = contrato.consultarInforme(id);
            if (informe.isPresent() && !id.equals(informe.get().idPrueba())) {
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ACCESO_DENEGADO);
            }
        } catch (RuntimeException error) {
            if (denegado(error)) {
                throw error;
            }
            falloInforme = error;
        }
        try {
            imagenes = contrato.listarImagenes(id);
            if (imagenes.stream().anyMatch(imagen -> !id.equals(imagen.idPrueba()))) {
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ACCESO_DENEGADO);
            }
        } catch (RuntimeException error) {
            if (denegado(error)) {
                throw error;
            }
            falloImagenes = error;
        }
        return new Detalle(informe, imagenes, falloInforme, falloImagenes);
    }

    private void presentarDetalle(Detalle detalle, String aviso) {
        if (detalle.falloInforme() == null && detalle.falloImagenes() == null) {
            recuperacionesPendientes.remove(idPrueba());
        }
        if (detalle.falloInforme() == null) {
            aplicarInforme(detalle.informe().orElse(null));
        }
        if (detalle.falloImagenes() == null) {
            estado.establecerImagenes(detalle.imagenes());
            vista.mostrarImagenes(estado.imagenes());
        }
        if (detalle.falloInforme() != null || detalle.falloImagenes() != null) {
            vista.mostrarEstado(aviso.isEmpty() ? "No se pudo consultar todo el detalle. Actualice para reintentar."
                    : aviso + " No se pudo actualizar el detalle.");
        } else if (aviso.isEmpty()) {
            vista.mostrarEstado(detalle.informe().isEmpty() ? "La prueba todavía no tiene informe." : "");
        }
    }

    private void aplicarInforme(InformeMedicoDto informe) {
        var prueba = estado.prueba();
        var reconciliada = new PruebaParaInformeDto(prueba.idPrueba(), prueba.fechaRealizacion(),
                prueba.modalidad(), informe != null, prueba.puedeCrear(), prueba.puedeConsultar());
        estado.establecerPruebas(estado.pruebas().stream()
                .map(fila -> fila.idPrueba().equals(prueba.idPrueba()) ? reconciliada : fila).toList());
        estado.establecerInforme(informe);
        vista.mostrarPruebas(estado.pruebas(), prueba.idPrueba());
        vista.mostrarInforme(informe);
    }

    private void seleccionarImagen(int fila) {
        seleccionImagen++;
        estado.seleccionarImagen(fila < 0 || fila >= estado.imagenes().size() ? null : estado.imagenes().get(fila));
        vista.mostrarRaster(null);
        vista.mostrarEstado("");
        habilitar();
    }

    private void ver() {
        if (sesion == null || estado.imagen() == null || !estado.prueba().puedeConsultar()) {
            return;
        }
        Contexto contexto = contexto();
        long token = seleccion;
        long tokenImagen = seleccionImagen;
        String prueba = idPrueba();
        String imagen = estado.imagen().idImagen();
        vista.mostrarRaster(null);
        vista.mostrarEstado("Consultando imagen…");
        leer(() -> trabajoLectura(() -> {
            var objeto = contexto.contrato().obtenerImagen(prueba, imagen);
            if (!prueba.equals(objeto.imagen().idPrueba()) || !imagen.equals(objeto.imagen().idImagen())) {
                throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.ACCESO_DENEGADO);
            }
            return decodificador.decodificar(objeto);
        }, (raster, error) -> {
            if (!vigente(contexto) || seleccion != token || seleccionImagen != tokenImagen) {
                return;
            }
            if (denegado(error)) {
                recuperarAcceso(false);
            } else {
                vista.mostrarRaster(raster);
                vista.mostrarEstado(error == null ? "Imagen disponible en el visor." : "No se pudo mostrar la imagen.");
            }
        }));
    }

    private void crear() {
        if (!altaDisponible() || !estado.puedeCrearInforme() || dialogoAbierto) {
            return;
        }
        Contexto contexto = contexto();
        long token = seleccion;
        dialogoAbierto = true;
        DatosInformeMedicoDto entrada;
        try {
            entrada = solicitarInforme.get();
        } finally {
            dialogoAbierto = false;
        }
        if (entrada == null || !vigente(contexto) || seleccion != token || !altaDisponible()
                || !estado.puedeCrearInforme()) {
            return;
        }
        String hallazgos = normalizar(entrada.hallazgos());
        String conclusiones = normalizar(entrada.conclusiones());
        if (hallazgos == null || conclusiones == null) {
            vista.mostrarEstado("Hallazgos y conclusiones son obligatorios y admiten hasta 4096 caracteres Unicode.");
            return;
        }
        String prueba = idPrueba();
        escribir(() -> contexto.contrato().crearInforme(prueba, new DatosInformeMedicoDto(hallazgos, conclusiones)),
                informe -> {
                    if (!prueba.equals(informe.idPrueba())) {
                        recuperarAcceso(true);
                        return;
                    }
                    aplicarInforme(informe);
                    refrescarConfirmado(prueba, "Informe guardado.");
                }, false);
    }

    static String normalizar(String texto) {
        if (texto == null) {
            return null;
        }
        String normalizado = texto.replace("\r\n", "\n").replace('\r', '\n').strip();
        int puntos = normalizado.codePointCount(0, normalizado.length());
        return puntos == 0 || puntos > 4096 || normalizado.codePoints().anyMatch(p -> p >= 0xD800 && p <= 0xDFFF)
                ? null : normalizado;
    }

    private void incorporar() {
        if (!altaDisponible() || !estado.puedeIncorporar()) {
            return;
        }
        String referencia = vista.referencia();
        if (!referencia.matches("[A-Za-z0-9_-]{1,128}")) {
            vista.mostrarEstado("Revise la referencia de origen.");
            return;
        }
        String prueba = idPrueba();
        GestionInformesImagenes enlace = contrato;
        escribir(() -> enlace.incorporarImagen(prueba, new DatosIncorporacionImagenDto(referencia)), imagen -> {
            if (!prueba.equals(imagen.idPrueba())) {
                recuperarAcceso(true);
                return;
            }
            vista.limpiarReferencia();
            refrescarConfirmado(prueba, "Imagen incorporada.");
        }, true);
    }

    private void refrescarConfirmado(String prueba, String aviso) {
        Contexto contexto = contexto();
        long token = seleccion;
        vista.mostrarEstado(aviso);
        leer(() -> trabajoLectura(() -> leerDetalle(contexto.contrato(), prueba), (detalle, error) -> {
            if (!vigente(contexto) || seleccion != token) {
                return;
            }
            if (denegado(error)) {
                recuperarAcceso(true);
            } else if (error != null) {
                vista.mostrarEstado("Operación guardada. No se pudo actualizar la vista.");
            } else {
                presentarDetalle(detalle, aviso);
            }
        }));
    }

    private <T> void escribir(Callable<T> entrada, java.util.function.Consumer<T> exito, boolean imagen) {
        Contexto contexto = contexto();
        String id = idPrueba();
        long token = seleccion;
        Object reserva = new Object();
        escrituras.put(sesion, reserva);
        vista.mostrarEstado("Guardando…");
        habilitar();
        trabajo(entrada, (resultado, error) -> {
            escrituras.remove(contexto.sesion(), reserva);
            if (contexto.sesion() == sesionRecuperacion && sesionActual.get().orElse(null) == contexto.sesion()
                    && error != null && (codigo(error) == null
                            || codigo(error) == CodigoErrorInformesImagenes.FALLO_PERSISTENCIA
                            || codigo(error) == CodigoErrorInformesImagenes.CONFLICTO)) {
                recuperacionesPendientes.add(id);
            }
            if (sesion == contexto.sesion() && sesionActual.get().orElse(null) == sesion) {
                if (!vigente(contexto)) {
                    listar(null, "", false);
                } else if (seleccion == token) {
                    terminarEscritura(resultado, error, exito, imagen);
                } else if (idPrueba() != null) {
                    listar(idPrueba(), "", false);
                }
            }
            habilitar();
        });
    }

    private <T> void terminarEscritura(T resultado, Throwable error, java.util.function.Consumer<T> exito,
            boolean imagen) {
        if (error == null) {
            exito.accept(resultado);
        } else if (denegado(error)) {
            recuperarAcceso(false);
        } else if (codigo(error) == CodigoErrorInformesImagenes.CONFLICTO) {
            listar(idPrueba(), mensaje(error, imagen), false);
        } else {
            vista.mostrarEstado(mensaje(error, imagen));
        }
    }

    private void recuperarAcceso(boolean confirmada) {
        limpiar();
        listar(null, "No se puede acceder a este recurso.", confirmada);
    }

    private void leer(Runnable lectura) {
        lecturaPendiente = lectura;
        continuarLecturas();
    }

    private void continuarLecturas() {
        if (!lecturaEnCurso && lecturaPendiente != null) {
            Runnable siguiente = lecturaPendiente;
            lecturaPendiente = null;
            lecturaEnCurso = true;
            siguiente.run();
        }
        habilitar();
    }

    private <T> void trabajo(Callable<T> operacion, BiConsumer<T, Throwable> terminar) {
        lanzar(operacion, terminar, false);
    }

    private <T> void trabajoLectura(Callable<T> operacion, BiConsumer<T, Throwable> terminar) {
        lanzar(operacion, terminar, true);
    }

    private <T> void lanzar(Callable<T> operacion, BiConsumer<T, Throwable> terminar, boolean lectura) {
        var worker = new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override protected void done() {
                T resultado = null;
                Throwable error = null;
                try {
                    resultado = get();
                } catch (ExecutionException fallo) {
                    error = fallo.getCause();
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    error = fallo;
                }
                finalizar(resultado, error);
            }

            private void finalizar(T resultado, Throwable error) {
                try {
                    terminar.accept(resultado, error);
                } finally {
                    if (lectura) {
                        lecturaEnCurso = false;
                        continuarLecturas();
                    }
                }
            }
        };
        try {
            ejecutarWorker.accept(worker);
        } catch (RuntimeException fallo) {
            try {
                terminar.accept(null, fallo);
            } finally {
                if (lectura) {
                    lecturaEnCurso = false;
                    continuarLecturas();
                }
            }
        }
    }

    private boolean altaDisponible() {
        return sesion != null && !escrituraPendiente(sesion) && !lecturaEnCurso
                && !recuperacionesPendientes.contains(idPrueba());
    }

    private void habilitar() {
        boolean alta = altaDisponible();
        vista.habilitar(alta && estado.puedeCrearInforme(), alta && estado.puedeIncorporar(),
                sesion != null && estado.imagen() != null && !lecturaEnCurso,
                sesion != null && !escrituraPendiente(sesion));
    }

    boolean escrituraPendiente(SesionUsuario usuario) {
        return escrituras.containsKey(usuario);
    }

    private Contexto contexto() {
        return new Contexto(sesion, contrato, activacion);
    }

    private boolean vigente(Contexto contexto) {
        return sesion == contexto.sesion() && activacion == contexto.activacion()
                && sesionActual.get().orElse(null) == sesion;
    }

    private String idPrueba() {
        return estado.prueba() == null ? null : estado.prueba().idPrueba();
    }

    private static boolean denegado(Throwable error) {
        return codigo(error) == CodigoErrorInformesImagenes.ACCESO_DENEGADO;
    }

    private static CodigoErrorInformesImagenes codigo(Throwable error) {
        return error instanceof ErrorInformesImagenes rechazo ? rechazo.codigo() : null;
    }

    private static String mensaje(Throwable error, boolean imagen) {
        var codigo = codigo(error);
        return codigo == null ? "No se pudo completar la operación. Actualice para comprobar el estado." : switch (codigo) {
            case ACCESO_DENEGADO -> "No se puede acceder a este recurso.";
            case ENTRADA_INVALIDA -> imagen ? "Revise la referencia o el formato de la imagen."
                    : "Revise los campos del informe.";
            case CONFLICTO -> "Los datos han cambiado o el recurso ya existe. Se consultará su estado.";
            case LIMITE_SUPERADO -> "Se ha alcanzado un límite para incorporar la imagen.";
            case ORIGEN_NO_DISPONIBLE -> "El origen de la imagen no está disponible. Inténtelo más tarde.";
            case FALLO_PERSISTENCIA -> "No se pudo completar la operación. Actualice para comprobar el estado.";
        };
    }

    private record Contexto(SesionUsuario sesion, GestionInformesImagenes contrato, long activacion) { }
    private record Detalle(Optional<InformeMedicoDto> informe, List<ImagenMedicaDto> imagenes,
            RuntimeException falloInforme, RuntimeException falloImagenes) { }
}

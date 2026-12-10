package es.uclm.esi.iso2.controlador;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.ContenidoImagenDicomDto;
import es.uclm.esi.iso2.contratos.DatosIncorporacionImagenDto;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.ImagenMedicaDto;
import es.uclm.esi.iso2.contratos.InformeMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.OrigenImagenDto;
import es.uclm.esi.iso2.contratos.PruebaParaInformeDto;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadRealizacion;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.modelo.ImagenMedica;
import es.uclm.esi.iso2.modelo.InformeMedico;
import es.uclm.esi.iso2.servicio.RegistradorAuditoria;
import es.uclm.esi.iso2.servicio.ServicioInformesImagenes;
import es.uclm.esi.iso2.servicio.ServicioSesiones;
import es.uclm.esi.iso2.servicio.ServicioSesiones.AdmisionMedicaAuditada;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.ACCESO_DENEGADO;
import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.FALLO_PERSISTENCIA;

public final class GestionInformesImagenesAdaptador implements GestionInformesImagenes {
    private final ServicioInformesImagenes servicio;
    private final ServicioSesiones sesiones;
    private final ResolutorIdentidadRealizacion identidades;
    private final String referencia;
    private final RegistradorAuditoria auditoria;
    private final Clock relojAuditoria;

    public GestionInformesImagenesAdaptador(ServicioInformesImagenes servicio, ServicioSesiones sesiones,
            ResolutorIdentidadRealizacion identidades, String referencia) {
        this(servicio, sesiones, identidades, referencia, null, null);
    }

    public GestionInformesImagenesAdaptador(ServicioInformesImagenes servicio, ServicioSesiones sesiones,
            ResolutorIdentidadRealizacion identidades, String referencia, RegistradorAuditoria auditoria,
            Clock relojAuditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.identidades = Objects.requireNonNull(identidades);
        this.referencia = referencia;
        this.auditoria = auditoria;
        this.relojAuditoria = auditoria == null ? null : Objects.requireNonNull(relojAuditoria);
    }

    @Override public List<PruebaParaInformeDto> consultarPruebas() {
        return ejecutar(OperacionAuditoria.CU09_CONSULTAR_PRUEBAS, TipoObjetoAuditoria.PRUEBA, lista -> null,
                (medico, readmitir) -> servicio.consultarPruebas(medico).stream().map(p ->
                new PruebaParaInformeDto(p.prueba().getIdPrueba(), p.prueba().getFechaRealizacion(),
                        ModalidadPruebaDto.valueOf(p.prueba().getModalidad().name()), p.informeDisponible(),
                        p.puedeCrear(), true)).toList());
    }

    @Override public InformeMedicoDto crearInforme(String idPrueba, DatosInformeMedicoDto datos) {
        if (auditoria == null) {
            return ejecutar(() -> informe(servicio.crearInforme(admitir(), idPrueba,
                    datos == null ? null : datos.hallazgos(), datos == null ? null : datos.conclusiones())));
        }
        return ejecutar(OperacionAuditoria.CU09_CREAR_INFORME, TipoObjetoAuditoria.INFORME,
                (CreacionInformeAuditada creacion) -> creacion.informe().idInforme(),
                (medico, readmitir) -> {
                    var creacion = servicio.crearInformeConResultado(medico, idPrueba,
                            datos == null ? null : datos.hallazgos(), datos == null ? null : datos.conclusiones());
                    return new CreacionInformeAuditada(informe(creacion.informe()), creacion.creado());
                }).informe();
    }

    @Override public Optional<InformeMedicoDto> consultarInforme(String idPrueba) {
        return ejecutar(OperacionAuditoria.CU09_CONSULTAR_INFORME, TipoObjetoAuditoria.INFORME,
                resultado -> resultado.map(InformeMedicoDto::idInforme).orElse(null),
                (medico, readmitir) -> servicio.consultarInforme(medico, idPrueba)
                        .map(GestionInformesImagenesAdaptador::informe));
    }

    @Override public ImagenMedicaDto incorporarImagen(String idPrueba, DatosIncorporacionImagenDto datos) {
        return ejecutar(OperacionAuditoria.CU09_INCORPORAR_IMAGEN, TipoObjetoAuditoria.IMAGEN, ImagenMedicaDto::idImagen,
                (medico, readmitir) -> imagen(servicio.incorporarImagen(medico, idPrueba,
                        datos == null ? null : datos.referenciaOrigen(), readmitir)));
    }

    @Override public List<ImagenMedicaDto> listarImagenes(String idPrueba) {
        return ejecutar(OperacionAuditoria.CU09_LISTAR_IMAGENES, TipoObjetoAuditoria.PRUEBA, lista -> null,
                (medico, readmitir) -> servicio.listarImagenes(medico, idPrueba).stream()
                        .map(GestionInformesImagenesAdaptador::imagen).toList());
    }

    @Override public ContenidoImagenDicomDto obtenerImagen(String idPrueba, String idImagen) {
        return ejecutar(OperacionAuditoria.CU09_OBTENER_IMAGEN, TipoObjetoAuditoria.IMAGEN,
                resultado -> resultado.imagen().idImagen(), (medico, readmitir) -> {
                    var imagen = servicio.obtenerImagen(medico, idPrueba, idImagen);
                    return new ContenidoImagenDicomDto(imagen(imagen), imagen.contenido());
                });
    }

    private String admitir() {
        try {
            String dni = sesiones.admitirMedico(referencia).orElseThrow();
            return resolverProfesional(dni).orElseThrow();
        } catch (RuntimeException fallo) {
            throw new ErrorInformesImagenes(ACCESO_DENEGADO);
        }
    }

    private Optional<String> resolverProfesional(String login) {
        return identidades.resolverIdMedicoAutorizado(login).filter(id -> !id.isBlank())
                .filter(id -> servicio.acreditaIdentidad(login, id));
    }

    private String admitirAuditada(Consumer<AdmisionMedicaAuditada> observar, Runnable observarFallo) {
        Optional<String> profesional;
        try {
            var admision = sesiones.admitirMedicoAuditado(referencia, observar);
            profesional = Optional.ofNullable(admision.medico())
                    .flatMap(medico -> resolverProfesional(medico.loginCanonico()));
        } catch (RuntimeException fallo) {
            observarFallo.run();
            throw new ErrorInformesImagenes(ACCESO_DENEGADO);
        }
        return profesional.orElseThrow(() -> new ErrorInformesImagenes(ACCESO_DENEGADO));
    }

    private <T> T ejecutar(OperacionAuditoria operacion, TipoObjetoAuditoria objeto, Function<T, String> idObjeto,
            BiFunction<String, Supplier<String>, T> negocio) {
        if (auditoria == null) {
            return ejecutar(() -> negocio.apply(admitir(), this::admitir));
        }

        var observada = new AtomicReference<AdmisionMedicaAuditada>();
        var falloAdmision = new AtomicBoolean();
        boolean negocioInvocado = false;
        T respuesta;
        try {
            String medico = admitirAuditada(observada::set, () -> falloAdmision.set(true));
            negocioInvocado = true;
            // La readmisión conserva la comprobación, sin sustituir el contexto de la primera.
            respuesta = negocio.apply(medico, () -> admitirAuditada(ignorada -> { }, () -> falloAdmision.set(true)));
        } catch (RuntimeException fallo) {
            registrar(operacion, objeto, observada.get(), null, idObjeto, fallo, falloAdmision.get(), negocioInvocado);
            if (fallo instanceof ErrorInformesImagenes contractual) {
                throw contractual;
            }
            throw new ErrorInformesImagenes(FALLO_PERSISTENCIA);
        }
        registrar(operacion, objeto, observada.get(), respuesta, idObjeto, null, false, true);
        return respuesta;
    }

    private <T> void registrar(OperacionAuditoria operacion, TipoObjetoAuditoria objeto, AdmisionMedicaAuditada contexto,
            T respuesta, Function<T, String> idObjeto, RuntimeException fallo, boolean falloAdmision,
            boolean negocioInvocado) {
        auditoria.registrar(() -> {
            String actor = contexto == null ? null : contexto.idActor();
            boolean escritura = operacion == OperacionAuditoria.CU09_CREAR_INFORME
                    || operacion == OperacionAuditoria.CU09_INCORPORAR_IMAGEN;
            ResultadoAuditoria resultado = ResultadoAuditoria.EXITO;
            CertezaEfectoAuditoria certeza = operacion == OperacionAuditoria.CU09_CREAR_INFORME
                    ? CertezaEfectoAuditoria.CONFIRMADO : CertezaEfectoAuditoria.NO_APLICA;
            MotivoAuditoria motivo = null;
            if (fallo != null) {
                motivo = motivoDelFallo(fallo, falloAdmision);
                boolean tecnico = motivo == MotivoAuditoria.FALLO_TECNICO;
                resultado = tecnico || motivo == MotivoAuditoria.DEPENDENCIA_NO_DISPONIBLE
                        ? ResultadoAuditoria.FALLO : ResultadoAuditoria.RECHAZO;
                certeza = escritura ? CertezaEfectoAuditoria.SIN_EFECTO : CertezaEfectoAuditoria.NO_APLICA;
                if (escritura && negocioInvocado && tecnico && !falloAdmision) {
                    certeza = CertezaEfectoAuditoria.INCIERTO;
                }
            } else if (respuesta instanceof CreacionInformeAuditada creacion && !creacion.creado()) {
                resultado = ResultadoAuditoria.SIN_CAMBIO;
                certeza = CertezaEfectoAuditoria.SIN_EFECTO;
            }
            var instante = relojAuditoria.instant();
            String identificador = fallo == null ? idObjeto.apply(respuesta) : null;
            return new HechoAuditoria(instante, operacion,
                    actor == null ? OrigenAuditoria.DESCONOCIDO : OrigenAuditoria.USUARIO,
                    actor, actor == null ? null : contexto.rolActor(), objeto,
                    HechoAuditoria.esIdentificadorInternoValido(identificador) ? identificador : null,
                    null, resultado, certeza, motivo);
        });
    }

    private static MotivoAuditoria motivoDelFallo(RuntimeException fallo, boolean falloAdmision) {
        if (falloAdmision || !(fallo instanceof ErrorInformesImagenes contractual)) {
            return MotivoAuditoria.FALLO_TECNICO;
        }
        return switch (contractual.codigo()) {
            case ACCESO_DENEGADO -> MotivoAuditoria.ACCESO_DENEGADO;
            case ENTRADA_INVALIDA -> MotivoAuditoria.ENTRADA_INVALIDA;
            case CONFLICTO -> MotivoAuditoria.CONFLICTO;
            case LIMITE_SUPERADO -> MotivoAuditoria.LIMITE_SUPERADO;
            case ORIGEN_NO_DISPONIBLE -> MotivoAuditoria.DEPENDENCIA_NO_DISPONIBLE;
            case FALLO_PERSISTENCIA -> MotivoAuditoria.FALLO_TECNICO;
        };
    }

    private static <T> T ejecutar(Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (ErrorInformesImagenes error) {
            throw error;
        } catch (RuntimeException error) {
            throw new ErrorInformesImagenes(FALLO_PERSISTENCIA);
        }
    }

    private static InformeMedicoDto informe(InformeMedico i) {
        return new InformeMedicoDto(i.id(), i.idPrueba(), i.autor(), i.fecha(), i.hallazgos(), i.conclusiones());
    }

    private static ImagenMedicaDto imagen(ImagenMedica i) {
        return new ImagenMedicaDto(i.id(), i.idPrueba(), i.uid(), i.tamano(),
                OrigenImagenDto.PROVEEDOR_SINTETICO, i.fecha());
    }

    private record CreacionInformeAuditada(InformeMedicoDto informe, boolean creado) { }
}

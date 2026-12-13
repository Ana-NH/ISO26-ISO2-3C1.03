package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.ACCESO_DENEGADO;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.CAMBIO_NO_PERMITIDO;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.CONFLICTO;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.ENTRADA_INVALIDA;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.FALLO_PERSISTENCIA;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.USUARIO_NO_ENCONTRADO;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.CAMBIO_APLICADO;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.SIN_CAMBIO;

import java.time.Clock;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.ErrorRolesPermisos;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.PermisoDto;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.PermisosRolDto;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.ResultadoPermisosRolDto;
import es.uclm.esi.iso2.contratos.ResultadoRolUsuarioDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.contratos.UsuarioAutenticableDto;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.servicio.DespachoProtegido.Enlace;
import es.uclm.esi.iso2.servicio.EstadoSeguridadEnMemoria.PlanCambio;
import es.uclm.esi.iso2.servicio.PoliticaAutorizacion.DecisionAdmision;

final class ServicioRolesPermisos {
    private final EstadoSeguridadEnMemoria estado;
    private final RepositorioPrivilegiosEnMemoria repositorio;
    private final ServicioSesiones sesiones;
    private final RegistradorAuditoria auditoria;
    private final Clock relojAuditoria;

    private final DespachoProtegido despacho;
    private final Enlace<Void, List<UsuarioAutenticableDto>> usuarios;
    private final Enlace<Void, List<Rol>> roles;
    private final Enlace<Void, List<PermisoDto>> catalogo;
    private final Enlace<Rol, PermisosRolDto> permisosRol;
    private final Enlace<CambioRol, ResultadoRolUsuarioDto> cambiarRol;
    private final Enlace<CambioPermiso, ResultadoPermisosRolDto> conceder;
    private final Enlace<CambioPermiso, ResultadoPermisosRolDto> retirar;

    ServicioRolesPermisos(EstadoSeguridadEnMemoria estado,
            RepositorioPrivilegiosEnMemoria repositorio, ServicioSesiones sesiones, DespachoProtegido despacho) {
        this(estado, repositorio, sesiones, despacho, null, null);
    }

    ServicioRolesPermisos(EstadoSeguridadEnMemoria estado, RepositorioPrivilegiosEnMemoria repositorio,
            ServicioSesiones sesiones, DespachoProtegido despacho, RegistradorAuditoria auditoria,
            Clock relojAuditoria) {
        this.estado = estado;
        this.repositorio = repositorio;
        this.sesiones = sesiones;
        this.despacho = despacho;
        this.auditoria = auditoria;
        this.relojAuditoria = relojAuditoria;
        usuarios = enlazarConsulta(RutaProtegida.CONSULTAR_USUARIOS,
                (privilegios, nada) -> privilegios.usuarios().stream().map(UsuarioAutenticable::dto).toList());
        roles = enlazarConsulta(RutaProtegida.CONSULTAR_ROLES, (privilegios, nada) -> List.of(Rol.values()));
        catalogo = enlazarConsulta(RutaProtegida.CONSULTAR_CATALOGO,
                (privilegios, nada) -> Arrays.stream(PermisoFuncional.values())
                        .sorted(Comparator.comparing(PermisoFuncional::name))
                        .map(permiso -> PoliticaAutorizacion.describir(permiso, despacho.cobertura()))
                        .filter(permiso -> permiso.permiso() != PermisoFuncional.CU16_GENERAR_INFORMES
                                || permiso.aplicado())
                        .toList());
        permisosRol = enlazarConsulta(RutaProtegida.CONSULTAR_PERMISOS_ROL, (privilegios, rol) -> {
            if (rol == null) {
                throw new ErrorRolesPermisos(ENTRADA_INVALIDA);
            }
            return privilegios.perfil(rol).dto();
        });
        cambiarRol = enlazarCambio(RutaProtegida.CAMBIAR_ROL, this::prepararRol);
        conceder = enlazarCambio(RutaProtegida.CONCEDER_PERMISO,
                (actual, actor, cambio) -> prepararPermiso(actual, cambio, true));
        retirar = enlazarCambio(RutaProtegida.RETIRAR_PERMISO,
                (actual, actor, cambio) -> prepararPermiso(actual, cambio, false));
    }

    List<UsuarioAutenticableDto> consultarUsuarios(String referencia) {
        return usuarios.ejecutar(referencia, null);
    }

    List<Rol> consultarRoles(String referencia) {
        return roles.ejecutar(referencia, null);
    }

    List<PermisoDto> consultarCatalogoPermisos(String referencia) {
        return catalogo.ejecutar(referencia, null);
    }

    PermisosRolDto consultarPermisosRol(String referencia, Rol rol) {
        return permisosRol.ejecutar(referencia, rol);
    }

    ResultadoRolUsuarioDto cambiarRolUsuario(String referencia, String idUsuario, Rol rol, long revisionEsperada) {
        return cambiarRol.ejecutar(referencia, new CambioRol(idUsuario, rol, revisionEsperada));
    }

    ResultadoPermisosRolDto concederPermiso(String referencia, Rol rol,
            PermisoFuncional permiso, long revisionEsperada) {
        return conceder.ejecutar(referencia, new CambioPermiso(rol, permiso, revisionEsperada));
    }

    ResultadoPermisosRolDto retirarPermiso(String referencia, Rol rol,
            PermisoFuncional permiso, long revisionEsperada) {
        return retirar.ejecutar(referencia, new CambioPermiso(rol, permiso, revisionEsperada));
    }

    private PlanCambio<ResultadoRolUsuarioDto> prepararRol(
            InstantaneaSeguridad actual, PrincipalAutenticado actor, CambioRol cambio) {
        String idUsuario = cambio.idUsuario();
        Rol rol = cambio.rol();
        long revisionEsperada = cambio.revision();
        if (!UsuarioAutenticable.idValido(idUsuario) || rol == null || revisionEsperada < 0) {
            throw new ErrorRolesPermisos(ENTRADA_INVALIDA);
        }
        var usuario = actual.privilegios().usuario(idUsuario)
                .orElseThrow(() -> new ErrorRolesPermisos(USUARIO_NO_ENCONTRADO));
        if (actor.idUsuario().equals(idUsuario) || !usuario.habilitado()) {
            throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO);
        }
        if (usuario.rol() == rol) {
            return PlanCambio.sinCambios(new ResultadoRolUsuarioDto(SIN_CAMBIO, usuario.dto()));
        }
        if (!usuario.admiteRol(rol)) {
            throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO);
        }
        comprobarRevision(usuario.revision(), revisionEsperada);
        var cambiado = usuario.conRol(rol);
        var privilegios = repositorio.prepararRol(actual.privilegios(), cambiado);
        if (!repositorio.tieneAdministradorOperativo(privilegios)) {
            throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO);
        }
        var candidata = new InstantaneaSeguridad(privilegios, sesiones.sinSesionesDeUsuario(actual, idUsuario));
        return new PlanCambio<>(candidata, new ResultadoRolUsuarioDto(CAMBIO_APLICADO, cambiado.dto()));
    }

    private PlanCambio<ResultadoPermisosRolDto> prepararPermiso(
            InstantaneaSeguridad actual, CambioPermiso cambio, boolean conceder) {
        Rol rol = cambio.rol();
        PermisoFuncional permiso = cambio.permiso();
        long revisionEsperada = cambio.revision();
        if (rol == null || permiso == null || revisionEsperada < 0) {
            throw new ErrorRolesPermisos(ENTRADA_INVALIDA);
        }
        var perfil = actual.privilegios().perfil(rol);
        if (!perfil.editable() || PoliticaAutorizacion.ESENCIALES.contains(permiso)
                || !PoliticaAutorizacion.esElegible(rol, permiso)
                || !PoliticaAutorizacion.estaAplicado(permiso, despacho.cobertura())) {
            throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO);
        }
        if (perfil.permisos().contains(permiso) == conceder) {
            return PlanCambio.sinCambios(new ResultadoPermisosRolDto(SIN_CAMBIO, perfil.dto()));
        }
        comprobarRevision(perfil.revision(), revisionEsperada);
        var permisos = new HashSet<>(perfil.permisos());
        if (conceder) {
            permisos.add(permiso);
        } else {
            permisos.remove(permiso);
        }
        var cambiado = perfil.conPermisos(permisos);
        var privilegios = repositorio.prepararPerfil(actual.privilegios(), cambiado);
        if (!repositorio.tieneAdministradorOperativo(privilegios)) {
            throw new ErrorRolesPermisos(CAMBIO_NO_PERMITIDO);
        }
        var candidata = new InstantaneaSeguridad(privilegios, sesiones.sinSesionesDeRol(actual, rol));
        return new PlanCambio<>(candidata, new ResultadoPermisosRolDto(CAMBIO_APLICADO, cambiado.dto()));
    }

    private <A, T> Enlace<A, T> enlazarConsulta(RutaProtegida ruta, BiFunction<InstantaneaPrivilegios, A, T> consulta) {
        return enlazar(ruta, false, (referencia, vinculada, argumento, observar) ->
                consultar(referencia, vinculada, privilegios -> consulta.apply(privilegios, argumento), observar));
    }

    private <A, T> Enlace<A, T> enlazarCambio(RutaProtegida ruta, PrepararCambio<A, T> preparacion) {
        return enlazar(ruta, true, (referencia, vinculada, argumento, observar) ->
                cambiar(referencia, vinculada, (actual, actor) -> preparacion.aplicar(actual, actor, argumento),
                        observar));
    }

    private <A, T> Enlace<A, T> enlazar(RutaProtegida ruta, boolean mutacion, Operacion<A, T> operacion) {
        if (auditoria == null) {
            return despacho.vincular(ruta, (referencia, vinculada, argumento) ->
                    operacion.ejecutar(referencia, vinculada, argumento, null));
        }
        return despacho.vincular(ruta, (referencia, vinculada, argumento) -> {
            var observada = new AtomicReference<DecisionAdmision>();
            T respuesta;
            try {
                respuesta = operacion.ejecutar(referencia, vinculada, argumento, observada::set);
            } catch (ErrorRolesPermisos fallo) {
                registrar(vinculada, mutacion, observada.get(), argumento, null, fallo);
                throw fallo;
            }
            registrar(vinculada, mutacion, observada.get(), argumento, respuesta, null);
            return respuesta;
        });
    }

    private void registrar(RutaProtegida ruta, boolean mutacion, DecisionAdmision decision, Object argumento,
            Object respuesta, ErrorRolesPermisos fallo) {
        auditoria.registrar(() -> {
            var operacion = switch (ruta) {
                case CONSULTAR_USUARIOS -> OperacionAuditoria.CU18_CONSULTAR_USUARIOS;
                case CONSULTAR_ROLES -> OperacionAuditoria.CU18_CONSULTAR_ROLES;
                case CONSULTAR_CATALOGO -> OperacionAuditoria.CU18_CONSULTAR_CATALOGO;
                case CONSULTAR_PERMISOS_ROL -> OperacionAuditoria.CU18_CONSULTAR_PERMISOS_ROL;
                case CAMBIAR_ROL -> OperacionAuditoria.CU18_CAMBIAR_ROL;
                case CONCEDER_PERMISO -> OperacionAuditoria.CU18_CONCEDER_PERMISO;
                case RETIRAR_PERMISO -> OperacionAuditoria.CU18_RETIRAR_PERMISO;
                default -> throw new IllegalArgumentException("Ruta ajena a la auditoría de privilegios.");
            };
            var objeto = switch (operacion) {
                case CU18_CONSULTAR_USUARIOS, CU18_CAMBIAR_ROL -> TipoObjetoAuditoria.USUARIO;
                case CU18_CONSULTAR_ROLES -> TipoObjetoAuditoria.ROLES;
                case CU18_CONSULTAR_CATALOGO -> TipoObjetoAuditoria.CATALOGO_PERMISOS;
                case CU18_CONSULTAR_PERMISOS_ROL -> TipoObjetoAuditoria.PERFIL_ROL;
                case CU18_CONCEDER_PERMISO, CU18_RETIRAR_PERMISO -> TipoObjetoAuditoria.PERMISO_ROL;
                default -> throw new IllegalArgumentException("Operación ajena a la auditoría de privilegios.");
            };
            var actor = decision == null ? null : decision.actorAuditoria();
            ResultadoAuditoria resultado;
            MotivoAuditoria motivo = null;
            String idObjeto = null;
            CertezaEfectoAuditoria certeza = mutacion ? CertezaEfectoAuditoria.SIN_EFECTO
                    : CertezaEfectoAuditoria.NO_APLICA;
            if (fallo != null) {
                resultado = fallo.codigo() == FALLO_PERSISTENCIA ? ResultadoAuditoria.FALLO : ResultadoAuditoria.RECHAZO;
                motivo = switch (fallo.codigo()) {
                    case ACCESO_DENEGADO -> MotivoAuditoria.ACCESO_DENEGADO;
                    case CAMBIO_NO_PERMITIDO -> MotivoAuditoria.REGLA_DE_NEGOCIO;
                    case CONFLICTO -> MotivoAuditoria.CONFLICTO;
                    case ENTRADA_INVALIDA -> MotivoAuditoria.ENTRADA_INVALIDA;
                    case FALLO_PERSISTENCIA -> MotivoAuditoria.FALLO_TECNICO;
                    case USUARIO_NO_ENCONTRADO -> MotivoAuditoria.OBJETIVO_NO_DISPONIBLE;
                };
            } else {
                resultado = ResultadoAuditoria.EXITO;
                if (respuesta instanceof ResultadoRolUsuarioDto cambio) {
                    String idUsuario = cambio.usuario().idUsuario();
                    idObjeto = HechoAuditoria.esIdentificadorInternoValido(idUsuario) ? idUsuario : null;
                    resultado = cambio.estado() == CAMBIO_APLICADO ? ResultadoAuditoria.EXITO
                            : ResultadoAuditoria.SIN_CAMBIO;
                } else if (respuesta instanceof ResultadoPermisosRolDto cambio) {
                    idObjeto = cambio.perfil().rol().name() + ":" + ((CambioPermiso) argumento).permiso().name();
                    resultado = cambio.estado() == CAMBIO_APLICADO ? ResultadoAuditoria.EXITO
                            : ResultadoAuditoria.SIN_CAMBIO;
                } else if (respuesta instanceof PermisosRolDto perfil) {
                    idObjeto = perfil.rol().name();
                }
                if (mutacion && resultado == ResultadoAuditoria.EXITO) {
                    certeza = CertezaEfectoAuditoria.CONFIRMADO;
                }
            }
            return new HechoAuditoria(relojAuditoria.instant(), operacion,
                    actor == null ? OrigenAuditoria.DESCONOCIDO : OrigenAuditoria.USUARIO,
                    actor == null ? null : actor.idUsuario(), actor == null ? null : actor.rol(),
                    objeto, idObjeto, null, resultado, certeza, motivo);
        });
    }

    private record CambioRol(String idUsuario, Rol rol, long revision) {
    }

    private record CambioPermiso(Rol rol, PermisoFuncional permiso, long revision) {
    }

    @FunctionalInterface
    private interface PrepararCambio<A, T> {
        PlanCambio<T> aplicar(InstantaneaSeguridad actual, PrincipalAutenticado actor, A argumento);
    }

    @FunctionalInterface
    private interface Operacion<A, T> {
        T ejecutar(String referencia, RutaProtegida ruta, A argumento, Consumer<DecisionAdmision> observar);
    }

    private <T> T consultar(String referencia, RutaProtegida ruta, Function<InstantaneaPrivilegios, T> operacion,
            Consumer<DecisionAdmision> observar) {
        try {
            return sesiones.conAdmision(referencia, ruta.rol(), ruta.permisos(), acceso -> {
                if (observar != null) {
                    observar.accept(acceso.decision());
                }
                exigirAdministrador(acceso.decision());
                return operacion.apply(acceso.privilegios());
            });
        } catch (ErrorRolesPermisos error) {
            throw error;
        } catch (RuntimeException error) {
            throw new ErrorRolesPermisos(FALLO_PERSISTENCIA);
        }
    }

    private <T> T cambiar(String referencia, RutaProtegida ruta,
            BiFunction<InstantaneaSeguridad, PrincipalAutenticado, PlanCambio<T>> preparar,
            Consumer<DecisionAdmision> observar) {
        try {
            String clave = ServicioSesiones.claveDe(referencia);
            return estado.cambiarPrivilegios(actual -> {
                var decision = sesiones.evaluar(actual, clave, ruta);
                if (observar != null) {
                    observar.accept(decision);
                }
                var actor = exigirAdministrador(decision);
                var plan = preparar.apply(actual, actor);
                var candidata = plan.candidata() == null ? actual : plan.candidata();
                return new PlanCambio<>(sesiones.renovarEnCambio(candidata, clave), plan.resultado());
            });
        } catch (ErrorRolesPermisos error) {
            throw error;
        } catch (RuntimeException error) {
            throw new ErrorRolesPermisos(FALLO_PERSISTENCIA);
        }
    }

    private static PrincipalAutenticado exigirAdministrador(DecisionAdmision decision) {
        if (!decision.admitida()) {
            throw new ErrorRolesPermisos(ACCESO_DENEGADO);
        }
        return decision.principal();
    }

    private static void comprobarRevision(long actual, long esperada) {
        if (actual != esperada) {
            throw new ErrorRolesPermisos(CONFLICTO);
        }
    }
}

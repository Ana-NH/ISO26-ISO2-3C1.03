package es.uclm.esi.iso2.modelo;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;

/** Hecho de servidor cuya procedencia acredita la frontera que lo construye. */
public record HechoAuditoria(
        Instant instante,
        OperacionAuditoria operacion,
        OrigenAuditoria origen,
        String idActor,
        Rol rolActor,
        TipoObjetoAuditoria tipoObjeto,
        String idObjeto,
        String idRelacionado,
        ResultadoAuditoria resultado,
        CertezaEfectoAuditoria certeza,
        MotivoAuditoria motivo) {

    private static final int LONGITUD_MAXIMA_ID = 128;
    private static final Pattern ID_INTERNO = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    public HechoAuditoria {
        Objects.requireNonNull(instante);
        Objects.requireNonNull(operacion);
        Objects.requireNonNull(origen);
        Objects.requireNonNull(tipoObjeto);
        Objects.requireNonNull(resultado);
        Objects.requireNonNull(certeza);

        validarActor(origen, idActor, rolActor);
        validarResultado(resultado, certeza);
        validarObjeto(operacion, tipoObjeto, resultado, idObjeto);
        if (operacion == OperacionAuditoria.CU07_EMITIR_SOLICITUD
                ? origen != OrigenAuditoria.SISTEMA : origen == OrigenAuditoria.SISTEMA) {
            throw new IllegalArgumentException("El origen no corresponde a la operación.");
        }
        if (idRelacionado != null) {
            if (operacion != OperacionAuditoria.CU07_EMITIR_SOLICITUD) {
                throw new IllegalArgumentException("La operación no admite un objeto relacionado.");
            }
            validarIdentificador(idRelacionado);
        }
    }

    private static void validarActor(OrigenAuditoria origen, String idActor, Rol rolActor) {
        if (origen == OrigenAuditoria.USUARIO) {
            validarIdentificador(Objects.requireNonNull(idActor));
            Objects.requireNonNull(rolActor);
        } else if (idActor != null || rolActor != null) {
            throw new IllegalArgumentException("El origen no admite datos de un usuario.");
        }
    }

    private static void validarResultado(ResultadoAuditoria resultado, CertezaEfectoAuditoria certeza) {
        boolean compatible = switch (resultado) {
            case EXITO -> certeza == CertezaEfectoAuditoria.CONFIRMADO || certeza == CertezaEfectoAuditoria.NO_APLICA;
            case SIN_CAMBIO -> certeza == CertezaEfectoAuditoria.SIN_EFECTO;
            case RECHAZO -> certeza == CertezaEfectoAuditoria.SIN_EFECTO || certeza == CertezaEfectoAuditoria.NO_APLICA;
            case FALLO -> certeza != CertezaEfectoAuditoria.CONFIRMADO;
        };
        if (!compatible) {
            throw new IllegalArgumentException("La certeza no es compatible con el resultado.");
        }
    }

    private static void validarObjeto(OperacionAuditoria operacion, TipoObjetoAuditoria tipoObjeto,
            ResultadoAuditoria resultado, String idObjeto) {
        TipoObjetoAuditoria esperado = switch (operacion) {
            case CU00_ABRIR_SESION, CU00_CERRAR_SESION -> TipoObjetoAuditoria.SESION;
            case CU01_CONSULTAR_CITAS, CU01_CONFIRMAR_CITA,
                    CU01_SOLICITAR_CAMBIO_CITA, CU01_CANCELAR_CITA -> TipoObjetoAuditoria.CITA;
            case CU18_CONSULTAR_USUARIOS, CU18_CAMBIAR_ROL -> TipoObjetoAuditoria.USUARIO;
            case CU18_CONSULTAR_ROLES -> TipoObjetoAuditoria.ROLES;
            case CU18_CONSULTAR_CATALOGO -> TipoObjetoAuditoria.CATALOGO_PERMISOS;
            case CU18_CONSULTAR_PERMISOS_ROL -> TipoObjetoAuditoria.PERFIL_ROL;
            case CU18_CONCEDER_PERMISO, CU18_RETIRAR_PERMISO -> TipoObjetoAuditoria.PERMISO_ROL;
            case CU07_PRESCRIBIR -> TipoObjetoAuditoria.PRESCRIPCION;
            case CU07_EMITIR_SOLICITUD -> TipoObjetoAuditoria.SOLICITUD;
            case CU09_CONSULTAR_PRUEBAS, CU09_LISTAR_IMAGENES -> TipoObjetoAuditoria.PRUEBA;
            case CU09_CREAR_INFORME, CU09_CONSULTAR_INFORME -> TipoObjetoAuditoria.INFORME;
            case CU09_INCORPORAR_IMAGEN, CU09_OBTENER_IMAGEN -> TipoObjetoAuditoria.IMAGEN;
            case CU19_CONSULTAR_EVENTOS -> TipoObjetoAuditoria.REGISTRO_AUDITORIA;
        };
        if (tipoObjeto != esperado) {
            throw new IllegalArgumentException("El tipo de objeto no corresponde a la operación.");
        }
        if (idObjeto == null) {
            return;
        }

        boolean admiteIdentificador = switch (operacion) {
            case CU18_CAMBIAR_ROL, CU18_CONCEDER_PERMISO, CU18_RETIRAR_PERMISO, CU09_CREAR_INFORME ->
                resultado == ResultadoAuditoria.EXITO || resultado == ResultadoAuditoria.SIN_CAMBIO;
            case CU18_CONSULTAR_PERMISOS_ROL, CU07_PRESCRIBIR, CU07_EMITIR_SOLICITUD,
                    CU09_CONSULTAR_INFORME, CU09_INCORPORAR_IMAGEN, CU09_OBTENER_IMAGEN ->
                resultado == ResultadoAuditoria.EXITO;
            default -> false;
        };
        if (!admiteIdentificador) {
            throw new IllegalArgumentException("La operación y el resultado no admiten un identificador de objeto.");
        }
        switch (tipoObjeto) {
            case PERFIL_ROL, PERMISO_ROL -> validarIdentificadorPrivilegios(tipoObjeto, idObjeto);
            default -> validarIdentificador(idObjeto);
        }
    }

    public static boolean esIdentificadorInternoValido(String identificador) {
        return identificador != null && identificador.length() <= LONGITUD_MAXIMA_ID
                && ID_INTERNO.matcher(identificador).matches();
    }

    private static void validarIdentificador(String identificador) {
        if (!esIdentificadorInternoValido(identificador)) {
            throw new IllegalArgumentException("Formato de identificador de auditoría inválido.");
        }
    }

    private static void validarIdentificadorPrivilegios(TipoObjetoAuditoria tipoObjeto, String identificador) {
        if (identificador.length() > LONGITUD_MAXIMA_ID) {
            throw new IllegalArgumentException("Identificador de privilegios demasiado largo.");
        }
        try {
            if (tipoObjeto == TipoObjetoAuditoria.PERFIL_ROL) {
                Rol.valueOf(identificador);
            } else {
                int separador = identificador.indexOf(':');
                if (separador < 0) {
                    throw new IllegalArgumentException("El identificador requiere rol y permiso.");
                }
                Rol.valueOf(identificador.substring(0, separador));
                PermisoFuncional.valueOf(identificador.substring(separador + 1));
            }
        } catch (IllegalArgumentException invalido) {
            throw new IllegalArgumentException("Identificador de privilegios inválido.");
        }
    }
}

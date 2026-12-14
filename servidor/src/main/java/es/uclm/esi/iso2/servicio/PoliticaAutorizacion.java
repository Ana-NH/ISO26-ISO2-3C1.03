package es.uclm.esi.iso2.servicio;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.contratos.PermisoDto;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.servicio.InstantaneaSeguridad.Sesion;

final class PoliticaAutorizacion {
    static final Set<PermisoFuncional> ESENCIALES = Set.of(
            PermisoFuncional.CU18_CONSULTAR, PermisoFuncional.CU18_GESTIONAR);

    static Set<PermisoFuncional> permisosIniciales(Rol rol) {
        return Arrays.stream(PermisoFuncional.values())
                .filter(permiso -> permiso != PermisoFuncional.CU16_GENERAR_INFORMES
                && permiso != PermisoFuncional.CU21_GENERAR_ESTADISTICAS_GLOBALES
                && esElegible(rol, permiso))
                .collect(Collectors.toUnmodifiableSet());
    }

    static boolean esElegible(Rol rol, PermisoFuncional permiso) {
        return rol == rolElegible(permiso);
    }

    private static Rol rolElegible(PermisoFuncional permiso) {
        return switch (permiso) {
            case CU01_CONSULTAR_CITAS, CU01_GESTIONAR_CITAS, CU02_GESTIONAR_NOTIFICACIONES,
                    CU03_CONSULTAR_HISTORIAL, CU04_GESTIONAR_INCIDENCIAS_ENCUESTAS,
                    CU05_CONSULTAR_SEGUIMIENTOS -> Rol.PACIENTE;
            case CU06_SOLICITAR_PRUEBAS, CU07_PRESCRIBIR_SEGUIMIENTO, CU08_CONSULTAR_SOLICITUDES_AGENDAS,
                    CU09_CONSULTAR_INFORMES_IMAGENES, CU09_CREAR_INFORMES_IMAGENES,
                    CU10_REGISTRAR_REALIZACION -> Rol.MEDICO;
            case CU12_CONSULTAR_PACIENTES, CU12_GESTIONAR_PACIENTES,
                    CU13_CONSULTAR_CITACION, CU13_GESTIONAR_CITACION,
                    CU14_CONSULTAR_AGENDAS, CU14_GESTIONAR_AGENDAS,
                    CU15_CONSULTAR_LISTA_ESPERA, CU15_GESTIONAR_LISTA_ESPERA,
                    CU16_GENERAR_INFORMES -> Rol.ADMINISTRATIVO;
            case CU17_CONSULTAR_PARAMETROS, CU17_GESTIONAR_PARAMETROS, CU18_CONSULTAR,
                    CU18_GESTIONAR, CU19_AUDITAR_ACCESOS,
                    CU20_CONSULTAR_INTEGRACIONES, CU20_GESTIONAR_INTEGRACIONES,
                    CU21_GENERAR_ESTADISTICAS_GLOBALES ->
                    Rol.ADMINISTRADOR;
        };
    }

    static boolean estaAplicado(PermisoFuncional permiso, Set<RutaProtegida> vinculadas) {
        var requeridas = switch (permiso) {
            case CU01_CONSULTAR_CITAS -> Set.of(RutaProtegida.CONSULTAR_CITAS, RutaProtegida.CONFIRMAR_CITA,
                    RutaProtegida.SOLICITAR_CAMBIO_CITA, RutaProtegida.CANCELAR_CITA);
            case CU01_GESTIONAR_CITAS -> Set.of(RutaProtegida.CONFIRMAR_CITA,
                    RutaProtegida.SOLICITAR_CAMBIO_CITA, RutaProtegida.CANCELAR_CITA);
            case CU18_CONSULTAR -> Set.of(RutaProtegida.CONSULTAR_USUARIOS, RutaProtegida.CONSULTAR_ROLES,
                    RutaProtegida.CONSULTAR_CATALOGO, RutaProtegida.CONSULTAR_PERMISOS_ROL);
            case CU18_GESTIONAR -> Set.of(RutaProtegida.CAMBIAR_ROL, RutaProtegida.CONCEDER_PERMISO,
                    RutaProtegida.RETIRAR_PERMISO);
            case CU19_AUDITAR_ACCESOS -> Set.of(RutaProtegida.CONSULTAR_AUDITORIA);
            case CU16_GENERAR_INFORMES -> Set.of(RutaProtegida.GENERAR_INFORMES_OPERATIVOS);
            default -> Set.<RutaProtegida>of();
            case CU21_GENERAR_ESTADISTICAS_GLOBALES -> Set.of(RutaProtegida.GENERAR_ESTADISTICAS_GLOBALES);
        };
        return !requeridas.isEmpty() && vinculadas.containsAll(requeridas)
                && requeridas.stream().allMatch(ruta ->
                ruta.rol() == rolElegible(permiso) && ruta.permisos().contains(permiso));
    }

    static PermisoDto describir(PermisoFuncional permiso, Set<RutaProtegida> vinculadas) {
        return new PermisoDto(permiso, Set.of(rolElegible(permiso)),
                ESENCIALES.contains(permiso), estaAplicado(permiso, vinculadas));
    }

    static DecisionAdmision comprobar(InstantaneaSeguridad estado, String huella, Rol rol,
            Set<PermisoFuncional> permisos, long ahoraNanos, long inactividadNanos, long vidaAbsolutaNanos) {
        Sesion sesion = huella == null ? null : estado.sesiones().get(huella);
        if (sesion == null || expirada(sesion, ahoraNanos, inactividadNanos, vidaAbsolutaNanos)) {
            return DecisionAdmision.denegada(Motivo.SESION_INVALIDA);
        }

        UsuarioAutenticable usuario = revalidar(estado, sesion);
        if (usuario == null) {
            return DecisionAdmision.denegada(Motivo.SESION_INVALIDA);
        }
        PrincipalAutenticado principal = sesion.principal();
        if (usuario.rol() != rol) {
            return new DecisionAdmision(null, null, Motivo.ROL_NO_ADMITIDO, principal);
        }
        if (!estado.privilegios().perfil(rol).permisos().containsAll(permisos)) {
            return new DecisionAdmision(null, null, Motivo.PERMISO_INSUFICIENTE, principal);
        }
        return new DecisionAdmision(principal, usuario.dniPaciente(), null, principal);
    }

    static UsuarioAutenticable revalidar(InstantaneaSeguridad estado, Sesion sesion) {
        PrincipalAutenticado principal = sesion.principal();
        UsuarioAutenticable usuario = estado.privilegios().usuario(principal.idUsuario()).orElse(null);
        if (usuario == null || !usuario.habilitado() || !usuario.loginCanonico().equals(principal.loginCanonico())
                || usuario.rol() != principal.rol()) {
            return null;
        }
        return usuario;
    }

    static boolean expirada(Sesion sesion, long ahora, long inactividad, long vidaAbsoluta) {
        return Long.compareUnsigned(ahora - sesion.creadaNanos(), vidaAbsoluta) >= 0
                || Long.compareUnsigned(ahora - sesion.ultimaActividadNanos(), inactividad) >= 0;
    }

    enum Motivo {
        SESION_INVALIDA, ROL_NO_ADMITIDO, PERMISO_INSUFICIENTE
    }

    record DecisionAdmision(PrincipalAutenticado principal, String dniPaciente, Motivo motivo,
            PrincipalAutenticado actorAuditoria) {
        private static DecisionAdmision denegada(Motivo motivo) {
            return new DecisionAdmision(null, null, motivo, null);
        }

        boolean admitida() {
            return principal != null;
        }
    }

    private PoliticaAutorizacion() {
    }
}

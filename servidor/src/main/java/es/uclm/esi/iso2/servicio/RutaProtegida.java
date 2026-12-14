package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_CONSULTAR_CITAS;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_GESTIONAR_CITAS;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU16_GENERAR_INFORMES;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU18_CONSULTAR;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU18_GESTIONAR;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU19_AUDITAR_ACCESOS;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU21_GENERAR_ESTADISTICAS_GLOBALES;

import java.util.Set;

import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.Rol;

/** Enlaces de admisión utilizados por el despacho de la composición protegida. */
enum RutaProtegida {
    CONSULTAR_CITAS(Rol.PACIENTE, CU01_CONSULTAR_CITAS),
    CONFIRMAR_CITA(Rol.PACIENTE, CU01_CONSULTAR_CITAS, CU01_GESTIONAR_CITAS),
    SOLICITAR_CAMBIO_CITA(Rol.PACIENTE, CU01_CONSULTAR_CITAS, CU01_GESTIONAR_CITAS),
    CANCELAR_CITA(Rol.PACIENTE, CU01_CONSULTAR_CITAS, CU01_GESTIONAR_CITAS),
    CONSULTAR_USUARIOS(Rol.ADMINISTRADOR, CU18_CONSULTAR),
    CONSULTAR_ROLES(Rol.ADMINISTRADOR, CU18_CONSULTAR),
    CONSULTAR_CATALOGO(Rol.ADMINISTRADOR, CU18_CONSULTAR),
    CONSULTAR_PERMISOS_ROL(Rol.ADMINISTRADOR, CU18_CONSULTAR),
    CAMBIAR_ROL(Rol.ADMINISTRADOR, CU18_GESTIONAR),
    CONCEDER_PERMISO(Rol.ADMINISTRADOR, CU18_GESTIONAR),
    RETIRAR_PERMISO(Rol.ADMINISTRADOR, CU18_GESTIONAR),
    CONSULTAR_AUDITORIA(Rol.ADMINISTRADOR, CU19_AUDITAR_ACCESOS),
    GENERAR_INFORMES_OPERATIVOS(Rol.ADMINISTRATIVO, CU16_GENERAR_INFORMES),
    GENERAR_ESTADISTICAS_GLOBALES(
            Rol.ADMINISTRADOR, CU21_GENERAR_ESTADISTICAS_GLOBALES);

    private final Rol rol;
    private final Set<PermisoFuncional> permisos;

    RutaProtegida(Rol rol, PermisoFuncional... permisos) {
        this.rol = rol;
        this.permisos = Set.of(permisos);
    }

    Rol rol() {
        return rol;
    }

    Set<PermisoFuncional> permisos() {
        return permisos;
    }
}
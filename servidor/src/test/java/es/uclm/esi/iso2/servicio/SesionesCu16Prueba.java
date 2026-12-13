package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.contratos.Rol.MEDICO;
import static es.uclm.esi.iso2.contratos.Rol.PACIENTE;

import java.util.List;
import java.util.UUID;

import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

final class SesionesCu16Prueba {
    static final String MEDICO_AGENDA = "MED-001";
    private static final String LOGIN_MEDICO = "87654321B";

    private SesionesCu16Prueba() {
    }

    static SemillaSeguridad semilla() {
        return new SemillaSeguridad(List.of(
                new Identidad(id(1), "Paciente de prueba", "12345678A", true, true, PACIENTE,
                        "12345678A", null, false),
                new Identidad(id(2), "Médico de prueba", LOGIN_MEDICO, true, true, MEDICO,
                        null, MEDICO_AGENDA, false),
                new Identidad(id(3), "Administrativo de prueba", "11223344C", true, true, ADMINISTRATIVO,
                        null, null, true),
                new Identidad(id(4), "Administrador de prueba", "44332211D", true, true, ADMINISTRADOR,
                        null, null, false)));
    }

    static String abrir(GestionSesiones sesiones, Rol rol) {
        return switch (rol) {
            case PACIENTE -> sesiones.abrirSesion("12345678A", "paciente123").orElseThrow().referencia();
            case MEDICO -> sesiones.abrirSesion(LOGIN_MEDICO, "medico123").orElseThrow().referencia();
            case ADMINISTRATIVO -> sesiones.abrirSesion("11223344C", "administrativo123").orElseThrow().referencia();
            case ADMINISTRADOR -> sesiones.abrirSesion("44332211D", "administrador123").orElseThrow().referencia();
        };
    }

    static boolean esLoginMedico(String login) {
        return LOGIN_MEDICO.equals(login);
    }

    private static String id(long numero) {
        return new UUID(0, numero).toString();
    }
}

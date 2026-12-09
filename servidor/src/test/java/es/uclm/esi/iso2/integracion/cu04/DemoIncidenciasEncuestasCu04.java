package es.uclm.esi.iso2.integracion.cu04;

import java.time.Clock;
import java.time.ZoneId;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Demostración gráfica del CU04 con los componentes
 * reales del cliente y del servidor.
 *
 * Utiliza exclusivamente usuarios y datos ficticios.
 */
public final class DemoIncidenciasEncuestasCu04 {

    private DemoIncidenciasEncuestasCu04() {
    }

    public static void main(String[] args) {

        ServicioSesiones sesiones =
                new ServicioSesiones((dni, contrasena) -> {

                    if (!"prueba123".equals(contrasena)) {
                        return null;
                    }

                    return switch (dni) {
                        case "12345678Z",
                             "87654321X" -> Rol.PACIENTE;

                        case "11111111H" -> Rol.MEDICO;

                        case "22222222J" -> Rol.ADMINISTRATIVO;

                        case "33333333P" -> Rol.ADMINISTRADOR;

                        default -> null;
                    };
                });

        Clock reloj = Clock.system(
                ZoneId.of("Europe/Madrid"));

        ComposicionIncidenciasEncuestasPaciente servidor =
                ComposicionIncidenciasEncuestasPaciente
                        .enMemoria(sesiones, reloj);

        AplicacionCliente
                .conIncidenciasEncuestasPaciente(
                        sesiones,
                        servidor::incidenciasEncuestasPaciente)
                .iniciar();
    }
}
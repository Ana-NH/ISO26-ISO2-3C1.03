package es.uclm.esi.iso2.cliente.controlador;

import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.JPanel;

import es.uclm.esi.iso2.cliente.modelo.DecodificadorImagenDicom;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInformesImagenes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionSesiones;

public final class PanelClienteCu09Prueba {
    private PanelClienteCu09Prueba() { }

    public static JPanel montar(GestionSesiones sesiones, Function<String, GestionInformesImagenes> enlazar,
            Supplier<DatosInformeMedicoDto> respuestaDialogo) {
        var inicio = new VistaInicioSesion();
        var navegador = new NavegadorAplicacion(inicio);
        var autenticacion = new ControladorAutenticacion(sesiones, ref -> {
            throw new AssertionError("El montaje solo autentica médicos y administrativos.");
        }, null, null, null, enlazar, inicio, navegador);
        var vista = new VistaInformesImagenes();
        var cu09 = new ControladorInformesImagenes(vista, autenticacion::getSesionActual, autenticacion::informesDe,
                autenticacion::accesoInformesTerminado, DecodificadorImagenDicom.imageIo(), respuestaDialogo);
        navegador.registrarInformesImagenes(vista,
                () -> autenticacion.getSesionActual().flatMap(autenticacion::informesDe).isPresent(),
                cu09::activar, cu09::desactivar, autenticacion::cerrarSesion);
        autenticacion.iniciar();
        return navegador.getPanelPrincipal();
    }
}

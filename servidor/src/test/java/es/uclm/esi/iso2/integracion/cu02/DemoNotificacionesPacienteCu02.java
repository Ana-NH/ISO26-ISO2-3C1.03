package es.uclm.esi.iso2.integracion.cu02;

import java.util.Arrays;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;

/** Abre CU00 con los datos de demostración de CU02 en el entorno de pruebas. */
public final class DemoNotificacionesPacienteCu02 {

    private DemoNotificacionesPacienteCu02() {
    }

    public static void main(String[] args) {
        var entorno = new EntornoNotificacionesCu02();
        if (Arrays.asList(args).contains("--fallo-lectura")) {
            entorno.almacen.fallarLecturaCon(new IllegalStateException("Fallo de lectura de demostración"));
        }
        AplicacionCliente.conNotificacionesPaciente(entorno.sesiones, entorno::enlazar).iniciar();
    }
}

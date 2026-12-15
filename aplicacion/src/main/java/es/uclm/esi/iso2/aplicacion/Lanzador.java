package es.uclm.esi.iso2.aplicacion;

public final class Lanzador {
    private Lanzador() {
    }

    public static void main(String[] args) {
        var entorno = Entorno.crear();
        entorno.iniciar();
    }
}

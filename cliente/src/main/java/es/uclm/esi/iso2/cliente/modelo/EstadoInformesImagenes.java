package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;

import es.uclm.esi.iso2.contratos.ImagenMedicaDto;
import es.uclm.esi.iso2.contratos.InformeMedicoDto;
import es.uclm.esi.iso2.contratos.PruebaParaInformeDto;

/** Estado de presentación confinado al EDT. */
public final class EstadoInformesImagenes {
    private List<PruebaParaInformeDto> pruebas = List.of();
    private List<ImagenMedicaDto> imagenes = List.of();
    private PruebaParaInformeDto prueba;
    private ImagenMedicaDto imagen;
    private InformeMedicoDto informe;
    private boolean informeConsultado;

    public List<PruebaParaInformeDto> pruebas() { return pruebas; }
    public List<ImagenMedicaDto> imagenes() { return imagenes; }
    public PruebaParaInformeDto prueba() { return prueba; }
    public ImagenMedicaDto imagen() { return imagen; }
    public InformeMedicoDto informe() { return informe; }

    public void establecerPruebas(List<PruebaParaInformeDto> resultado) {
        pruebas = List.copyOf(resultado);
    }

    public void seleccionar(PruebaParaInformeDto seleccion) {
        prueba = seleccion;
        imagenes = List.of();
        imagen = null;
        informe = null;
        informeConsultado = false;
    }

    public void establecerImagenes(List<ImagenMedicaDto> resultado) {
        imagenes = List.copyOf(resultado);
        imagen = null;
    }

    public void seleccionarImagen(ImagenMedicaDto seleccion) { imagen = seleccion; }

    public void establecerInforme(InformeMedicoDto resultado) {
        informe = resultado;
        informeConsultado = true;
    }

    public boolean puedeCrearInforme() {
        return puedeIncorporar() && informeConsultado && informe == null;
    }

    public boolean puedeIncorporar() {
        return prueba != null && prueba.puedeCrear();
    }

    public void limpiar() {
        pruebas = List.of();
        seleccionar(null);
    }
}

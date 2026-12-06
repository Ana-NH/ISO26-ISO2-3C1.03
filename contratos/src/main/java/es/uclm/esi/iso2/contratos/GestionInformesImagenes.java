package es.uclm.esi.iso2.contratos;

import java.util.List;
import java.util.Optional;

public interface GestionInformesImagenes {
    List<PruebaParaInformeDto> consultarPruebas();
    InformeMedicoDto crearInforme(String idPrueba, DatosInformeMedicoDto datos);
    Optional<InformeMedicoDto> consultarInforme(String idPrueba);
    ImagenMedicaDto incorporarImagen(String idPrueba, DatosIncorporacionImagenDto datos);
    List<ImagenMedicaDto> listarImagenes(String idPrueba);
    ContenidoImagenDicomDto obtenerImagen(String idPrueba, String idImagen);
}

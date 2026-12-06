package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import es.uclm.esi.iso2.contratos.ContenidoImagenDicomDto;
import es.uclm.esi.iso2.contratos.DatosIncorporacionImagenDto;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.ImagenMedicaDto;
import es.uclm.esi.iso2.contratos.InformeMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.OrigenImagenDto;
import es.uclm.esi.iso2.contratos.PruebaParaInformeDto;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadRealizacion;
import es.uclm.esi.iso2.modelo.ImagenMedica;
import es.uclm.esi.iso2.modelo.InformeMedico;
import es.uclm.esi.iso2.servicio.ServicioInformesImagenes;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.ACCESO_DENEGADO;
import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.FALLO_PERSISTENCIA;

public final class GestionInformesImagenesAdaptador implements GestionInformesImagenes {
    private final ServicioInformesImagenes servicio;
    private final ServicioSesiones sesiones;
    private final ResolutorIdentidadRealizacion identidades;
    private final String referencia;

    public GestionInformesImagenesAdaptador(ServicioInformesImagenes servicio, ServicioSesiones sesiones,
            ResolutorIdentidadRealizacion identidades, String referencia) {
        this.servicio = Objects.requireNonNull(servicio);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.identidades = Objects.requireNonNull(identidades);
        this.referencia = referencia;
    }

    @Override public List<PruebaParaInformeDto> consultarPruebas() {
        return ejecutar(() -> servicio.consultarPruebas(admitir()).stream().map(p ->
                new PruebaParaInformeDto(p.prueba().getIdPrueba(), p.prueba().getFechaRealizacion(),
                        ModalidadPruebaDto.valueOf(p.prueba().getModalidad().name()), p.informeDisponible(),
                        p.puedeCrear(), true)).toList());
    }

    @Override public InformeMedicoDto crearInforme(String idPrueba, DatosInformeMedicoDto datos) {
        return ejecutar(() -> informe(servicio.crearInforme(admitir(), idPrueba,
                datos == null ? null : datos.hallazgos(), datos == null ? null : datos.conclusiones())));
    }

    @Override public Optional<InformeMedicoDto> consultarInforme(String idPrueba) {
        return ejecutar(() -> servicio.consultarInforme(admitir(), idPrueba)
                .map(GestionInformesImagenesAdaptador::informe));
    }

    @Override public ImagenMedicaDto incorporarImagen(String idPrueba, DatosIncorporacionImagenDto datos) {
        return ejecutar(() -> imagen(servicio.incorporarImagen(admitir(), idPrueba,
                datos == null ? null : datos.referenciaOrigen(), this::admitir)));
    }

    @Override public List<ImagenMedicaDto> listarImagenes(String idPrueba) {
        return ejecutar(() -> servicio.listarImagenes(admitir(), idPrueba).stream()
                .map(GestionInformesImagenesAdaptador::imagen).toList());
    }

    @Override public ContenidoImagenDicomDto obtenerImagen(String idPrueba, String idImagen) {
        return ejecutar(() -> {
            var imagen = servicio.obtenerImagen(admitir(), idPrueba, idImagen);
            return new ContenidoImagenDicomDto(imagen(imagen), imagen.contenido());
        });
    }

    private String admitir() {
        try {
            String dni = sesiones.admitirMedico(referencia).orElseThrow();
            return identidades.resolverIdMedicoAutorizado(dni).filter(id -> !id.isBlank())
                    .filter(id -> servicio.acreditaIdentidad(dni, id)).orElseThrow();
        } catch (RuntimeException fallo) {
            throw new ErrorInformesImagenes(ACCESO_DENEGADO);
        }
    }

    private static <T> T ejecutar(Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (ErrorInformesImagenes error) {
            throw error;
        } catch (RuntimeException error) {
            throw new ErrorInformesImagenes(FALLO_PERSISTENCIA);
        }
    }

    private static InformeMedicoDto informe(InformeMedico i) {
        return new InformeMedicoDto(i.id(), i.idPrueba(), i.autor(), i.fecha(), i.hallazgos(), i.conclusiones());
    }

    private static ImagenMedicaDto imagen(ImagenMedica i) {
        return new ImagenMedicaDto(i.id(), i.idPrueba(), i.uid(), i.tamano(),
                OrigenImagenDto.PROVEEDOR_SINTETICO, i.fecha());
    }
}

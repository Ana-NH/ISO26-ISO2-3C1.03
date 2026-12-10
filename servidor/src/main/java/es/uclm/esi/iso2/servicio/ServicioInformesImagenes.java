package es.uclm.esi.iso2.servicio;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.integracion.CatalogoImagenesSinteticas;
import es.uclm.esi.iso2.integracion.DirectorioMedicoCu09;
import es.uclm.esi.iso2.integracion.OrigenImagenesDicom;
import es.uclm.esi.iso2.integracion.ValidadorDicom;
import es.uclm.esi.iso2.modelo.ImagenMedica;
import es.uclm.esi.iso2.modelo.InformeMedico;
import es.uclm.esi.iso2.persistencia.RepositorioImagenesMedicas;
import es.uclm.esi.iso2.persistencia.RepositorioInformesMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.*;
import static es.uclm.esi.iso2.servicio.PoliticaAccesoInformesImagenes.Permiso.*;

public final class ServicioInformesImagenes {
    public record PruebaAccesible(PruebaRealizada prueba, boolean informeDisponible, boolean puedeCrear) {
        @Override public String toString() { return "PruebaAccesible"; }
    }

    public record ResultadoCreacionInforme(InformeMedico informe, boolean creado) { }

    private final RepositorioSolicitudes solicitudes;
    private final RepositorioPruebasRealizadas pruebas;
    private final RepositorioInformesMedicos informes;
    private final RepositorioImagenesMedicas imagenes;
    private final PoliticaAccesoInformesImagenes politica;
    private final DirectorioMedicoCu09 directorio;
    private final CatalogoImagenesSinteticas catalogo;
    private final LecturaOrigenDicom lectura;
    private final ValidadorDicom validador;
    private final Clock reloj;
    private final Supplier<String> identificadores;
    private final Semaphore incorporaciones = new Semaphore(2);

    public ServicioInformesImagenes(RepositorioSolicitudes solicitudes, RepositorioPruebasRealizadas pruebas,
            DirectorioMedicoCu09 directorio, CatalogoImagenesSinteticas catalogo,
            OrigenImagenesDicom origen, ValidadorDicom validador, Clock reloj) {
        this(solicitudes, pruebas, directorio, catalogo, origen, validador, reloj,
                System::nanoTime, () -> UUID.randomUUID().toString(),
                new RepositorioInformesMedicos(), new RepositorioImagenesMedicas());
    }

    ServicioInformesImagenes(RepositorioSolicitudes solicitudes, RepositorioPruebasRealizadas pruebas,
            DirectorioMedicoCu09 directorio, CatalogoImagenesSinteticas catalogo,
            OrigenImagenesDicom origen, ValidadorDicom validador, Clock reloj, LongSupplier nanos,
            Supplier<String> identificadores, RepositorioInformesMedicos informes,
            RepositorioImagenesMedicas imagenes) {
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.pruebas = Objects.requireNonNull(pruebas);
        this.informes = Objects.requireNonNull(informes);
        this.imagenes = Objects.requireNonNull(imagenes);
        this.politica = new PoliticaAccesoInformesImagenes(solicitudes, directorio);
        this.directorio = directorio;
        this.catalogo = Objects.requireNonNull(catalogo);
        this.lectura = new LecturaOrigenDicom(origen, nanos);
        this.validador = Objects.requireNonNull(validador);
        this.reloj = Objects.requireNonNull(reloj);
        this.identificadores = Objects.requireNonNull(identificadores);
    }

    public boolean acreditaIdentidad(String dniAutenticado, String clave) {
        return directorio.resolverIdMedicoAutorizado(dniAutenticado).filter(clave::equals).isPresent();
    }

    public List<PruebaAccesible> consultarPruebas(String medico) {
        return coordinar(informes, () -> {
            var accesibles = new ArrayList<PruebaAccesible>();
            for (var prueba : pruebas.listarRealizaciones()) {
                var permiso = politica.comprobar(medico, prueba);
                if (permiso != DENEGADO) {
                    accesibles.add(new PruebaAccesible(prueba, informes.buscar(prueba.getIdPrueba()).isPresent(),
                            permiso == CREACION));
                }
            }
            return accesibles.stream().sorted(Comparator
                    .comparing((PruebaAccesible p) -> p.prueba().getFechaRealizacion()).reversed()
                    .thenComparing(p -> p.prueba().getIdPrueba())).toList();
        });
    }

    public InformeMedico crearInforme(String medico, String idPrueba, String hallazgos, String conclusiones) {
        return crearInformeConResultado(medico, idPrueba, hallazgos, conclusiones).informe();
    }

    public ResultadoCreacionInforme crearInformeConResultado(String medico, String idPrueba, String hallazgos,
            String conclusiones) {
        return coordinar(informes, () -> {
            exigirPermiso(medico, idPrueba, true);
            var insercion = informes.insertarConResultado(new InformeMedico(identificadores.get(), idPrueba, medico,
                    reloj.instant(),
                    hallazgos, conclusiones));
            return new ResultadoCreacionInforme(insercion.informe(), insercion.creado());
        });
    }

    public Optional<InformeMedico> consultarInforme(String medico, String idPrueba) {
        return coordinar(informes, () -> {
            exigirPermiso(medico, idPrueba, false);
            return informes.buscar(idPrueba);
        });
    }

    public ImagenMedica incorporarImagen(String medico, String idPrueba, String referencia,
            Supplier<String> readmitir) {
        var existente = coordinar(imagenes, () -> {
            exigirPermiso(medico, idPrueba, true);
            if (!CatalogoImagenesSinteticas.referenciaValida(referencia)) {
                throw new ErrorInformesImagenes(ENTRADA_INVALIDA);
            }
            return imagenes.buscarPorReferencia(idPrueba, referencia);
        });
        if (existente.isPresent()) {
            return existente.orElseThrow();
        }
        var vinculo = catalogo.buscar(idPrueba, referencia)
                .orElseThrow(() -> new ErrorInformesImagenes(ACCESO_DENEGADO));
        if (!incorporaciones.tryAcquire()) {
            throw new ErrorInformesImagenes(LIMITE_SUPERADO);
        }
        try {
            byte[] contenido = lectura.leer(referencia, vinculo.proveedor());
            String uid = validador.verificar(contenido, vinculo);
            var candidata = new ImagenMedica(identificadores.get(), idPrueba, medico, reloj.instant(), uid,
                    huella(contenido), contenido);
            if (!medico.equals(readmitir.get())) {
                throw new ErrorInformesImagenes(ACCESO_DENEGADO);
            }
            return coordinar(imagenes, () -> {
                exigirPermiso(medico, idPrueba, true);
                return imagenes.publicar(candidata, referencia);
            });
        } finally {
            incorporaciones.release();
        }
    }

    public List<ImagenMedica> listarImagenes(String medico, String idPrueba) {
        return coordinar(imagenes, () -> {
            exigirPermiso(medico, idPrueba, false);
            return imagenes.listar(idPrueba);
        });
    }

    public ImagenMedica obtenerImagen(String medico, String idPrueba, String idImagen) {
        return coordinar(imagenes, () -> {
            exigirPermiso(medico, idPrueba, false);
            return imagenes.buscar(idPrueba, idImagen)
                    .orElseThrow(() -> new ErrorInformesImagenes(ACCESO_DENEGADO));
        });
    }

    private void exigirPermiso(String medico, String idPrueba, boolean crear) {
        PruebaRealizada prueba = pruebas.buscarPorId(idPrueba)
                .orElseThrow(() -> new ErrorInformesImagenes(ACCESO_DENEGADO));
        var permiso = politica.comprobar(medico, prueba);
        if (permiso == DENEGADO || (crear && permiso != CREACION)) {
            throw new ErrorInformesImagenes(ACCESO_DENEGADO);
        }
    }

    private <T> T coordinar(Object almacen, Supplier<T> operacion) {
        try {
            synchronized (solicitudes) {
                synchronized (pruebas) {
                    synchronized (almacen) {
                        return operacion.get();
                    }
                }
            }
        } catch (ErrorInformesImagenes error) {
            throw error;
        } catch (RuntimeException error) {
            throw new ErrorInformesImagenes(FALLO_PERSISTENCIA);
        }
    }

    private static String huella(byte[] contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 no disponible.", error);
        }
    }
}

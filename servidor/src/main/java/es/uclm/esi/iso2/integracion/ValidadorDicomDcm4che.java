package es.uclm.esi.iso2.integracion;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Fragments;
import org.dcm4che3.data.Sequence;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.util.ByteUtils;
import org.dcm4che3.util.UIDUtils;

import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.persistencia.RepositorioImagenesMedicas;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.ACCESO_DENEGADO;
import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.ENTRADA_INVALIDA;

public final class ValidadorDicomDcm4che implements ValidadorDicom {
    @Override
    public String verificar(byte[] contenido, CatalogoImagenesSinteticas.Vinculo vinculo) {
        if (contenido.length > RepositorioImagenesMedicas.MAX_BYTES_OBJETO) {
            throw new ErrorInformesImagenes(ENTRADA_INVALIDA);
        }
        try (var entrada = new EntradaAcotada(contenido)) {
            Attributes meta = entrada.readFileMetaInformation();
            exigir(entrada.getPreamble() != null && meta != null);
            entrada.terminarMeta();
            exigir(Arrays.equals(new byte[] {0, 1}, meta.getBytes(Tag.FileMetaInformationVersion)));
            uid(meta, Tag.ImplementationClassUID);
            exigir(UID.ExplicitVRLittleEndian.equals(unico(meta, Tag.TransferSyntaxUID, VR.UI)));
            exigir(UID.SecondaryCaptureImageStorage.equals(unico(meta, Tag.MediaStorageSOPClassUID, VR.UI)));
            var datos = new Attributes();
            entrada.readAttributes(datos, contenido.length - entrada.getPosition(), in -> false);
            exigir(entrada.getPosition() == contenido.length
                    && UID.SecondaryCaptureImageStorage.equals(unico(datos, Tag.SOPClassUID, VR.UI)));
            String instancia = uid(datos, Tag.SOPInstanceUID);
            exigir(instancia.equals(uid(meta, Tag.MediaStorageSOPInstanceUID)));
            String estudio = uid(datos, Tag.StudyInstanceUID);
            String serie = uid(datos, Tag.SeriesInstanceUID);
            String paciente = unico(datos, Tag.PatientID, VR.LO);
            verificarPixeles(datos);
            if (!vinculo.instanciaUid().equals(instancia) || !vinculo.estudioUid().equals(estudio)
                    || !vinculo.serieUid().equals(serie) || !vinculo.pacienteSintetico().equals(paciente)) {
                throw new ErrorInformesImagenes(ACCESO_DENEGADO);
            }
            return instancia;
        } catch (ErrorInformesImagenes error) {
            throw error;
        } catch (IOException | RuntimeException error) {
            throw new ErrorInformesImagenes(ENTRADA_INVALIDA);
        }
    }

    private static void verificarPixeles(Attributes datos) throws IOException {
        int filas = entero(datos, Tag.Rows);
        int columnas = entero(datos, Tag.Columns);
        exigir(filas >= 1 && filas <= 2048 && columnas >= 1 && columnas <= 2048);
        exigir("MONOCHROME2".equals(unico(datos, Tag.PhotometricInterpretation, VR.CS))
                && entero(datos, Tag.SamplesPerPixel) == 1 && entero(datos, Tag.BitsAllocated) == 8
                && entero(datos, Tag.BitsStored) == 8 && entero(datos, Tag.HighBit) == 7
                && entero(datos, Tag.PixelRepresentation) == 0);
        if (datos.contains(Tag.NumberOfFrames)) {
            unico(datos, Tag.NumberOfFrames, VR.IS);
            exigir(datos.getInt(Tag.NumberOfFrames, -1) == 1);
        }
        long muestras = (long) filas * columnas;
        exigir(datos.getVR(Tag.PixelData) == VR.OB);
        byte[] pixeles = datos.getBytes(Tag.PixelData);
        exigir(pixeles != null && pixeles.length == muestras + (muestras % 2)
                && (muestras % 2 == 0 || pixeles[pixeles.length - 1] == 0));
    }

    private static int entero(Attributes atributos, int tag) throws IOException {
        exigir(atributos.getVR(tag) == VR.US);
        int[] valores = atributos.getInts(tag);
        exigir(valores != null && valores.length == 1);
        return valores[0];
    }

    private static String unico(Attributes atributos, int tag, VR vr) throws IOException {
        exigir(atributos.getVR(tag) == vr);
        String[] valores = atributos.getStrings(tag);
        exigir(valores != null && valores.length == 1 && !valores[0].isBlank());
        return valores[0];
    }

    private static String uid(Attributes atributos, int tag) throws IOException {
        String valor = unico(atributos, tag, VR.UI);
        exigir(UIDUtils.isValid(valor));
        return valor;
    }

    private static void exigir(boolean condicion) throws IOException {
        if (!condicion) {
            throw new IOException("Objeto fuera del perfil admitido.");
        }
    }

    /**
     * El parser interpreta la estructura. El perfil sintético acota profundidad, número
     * de atributos y longitudes antes de delegar su lectura al parser.
     */
    private static final class EntradaAcotada extends DicomInputStream {
        private final int total;
        private int atributosLeidos;
        private long finMeta = -1;
        private boolean leyendoDataset;

        EntradaAcotada(byte[] contenido) throws IOException {
            super(new ByteArrayInputStream(contenido));
            total = contenido.length;
            setAllocateLimit(total);
        }

        @Override
        public void readValue(DicomInputStream entrada, Attributes atributos) throws IOException {
            comprobarLongitud();
            int etiqueta = tag();
            exigir(!leyendoDataset || (etiqueta >>> 16) != 2);
            if (etiqueta == Tag.FileMetaInformationGroupLength) {
                exigir(finMeta < 0 && atributosLeidos == 1 && vr() == VR.UL && length() == Integer.BYTES);
                byte[] longitud = readValue();
                finMeta = getPosition() + Integer.toUnsignedLong(ByteUtils.bytesToIntLE(longitud, 0));
                exigir(finMeta <= total);
                setFileMetaInformationGroupLength(longitud);
                return;
            }
            exigir(!atributos.contains(etiqueta));
            long fin = getPosition() + unsignedLength();
            super.readValue(entrada, atributos);
            exigir(getPosition() == fin);
            if (etiqueta == Tag.TransferSyntaxUID) {
                exigir(UID.ExplicitVRLittleEndian.equals(unico(atributos, Tag.TransferSyntaxUID, VR.UI)));
            }
        }

        @Override
        public void readValue(DicomInputStream entrada, Sequence secuencia) throws IOException {
            comprobarLongitud();
            long fin = getPosition() + unsignedLength();
            super.readValue(entrada, secuencia);
            exigir(getPosition() == fin);
        }

        @Override
        public void readValue(DicomInputStream entrada, Fragments fragmentos) throws IOException {
            throw new IOException("El perfil no admite datos encapsulados.");
        }

        private void comprobarLongitud() throws IOException {
            long longitud = unsignedLength();
            exigir(++atributosLeidos <= 4096 && level() <= 8 && length() >= 0
                    && longitud % 2 == 0 && longitud <= total - getPosition());
        }

        void terminarMeta() throws IOException {
            exigir(getPosition() == finMeta);
            leyendoDataset = true;
        }
    }
}

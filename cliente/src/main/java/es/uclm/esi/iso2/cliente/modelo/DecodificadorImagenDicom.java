package es.uclm.esi.iso2.cliente.modelo;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.imageio.stream.MemoryCacheImageInputStream;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Fragments;
import org.dcm4che3.data.Sequence;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.dcm4che3.imageio.plugins.dcm.DicomImageReaderSpi;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.util.ByteUtils;

import es.uclm.esi.iso2.contratos.ContenidoImagenDicomDto;

@FunctionalInterface
public interface DecodificadorImagenDicom {
    int MAX_BYTES = 8 * 1024 * 1024;

    BufferedImage decodificar(ContenidoImagenDicomDto contenido) throws IOException;

    static DecodificadorImagenDicom imageIo() {
        return DecodificadorImagenDicom::leer;
    }

    private static BufferedImage leer(ContenidoImagenDicomDto contenido) throws IOException {
        long tamano = contenido.imagen().tamanoBytes();
        exigir(tamano > 0 && tamano <= MAX_BYTES && "application/dicom".equals(contenido.tipoMedio()));
        byte[] bytes = contenido.contenido();
        exigir(bytes.length == tamano);
        try (var entrada = new EntradaAcotada(bytes)) {
            Attributes meta = entrada.readFileMetaInformation();
            exigir(entrada.getPreamble() != null && meta != null);
            entrada.terminarMeta();
            exigir(UID.ExplicitVRLittleEndian.equals(unico(meta, Tag.TransferSyntaxUID, VR.UI))
                    && UID.SecondaryCaptureImageStorage.equals(unico(meta, Tag.MediaStorageSOPClassUID, VR.UI)));
            var datos = new Attributes();
            entrada.readAttributes(datos, bytes.length - entrada.getPosition(), in -> false);
            String instancia = unico(datos, Tag.SOPInstanceUID, VR.UI);
            exigir(entrada.getPosition() == bytes.length
                    && UID.SecondaryCaptureImageStorage.equals(unico(datos, Tag.SOPClassUID, VR.UI))
                    && instancia.equals(unico(meta, Tag.MediaStorageSOPInstanceUID, VR.UI))
                    && instancia.equals(contenido.imagen().sopInstanceUid()));
            int filas = entero(datos, Tag.Rows);
            int columnas = entero(datos, Tag.Columns);
            exigir(filas > 0 && filas <= 2048 && columnas > 0 && columnas <= 2048
                    && "MONOCHROME2".equals(unico(datos, Tag.PhotometricInterpretation, VR.CS))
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
            exigir(pixeles != null && pixeles.length == muestras + muestras % 2
                    && (muestras % 2 == 0 || pixeles[pixeles.length - 1] == 0));
        }

        var lector = new DicomImageReaderSpi().createReaderInstance();
        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            lector.setInput(entrada);
            var raster = lector.readRaster(0, null);
            var imagen = new BufferedImage(raster.getWidth(), raster.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
            imagen.getRaster().setRect(raster);
            return imagen;
        } finally {
            lector.dispose();
        }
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

    private static void exigir(boolean condicion) throws IOException {
        if (!condicion) {
            throw new IOException("Objeto fuera del perfil admitido.");
        }
    }

    /** Acota la lectura de atributos antes de dejar que ImageIO reserve el raster. */
    final class EntradaAcotada extends DicomInputStream {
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

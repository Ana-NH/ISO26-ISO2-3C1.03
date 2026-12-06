package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.dcm4che3.io.DicomOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.DecodificadorImagenDicom;
import es.uclm.esi.iso2.contratos.ContenidoImagenDicomDto;
import es.uclm.esi.iso2.contratos.ImagenMedicaDto;

class VisorImagenDicomTest {
    private static final String INSTANCIA = "2.25.403";

    @ParameterizedTest(name = "PW-V {index} · ancho={0}, viewport={1}×{2}, manual={3}")
    @CsvSource({"256,320,320,false", "256,640,360,true", "512,320,320,true", "512,640,360,false"})
    void pixelesYGeometria(int ancho, int viewportAncho, int viewportAlto, boolean manual) throws Exception {
        var raster = DecodificadorImagenDicom.imageIo().decodificar(objeto(fixture(ancho, 256, "MONOCHROME2")));
        assertEquals(256, raster.getHeight());
        assertEquals(ancho, raster.getWidth());
        assertEquals(0, raster.getRaster().getSample(0, 0, 0));
        assertEquals(255, raster.getRaster().getSample(ancho - 1, 255, 0));
        assertEquals(73, raster.getRaster().getSample(73, 0, 0));
        SwingUtilities.invokeAndWait(() -> {
            var visor = new VisorImagenDicom();
            var scroll = (JScrollPane) visor.getComponent(0);
            scroll.getViewport().setExtentSize(new Dimension(viewportAncho, viewportAlto));
            visor.mostrar(raster);
            if (manual) {
                boton(visor, "100 %").doClick(0);
                for (int paso = 0; paso < 4; paso++) {
                    boton(visor, "+").doClick(0);
                }
            }
            double esperada = manual ? 2 : Math.min(1, (double) viewportAncho / ancho);
            assertEquals(esperada, visor.escala(), 0.00001);
            scroll.getViewport().setExtentSize(new Dimension(100, 100));
            assertEquals(manual ? 2 : 100.0 / ancho, visor.escala(), 0.00001);
            boton(visor, "Ajustar").doClick(0);
            assertEquals(100.0 / ancho, visor.escala(), 0.00001);
            scroll.getViewport().setExtentSize(new Dimension(20, 20));
            assertEquals(20.0 / ancho, visor.escala(), 0.00001);
            visor.mostrar(null);
            assertFalse(boton(visor, "+").isEnabled());
        });
    }

    @Test
    void zoomSaturaYLimpia() throws Exception {
        var imagen = DecodificadorImagenDicom.imageIo().decodificar(objeto(fixture(1, 1, "MONOCHROME2")));
        SwingUtilities.invokeAndWait(() -> {
            var visor = new VisorImagenDicom();
            visor.mostrar(imagen);
            boton(visor, "100 %").doClick(0);
            assertEquals(1, visor.escala());
            for (int i = 0; i < 16; i++) {
                boton(visor, "+").doClick(0);
            }
            assertEquals(4, visor.escala());
            for (int i = 0; i < 20; i++) {
                boton(visor, "−").doClick(0);
            }
            assertEquals(0.25, visor.escala());
            visor.mostrar(null);
            assertEquals(0, visor.escala());
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4})
    void rechazaObjetosInvalidos(int caso) throws Exception {
        byte[] valido = fixture(2, 2, "MONOCHROME2");
        byte[] invalido = switch (caso) {
            case 0 -> Arrays.copyOf(valido, valido.length - 1);
            case 1 -> fixture(2, 2, "MONOCHROME1");
            case 2 -> fixture(2049, 1, "MONOCHROME2");
            case 3 -> new byte[DecodificadorImagenDicom.MAX_BYTES + 1];
            default -> new byte[28];
        };
        assertThrows(IOException.class, () -> DecodificadorImagenDicom.imageIo().decodificar(objeto(invalido)));
    }

    @Test
    void dtoProtegeElObjetoSintetico() throws Exception {
        byte[] bytes = fixture(4, 2, "MONOCHROME2");
        var dto = objeto(bytes);
        Arrays.fill(bytes, (byte) 0);
        Arrays.fill(dto.contenido(), (byte) 0);
        assertEquals(7, DecodificadorImagenDicom.imageIo().decodificar(dto).getRaster().getSample(3, 1, 0));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4})
    void rechazaVariantesDePerfilAntesDeMostrar(int variante) throws Exception {
        String sintaxis = variante == 0 ? UID.ImplicitVRLittleEndian : UID.ExplicitVRLittleEndian;
        byte[] bytes = fixture(2, 2, "MONOCHROME2", sintaxis, datos -> {
            switch (variante) {
                case 1 -> datos.setString(Tag.NumberOfFrames, VR.IS, "2");
                case 2 -> datos.setInt(Tag.BitsAllocated, VR.US, 16);
                case 3 -> datos.setString(Tag.SOPClassUID, VR.UI, UID.CTImageStorage);
                case 4 -> datos.setInt(Tag.Rows, VR.US, 65535);
                default -> { }
            }
        });
        assertThrows(IOException.class, () -> DecodificadorImagenDicom.imageIo().decodificar(objeto(bytes)));
    }

    @Test
    void aceptaDimensionesMaximasYRechazaTamanoAnunciadoIncorrecto() throws Exception {
        byte[] bytes = fixture(2048, 2048, "MONOCHROME2");
        var imagen = DecodificadorImagenDicom.imageIo().decodificar(objeto(bytes));
        assertEquals(2048, imagen.getWidth());
        assertEquals(2048, imagen.getHeight());
        assertEquals(255, imagen.getRaster().getSample(2047, 2047, 0));
        var metadatos = new ImagenMedicaDto("I", "P", INSTANCIA, bytes.length - 1, null, Instant.EPOCH);
        assertThrows(IOException.class, () -> DecodificadorImagenDicom.imageIo()
                .decodificar(new ContenidoImagenDicomDto(metadatos, bytes)));
    }

    @Test
    void admiteObjetoValidoDeExactamenteOchoMib() throws Exception {
        int base = fixture(2, 2, "MONOCHROME2").length;
        int sobrecarga = fixture(2, 2, "MONOCHROME2", UID.ExplicitVRLittleEndian,
                datos -> datos.setBytes(Tag.DataSetTrailingPadding, VR.OB, new byte[2])).length - base - 2;
        byte[] bytes = fixture(2, 2, "MONOCHROME2", UID.ExplicitVRLittleEndian, datos -> datos.setBytes(
                Tag.DataSetTrailingPadding, VR.OB, new byte[DecodificadorImagenDicom.MAX_BYTES - base - sobrecarga]));
        assertEquals(DecodificadorImagenDicom.MAX_BYTES, bytes.length);
        assertEquals(3, DecodificadorImagenDicom.imageIo().decodificar(objeto(bytes)).getRaster().getSample(1, 1, 0));
    }

    private static JButton boton(Container contenedor, String texto) {
        for (Component hijo : contenedor.getComponents()) {
            if (hijo instanceof JButton boton && texto.equals(boton.getText())) {
                return boton;
            }
            if (hijo instanceof Container panel) {
                JButton encontrado = boton(panel, texto);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    private static ContenidoImagenDicomDto objeto(byte[] bytes) {
        return new ContenidoImagenDicomDto(new ImagenMedicaDto("I", "P", INSTANCIA,
                bytes.length, null, Instant.EPOCH), bytes);
    }

    private static byte[] fixture(int columnas, int filas, String interpretacion) throws IOException {
        return fixture(columnas, filas, interpretacion, UID.ExplicitVRLittleEndian, datos -> { });
    }

    private static byte[] fixture(int columnas, int filas, String interpretacion, String sintaxis,
            Consumer<Attributes> modificar) throws IOException {
        var atributos = new Attributes();
        atributos.setString(Tag.SOPClassUID, VR.UI, UID.SecondaryCaptureImageStorage);
        atributos.setString(Tag.SOPInstanceUID, VR.UI, INSTANCIA);
        atributos.setInt(Tag.Rows, VR.US, filas);
        atributos.setInt(Tag.Columns, VR.US, columnas);
        atributos.setInt(Tag.SamplesPerPixel, VR.US, 1);
        atributos.setInt(Tag.BitsAllocated, VR.US, 8);
        atributos.setInt(Tag.BitsStored, VR.US, 8);
        atributos.setInt(Tag.HighBit, VR.US, 7);
        atributos.setInt(Tag.PixelRepresentation, VR.US, 0);
        atributos.setString(Tag.PhotometricInterpretation, VR.CS, interpretacion);
        byte[] muestras = new byte[columnas * filas];
        for (int i = 0; i < muestras.length; i++) {
            muestras[i] = (byte) i;
        }
        atributos.setBytes(Tag.PixelData, VR.OB, muestras);
        modificar.accept(atributos);
        var memoria = new ByteArrayOutputStream();
        try (var salida = new DicomOutputStream(memoria, UID.ExplicitVRLittleEndian)) {
            salida.writeDataset(atributos.createFileMetaInformation(sintaxis), atributos);
        }
        return memoria.toByteArray();
    }
}

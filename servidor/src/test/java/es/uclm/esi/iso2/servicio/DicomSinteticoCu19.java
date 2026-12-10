package es.uclm.esi.iso2.servicio;

import java.io.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.dcm4che3.data.*;
import org.dcm4che3.io.DicomOutputStream;

import es.uclm.esi.iso2.integracion.*;

public final class DicomSinteticoCu19 {
    public static final String PROVEEDOR = "PACS-SINT-CU19";
    public static final String PACIENTE = "PACIENTE-DICOM-CU19";
    public static final String ESTUDIO = "2.25.1901";
    public static final String SERIE = "2.25.1902";
    public static final String UID_IMAGEN = "2.25.1903";
    public final CatalogoImagenesSinteticas catalogo = new CatalogoImagenesSinteticas(Map.of());
    private final Map<String, byte[]> contenido = new ConcurrentHashMap<>();
    public OrigenImagenesDicom origen = referencia -> new OrigenImagenesDicom.Entrada(PROVEEDOR,
            new ByteArrayInputStream(contenido.get(referencia)));

    public byte[] registrar(String prueba, String referencia, String instancia) {
        var datos = new Attributes();
        datos.setString(Tag.SOPClassUID, VR.UI, UID.SecondaryCaptureImageStorage);
        datos.setString(Tag.SOPInstanceUID, VR.UI, instancia);
        datos.setString(Tag.StudyInstanceUID, VR.UI, ESTUDIO);
        datos.setString(Tag.SeriesInstanceUID, VR.UI, SERIE);
        datos.setString(Tag.PatientID, VR.LO, PACIENTE);
        datos.setInt(Tag.Rows, VR.US, 2);
        datos.setInt(Tag.Columns, VR.US, 2);
        datos.setInt(Tag.SamplesPerPixel, VR.US, 1);
        datos.setInt(Tag.BitsAllocated, VR.US, 8);
        datos.setInt(Tag.BitsStored, VR.US, 8);
        datos.setInt(Tag.HighBit, VR.US, 7);
        datos.setInt(Tag.PixelRepresentation, VR.US, 0);
        datos.setString(Tag.PhotometricInterpretation, VR.CS, "MONOCHROME2");
        datos.setBytes(Tag.PixelData, VR.OB, new byte[] {0, 64, 127, -1});
        var memoria = new ByteArrayOutputStream();
        try (var dicom = new DicomOutputStream(memoria, UID.ExplicitVRLittleEndian)) {
            dicom.writeDataset(datos.createFileMetaInformation(UID.ExplicitVRLittleEndian), datos);
        } catch (IOException fallo) {
            throw new UncheckedIOException(fallo);
        }
        byte[] bytes = memoria.toByteArray();
        contenido.put(referencia, bytes);
        catalogo.registrar(referencia,
                new CatalogoImagenesSinteticas.Vinculo(prueba, PROVEEDOR, PACIENTE, ESTUDIO, SERIE, instancia));
        return bytes.clone();
    }
}

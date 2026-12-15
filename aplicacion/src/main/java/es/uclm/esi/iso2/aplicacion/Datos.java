package es.uclm.esi.iso2.aplicacion;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.dcm4che3.io.DicomOutputStream;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.CatalogoImagenesSinteticas;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.ServicioRealizacionPruebas;

final class Datos {
    static final String PACIENTE = "12345678A";
    static final String LOGIN_MEDICO = "87654321B";
    static final String MEDICO = "MED-001";
    static final String PROVEEDOR = "PACS-DEMO";
    static final Map<String, TipoPruebaCatalogo> TIPOS = Map.of(
            "RADIOGRAFIA", new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografía"),
            "ECO", new TipoPruebaCatalogo(ModalidadPrueba.ECOGRAFIA, "Ecografía"),
            "TAC", new TipoPruebaCatalogo(ModalidadPrueba.TAC, "Tomografía"));

    private Datos() {
    }

    static SemillaSeguridad identidades() {
        return new SemillaSeguridad(List.of(
                identidad(PACIENTE, Rol.PACIENTE, PACIENTE, null),
                identidad(LOGIN_MEDICO, Rol.MEDICO, null, MEDICO),
                identidad("11223344C", Rol.ADMINISTRATIVO, null, null),
                identidad("44332211D", Rol.ADMINISTRADOR, null, null)));
    }

    private static SemillaSeguridad.Identidad identidad(String dni, Rol rol, String paciente, String medico) {
        return new SemillaSeguridad.Identidad(new UUID(0, rol.ordinal() + 1).toString(),
                "Demo " + rol, dni, true, true, rol, paciente, medico, rol == Rol.ADMINISTRATIVO);
    }

    static byte[] poblar(ComposicionCitasAdministrativas admin, ServicioRealizacionPruebas realizacion,
            CatalogoImagenesSinteticas catalogo, Clock reloj) {
        admin.pacientes().darAltaPaciente(PACIENTE, new DatosPacienteDto("Ana", "Ejemplo",
                LocalDate.of(1990, 3, 10), "600000001", "paciente@example.test"));
        var ayer = LocalDate.now(reloj).minusDays(1);
        var hueco = hueco(admin, ayer, 9);
        var cita = admin.citas().asignarCita(solicitar(admin, "RADIOGRAFIA"), hueco);
        var prueba = realizacion.registrarRealizacion(MEDICO, cita.idCita(), hueco, ayer.atTime(9, 0), null);
        admin.citas().asignarCita(solicitar(admin, "TAC"), hueco(admin, ayer.plusDays(3), 10));
        solicitar(admin, "ECO");
        hueco(admin, ayer.plusDays(3), 11);
        hueco(admin, ayer, 12);
        catalogo.registrar("IMAGEN1", new CatalogoImagenesSinteticas.Vinculo(prueba.getIdPrueba(),
                PROVEEDOR, "SINT-01", "2.25.101", "2.25.102", "2.25.103"));
        return dicom();
    }

    private static String solicitar(ComposicionCitasAdministrativas admin, String tipo) {
        return admin.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                PACIENTE, tipo, "Indicación sintética", "Control", PrioridadDto.ORDINARIO)).idSolicitud();
    }

    private static String hueco(ComposicionCitasAdministrativas admin, LocalDate dia, int hora) {
        var inicio = LocalTime.of(hora, 0);
        return admin.agendas().habilitarHuecoAgenda(MEDICO, dia, inicio, inicio.plusMinutes(20)).idHueco();
    }

    private static byte[] dicom() {
        var imagen = new Attributes();
        imagen.setString(Tag.PatientID, VR.LO, "SINT-01");
        imagen.setString(Tag.StudyInstanceUID, VR.UI, "2.25.101");
        imagen.setString(Tag.SeriesInstanceUID, VR.UI, "2.25.102");
        imagen.setString(Tag.SOPInstanceUID, VR.UI, "2.25.103");
        imagen.setString(Tag.SOPClassUID, VR.UI, UID.SecondaryCaptureImageStorage);
        imagen.setString(Tag.PhotometricInterpretation, VR.CS, "MONOCHROME2");
        imagen.setInt(Tag.SamplesPerPixel, VR.US, 1);
        imagen.setInt(Tag.Rows, VR.US, 256);
        imagen.setInt(Tag.Columns, VR.US, 256);
        imagen.setInt(Tag.BitsAllocated, VR.US, 8);
        imagen.setInt(Tag.BitsStored, VR.US, 8);
        imagen.setInt(Tag.HighBit, VR.US, 7);
        imagen.setInt(Tag.PixelRepresentation, VR.US, 0);
        byte[] pixeles = new byte[256 * 256];
        for (int i = 0; i < pixeles.length; i++) {
            pixeles[i] = (byte) (i ^ (i >> 8));
        }
        imagen.setBytes(Tag.PixelData, VR.OB, pixeles);
        var salida = new ByteArrayOutputStream();
        try (var dicom = new DicomOutputStream(salida, UID.ExplicitVRLittleEndian)) {
            dicom.writeDataset(imagen.createFileMetaInformation(UID.ExplicitVRLittleEndian), imagen);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return salida.toByteArray();
    }
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.dcm4che3.io.DicomOutputStream;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosIncorporacionImagenDto;
import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.CatalogoImagenesSinteticas;
import es.uclm.esi.iso2.integracion.DirectorioMedicoCu09;
import es.uclm.esi.iso2.integracion.OrigenImagenesDicom;

/** Montaje Swing con sesiones, solicitudes, realizaciones y CU09 reales en memoria. */
public final class DemoInformesImagenesCu09 {
    static final String AJENO = "DNI-M3";
    static final String CLAVE = "prueba";
    static final String RECTANGULAR = "RECTANGULAR";
    private static final String PROVEEDOR = "PACS-DEMO";
    private static final String PACIENTE_DICOM = "SINT-CU09";
    private static final String ESTUDIO = "2.25.411";
    private static final String SERIE = "2.25.412";

    private DemoInformesImagenesCu09() { }

    record Entorno(ComposicionCitasAdministrativas.ConInformesImagenes flujo,
            String sinInforme, String conInforme, AplicacionCliente app) { }

    static Rol autenticar(String dni, String clave) {
        return switch (dni) {
            case AJENO -> CLAVE.equals(clave) ? Rol.MEDICO : null;
            case DNI_MEDICO, DNI_OTRO_MEDICO, "ADM" -> SSO.autenticar(dni, clave);
            default -> null;
        };
    }

    static Entorno preparar() throws IOException {
        return preparar(new ServicioSesiones(DemoInformesImagenesCu09::autenticar), () -> { });
    }

    static Entorno preparar(ServicioSesiones sesiones, Runnable antesDeLeerRectangular) throws IOException {
        var directorio = new DirectorioMedicoCu09(Map.of(
                DNI_MEDICO, MEDICO, DNI_OTRO_MEDICO, OTRO_MEDICO, AJENO, "MED-303"));
        var catalogo = new CatalogoImagenesSinteticas(Map.of());
        var bytes = new HashMap<String, byte[]>();
        var fallaUnaVez = new AtomicBoolean(true);
        var flujo = ComposicionCitasAdministrativas.enMemoriaConInformesImagenes(sesiones, directorio,
                EntornoCu10::tipo, Clock.fixed(INSTANTE.plusSeconds(1800), MADRID), catalogo, referencia -> {
                    if (RECTANGULAR.equals(referencia)) {
                        antesDeLeerRectangular.run();
                    }
                    if ("FALLO".equals(referencia) && fallaUnaVez.getAndSet(false)) {
                        throw new IOException("Fallo sintético del origen.");
                    }
                    if ("RETENIDA".equals(referencia)) {
                        try {
                            TimeUnit.SECONDS.sleep(3);
                        } catch (InterruptedException error) {
                            Thread.currentThread().interrupt();
                            throw new IOException("Lectura sintética interrumpida.", error);
                        }
                    }
                    return new OrigenImagenesDicom.Entrada(PROVEEDOR,
                            new ByteArrayInputStream(bytes.get(referencia)));
                });
        var admin = flujo.administrativa();
        admin.pacientes().darAltaPaciente(PACIENTE,
                new DatosPacienteDto("Paciente", "Sintético", LocalDate.of(1990, 1, 1),
                        "600000001", "cu09@example.test"));
        admin.pacientes().darAltaPaciente(OTRO_PACIENTE,
                new DatosPacienteDto("Otro paciente", "Sintético", LocalDate.of(1991, 1, 1),
                        "600000002", "cu09-otro@example.test"));
        var realizador = sesiones.abrirSesion(DNI_MEDICO, CLAVE).orElseThrow().referencia();
        var solicitante = sesiones.abrirSesion(DNI_OTRO_MEDICO, CLAVE).orElseThrow().referencia();
        String sinInforme = realizar(flujo, solicitante, realizador, PACIENTE, FECHA);
        String conInforme = realizar(flujo, solicitante, realizador, OTRO_PACIENTE, FECHA.plusMinutes(15));
        registrar(catalogo, bytes, conInforme, "CUADRADA", "2.25.421", 256);
        registrar(catalogo, bytes, sinInforme, RECTANGULAR, "2.25.422", 512);
        registrar(catalogo, bytes, sinInforme, "RETENIDA", "2.25.423", 512);
        registrar(catalogo, bytes, sinInforme, "FALLO", "2.25.424", 512);
        var informes = flujo.informesImagenes(realizador);
        informes.crearInforme(conInforme, new DatosInformeMedicoDto("Hallazgo sintético", "Conclusión sintética"));
        informes.incorporarImagen(conInforme, new DatosIncorporacionImagenDto("CUADRADA"));
        sesiones.cerrarSesion(realizador);
        sesiones.cerrarSesion(solicitante);
        var app = AplicacionCliente.conCitasPaciente(sesiones, ref -> {
            throw new IllegalStateException("El montaje de demostración no dispone de acceso paciente.");
        }, null, null, null, null, null, null, null, null, null, flujo::informesImagenes);
        return new Entorno(flujo, sinInforme, conInforme, app);
    }

    private static String realizar(ComposicionCitasAdministrativas.ConInformesImagenes flujo,
            String solicitante, String realizador, String paciente, LocalDateTime fecha) {
        var solicitud = flujo.solicitudes(solicitante).solicitarPruebaDiagnostica(
                new DatosSolicitudPruebaDto(paciente, TIPO, "Indicación sintética", "Justificación sintética",
                        PrioridadDto.ORDINARIO));
        var admin = flujo.administrativa();
        var hueco = admin.agendas().habilitarHuecoAgenda(MEDICO, fecha.toLocalDate(), fecha.toLocalTime(),
                fecha.plusMinutes(15).toLocalTime());
        var cita = admin.citas().asignarCita(solicitud.idSolicitud(), hueco.idHueco());
        return flujo.realizacionPruebas(realizador).registrarRealizacion(
                new DatosRealizacionPruebaDto(cita.idCita(), hueco.idHueco(), fecha, null)).idPrueba();
    }

    private static void registrar(CatalogoImagenesSinteticas catalogo, Map<String, byte[]> bytes,
            String prueba, String referencia, String instancia, int ancho) throws IOException {
        var datos = new Attributes();
        datos.setString(Tag.SOPClassUID, VR.UI, UID.SecondaryCaptureImageStorage);
        datos.setString(Tag.SOPInstanceUID, VR.UI, instancia);
        datos.setString(Tag.StudyInstanceUID, VR.UI, ESTUDIO);
        datos.setString(Tag.SeriesInstanceUID, VR.UI, SERIE);
        datos.setString(Tag.PatientID, VR.LO, PACIENTE_DICOM);
        datos.setInt(Tag.Rows, VR.US, 256);
        datos.setInt(Tag.Columns, VR.US, ancho);
        datos.setInt(Tag.SamplesPerPixel, VR.US, 1);
        datos.setInt(Tag.BitsAllocated, VR.US, 8);
        datos.setInt(Tag.BitsStored, VR.US, 8);
        datos.setInt(Tag.HighBit, VR.US, 7);
        datos.setInt(Tag.PixelRepresentation, VR.US, 0);
        datos.setString(Tag.PhotometricInterpretation, VR.CS, "MONOCHROME2");
        byte[] pixeles = new byte[ancho * 256];
        for (int i = 0; i < pixeles.length; i++) {
            int cuadrante = (i / ancho >= 128 ? 2 : 0) + (i % ancho >= ancho / 2 ? 1 : 0);
            pixeles[i] = (byte) (cuadrante == 3 ? 255 : cuadrante * 64);
        }
        datos.setBytes(Tag.PixelData, VR.OB, pixeles);
        var memoria = new ByteArrayOutputStream();
        try (var dicom = new DicomOutputStream(memoria, UID.ExplicitVRLittleEndian)) {
            dicom.writeDataset(datos.createFileMetaInformation(UID.ExplicitVRLittleEndian), datos);
        }
        bytes.put(referencia, memoria.toByteArray());
        catalogo.registrar(referencia,
                new CatalogoImagenesSinteticas.Vinculo(prueba, PROVEEDOR, PACIENTE_DICOM, ESTUDIO, SERIE, instancia));
    }

    public static void main(String[] args) throws IOException {
        preparar().app().iniciar();
    }
}

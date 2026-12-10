package es.uclm.esi.iso2.configuracion;

import static es.uclm.esi.iso2.configuracion.FixtureClinicaCu19.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.EXITO;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.contratos.*;

class AuditoriaInformesCu19IntegracionTest {
    @ParameterizedTest(name = "O-16 realizada={0}") @ValueSource(booleans = {true, false})
    void operacion16(boolean realizada) {
        try (var f = new FixtureClinicaCu19(realizada)) {
            long base = f.registro.corte();
            var pruebas = f.informes().consultarPruebas();
            assertEquals(realizada ? 1 : 0, pruebas.size());
            if (realizada) assertEquals(f.prueba, pruebas.getFirst().idPrueba());
            comprobar(f, base, CU09_CONSULTAR_PRUEBAS, TipoObjetoAuditoria.PRUEBA, null, NO_APLICA);
            assertEquals(pruebas, f.informes().consultarPruebas());
        }
    }

    @Test @DisplayName("O-17")
    void operacion17() {
        try (var f = new FixtureClinicaCu19(true)) {
            long base = f.registro.corte();
            var informe = f.informes().crearInforme(f.prueba, INFORME);
            assertEquals(f.prueba, informe.idPrueba());
            assertEquals(INFORME.hallazgos(), informe.hallazgos());
            comprobar(f, base, CU09_CREAR_INFORME, TipoObjetoAuditoria.INFORME, informe.idInforme(), CONFIRMADO);
            assertEquals(informe, f.informes().consultarInforme(f.prueba).orElseThrow());
        }
    }

    @ParameterizedTest(name = "O-18 informe-previo={0}") @ValueSource(booleans = {true, false})
    void operacion18(boolean previo) {
        try (var f = new FixtureClinicaCu19(true)) {
            var esperado = previo ? java.util.Optional.of(f.informes().crearInforme(f.prueba, INFORME))
                    : java.util.Optional.<InformeMedicoDto>empty();
            long base = f.registro.corte();
            assertEquals(esperado, f.informes().consultarInforme(f.prueba));
            comprobar(f, base, CU09_CONSULTAR_INFORME, TipoObjetoAuditoria.INFORME,
                    esperado.map(InformeMedicoDto::idInforme).orElse(null), NO_APLICA);
        }
    }

    @Test @DisplayName("O-19")
    void operacion19() {
        try (var f = new FixtureClinicaCu19(true)) {
            long base = f.registro.corte();
            var imagen = incorporar(f);
            assertEquals(f.prueba, imagen.idPrueba());
            comprobar(f, base, CU09_INCORPORAR_IMAGEN, TipoObjetoAuditoria.IMAGEN, imagen.idImagen(), NO_APLICA);
            assertEquals(java.util.List.of(imagen), f.informes().listarImagenes(f.prueba));
        }
    }

    @ParameterizedTest(name = "O-20 imagen-previa={0}") @ValueSource(booleans = {true, false})
    void operacion20(boolean previa) {
        try (var f = new FixtureClinicaCu19(true)) {
            var esperadas = previa ? java.util.List.of(incorporar(f)) : java.util.List.<ImagenMedicaDto>of();
            long base = f.registro.corte();
            assertEquals(esperadas, f.informes().listarImagenes(f.prueba));
            comprobar(f, base, CU09_LISTAR_IMAGENES, TipoObjetoAuditoria.PRUEBA, null, NO_APLICA);
        }
    }

    @Test @DisplayName("O-21")
    void operacion21() {
        try (var f = new FixtureClinicaCu19(true)) {
            var imagen = incorporar(f);
            long base = f.registro.corte();
            var resultado = f.informes().obtenerImagen(f.prueba, imagen.idImagen());
            assertEquals(imagen, resultado.imagen());
            assertArrayEquals(f.bytes, resultado.contenido());
            comprobar(f, base, CU09_OBTENER_IMAGEN, TipoObjetoAuditoria.IMAGEN, imagen.idImagen(), NO_APLICA);
            assertEquals(java.util.List.of(imagen), f.informes().listarImagenes(f.prueba));
        }
    }

    static ImagenMedicaDto incorporar(FixtureClinicaCu19 f) {
        return f.informes().incorporarImagen(f.prueba, new DatosIncorporacionImagenDto(REFERENCIA_DICOM));
    }

    private static void comprobar(FixtureClinicaCu19 f, long base, OperacionAuditoria op, TipoObjetoAuditoria tipo,
            String idObjeto, CertezaEfectoAuditoria certeza) {
        f.registro.comprobar(base, hecho(op, 21, Rol.MEDICO, tipo, idObjeto, null, EXITO, certeza, null));
    }
}

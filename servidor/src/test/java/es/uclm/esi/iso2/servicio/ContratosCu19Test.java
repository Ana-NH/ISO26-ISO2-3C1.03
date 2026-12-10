package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.EventoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;

class ContratosCu19Test {

    @Test
    @DisplayName("CT-01 contratoSoloLectura")
    void contratoSoloLectura() throws ReflectiveOperationException {
        assertTrue(GestionAuditoria.class.isInterface());
        Method consulta = GestionAuditoria.class.getMethod("consultarEventos");
        assertEquals(List.of(consulta), List.of(GestionAuditoria.class.getMethods()));
        assertEquals(List.class, consulta.getReturnType());
        var retorno = assertInstanceOf(ParameterizedType.class, consulta.getGenericReturnType());
        assertArrayEquals(new Object[] {EventoAuditoriaDto.class}, retorno.getActualTypeArguments());
        assertArrayEquals(new Class<?>[] {ErrorAuditoria.class}, consulta.getExceptionTypes());

        assertTrue(RegistradorAuditoria.class.isInterface());
        assertTrue(RegistradorAuditoria.class.isSealed());
        assertArrayEquals(new Class<?>[] {ServicioAuditoria.class}, RegistradorAuditoria.class.getPermittedSubclasses());
        Method registrar = RegistradorAuditoria.class.getMethod("registrar", Supplier.class);
        assertEquals(List.of(registrar), List.of(RegistradorAuditoria.class.getMethods()));
        assertEquals(boolean.class, registrar.getReturnType());
        var proveedor = assertInstanceOf(ParameterizedType.class, registrar.getGenericParameterTypes()[0]);
        assertArrayEquals(new Object[] {HechoAuditoria.class}, proveedor.getActualTypeArguments());

        assertTrue(EstadoAuditoria.class.isRecord());
        assertVisibilidadDePaquete(EstadoAuditoria.class.getModifiers());
        assertEquals(List.of("fallosAnexado", "fallosLectura"), Arrays.stream(EstadoAuditoria.class.getRecordComponents())
                .map(RecordComponent::getName).toList());
        assertArrayEquals(new Class<?>[] {long.class, long.class}, tipos(EstadoAuditoria.class));
        Method estado = ServicioAuditoria.class.getDeclaredMethod("estado");
        assertEquals(EstadoAuditoria.class, estado.getReturnType());
        assertVisibilidadDePaquete(estado.getModifiers());
    }

    private static void assertVisibilidadDePaquete(int modificadores) {
        assertEquals(0, modificadores & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE));
    }

    @Test
    @DisplayName("CT-02 proyeccionInmutable")
    void proyeccionInmutable() throws ReflectiveOperationException {
        var nombresHecho = List.of("instante", "operacion", "origen", "idActor", "rolActor", "tipoObjeto",
                "idObjeto", "idRelacionado", "resultado", "certeza", "motivo");
        Class<?>[] tiposHecho = {Instant.class, OperacionAuditoria.class, OrigenAuditoria.class, String.class, Rol.class,
            TipoObjetoAuditoria.class, String.class, String.class, ResultadoAuditoria.class, CertezaEfectoAuditoria.class,
            MotivoAuditoria.class};
        Object[] valoresHecho = {Instant.parse("2026-03-20T09:00:00Z"), OperacionAuditoria.CU09_CREAR_INFORME,
            OrigenAuditoria.USUARIO, "M01", Rol.MEDICO, TipoObjetoAuditoria.INFORME, "IN-01", null,
            ResultadoAuditoria.EXITO, CertezaEfectoAuditoria.CONFIRMADO, null};
        var hecho = verificarRecord(HechoAuditoria.class, nombresHecho, tiposHecho, valoresHecho);

        var nombresDto = Stream.concat(Stream.of("secuencia"), nombresHecho.stream()).toList();
        var tiposDto = Stream.concat(Stream.of(long.class), Arrays.stream(tiposHecho)).toArray(Class<?>[]::new);
        var valoresDto = Stream.concat(Stream.of(7L), Arrays.stream(valoresHecho)).toArray(Object[]::new);
        verificarRecord(EventoAuditoriaDto.class, nombresDto, tiposDto, valoresDto);
        verificarRecord(EventoAuditoria.class, List.of("secuencia", "hecho"),
                new Class<?>[] {long.class, HechoAuditoria.class}, new Object[] {7L, hecho});
    }

    private static <T> T verificarRecord(Class<T> tipo, List<String> nombres, Class<?>[] tipos, Object[] valores)
            throws ReflectiveOperationException {
        assertTrue(tipo.isRecord());
        assertEquals(nombres, Arrays.stream(tipo.getRecordComponents()).map(RecordComponent::getName).toList());
        assertArrayEquals(tipos, tipos(tipo));
        // La lista exacta de campos de instancia excluye también datos sensibles adicionales.
        var campos = Arrays.stream(tipo.getDeclaredFields()).filter(campo -> !Modifier.isStatic(campo.getModifiers()))
                .toList();
        assertEquals(Set.copyOf(nombres), campos.stream().map(campo -> campo.getName()).collect(Collectors.toSet()));
        assertTrue(campos.stream().allMatch(campo -> Modifier.isPrivate(campo.getModifiers())
                && Modifier.isFinal(campo.getModifiers())));
        assertTrue(Arrays.stream(tipo.getMethods()).noneMatch(metodo -> metodo.getName().startsWith("set")));

        var constructor = tipo.getConstructor(tipos);
        assertEquals(1, tipo.getConstructors().length);
        var valor = constructor.newInstance(valores);
        var copia = constructor.newInstance(valores);
        assertNotSame(valor, copia);
        assertEquals(valor, copia);
        assertEquals(valor.hashCode(), copia.hashCode());
        for (int i = 0; i < nombres.size(); i++) {
            var accesor = tipo.getMethod(nombres.get(i));
            assertEquals(tipos[i], accesor.getReturnType(), nombres.get(i));
            assertEquals(valores[i], accesor.invoke(valor), nombres.get(i));
        }
        return valor;
    }

    private static Class<?>[] tipos(Class<?> tipo) {
        return Arrays.stream(tipo.getRecordComponents()).map(RecordComponent::getType).toArray(Class<?>[]::new);
    }

    @ParameterizedTest(name = "CT-03 {0}")
    @MethodSource
    void codigosSeguros(String variante, CodigoErrorAuditoria codigo, String mensaje) {
        if (codigo == null) {
            assertThrows(NullPointerException.class, () -> new ErrorAuditoria(null));
        } else {
            var error = new ErrorAuditoria(codigo);
            assertSame(codigo, error.codigo());
            assertEquals(mensaje, error.getMessage());
            assertNull(error.getCause());
        }
    }

    private static Stream<Arguments> codigosSeguros() {
        return Stream.of(
                Arguments.of("acceso-denegado", CodigoErrorAuditoria.ACCESO_DENEGADO, "ACCESO_DENEGADO"),
                Arguments.of("admision-no-disponible", CodigoErrorAuditoria.ADMISION_NO_DISPONIBLE,
                        "ADMISION_NO_DISPONIBLE"),
                Arguments.of("lectura-no-disponible", CodigoErrorAuditoria.LECTURA_NO_DISPONIBLE,
                        "LECTURA_NO_DISPONIBLE"),
                Arguments.of("registro-no-disponible", CodigoErrorAuditoria.REGISTRO_NO_DISPONIBLE,
                        "REGISTRO_NO_DISPONIBLE"),
                Arguments.of("codigo-nulo", null, null));
    }

    @ParameterizedTest(name = "CT-04 {0}")
    @MethodSource
    void enumsExactos(String variante, Class<? extends Enum<?>> tipo, List<String> nombres) {
        assertEquals(nombres, nombresDe(tipo));
        if (tipo == OperacionAuditoria.class) {
            assertEquals(22, nombresDe(tipo).size());
            assertEquals(List.of("PACIENTE", "MEDICO", "ADMINISTRATIVO", "ADMINISTRADOR"), nombresDe(Rol.class));
        }
    }

    private static List<String> nombresDe(Class<? extends Enum<?>> tipo) {
        return Arrays.stream(tipo.getEnumConstants()).map(Enum::name).toList();
    }

    private static Stream<Arguments> enumsExactos() {
        return Stream.of(
                Arguments.of("operaciones-y-Rol", OperacionAuditoria.class, List.of(
                        "CU00_ABRIR_SESION", "CU00_CERRAR_SESION", "CU01_CONSULTAR_CITAS", "CU01_CONFIRMAR_CITA",
                        "CU01_SOLICITAR_CAMBIO_CITA", "CU01_CANCELAR_CITA", "CU18_CONSULTAR_USUARIOS",
                        "CU18_CONSULTAR_ROLES", "CU18_CONSULTAR_CATALOGO", "CU18_CONSULTAR_PERMISOS_ROL",
                        "CU18_CAMBIAR_ROL", "CU18_CONCEDER_PERMISO", "CU18_RETIRAR_PERMISO", "CU07_PRESCRIBIR",
                        "CU07_EMITIR_SOLICITUD", "CU09_CONSULTAR_PRUEBAS", "CU09_CREAR_INFORME", "CU09_CONSULTAR_INFORME",
                        "CU09_INCORPORAR_IMAGEN", "CU09_LISTAR_IMAGENES", "CU09_OBTENER_IMAGEN", "CU19_CONSULTAR_EVENTOS")),
                Arguments.of("origenes", OrigenAuditoria.class, List.of("USUARIO", "SISTEMA", "DESCONOCIDO")),
                Arguments.of("tipos", TipoObjetoAuditoria.class, List.of("SESION", "CITA", "USUARIO", "ROLES",
                        "CATALOGO_PERMISOS", "PERFIL_ROL", "PERMISO_ROL", "PRESCRIPCION", "SOLICITUD", "PRUEBA",
                        "INFORME", "IMAGEN", "REGISTRO_AUDITORIA")),
                Arguments.of("resultados", ResultadoAuditoria.class, List.of("EXITO", "SIN_CAMBIO", "RECHAZO", "FALLO")),
                Arguments.of("certezas", CertezaEfectoAuditoria.class,
                        List.of("CONFIRMADO", "SIN_EFECTO", "INCIERTO", "NO_APLICA")),
                Arguments.of("motivos", MotivoAuditoria.class, List.of("ACCESO_DENEGADO", "ENTRADA_INVALIDA",
                        "OBJETIVO_NO_DISPONIBLE", "CONFLICTO", "REGLA_DE_NEGOCIO", "LIMITE_SUPERADO",
                        "DEPENDENCIA_NO_DISPONIBLE", "FALLO_TECNICO", "LECTURA_NO_DISPONIBLE", "CAUSA_NO_DETERMINADA")),
                Arguments.of("codigos", CodigoErrorAuditoria.class, List.of("ACCESO_DENEGADO", "ADMISION_NO_DISPONIBLE",
                        "LECTURA_NO_DISPONIBLE", "REGISTRO_NO_DISPONIBLE")));
    }
}

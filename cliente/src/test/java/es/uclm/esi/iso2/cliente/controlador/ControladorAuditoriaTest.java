package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.BorderLayout;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaAuditoria;
import es.uclm.esi.iso2.contratos.*;

@Timeout(15)
class ControladorAuditoriaTest implements CasoIdentificado {
    private static final String CARGA = "Cargando el registro de auditoría…";
    private static final String CENTINELA = "referencia-secreta-excepcion-sintetica";
    private record Estado(List<List<Object>> filas, String mensaje, boolean habilitado) { }

    private static final class Puerta {
        final CountDownLatch inicio = new CountDownLatch(1);
        final CountDownLatch liberar = new CountDownLatch(1);
        final CountDownLatch fisico = new CountDownLatch(1);
        final String desenlace;
        final List<EventoAuditoriaDto> filas;

        Puerta(String desenlace, List<EventoAuditoriaDto> filas) {
            this.desenlace = desenlace;
            this.filas = filas;
        }

        List<EventoAuditoriaDto> resolver() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            inicio.countDown();
            try {
                long fin = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (true) {
                    try {
                        assertTrue(liberar.await(Math.max(0,fin-System.nanoTime()),TimeUnit.NANOSECONDS));
                        break;
                    } catch (InterruptedException cancelada) {
                        // La operación simulada conserva su duración aunque SwingWorker se cancele.
                    }
                }
                return switch (desenlace) {
                    case "Filas" -> filas;
                    case "Vacío" -> List.of();
                    case "Inesperado" -> throw new IllegalStateException(CENTINELA);
                    default -> throw new ErrorAuditoria(CodigoErrorAuditoria.valueOf(desenlace));
                };
            } finally {
                fisico.countDown();
            }
        }
    }

    private record Trabajo(SwingWorker<?,?> worker, CountDownLatch done) {
        void esperarDone() throws Exception { esperar(done); edt(() -> {}); }
    }

    private static final class Entorno implements AutoCloseable {
        final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(new SesionUsuario(Rol.ADMINISTRADOR));
        final AtomicReference<GestionAuditoria> vinculo = new AtomicReference<>();
        final Queue<Puerta> previstas = new ConcurrentLinkedQueue<>();
        final List<Puerta> puertas = new ArrayList<>();
        final AtomicInteger llamadas = new AtomicInteger();
        final AtomicInteger vinculaciones = new AtomicInteger();
        final AtomicReference<Throwable> fueraEdt = new AtomicReference<>();
        final VistaAuditoria vista;
        final ControladorAuditoria controlador;
        final JTable tabla;
        final JButton actualizar;
        final JLabel estado;

        Entorno() throws Exception {
            vinculo.set(this::consultar);
            vista = edt(VistaAuditoria::new);
            controlador = edt(() -> new ControladorAuditoria(vista, () -> Optional.ofNullable(sesion.get()), s -> {
                vinculaciones.incrementAndGet();
                return Optional.ofNullable(vinculo.get());
            }));
            tabla = edt(() -> componentes(vista,JTable.class).getFirst());
            actualizar = edt(() -> boton(vista,"Actualizar"));
            estado = edt(() -> (JLabel)((BorderLayout)vista.getLayout()).getLayoutComponent(BorderLayout.SOUTH));
            edt(() -> {
                tabla.getModel().addTableModelListener(e -> comprobarEdt());
                estado.addPropertyChangeListener("text",e -> comprobarEdt());
                actualizar.addPropertyChangeListener("enabled",e -> comprobarEdt());
            });
        }

        void comprobarEdt() {
            if (!SwingUtilities.isEventDispatchThread()) fueraEdt.set(new AssertionError("Mutación fuera del EDT"));
        }

        List<EventoAuditoriaDto> consultar() {
            llamadas.incrementAndGet();
            return Objects.requireNonNull(previstas.poll(),"consulta inesperada").resolver();
        }

        Puerta preparar(String desenlace, EventoAuditoriaDto... filas) {
            var p = new Puerta(desenlace,List.of(filas));
            puertas.add(p);
            previstas.add(p);
            return p;
        }

        Trabajo lanzar(Runnable accion) throws Exception {
            return edt(() -> {
                accion.run();
                var worker = (SwingWorker<?,?>)campo(controlador,"enCurso");
                assertNotNull(worker);
                var done = new CountDownLatch(1);
                worker.addPropertyChangeListener(e -> {
                    if ("state".equals(e.getPropertyName()) && e.getNewValue() == SwingWorker.StateValue.DONE) done.countDown();
                });
                return new Trabajo(worker,done);
            });
        }

        Estado estado() throws Exception {
            return edt(() -> {
                var filas = new ArrayList<List<Object>>();
                for(int r=0;r<tabla.getRowCount();r++){
                    var fila = new ArrayList<>();
                    for(int c=0;c<12;c++) fila.add(tabla.getValueAt(r,c));
                    filas.add(fila);
                }
                return new Estado(filas,estado.getText(),actualizar.isEnabled());
            });
        }

        void completar(Puerta p, Trabajo t) throws Exception {
            p.liberar.countDown();
            esperar(p.fisico);
            t.esperarDone();
        }

        @Override public void close() throws Exception {
            try {
                edt(controlador::desactivar);
            } finally {
                puertas.forEach(p -> p.liberar.countDown());
            }
            assertNull(fueraEdt.get());
        }
    }

    private static List<Object> valores(EventoAuditoriaDto d) {
        return Arrays.asList(d.secuencia(),d.instante(),d.operacion(),d.origen(),d.idActor(),d.rolActor(),
                d.tipoObjeto(),d.idObjeto(),d.idRelacionado(),d.resultado(),d.certeza(),d.motivo());
    }

    private static Estado esperado(String caso, EventoAuditoriaDto... filas) {
        String mensaje = switch (caso) {
            case "Filas" -> " ";
            case "Vacío" -> "No hay eventos de auditoría disponibles.";
            case "ACCESO_DENEGADO" -> "No tienes acceso al registro de auditoría.";
            case "ADMISION_NO_DISPONIBLE" -> "No se ha podido comprobar el acceso. Inténtalo de nuevo.";
            case "LECTURA_NO_DISPONIBLE" -> "El registro de auditoría no está disponible en este momento.";
            case "REGISTRO_NO_DISPONIBLE" -> "No se ha podido completar la consulta de auditoría. Inténtalo de nuevo.";
            default -> "No se ha podido consultar el registro de auditoría.";
        };
        return new Estado(Arrays.stream(filas).map(ControladorAuditoriaTest::valores).toList(),mensaje,
                !"ACCESO_DENEGADO".equals(caso));
    }

    @ParameterizedTest(name="CT-01 {0}") @ValueSource(strings={"sin-sesion","paciente","sin-contrato"})
    void activacionInvalida(String caso) throws Exception {
        try(var e=new Entorno()) {
            switch(caso){
                case "sin-sesion" -> e.sesion.set(null);
                case "paciente" -> e.sesion.set(new SesionUsuario(Rol.PACIENTE));
                case "sin-contrato" -> e.vinculo.set(null);
                default -> throw new AssertionError(caso);
            }
            edt(() -> { assertFalse(e.controlador.disponible()); e.controlador.activar(); });
            assertEquals("sin-contrato".equals(caso)?2:0,e.vinculaciones.get());
            assertEquals(0,e.llamadas.get());
            assertEquals(new Estado(List.of()," ",false),e.estado());
        }
    }

    @Test @DisplayName("CT-02")
    void unaConsultaPorCarga() throws Exception {
        try(var e=new Entorno()) {
            var a=e.preparar("Filas",A);
            e.completar(a,e.lanzar(e.controlador::activar));
            assertEquals(esperado("Filas",A),e.estado());
            var b=e.preparar("Filas",B);
            var tarea=e.lanzar(() -> e.actualizar.doClick(0));
            esperar(b.inicio);
            edt(() -> e.actualizar.doClick(0));
            assertEquals(new Estado(List.of(),CARGA,false),e.estado());
            assertEquals(2,e.llamadas.get());
            e.completar(b,tarea);
            assertEquals(esperado("Filas",B),e.estado());
        }
    }

    @ParameterizedTest(name="CT-03 {0}")
    @ValueSource(strings={"Filas","Vacío","ACCESO_DENEGADO","LECTURA_NO_DISPONIBLE","Inesperado"})
    void sinReintentoAutomatico(String caso) throws Exception {
        try(var e=new Entorno()) {
            var p=e.preparar(caso,A);
            e.completar(p,e.lanzar(e.controlador::activar));
            assertEquals(1,e.llamadas.get());
            assertEquals("Filas".equals(caso)?esperado(caso,A):esperado(caso),e.estado());
            assertFalse(e.estado().mensaje().contains(CENTINELA));
        }
    }

    @Test @DisplayName("CT-04")
    void denegacionHastaReentrada() throws Exception {
        try(var e=new Entorno()) {
            var s=e.sesion.get();
            var a=e.preparar("ACCESO_DENEGADO");
            e.completar(a,e.lanzar(e.controlador::activar));
            edt(() -> e.actualizar.doClick(0));
            assertEquals(esperado("ACCESO_DENEGADO"),e.estado());
            assertEquals(1,e.llamadas.get());
            assertSame(s,e.sesion.get());
            assertTrue(edt(e.controlador::disponible));
            edt(e.controlador::desactivar);
            var b=e.preparar("Filas",A);
            e.completar(b,e.lanzar(e.controlador::activar));
            assertEquals(esperado("Filas",A),e.estado());
            assertEquals(2,e.llamadas.get());
        }
    }

    @ParameterizedTest(name="CT-05 {0}")
    @ValueSource(strings={"ADMISION_NO_DISPONIBLE","LECTURA_NO_DISPONIBLE","REGISTRO_NO_DISPONIBLE","Inesperado"})
    void reintentoSoloExplicito(String caso) throws Exception {
        try(var e=new Entorno()) {
            var a=e.preparar(caso);
            e.completar(a,e.lanzar(e.controlador::activar));
            assertEquals(esperado(caso),e.estado());
            assertEquals(1,e.llamadas.get());
            var b=e.preparar("Filas",A);
            e.completar(b,e.lanzar(() -> e.actualizar.doClick(0)));
            assertEquals(esperado("Filas",A),e.estado());
            assertEquals(2,e.llamadas.get());
        }
    }

    @ParameterizedTest(name="CT-06 {0} {1}/{2}/{3}")
    @CsvSource({"ASI-01,Entrada,Filas,Actual",
        "ASI-02,Entrada,Vacío,Fuera de tarjeta",
        "ASI-03,Entrada,ACCESO_DENEGADO,Nueva activación misma sesión",
        "ASI-04,Entrada,ADMISION_NO_DISPONIBLE,Nueva sesión mismo rol",
        "ASI-05,Entrada,LECTURA_NO_DISPONIBLE,Contrato sustituido",
        "ASI-06,Actualizar,Filas,Fuera de tarjeta",
        "ASI-07,Actualizar,Vacío,Actual",
        "ASI-08,Actualizar,ACCESO_DENEGADO,Nueva sesión mismo rol",
        "ASI-09,Actualizar,ADMISION_NO_DISPONIBLE,Nueva activación misma sesión",
        "ASI-10,Actualizar,REGISTRO_NO_DISPONIBLE,Contrato sustituido",
        "ASI-11,Entrada,REGISTRO_NO_DISPONIBLE,Actual",
        "ASI-12,Entrada,Inesperado,Actual",
        "ASI-13,Actualizar,LECTURA_NO_DISPONIBLE,Actual",
        "ASI-14,Actualizar,Inesperado,Fuera de tarjeta",
        "ASI-15,Entrada,Filas,Nueva activación misma sesión",
        "ASI-16,Entrada,Filas,Nueva sesión mismo rol",
        "ASI-17,Entrada,Filas,Contrato sustituido",
        "ASI-18,Entrada,Vacío,Nueva activación misma sesión",
        "ASI-19,Entrada,Vacío,Nueva sesión mismo rol",
        "ASI-20,Entrada,Vacío,Contrato sustituido",
        "ASI-21,Entrada,ACCESO_DENEGADO,Actual",
        "ASI-22,Entrada,ACCESO_DENEGADO,Fuera de tarjeta",
        "ASI-23,Entrada,ACCESO_DENEGADO,Contrato sustituido",
        "ASI-24,Entrada,ADMISION_NO_DISPONIBLE,Actual",
        "ASI-25,Entrada,ADMISION_NO_DISPONIBLE,Fuera de tarjeta",
        "ASI-26,Entrada,ADMISION_NO_DISPONIBLE,Contrato sustituido",
        "ASI-27,Entrada,LECTURA_NO_DISPONIBLE,Fuera de tarjeta",
        "ASI-28,Entrada,LECTURA_NO_DISPONIBLE,Nueva activación misma sesión",
        "ASI-29,Entrada,LECTURA_NO_DISPONIBLE,Nueva sesión mismo rol",
        "ASI-30,Entrada,REGISTRO_NO_DISPONIBLE,Fuera de tarjeta",
        "ASI-31,Entrada,REGISTRO_NO_DISPONIBLE,Nueva activación misma sesión",
        "ASI-32,Entrada,REGISTRO_NO_DISPONIBLE,Nueva sesión mismo rol",
        "ASI-33,Entrada,Inesperado,Nueva activación misma sesión",
        "ASI-34,Entrada,Inesperado,Nueva sesión mismo rol",
        "ASI-35,Entrada,Inesperado,Contrato sustituido"})
    void desenlaceSegunVigencia(String fila,String disparador,String desenlace,String vigencia) throws Exception {
        try(var e=new Entorno()) {
            boolean actualiza="Actualizar".equals(disparador);
            if(actualiza){
                var previa=e.preparar("Filas",B);
                e.completar(previa,e.lanzar(e.controlador::activar));
            }
            var a=e.preparar(desenlace,A);
            var trabajo=e.lanzar(actualiza?() -> e.actualizar.doClick(0):e.controlador::activar);
            esperar(a.inicio);
            boolean nueva=vigencia.startsWith("Nueva");
            boolean sustituido="Contrato sustituido".equals(vigencia);
            Puerta b=nueva || sustituido ? e.preparar("Filas",B) : null;
            Trabajo siguiente=null;
            switch(vigencia){
                case "Actual" -> { }
                case "Fuera de tarjeta" -> edt(e.controlador::desactivar);
                case "Contrato sustituido" -> edt(() -> e.vinculo.set(e::consultar));
                case "Nueva activación misma sesión" -> siguiente=e.lanzar(e.controlador::activar);
                case "Nueva sesión mismo rol" -> {
                    siguiente=e.lanzar(() -> {
                        var anterior=e.sesion.getAndSet(new SesionUsuario(Rol.ADMINISTRADOR));
                        assertEquals(anterior,e.sesion.get());
                        assertNotSame(anterior,e.sesion.get());
                        e.controlador.activar();
                    });
                }
                default -> throw new AssertionError(vigencia);
            }
            if(nueva) esperar(b.inicio);
            Estado antes=e.estado();
            e.completar(a,trabajo);
            if("Actual".equals(vigencia)){
                assertEquals("Filas".equals(desenlace)?esperado(desenlace,A):esperado(desenlace),e.estado(),fila);
            } else {
                assertEquals(antes,e.estado(),fila);
                if(nueva){
                    var vigente=siguiente;
                    edt(() -> assertSame(vigente.worker(),campo(e.controlador,"enCurso")));
                    e.completar(b,siguiente);
                    assertEquals(esperado("Filas",B),e.estado());
                } else if (sustituido) {
                    assertEquals(new Estado(List.of(),CARGA,false),e.estado());
                    edt(() -> assertSame(trabajo.worker(),campo(e.controlador,"enCurso")));
                    edt(e.controlador::desactivar);
                    assertEquals(new Estado(List.of()," ",false),e.estado());
                    e.completar(b,e.lanzar(e.controlador::activar));
                    assertEquals(esperado("Filas",B),e.estado());
                } else assertEquals(new Estado(List.of()," ",false),e.estado());
            }
            assertEquals((actualiza ? 2 : 1) + (nueva || sustituido ? 1 : 0),e.llamadas.get());
        }
    }

    @ParameterizedTest(name="CT-07 antigua-primero={0}") @ValueSource(booleans={true,false})
    void operacionAntiguaNoInterrumpible(boolean antiguaPrimero) throws Exception {
        try(var e=new Entorno()){
            var a=e.preparar("Filas",A);
            var antigua=e.lanzar(e.controlador::activar);
            esperar(a.inicio);
            edt(e.controlador::desactivar);
            assertTrue(antigua.worker().isCancelled());
            assertEquals(1,a.fisico.getCount());
            var b=e.preparar("Filas",B);
            var nueva=e.lanzar(e.controlador::activar);
            esperar(b.inicio);
            if(!antiguaPrimero) e.completar(b,nueva);
            var antes=e.estado();
            e.completar(a,antigua);
            assertEquals(antes,e.estado());
            if(antiguaPrimero){
                edt(() -> assertSame(nueva.worker(),campo(e.controlador,"enCurso")));
                e.completar(b,nueva);
            }
            assertEquals(esperado("Filas",B),e.estado());
            assertEquals(2,e.llamadas.get());
        }
    }
}

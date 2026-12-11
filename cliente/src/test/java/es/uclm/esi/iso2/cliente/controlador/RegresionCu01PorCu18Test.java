package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.controlador.SwingCu01Test.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorAccesoCitas.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaCitasPaciente;
import es.uclm.esi.iso2.contratos.*;

/** SW-01..14 y PW-S. Cada invocación usa una vista y dos sesiones independientes. */
class RegresionCu01PorCu18Test {
    private static final String ACTUALIZAR="Actualizar", CONFIRMAR="Confirmar cita", CAMBIO="Solicitar cambio", CANCELAR="Cancelar cita";
    private static final List<String> MUTACIONES=List.of(CONFIRMAR,CAMBIO,CANCELAR);
    private static final CitaPacienteDto C01=new CitaPacienteDto("C01",LocalDateTime.of(2027,1,3,10,0),"RX",EstadoCitaDto.PROGRAMADA);
    private static final CitaPacienteDto C03=new CitaPacienteDto("C03",LocalDateTime.of(2027,1,3,11,0),"RX",EstadoCitaDto.PROGRAMADA);
    private static final CitaPacienteDto CONFIRMADA=new CitaPacienteDto("C01",C01.fecha(),"RX",EstadoCitaDto.CONFIRMADA);
    private static ErrorAccesoCitas error(CodigoErrorAccesoCitas c){return new ErrorAccesoCitas(c);}
    private record Llamada(String operacion,String id,Thread hilo,CompletableFuture<Object> respuesta){
        void responder(Object x){respuesta.complete(x);}
        void fallar(RuntimeException x){respuesta.completeExceptionally(x);}
    }
    private static final class Contrato implements CitasPaciente {
        final BlockingQueue<Llamada> cola=new LinkedBlockingQueue<>();
        final List<Llamada> llamadas=new CopyOnWriteArrayList<>();
        final AtomicInteger escrituras=new AtomicInteger();
        private Object pedir(String op,String id){
            assertFalse(SwingUtilities.isEventDispatchThread());
            if(!op.equals(ACTUALIZAR))escrituras.incrementAndGet();
            var l=new Llamada(op,id,Thread.currentThread(),new CompletableFuture<>());llamadas.add(l);cola.add(l);
            try{return l.respuesta.get(5,TimeUnit.SECONDS);}catch(ExecutionException ex){if(ex.getCause() instanceof RuntimeException r)throw r;throw new AssertionError(ex.getCause());}
            catch(InterruptedException ex){Thread.currentThread().interrupt();throw new AssertionError(ex);}catch(TimeoutException ex){throw new AssertionError("Respuesta no liberada",ex);}
        }
        @SuppressWarnings("unchecked") public List<CitaPacienteDto> consultarCitas(){return (List<CitaPacienteDto>)pedir(ACTUALIZAR,null);}
        public boolean confirmarCita(String id){return (boolean)pedir(CONFIRMAR,id);}
        public boolean solicitarCambioCita(String id,String motivo){assertEquals("Preferencia",motivo);return (boolean)pedir(CAMBIO,id);}
        public boolean cancelarCita(String id){return (boolean)pedir(CANCELAR,id);}
        Llamada tomar(String op)throws Exception{var l=cola.poll(5,TimeUnit.SECONDS);assertTrue(l!=null);assertEquals(op,l.operacion);return l;}
        void liberar(){llamadas.forEach(l->l.fallar(new IllegalStateException("fin de fixture")));}
    }
    private static final class Montaje implements AutoCloseable {
        final SesionUsuario p=new SesionUsuario(Rol.PACIENTE), q=new SesionUsuario(Rol.PACIENTE);
        final AtomicReference<SesionUsuario> sesion=new AtomicReference<>(p);
        final Contrato uno=new Contrato(),dos=new Contrato();
        final List<SesionUsuario> cierres=new ArrayList<>();final List<Boolean> confirmadas=new ArrayList<>();
        VistaCitasPaciente vista;ControladorCitasPaciente control;JTable tabla;JTextArea mensaje;
        final AtomicBoolean todoEdt=new AtomicBoolean(true);
        Montaje()throws Exception{edt(()->{vista=new VistaCitasPaciente(()->"Preferencia",c->true);tabla=elementos(vista,JTable.class).getFirst();mensaje=elementos(vista,JTextArea.class).getFirst();
            control=new ControladorCitasPaciente(vista,()->Optional.ofNullable(sesion.get()),s->Optional.of(s==p?uno:dos),(s,r)->{assertTrue(SwingUtilities.isEventDispatchThread());cierres.add(s);confirmadas.add(r);if(sesion.get()==s){sesion.set(null);control.desactivar();}});
            tabla.getModel().addTableModelListener(e->{if(!SwingUtilities.isEventDispatchThread())todoEdt.set(false);});control.iniciar();});}
        void cargar()throws Exception{edt(control::activar);uno.tomar(ACTUALIZAR).responder(List.of(C01));esperar(()->disponible()&&tabla.getRowCount()==1);seleccionar();}
        void seleccionar()throws Exception{edt(()->tabla.setRowSelectionInterval(0,0));}
        boolean disponible(){return boton(vista,ACTUALIZAR).isEnabled();}
        void click(String s)throws Exception{edt(()->{assertTrue(boton(vista,s).isEnabled());boton(vista,s).doClick(0);});}
        void salir()throws Exception{edt(control::desactivar);edt(()->{assertEquals(0,tabla.getRowCount());assertEquals(-1,tabla.getSelectedRow());});}
        void otra(boolean activar)throws Exception{edt(()->{control.desactivar();sesion.set(q);if(activar)control.activar();});}
        void fresca(Contrato contrato,CitaPacienteDto cita)throws Exception{contrato.tomar(ACTUALIZAR).responder(List.of(cita));esperar(()->disponible()&&tabla.getRowCount()==1&&cita.idCita().equals(tabla.getValueAt(0,0)));seleccionar();}
        void acciones(boolean esperado)throws Exception{edt(()->{for(String s:MUTACIONES)assertEquals(esperado,boton(vista,s).isEnabled());});}
        void sinCierre()throws Exception{edt(()->assertTrue(cierres.isEmpty()));}
        void fila(String id)throws Exception{edt(()->{assertEquals(1,tabla.getRowCount());assertEquals(id,tabla.getValueAt(0,0));});}
        void mensaje(String texto)throws Exception{edt(()->assertTrue(mensaje.getText().contains(texto)));}
        void vacia()throws Exception{edt(()->{assertEquals(0,tabla.getRowCount());assertEquals(-1,tabla.getSelectedRow());});}
        @Override public void close()throws Exception{uno.liberar();dos.liberar();edt(()->{sesion.set(null);control.desactivar();});}
    }
    /** Para trabajos descartados sin evento visual: esperar a que el ejecutor del SwingWorker
     * haya terminado la tarea (no solo el contrato), luego esperar el done de un centinela EDT.
     * El orden FIFO de notificaciones de SwingWorker de Java 21 garantiza la entrega anterior.
     * No se altera producción ni se usa sleep. */
    private static void descartar(Llamada l)throws Exception{
        esperar(()->Arrays.stream(l.hilo.getStackTrace()).anyMatch(s->s.getClassName().equals("java.util.concurrent.ThreadPoolExecutor")&&s.getMethodName().equals("getTask")));
        var listo=new CountDownLatch(1);edt(()->new SwingWorker<Void,Void>(){
            @Override protected Void doInBackground(){return null;}
            @Override protected void done(){listo.countDown();}
        }.execute());assertTrue(listo.await(5,TimeUnit.SECONDS));edt(()->{});
    }
    @ParameterizedTest(name="SW-01 {0}") @ValueSource(ints={0,1})
    void invalida(int i)throws Exception{try(var m=new Montaje()){Llamada l;if(i==0){edt(m.control::activar);l=m.uno.tomar(ACTUALIZAR);}else{m.cargar();m.click(CONFIRMAR);l=m.uno.tomar(CONFIRMAR);}l.fallar(error(SESION_INVALIDA));esperar(()->m.sesion.get()==null);edt(()->{assertEquals(1,m.cierres.size());assertTrue(m.cierres.getFirst()==m.p);assertEquals(false,m.confirmadas.getFirst());});m.vacia();assertEquals(i,m.uno.escrituras.get());}}
    @ParameterizedTest(name="SW-02 {0}") @ValueSource(ints={0,1})
    void anterior(int i)throws Exception{try(var m=new Montaje()){m.cargar();String op=i==0?ACTUALIZAR:CONFIRMAR;m.click(op);var l=m.uno.tomar(op);m.otra(false);l.fallar(error(SESION_INVALIDA));descartar(l);m.vacia();m.sinCierre();edt(m.control::activar);m.fresca(m.dos,C03);m.acciones(true);assertEquals(i,m.uno.escrituras.get());}}
    @Test void sw03ConsultaDenegada()throws Exception{try(var m=new Montaje()){m.cargar();m.click(ACTUALIZAR);m.uno.tomar(ACTUALIZAR).fallar(error(ACCESO_DENEGADO));esperar(m::disponible);m.vacia();m.acciones(false);m.sinCierre();m.mensaje("autorización para consultar");assertEquals(0,m.uno.escrituras.get());}}
    @ParameterizedTest(name="SW-04 {0}") @ValueSource(ints={0,1,2})
    void denegarAccion(int i)throws Exception{try(var m=new Montaje()){m.cargar();String op=MUTACIONES.get(i);m.click(op);var l=m.uno.tomar(op);assertEquals("C01",l.id);l.fallar(error(ACCESO_DENEGADO));esperar(m::disponible);m.acciones(false);m.sinCierre();m.mensaje("autorización para gestionar");m.click(ACTUALIZAR);m.fresca(m.uno,C01);m.acciones(false);assertEquals(1,m.uno.escrituras.get());}}
    @Test void sw05MismaSesion()throws Exception{reentrada(false);}
    @Test void sw06NuevaSesion()throws Exception{reentrada(true);}
    private void reentrada(boolean nueva)throws Exception{try(var m=new Montaje()){m.cargar();m.click(CONFIRMAR);m.uno.tomar(CONFIRMAR).fallar(error(ACCESO_DENEGADO));esperar(m::disponible);m.acciones(false);m.salir();if(nueva)m.otra(true);else edt(m.control::activar);m.fresca(nueva?m.dos:m.uno,nueva?C03:C01);m.acciones(nueva);m.sinCierre();assertEquals(1,m.uno.escrituras.get());}}
    @ParameterizedTest(name="SW-07 {0}") @ValueSource(ints={0,1})
    void tardia(int i)throws Exception{try(var m=new Montaje()){m.cargar();m.click(CONFIRMAR);var l=m.uno.tomar(CONFIRMAR);m.salir();if(i==0)edt(m.control::activar);l.fallar(error(ACCESO_DENEGADO));if(i==1){descartar(l);m.vacia();edt(m.control::activar);}m.fresca(m.uno,C01);m.acciones(false);m.sinCierre();assertEquals(1,m.uno.escrituras.get());}}
    @ParameterizedTest(name="SW-08 {0}") @ValueSource(ints={0,1})
    void reemplazado(int i)throws Exception{try(var m=new Montaje()){m.cargar();m.click(CONFIRMAR);var l=m.uno.tomar(CONFIRMAR);m.otra(true);var nueva=m.dos.tomar(ACTUALIZAR);if(i==1){nueva.responder(List.of(C03));esperar(m::disponible);}l.fallar(error(ACCESO_DENEGADO));descartar(l);if(i==0){nueva.responder(List.of(C03));esperar(m::disponible);}m.fila("C03");m.seleccionar();m.acciones(true);m.sinCierre();assertEquals(1,m.uno.escrituras.get());}}
    @Test void sw09DatosObsoletos()throws Exception{try(var m=new Montaje()){m.cargar();m.click(ACTUALIZAR);var l=m.uno.tomar(ACTUALIZAR);m.otra(true);m.fresca(m.dos,C03);l.responder(List.of(C01));descartar(l);m.fila("C03");m.sinCierre();m.acciones(true);}}
    @ParameterizedTest(name="SW-10 {0}") @ValueSource(ints={0,1})
    void refrescoDenegado(int i)throws Exception{try(var m=new Montaje()){m.cargar();m.click(CONFIRMAR);m.uno.tomar(CONFIRMAR).responder(true);m.uno.tomar(ACTUALIZAR).fallar(error(i==0?ACCESO_DENEGADO:SESION_INVALIDA));if(i==0){esperar(m::disponible);m.vacia();m.acciones(false);m.sinCierre();m.mensaje("Cita confirmada");}else{esperar(()->m.sesion.get()==null);edt(()->{assertEquals(1,m.cierres.size());assertTrue(m.cierres.getFirst()==m.p);assertEquals(true,m.confirmadas.getFirst());});}assertEquals(1,m.uno.escrituras.get());}}
    @Test void sw11RefrescoTecnico()throws Exception{try(var m=new Montaje()){m.cargar();m.click(CONFIRMAR);m.uno.tomar(CONFIRMAR).responder(true);m.uno.tomar(ACTUALIZAR).fallar(new IllegalStateException("fallo"));esperar(m::disponible);m.mensaje("Cita confirmada");m.mensaje("No se pudo actualizar");m.acciones(false);m.sinCierre();m.click(ACTUALIZAR);m.fresca(m.uno,CONFIRMADA);edt(()->{assertFalse(boton(m.vista,CONFIRMAR).isEnabled());assertTrue(boton(m.vista,CANCELAR).isEnabled());});assertEquals(1,m.uno.escrituras.get());}}
    @ParameterizedTest(name="SW-12 {0}") @ValueSource(ints={0,1})
    void neutral(int i)throws Exception{try(var m=new Montaje()){m.cargar();m.click(CANCELAR);var l=m.uno.tomar(CANCELAR);if(i==0){l.responder(false);m.uno.tomar(ACTUALIZAR).responder(List.of(C01));}else l.fallar(new IllegalStateException("fallo"));esperar(m::disponible);m.mensaje(i==0?"ya no está disponible":"No se pudo confirmar");m.sinCierre();assertEquals(1,m.uno.escrituras.get());}}
    @ParameterizedTest(name="SW-13 {0}") @ValueSource(ints={0,1})
    void inactiva(int i)throws Exception{try(var m=new Montaje()){m.cargar();m.click(CONFIRMAR);var l=m.uno.tomar(CONFIRMAR);m.salir();if(i==0)edt(()->m.sesion.set(null));l.fallar(error(SESION_INVALIDA));descartar(l);m.vacia();m.sinCierre();assertEquals(1,m.uno.escrituras.get());}}
    @Test void sw14Edt()throws Exception{try(var m=new Montaje()){edt(m.control::activar);var carga=m.uno.tomar(ACTUALIZAR);var centinela=new CountDownLatch(1);SwingUtilities.invokeLater(centinela::countDown);assertTrue(centinela.await(5,TimeUnit.SECONDS));carga.responder(List.of(C01));esperar(m::disponible);m.seleccionar();m.click(CONFIRMAR);var escritura=m.uno.tomar(CONFIRMAR);assertEquals("C01",escritura.id);escritura.responder(true);m.uno.tomar(ACTUALIZAR).responder(List.of(CONFIRMADA));esperar(m::disponible);assertTrue(m.todoEdt.get());assertEquals(1,m.uno.escrituras.get());}}
    record Fila(String id,String etapa,String respuesta,String contexto){public String toString(){return id;}}
    static Stream<Fila> pwS(){return Stream.of(
        new Fila("PW-S-01","consulta","ok","vigente"),
        new Fila("PW-S-02","mutacion","sesion-invalida","misma-inactiva"),
        new Fila("PW-S-03","refresco-tras-exito","acceso-denegado","misma-reentrada"),
        new Fila("PW-S-04","consulta","tecnico","sesion-anterior"),
        new Fila("PW-S-05","consulta","sesion-invalida","trabajador-reemplazado"),
        new Fila("PW-S-06","consulta","acceso-denegado","misma-inactiva"),
        new Fila("PW-S-07","mutacion","ok","misma-reentrada"),
        new Fila("PW-S-08","mutacion","acceso-denegado","vigente"),
        new Fila("PW-S-09","mutacion","tecnico","trabajador-reemplazado"),
        new Fila("PW-S-10","refresco-tras-exito","ok","misma-inactiva"),
        new Fila("PW-S-11","refresco-tras-exito","sesion-invalida","vigente"),
        new Fila("PW-S-12","consulta","sesion-invalida","misma-reentrada"),
        new Fila("PW-S-13","mutacion","ok","sesion-anterior"),
        new Fila("PW-S-14","refresco-tras-exito","ok","trabajador-reemplazado"),
        new Fila("PW-S-15","refresco-tras-exito","sesion-invalida","sesion-anterior"),
        new Fila("PW-S-16","refresco-tras-exito","tecnico","vigente"),
        new Fila("PW-S-17","consulta","acceso-denegado","sesion-anterior"),
        new Fila("PW-S-18","consulta","acceso-denegado","trabajador-reemplazado"),
        new Fila("PW-S-19","consulta","tecnico","misma-inactiva"),
        new Fila("PW-S-20","consulta","tecnico","misma-reentrada")
    );}
    @ParameterizedTest(name="{0}") @MethodSource("pwS")
    void matrizSwing(Fila f)throws Exception{try(var m=new Montaje()){m.cargar();boolean consulta=f.etapa.equals("consulta"),refresco=f.etapa.equals("refresco-tras-exito");String op=consulta?ACTUALIZAR:CONFIRMAR;m.click(op);Llamada l=m.uno.tomar(op);
        if(refresco){l.responder(true);l=m.uno.tomar(ACTUALIZAR);}
        Llamada nueva=null;switch(f.contexto){case "vigente"->{}case "misma-inactiva"->m.salir();case "misma-reentrada"->{m.salir();edt(m.control::activar);}case "sesion-anterior"->m.otra(false);case "trabajador-reemplazado"->{m.otra(true);nueva=m.dos.tomar(ACTUALIZAR);nueva.responder(List.of(C03));esperar(m::disponible);}default->throw new AssertionError(f);}
        switch(f.respuesta){case "ok"->{if(consulta||refresco)l.responder(List.of(consulta?C01:CONFIRMADA));else{l.responder(true);l=m.uno.tomar(ACTUALIZAR);l.responder(List.of(CONFIRMADA));}}case "sesion-invalida"->l.fallar(error(SESION_INVALIDA));case "acceso-denegado"->l.fallar(error(ACCESO_DENEGADO));case "tecnico"->l.fallar(new IllegalStateException("fallo"));default->throw new AssertionError(f);}
        switch(f.contexto){case "vigente"->{if(f.respuesta.equals("sesion-invalida")){esperar(()->m.sesion.get()==null);edt(()->{assertEquals(1,m.cierres.size());assertEquals(refresco,m.confirmadas.getFirst());});}else{esperar(m::disponible);m.sinCierre();if(f.respuesta.equals("acceso-denegado")||f.respuesta.equals("tecnico")){m.acciones(false);if(consulta||refresco&&f.respuesta.equals("acceso-denegado")){if(f.respuesta.equals("acceso-denegado"))m.vacia();}if(refresco)m.mensaje("Cita confirmada");}else{m.fila("C01");}}}
            case "misma-reentrada"->{m.fresca(m.uno,C01);m.sinCierre();m.acciones(!(f.etapa.equals("mutacion")&&f.respuesta.equals("acceso-denegado")));}
            case "misma-inactiva","sesion-anterior"->{descartar(l);m.vacia();m.sinCierre();if(f.contexto.equals("sesion-anterior")){edt(m.control::activar);m.fresca(m.dos,C03);m.acciones(true);}}
            case "trabajador-reemplazado"->{descartar(l);m.fila("C03");m.seleccionar();m.acciones(true);m.sinCierre();}
            default->throw new AssertionError(f);}
        assertEquals(consulta?0:1,m.uno.escrituras.get());assertEquals(0,m.dos.escrituras.get());}}
}

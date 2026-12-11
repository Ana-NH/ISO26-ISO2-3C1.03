package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_GESTIONAR_CITAS;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.persistencia.*;
import es.uclm.esi.iso2.servicio.*;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;
import es.uclm.esi.iso2.contratos.EstadoModificacion;

/** SW-15: login, navegación y contrato real protegido en una JVM, sin completar #106. */
class Cu18Cu01SwingIntegracionTest {
    private static final String CLAVE="prueba-correcta";
    private JPanel raiz;
    private static void edt(Runnable r)throws Exception{SwingUtilities.invokeAndWait(r);}
    private static void esperar(BooleanSupplier condicion)throws Exception{
        var listo=new CountDownLatch(1);var reloj=new javax.swing.Timer(5,e->{if(condicion.getAsBoolean())listo.countDown();});
        edt(reloj::start);try{assertTrue(listo.await(5,TimeUnit.SECONDS));}finally{edt(reloj::stop);}}
    private static <T extends Component> void buscar(Component c,Class<T> clase,List<T> resultado){
        if(!c.isVisible())return;if(clase.isInstance(c))resultado.add(clase.cast(c));if(c instanceof Container cont)for(Component hijo:cont.getComponents())buscar(hijo,clase,resultado);}
    private <T extends Component> List<T> visibles(Class<T> c){var r=new ArrayList<T>();buscar(raiz,c,r);return r;}
    private JButton boton(String texto){return visibles(JButton.class).stream().filter(b->texto.equals(b.getText())).findFirst().orElse(null);}
    private void click(String texto)throws Exception{edt(()->{var b=boton(texto);assertTrue(b!=null&&b.isEnabled());b.doClick(0);});}
    private void login()throws Exception{esperar(()->boton("Iniciar sesión")!=null&&boton("Iniciar sesión").isEnabled());edt(()->{visibles(JTextField.class).getFirst().setText("p01");visibles(JPasswordField.class).getFirst().setText(CLAVE);boton("Iniciar sesión").doClick(0);});esperar(()->boton("Mis citas")!=null);}
    private void misCitas()throws Exception{click("Mis citas");esperar(()->boton("Actualizar")!=null&&boton("Actualizar").isEnabled()&&!visibles(JTable.class).isEmpty()&&visibles(JTable.class).getFirst().getRowCount()==1);edt(()->{var tabla=visibles(JTable.class).getFirst();assertEquals("C01",tabla.getValueAt(0,0));tabla.setRowSelectionInterval(0,0);});}
    @Test void revocacionYReentrada()throws Exception{
        var fecha=LocalDateTime.of(2027,1,3,10,0);var citas=new RepositorioCitas();citas.guardar(new Cita("C01","DP01",fecha,"RX"));citas.guardar(new Cita("C03","DP02",fecha.plusHours(1),"RX"));
        var dominio=new GestionCitasPacienteService(new OperacionesCitas(citas,new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(),"RX"::equals),new RepositorioAgendasMedicos()));
        var semilla=new SemillaSeguridad(List.of(new Identidad("00000000-0000-0000-0000-000000000001","Admin","a01",true,true,ADMINISTRADOR,null,null,false),new Identidad("00000000-0000-0000-0000-000000000011","Paciente","p01",true,true,PACIENTE,"DP01",null,false),new Identidad("00000000-0000-0000-0000-000000000012","Otro","p02",true,true,PACIENTE,"DP02",null,false)));
        var servidor=ComposicionSeguridad.enMemoria((login,clave)->CLAVE.equals(clave)?switch(login){case "a01"->ADMINISTRADOR;case "p01","p02"->PACIENTE;default->null;}:null,semilla,dominio);
        String a=servidor.sesiones().abrirSesion("a01",CLAVE).orElseThrow().referencia();
        var admin=servidor.rolesPermisos(a);
        try{
            var aplicacion=AplicacionCliente.conCitasPaciente(servidor.sesiones(),servidor::citasPaciente,null,null,null,null);
            edt(()->raiz=aplicacion.crearNavegador().getPanelPrincipal());login();misCitas();
            assertEquals(EstadoModificacion.CAMBIO_APLICADO,admin.retirarPermiso(PACIENTE,CU01_GESTIONAR_CITAS,0).estado());
            click("Confirmar cita");esperar(()->boton("Iniciar sesión")!=null&&visibles(JTextArea.class).stream().anyMatch(t->t.getText().contains("La sesión ha finalizado")));
            edt(()->assertTrue(visibles(JTable.class).isEmpty()));
            login();misCitas();click("Confirmar cita");esperar(()->boton("Actualizar")!=null&&boton("Actualizar").isEnabled()&&visibles(JTextArea.class).stream().anyMatch(t->t.getText().contains("autorización para gestionar")));
            edt(()->{for(String b:List.of("Confirmar cita","Solicitar cambio","Cancelar cita"))assertFalse(boton(b).isEnabled());});
            click("Volver al área del paciente");misCitas();edt(()->{for(String b:List.of("Confirmar cita","Solicitar cambio","Cancelar cita"))assertFalse(boton(b).isEnabled());});
            assertEquals(EstadoCita.PROGRAMADA,citas.buscarPorId("C01").getEstado());assertEquals(EstadoCita.PROGRAMADA,citas.buscarPorId("C03").getEstado());
            click("Cerrar sesión");esperar(()->boton("Iniciar sesión")!=null);
        }finally{servidor.sesiones().cerrarSesion(a);}
    }
}

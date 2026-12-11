package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.*;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.swing.JButton;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba;
import es.uclm.esi.iso2.contratos.*;

@Timeout(15)
class AplicacionClienteCu19Test implements CasoIdentificado {
    @ParameterizedTest(name="CP-01 {0}")
    @CsvSource({"NAV-01,ADMINISTRADOR,false,false","NAV-02,ADMINISTRADOR,true,true","NAV-03,PACIENTE,true,false",
        "NAV-04,MEDICO,false,false","NAV-05,ADMINISTRATIVO,false,false","NAV-06,SIN_SESION,false,false",
        "NAV-07,PACIENTE,false,false","NAV-08,MEDICO,true,false","NAV-09,ADMINISTRATIVO,true,false",
        "NAV-10,SIN_SESION,true,false"})
    void navegacionSegunMontaje(String fila,String rol,boolean configurado,boolean admitido) throws Exception {
        boolean sinSesion="SIN_SESION".equals(rol);
        var sso=new AccesoCu19Prueba(sinSesion?Rol.ADMINISTRADOR:Rol.valueOf(rol));
        var vinculos=new AtomicInteger();
        var consultas=new AtomicInteger();
        var llamada=new CountDownLatch(1);
        var app=configurado?sso.aplicar(null,ref -> {
            vinculos.incrementAndGet();
            assertEquals(sso.referencia(1),ref);
            return () -> {consultas.incrementAndGet();llamada.countDown();return List.of();};
        }):AplicacionCliente.conCitasPaciente(sso,r->citas(),null,null,null,null);
        var ui=montar(app);
        try {
            if(!sinSesion) iniciar(ui.panel());
            edt(() -> {
                var encontrados=componentes(ui.panel(),JButton.class).stream().filter(b->ABRIR_AUDITORIA.equals(b.getText())).toList();
                assertEquals(configurado?1:0,encontrados.size(),fila);
                if(configurado){
                    var boton=encontrados.getFirst();
                    assertEquals(admitido,visible(boton,ui.panel()),fila);
                    boton.doClick(0);
                    assertEquals(admitido,"auditoria".equals(tarjeta(ui.navegador())),fila);
                }
            });
            if(admitido) esperar(llamada);
            assertEquals(admitido?1:0,vinculos.get());
            assertEquals(admitido?1:0,consultas.get());
            assertEquals(sinSesion?0:1,sso.aperturas.get());
        } finally { edt(ui.autenticacion()::cerrarSesion); }
    }

    @ParameterizedTest(name="CP-02 {0}") @ValueSource(strings={"SSO","citas","roles"})
    void fabricasHistoricas(String caso) throws Exception {
        var rol="citas".equals(caso)?Rol.PACIENTE:Rol.ADMINISTRADOR;
        var sso=new AccesoCu19Prueba(rol);
        var app=switch(caso){
            case "SSO" -> new AplicacionCliente((dni,clave)->rol);
            case "citas" -> AplicacionCliente.conCitasPaciente(sso,r->citas(),null,null,null,null);
            case "roles" -> AplicacionCliente.conRolesPermisos(sso,r->roles());
            default -> throw new AssertionError(caso);
        };
        var ui=montar(app);
        try{
            iniciar(ui.panel());
            edt(() -> {
                assertSame(rol,ui.autenticacion().getSesionActual().orElseThrow().rol());
                assertTrue(componentes(ui.panel(),JButton.class).stream().noneMatch(b->ABRIR_AUDITORIA.equals(b.getText())));
                if("citas".equals(caso)) pulsar(ui.panel(),"Mis citas");
                if("roles".equals(caso)) pulsar(ui.panel(),"Gestionar roles y permisos");
                if(!"SSO".equals(caso)) assertTrue(tarjeta(ui.navegador()).contains(caso));
            });
            assertEquals("SSO".equals(caso)?0:1,sso.aperturas.get());
        } finally {edt(ui.autenticacion()::cerrarSesion);}
    }

    @Test @DisplayName("CP-03")
    void coexistenCu18YCu19() throws Exception {
        var sso=new AccesoCu19Prueba(Rol.ADMINISTRADOR);
        var refs=new ConcurrentLinkedQueue<String>();
        var consultas=new AtomicInteger();
        var llamada=new CountDownLatch(1);
        var ui=montar(sso.aplicar(ref -> {refs.add(ref);return roles();},ref -> {
            refs.add(ref);return ()->{consultas.incrementAndGet();llamada.countDown();return List.of();};
        }));
        try{
            iniciar(ui.panel());
            edt(() -> {
                pulsar(ui.panel(),"Gestionar roles y permisos");
                assertEquals("roles-permisos",tarjeta(ui.navegador()));
                pulsar(ui.panel(),VOLVER);
                pulsar(ui.panel(),ABRIR_AUDITORIA);
                assertEquals("auditoria",tarjeta(ui.navegador()));
            });
            esperar(llamada);
            assertEquals(List.of(sso.referencia(1),sso.referencia(1)),List.copyOf(refs));
            assertEquals(1,sso.aperturas.get());
            assertEquals(1,consultas.get());
        }finally{edt(ui.autenticacion()::cerrarSesion);}
    }
}

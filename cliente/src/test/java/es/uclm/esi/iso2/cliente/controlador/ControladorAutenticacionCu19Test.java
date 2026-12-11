package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.*;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.swing.JLabel;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba;
import es.uclm.esi.iso2.contratos.*;

@Timeout(15)
class ControladorAutenticacionCu19Test implements CasoIdentificado {
    @ParameterizedTest(name="AU-01 {0}") @EnumSource(Rol.class)
    void vinculacionPorRolEIdentidad(Rol rol) throws Exception {
        var sesiones=new AccesoCu19Prueba(rol);
        var refs=new ConcurrentLinkedQueue<String>();
        GestionAuditoria contrato=List::of;
        var ui=montar(sesiones.aplicar(null,r->{refs.add(r);return contrato;}));
        try{
            iniciar(ui.panel());
            edt(() -> {
                var s=ui.autenticacion().getSesionActual().orElseThrow();
                assertSame(rol,s.rol());
                var igual=new SesionUsuario(rol);
                assertEquals(s,igual);
                assertNotSame(s,igual);
                assertTrue(ui.autenticacion().auditoriaDe(igual).isEmpty());
                assertSame(rol==Rol.ADMINISTRADOR?contrato:null,ui.autenticacion().auditoriaDe(s).orElse(null));
            });
            assertEquals(rol==Rol.ADMINISTRADOR?List.of(sesiones.referencia(1)):List.of(),List.copyOf(refs));
        } finally{edt(ui.autenticacion()::cerrarSesion);}
    }

    @ParameterizedTest(name="AU-02 lanza={0}") @ValueSource(booleans={true,false})
    void compensaVinculacionFallida(boolean lanza) throws Exception {
        var sesiones=new AccesoCu19Prueba(Rol.ADMINISTRADOR);
        var refs=new ConcurrentLinkedQueue<String>();
        var ui=montar(sesiones.aplicar(r->{refs.add(r);return roles();},r->{
            refs.add(r);
            if(lanza)throw new IllegalStateException("CENTINELA-CU19");
            return null;
        }));
        iniciar(ui.panel());
        assertEquals(sesiones.referencia(1),sesiones.cierre());
        assertTrue(sesiones.cierres.isEmpty());
        assertEquals(List.of(sesiones.referencia(1),sesiones.referencia(1)),List.copyOf(refs));
        edt(() -> {
            assertTrue(ui.autenticacion().getSesionActual().isEmpty());
            assertTrue(ui.autenticacion().rolesPermisosDe(new SesionUsuario(Rol.ADMINISTRADOR)).isEmpty());
            assertTrue(ui.autenticacion().auditoriaDe(new SesionUsuario(Rol.ADMINISTRADOR)).isEmpty());
            assertNull(campo(ui.autenticacion(),"acceso"));
            assertEquals("inicio-sesion",tarjeta(ui.navegador()));
            assertFalse(componentes(ui.panel(),JLabel.class).stream().anyMatch(l->l.getText()!=null&&l.getText().contains("CENTINELA")));
        });
    }

    @Test @DisplayName("AU-03")
    void identidadTrasCerrarYReabrir() throws Exception {
        var sesiones=new AccesoCu19Prueba(Rol.ADMINISTRADOR);
        var ui=montar(sesiones.aplicar(null,r->()->r.startsWith("REF")?List.of(A):List.of(B)));
        try{
            iniciar(ui.panel());
            var anterior=edt(() -> ui.autenticacion().getSesionActual().orElseThrow());
            var contrato=edt(() -> ui.autenticacion().auditoriaDe(anterior).orElseThrow());
            var entrada=new java.util.concurrent.CountDownLatch(1);
            edt(() -> {
                var boton=boton(ui.panel(),"Iniciar sesión");
                boton.addPropertyChangeListener("enabled",e->{if(Boolean.TRUE.equals(e.getNewValue()))entrada.countDown();});
                ui.autenticacion().cerrarSesion();
                if(boton.isEnabled())entrada.countDown();
            });
            assertEquals(sesiones.referencia(1),sesiones.cierre());
            esperar(entrada);
            iniciar(ui.panel());
            edt(() -> {
                var nueva=ui.autenticacion().getSesionActual().orElseThrow();
                assertEquals(anterior,nueva);
                assertNotSame(anterior,nueva);
                assertTrue(ui.autenticacion().auditoriaDe(anterior).isEmpty());
                assertNotSame(contrato,ui.autenticacion().auditoriaDe(nueva).orElseThrow());
            });
        }finally{edt(ui.autenticacion()::cerrarSesion);}
    }
}

package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.*;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.*;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorAuditoriaTest implements CasoIdentificado {
    private static final class Entorno {
        final NavegadorAplicacion n=new NavegadorAplicacion(new VistaInicioSesion());
        final JPanel panel=n.getPanelPrincipal();
        final AtomicBoolean disponible=new AtomicBoolean(true);
        final AtomicInteger entradas=new AtomicInteger(), salidas=new AtomicInteger(), cierres=new AtomicInteger();
        Entorno(){
            n.registrarAuditoria(new JPanel(),disponible::get,entradas::incrementAndGet,salidas::incrementAndGet,
                    () -> {cierres.incrementAndGet();n.mostrarInicioSesion();});
        }
        void abrir(){n.mostrarVistaSegunRol(Rol.ADMINISTRADOR);pulsar(panel,ABRIR_AUDITORIA);}
        JButton cerrar(){return componentes(panel,JButton.class).stream().filter(b->"Cerrar sesión".equals(b.getText())
                && visible(b,panel)).findFirst().orElseThrow();}
    }

    @ParameterizedTest(name="NA-01 {0}") @ValueSource(strings={"inicio","guarda","volver","cerrar"})
    void guardasDeTarjetas(String caso) throws Exception {
        edt(() -> {
            var e=new Entorno();
            JButton accion;
            if("inicio".equals(caso)) accion=boton(e.panel,ABRIR_AUDITORIA);
            else if("guarda".equals(caso)){
                e.n.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
                e.disponible.set(false);
                accion=boton(e.panel,ABRIR_AUDITORIA);
            }else{
                e.abrir();
                accion="volver".equals(caso)?boton(e.panel,VOLVER):e.cerrar();
                e.n.mostrarInicioSesion();
            }
            String antes=tarjeta(e.n);
            int entradas=e.entradas.get(),salidas=e.salidas.get();
            accion.doClick(0);
            assertEquals(antes,tarjeta(e.n));
            assertEquals(entradas,e.entradas.get());
            assertEquals(salidas,e.salidas.get());
            assertEquals(0,e.cierres.get());
        });
    }

    @Test @DisplayName("NA-02")
    void rechazaRegistroDuplicado() throws Exception {
        edt(() -> {
            var e=new Entorno();
            assertThrows(IllegalStateException.class,() -> e.n.registrarAuditoria(new JPanel(),()->false,
                    ()->{throw new AssertionError();},()->{},()->{}));
            assertEquals(1,componentes(e.panel,JButton.class).stream().filter(b->ABRIR_AUDITORIA.equals(b.getText())).count());
            e.abrir();
            assertEquals(1,e.entradas.get());
            assertEquals("auditoria",tarjeta(e.n));
        });
    }

    @ParameterizedTest(name="NA-03 {0}") @ValueSource(strings={"volver","volver-sin-acceso","cerrar","inicio"})
    void desactivaAlAbandonar(String caso) throws Exception {
        edt(() -> {
            var e=new Entorno();
            e.n.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            var admin=tarjeta(e.n);
            e.abrir();
            switch(caso){
                case "volver" -> pulsar(e.panel,VOLVER);
                case "volver-sin-acceso" -> {e.disponible.set(false);pulsar(e.panel,VOLVER);}
                case "cerrar" -> e.cerrar().doClick(0);
                case "inicio" -> e.n.mostrarInicioSesion();
                default -> throw new AssertionError(caso);
            }
            assertEquals("volver".equals(caso)?admin:"inicio-sesion",tarjeta(e.n));
            assertEquals(1,e.salidas.get());
            assertEquals("cerrar".equals(caso)?1:0,e.cierres.get());
        });
    }
}

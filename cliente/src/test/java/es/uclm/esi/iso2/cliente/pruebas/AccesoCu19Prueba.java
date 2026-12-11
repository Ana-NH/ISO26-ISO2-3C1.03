package es.uclm.esi.iso2.cliente.pruebas;

import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Function;
import javax.swing.*;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;

public final class AccesoCu19Prueba implements GestionSesiones {
    public static final String ABRIR_AUDITORIA="Auditar actividades y accesos";
    public static final String VOLVER="Volver al área de administrador";
    public final AtomicInteger aperturas=new AtomicInteger();
    public final BlockingQueue<String> cierres=new LinkedBlockingQueue<>();
    public final Rol rol;

    public AccesoCu19Prueba(Rol rol){this.rol=rol;}
    public String referencia(int n){return "REF-SINT-"+n;}

    @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni,String clave){
        assertFalse(SwingUtilities.isEventDispatchThread());
        assertEquals("cu19",dni);
        assertEquals("prueba-sintetica",clave);
        return Optional.of(new SesionAutenticadaDto(referencia(aperturas.incrementAndGet()),rol));
    }
    @Override public void cerrarSesion(String referencia){cierres.add(referencia);}
    public String cierre() throws Exception {
        return Objects.requireNonNull(cierres.poll(5,TimeUnit.SECONDS),"No se revocó la referencia");
    }

    public static CitasPaciente citas() {
        return new CitasPaciente() {
            @Override public List<CitaPacienteDto> consultarCitas(){return List.of();}
            @Override public boolean confirmarCita(String id){throw new AssertionError();}
            @Override public boolean solicitarCambioCita(String id,String motivo){throw new AssertionError();}
            @Override public boolean cancelarCita(String id){throw new AssertionError();}
        };
    }

    public static GestionRolesPermisos roles() {
        return new GestionRolesPermisos() {
            @Override public List<UsuarioAutenticableDto> consultarUsuarios(){return List.of();}
            @Override public List<Rol> consultarRoles(){return List.of(Rol.values());}
            @Override public List<PermisoDto> consultarCatalogoPermisos(){return List.of();}
            @Override public PermisosRolDto consultarPermisosRol(Rol rol){return new PermisosRolDto(rol,Set.of(),false,0);}
            @Override public ResultadoRolUsuarioDto cambiarRolUsuario(String id,Rol rol,long revision){throw new AssertionError();}
            @Override public ResultadoPermisosRolDto concederPermiso(Rol rol,PermisoFuncional p,long r){throw new AssertionError();}
            @Override public ResultadoPermisosRolDto retirarPermiso(Rol rol,PermisoFuncional p,long r){throw new AssertionError();}
        };
    }

    public AplicacionCliente aplicar(Function<String,GestionRolesPermisos> roles,Function<String,GestionAuditoria> auditoria){
        return AplicacionCliente.conAuditoria(this,ref -> citas(),null,null,null,null,null,null,
                null,null,null,null,null,null,null,null,roles,auditoria);
    }

    public record Interfaz(NavegadorAplicacion navegador, ControladorAutenticacion autenticacion){
        public JPanel panel(){return navegador.getPanelPrincipal();}
    }

    public static Interfaz montar(AplicacionCliente aplicacion) throws Exception {
        return edt(() -> {
            var metodo=AplicacionCliente.class.getDeclaredMethod("crearInterfaz");
            assertTrue(metodo.trySetAccessible());
            var interfaz=metodo.invoke(aplicacion);
            return new Interfaz((NavegadorAplicacion)campo(interfaz,"navegador"),
                    (ControladorAutenticacion)campo(interfaz,"autenticacion"));
        });
    }

    public static void iniciar(JPanel panel) throws Exception {
        var fin=new CountDownLatch(1);
        edt(() -> {
            var vista=componentes(panel,VistaInicioSesion.class).getFirst();
            componentes(vista,JTextField.class).stream().filter(c -> !(c instanceof JPasswordField))
                    .findFirst().orElseThrow().setText("cu19");
            componentes(vista,JPasswordField.class).getFirst().setText("prueba-sintetica");
            var boton=boton(vista,"Iniciar sesión");
            boton.addPropertyChangeListener("enabled",e -> {if(Boolean.TRUE.equals(e.getNewValue()))fin.countDown();});
            boton.doClick(0);
        });
        esperar(fin);
        edt(() -> {});
    }

    public static String tarjeta(NavegadorAplicacion navegador){return (String)campo(navegador,"tarjetaActual");}

    public static void pulsar(JPanel panel,String etiqueta) {
        componentes(panel,JButton.class).stream().filter(b -> etiqueta.equals(b.getText()) && visible(b,panel))
                .findFirst().orElseThrow(() -> new AssertionError("Falta acción visible: "+etiqueta)).doClick(0);
    }

    public static boolean visible(java.awt.Component c, JPanel raiz) {
        for(var nodo=c;nodo!=null;nodo=nodo.getParent()){
            if(!nodo.isVisible())return false;
            if(nodo==raiz)return true;
        }
        return false;
    }
}

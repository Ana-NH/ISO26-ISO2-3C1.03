package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.*;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.servicio.CitasProtegidasCu18Test.Clinica;

class ConcurrenciaCu18Test {
    private static <T> T resultado(Future<T> f)throws Exception{return f.get(5,TimeUnit.SECONDS);}
    private static void cerrar(ExecutorService e)throws Exception{e.shutdownNow();assertTrue(e.awaitTermination(5,TimeUnit.SECONDS));}
    private static Object capturar(Callable<?> c)throws Exception{try{return c.call();}catch(ErrorRolesPermisos ex){return ex.codigo();}catch(ErrorAccesoCitas ex){return ex.codigo();}}
    /** El coordinador no espera al segundo dentro del monitor: su señal precede a la invocación. */
    private static List<Object> carreraReloj(MontajeCu18 m,Callable<?> primera,Callable<?> segunda)throws Exception{
        var entro=new CountDownLatch(1);var liberar=new CountDownLatch(1);var invoca=new CountDownLatch(1);var e=Executors.newFixedThreadPool(2);
        m.reloj.siguiente.set(()->{entro.countDown();esperar(liberar);});
        try{var f=e.submit(()->capturar(primera));esperar(entro);var g=e.submit(()->{invoca.countDown();return capturar(segunda);});esperar(invoca);liberar.countDown();return List.of(resultado(f),resultado(g));}
        finally{liberar.countDown();cerrar(e);}
    }
    @ParameterizedTest(name="K-01/K-02 {0}") @ValueSource(ints={0,1,2,3})
    void apertura(int i)throws Exception{
        boolean rol=i<2, primeroCambio=i%2==0;var entro=new CountDownLatch(1);var soltar=new CountDownLatch(1);var proveedor=proveedor();
        var m=new MontajeCu18(semilla(),(login,clave)->{if("p01".equals(login)&&primeroCambio){entro.countDown();esperar(soltar);}return proveedor.autenticar(login,clave);},FixtureCu18.dominioVacio());
        var a=m.admin();var e=Executors.newSingleThreadExecutor();try{var f=e.submit(()->m.sesiones.abrirSesion("p01",FixtureCu18.CLAVE).orElseThrow());SesionAutenticadaDto sesion;
            if(primeroCambio){esperar(entro);if(rol)a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,0);else a.retirarPermiso(PACIENTE,C,0);soltar.countDown();sesion=resultado(f);}
            else{sesion=resultado(f);if(rol)a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,0);else a.retirarPermiso(PACIENTE,C,0);}
            assertEquals(rol&&primeroCambio?MEDICO:PACIENTE,sesion.rol());var c=m.citas(sesion.referencia());errorCita(primeroCambio?CodigoErrorAccesoCitas.ACCESO_DENEGADO:CodigoErrorAccesoCitas.SESION_INVALIDA,c::consultarCitas);
            if(primeroCambio)m.viva(sesion.referencia(),sesion.rol());else m.revocada(sesion.referencia(),PACIENTE);
        }finally{soltar.countDown();cerrar(e);}}
    @ParameterizedTest(name="K-03 {0}") @ValueSource(ints={0,1})
    void admision(int i)throws Exception{var d=new Clinica(EstadoCita.PROGRAMADA,false);var entro=new CountDownLatch(1);var liberar=new CountDownLatch(1);
        GestionCitasPaciente decorador=new GestionCitasPaciente(){
            public List<Cita> consultarCitas(String dni){return d.e.paciente.consultarCitas(dni);}
            public boolean confirmarCita(String dni,String id){entro.countDown();esperar(liberar);return d.e.paciente.confirmarCita(dni,id);}
            public boolean solicitarCambioCita(String dni,String id,String motivo){return d.e.paciente.solicitarCambioCita(dni,id,motivo);}
            public boolean cancelarCita(String dni,String id){return d.e.paciente.cancelarCita(dni,id);}};
        var m=new MontajeCu18(Clinica.semillaClinica(),proveedor(),decorador);var a=m.admin();String ref=m.abrir("p01");var c=m.citas(ref);var ajena=d.observar().get(1);var e=Executors.newSingleThreadExecutor();
        try{if(i==0){var f=e.submit(()->c.confirmarCita(d.propia));esperar(entro);a.retirarPermiso(PACIENTE,G,0);liberar.countDown();assertTrue(resultado(f));d.estado(EstadoCita.CONFIRMADA);}
        else{a.retirarPermiso(PACIENTE,G,0);errorCita(CodigoErrorAccesoCitas.SESION_INVALIDA,()->c.confirmarCita(d.propia));assertEquals(1L,entro.getCount());d.estado(EstadoCita.PROGRAMADA);}
        errorCita(CodigoErrorAccesoCitas.SESION_INVALIDA,()->c.confirmarCita(d.propia));assertEquals(ajena,d.observar().get(1));m.revocada(ref,PACIENTE);}finally{liberar.countDown();cerrar(e);}}
    @ParameterizedTest(name="K-04 {0}") @ValueSource(ints={0,1})
    void usuario(int i)throws Exception{var m=new MontajeCu18();var a=m.admin();var b=m.contrato(m.abrir("a02"));String id=FixtureCu18.id(11),p=m.abrir("p01"),q=m.abrir("p02");
        Rol primero=i==0?MEDICO:ADMINISTRATIVO,segundo=i==0?ADMINISTRATIVO:MEDICO;var x=i==0?a:b;var y=i==0?b:a;
        assertEquals(List.of(CAMBIO_APLICADO,CONFLICTO),carreraReloj(m,()->x.cambiarRolUsuario(id,primero,0).estado(),()->y.cambiarRolUsuario(id,segundo,0).estado()));var u=m.observar().privilegios().usuario(id).orElseThrow();assertEquals(primero,u.rol());assertEquals(1L,u.revision());m.revocada(p,PACIENTE);m.viva(q,PACIENTE);}
    @ParameterizedTest(name="K-05 {0}") @ValueSource(ints={0,1,2,3})
    void perfil(int i)throws Exception{var m=new MontajeCu18();var a=m.admin();var b=m.contrato(m.abrir("a02"));String p=m.abrir("p01");boolean mismo=i>=2;var primero=i==1?G:C;var segundo=mismo?C:i==1?C:G;var x=i%2==0?a:b;var y=i%2==0?b:a;
        assertEquals(List.of(CAMBIO_APLICADO,mismo?SIN_CAMBIO:CONFLICTO),carreraReloj(m,()->x.retirarPermiso(PACIENTE,primero,0).estado(),()->y.retirarPermiso(PACIENTE,segundo,0).estado()));var perfil=a.consultarPermisosRol(PACIENTE);assertEquals(1L,perfil.revision());assertFalse(perfil.permisos().contains(primero));assertTrue(perfil.permisos().contains(primero==C?G:C));m.revocada(p,PACIENTE);}
    @ParameterizedTest(name="K-06 {0}") @ValueSource(ints={0,1})
    void administradores(int i)throws Exception{var m=new MontajeCu18();String a=m.abrir("a01"),b=m.abrir("a02"),id1=FixtureCu18.id(1),id2=FixtureCu18.id(2);var x=m.contrato(i==0?a:b);var y=m.contrato(i==0?b:a);String destino1=i==0?id2:id1,destino2=i==0?id1:id2;
        assertEquals(List.of(CAMBIO_APLICADO,ACCESO_DENEGADO),carreraReloj(m,()->x.cambiarRolUsuario(destino1,PACIENTE,0).estado(),()->y.cambiarRolUsuario(destino2,PACIENTE,0).estado()));assertEquals(1L,m.observar().privilegios().usuarios().stream().filter(u->u.rol()==ADMINISTRADOR).count());m.viva(i==0?a:b,ADMINISTRADOR);m.revocada(i==0?b:a,ADMINISTRADOR);}
    @ParameterizedTest(name="K-07 {0}") @ValueSource(ints={0,1})
    void rolYPermiso(int i)throws Exception{var m=new MontajeCu18();var a=m.admin();var b=m.contrato(m.abrir("a02"));String id=FixtureCu18.id(11);Callable<EstadoModificacion> rol=()->a.cambiarRolUsuario(id,MEDICO,0).estado(),permiso=()->b.retirarPermiso(PACIENTE,C,0).estado();var e=Executors.newFixedThreadPool(2);var liberar=new CountDownLatch(1);var listo=new CountDownLatch(1);
        try{var segunda=e.submit(()->{listo.countDown();esperar(liberar);return (i==0?permiso:rol).call();});esperar(listo);assertEquals(CAMBIO_APLICADO,resultado(e.submit(i==0?rol:permiso)));String p=m.abrir("p01"),q=m.abrir("p02");liberar.countDown();assertEquals(CAMBIO_APLICADO,resultado(segunda));
            if(i==0){m.viva(p,MEDICO);m.revocada(q,PACIENTE);}else{m.revocada(p,PACIENTE);m.viva(q,PACIENTE);}assertEquals(1L,a.consultarPermisosRol(PACIENTE).revision());assertEquals(1L,m.observar().privilegios().usuario(id).orElseThrow().revision());}finally{liberar.countDown();cerrar(e);}}
    @ParameterizedTest(name="K-08/K-09 {0}") @ValueSource(ints={0,1,2,3})
    void renovar(int i)throws Exception{var m=new MontajeCu18();boolean paciente=i<2,renovarPrimero=i%2==0;String ref=m.abrir(paciente?"p01":"a01"), testigo=m.abrir("a02");var a=m.contrato(testigo);
        Callable<?> lectura=paciente?()->m.citas(ref).consultarCitas():()->m.contrato(ref).consultarRoles();Callable<?> retirar=()->{if(paciente)a.retirarPermiso(PACIENTE,C,0);else m.sesiones.cerrarSesion(ref);return true;};
        if(renovarPrimero){var resultados=carreraReloj(m,lectura,retirar);assertEquals(paciente?List.of():FixtureCu18.ROLES,resultados.get(0));assertEquals(true,resultados.get(1));}
        else{var e=Executors.newSingleThreadExecutor();try{resultado(e.submit(retirar));assertEquals(paciente?CodigoErrorAccesoCitas.SESION_INVALIDA:ACCESO_DENEGADO,resultado(e.submit(()->capturar(lectura))));}finally{cerrar(e);}}
        m.revocada(ref,paciente?PACIENTE:ADMINISTRADOR);m.viva(testigo,ADMINISTRADOR);}
}

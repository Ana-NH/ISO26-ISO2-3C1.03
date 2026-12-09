package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.contratos.*;

class RevisionesRevocacionCu18Test {
    static final long[] REVISIONES={-1,0,1,2,Long.MAX_VALUE};
    @ParameterizedTest(name="V-01 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29})
    void revisiones(int i){probarRevision(i/10,i%10<5,REVISIONES[i%5]);}
    static void probarRevision(int op,boolean efectivo,long r){var m=new MontajeCu18();String actor=m.abrir("a01");var a=m.contrato(actor);
        if(op==0)a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,0);
        else if(op==1){a.retirarPermiso(PACIENTE,efectivo?C:G,0);}else{a.retirarPermiso(PACIENTE,efectivo?G:C,0);}
        var objetivo=op==0?(efectivo?PACIENTE:MEDICO):PACIENTE;
        String u=m.abrir("p01"), t=m.abrir("a02");Rol rolPrevio=op==0?MEDICO:PACIENTE;
        var antes=m.observar();m.nanos.set(1);java.util.function.Supplier<EstadoModificacion> llamada=()->op==0?a.cambiarRolUsuario(FixtureCu18.id(11),objetivo,r).estado():editar(a,op==1,PACIENTE,C,r).estado();
        if(r<0||efectivo&&r!=1){error(r<0?ENTRADA_INVALIDA:CONFLICTO,()->llamada.get());assertEquals(antes,m.observar());m.viva(u,rolPrevio);}
        else{assertEquals(efectivo?CAMBIO_APLICADO:SIN_CAMBIO,llamada.get());assertEquals(1L,m.observar().sesiones().get(ServicioSesiones.claveDe(actor)).ultimaActividadNanos());long rev=op==0?m.observar().privilegios().usuario(FixtureCu18.id(11)).orElseThrow().revision():a.consultarPermisosRol(PACIENTE).revision();assertEquals(efectivo?2L:1L,rev);if(efectivo)m.revocada(u,rolPrevio);else{m.viva(u,rolPrevio);assertEquals(antes.privilegios(),m.observar().privilegios());}}
        m.viva(t,ADMINISTRADOR);}
    @ParameterizedTest(name="V-02 {0}") @ValueSource(ints={0,1})
    void repetir(int i){var m=new MontajeCu18();var a=m.admin();String id=FixtureCu18.id(11);
        if(i==0){assertEquals(CAMBIO_APLICADO,a.cambiarRolUsuario(id,MEDICO,0).estado());assertEquals(SIN_CAMBIO,a.cambiarRolUsuario(id,MEDICO,0).estado());a.cambiarRolUsuario(id,PACIENTE,1);}
        else{assertEquals(CAMBIO_APLICADO,a.retirarPermiso(PACIENTE,C,0).estado());assertEquals(SIN_CAMBIO,a.retirarPermiso(PACIENTE,C,0).estado());a.concederPermiso(PACIENTE,C,1);}
        String p=m.abrir("p01");var antes=m.observar();error(CONFLICTO,()->{if(i==0)a.cambiarRolUsuario(id,MEDICO,0);else a.retirarPermiso(PACIENTE,C,0);});assertEquals(antes,m.observar());m.viva(p,PACIENTE);}
    @ParameterizedTest(name="V-03 {0}") @ValueSource(ints={0,1})
    void desbordamiento(int i){var repo=new RepositorioPrivilegiosEnMemoria();var p=repo.inicial(semilla());
        if(i==0){var u=p.usuario(FixtureCu18.id(11)).orElseThrow();p=repo.prepararRol(p,new UsuarioAutenticable(u.idUsuario(),u.etiqueta(),u.loginCanonico(),u.habilitado(),u.vinculoSsoVerificado(),u.rol(),u.dniPaciente(),u.claveProfesional(),u.vinculoAdministrativo(),Long.MAX_VALUE));}
        else p=repo.prepararPerfil(p,new PerfilPermisosRol(PACIENTE,p.perfil(PACIENTE).permisos(),Long.MAX_VALUE));
        var m=new MontajeCu18(p,proveedor(),FixtureCu18.dominioVacio(),null);var a=m.admin();String u=m.abrir("p01");var antes=m.observar();error(FALLO_PERSISTENCIA,()->{if(i==0)a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,Long.MAX_VALUE);else a.retirarPermiso(PACIENTE,C,Long.MAX_VALUE);});assertEquals(antes,m.observar());m.viva(u,PACIENTE);}
    @Test void rv01Usuario(){var m=new MontajeCu18();var a=m.admin();String[] p={m.abrir("p01"),m.abrir("p01")},q={m.abrir("p02"),m.abrir("p02")};String t=m.abrir("a02");var perfiles=m.observar().privilegios().perfiles();
        assertEquals(1L,a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,0).usuario().revision());for(String s:p)m.revocada(s,PACIENTE);for(String s:q)m.viva(s,PACIENTE);m.viva(t,ADMINISTRADOR);assertEquals(MEDICO,m.sesiones.abrirSesion("p01",FixtureCu18.CLAVE).orElseThrow().rol());assertEquals(perfiles,m.observar().privilegios().perfiles());}
    @Test void rv02Rol(){var m=new MontajeCu18();var a=m.admin();String[] p={m.abrir("p01"),m.abrir("p01"),m.abrir("p02"),m.abrir("p02")};String t=m.abrir("a02"), med=m.abrir("m01"),adm=m.abrir("t01");
        assertEquals(1L,a.retirarPermiso(PACIENTE,C,0).perfil().revision());for(String s:p)m.revocada(s,PACIENTE);String u=m.abrir("p01"),v=m.abrir("p02");errorCita(CodigoErrorAccesoCitas.ACCESO_DENEGADO,()->m.citas(u).consultarCitas());assertEquals(2L,a.concederPermiso(PACIENTE,C,1).perfil().revision());m.revocada(u,PACIENTE);m.revocada(v,PACIENTE);assertEquals(List.of(),m.citas(m.abrir("p01")).consultarCitas());m.viva(t,ADMINISTRADOR);m.viva(med,MEDICO);m.viva(adm,ADMINISTRATIVO);}
    @ParameterizedTest(name="RV-03 {0}") @ValueSource(ints={0,1,2,3})
    void rv03Conservar(int i){var m=new MontajeCu18();var a=m.admin();String[] p={m.abrir("p01"),m.abrir("p01"),m.abrir("p02")};String t=m.abrir("m01");var antes=m.observar();
        switch(i){case 0->assertEquals(SIN_CAMBIO,a.concederPermiso(PACIENTE,C,0).estado());case 1->error(CAMBIO_NO_PERMITIDO,()->a.retirarPermiso(ADMINISTRADOR,C,0));case 2->error(CONFLICTO,()->a.retirarPermiso(PACIENTE,C,1));case 3->{m.reloj.siguiente.set(()->{throw new IllegalStateException("fallo sintético");});error(FALLO_PERSISTENCIA,()->a.retirarPermiso(PACIENTE,C,0));}default->throw new AssertionError(i);}
        assertEquals(antes.privilegios(),m.observar().privilegios());assertEquals(antes.sesiones().keySet(),m.observar().sesiones().keySet());for(String s:p)m.viva(s,PACIENTE);m.viva(t,MEDICO);}
}

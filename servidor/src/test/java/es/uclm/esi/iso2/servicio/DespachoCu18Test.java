package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.servicio.CitasProtegidasCu18Test.*;
import static es.uclm.esi.iso2.servicio.RutaProtegida.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.*;

class DespachoCu18Test {
    static Object llamada(GestionRolesPermisos a,int op){return switch(op){case 0->a.consultarUsuarios();case 1->a.consultarRoles();case 2->a.consultarCatalogoPermisos();case 3->a.consultarPermisosRol(PACIENTE);case 4->a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,0);case 5->a.concederPermiso(PACIENTE,C,0);case 6->a.retirarPermiso(PACIENTE,G,0);default->throw new AssertionError(op);};}
    @ParameterizedTest(name="D-01 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21})
    void once(int i){var d=new Clinica(EstadoCita.PROGRAMADA,false);var c=ComposicionSeguridad.enMemoria(proveedor(),Clinica.semillaClinica(),d.e.paciente);int op=i%11;String ref=FixtureCu18.abrir(c.sesiones(),op<7?"a01":"p01");
        var a=c.rolesPermisos(ref);var citas=c.citasPaciente(ref);var antes=d.observar();
        if(i>=11){c.sesiones().cerrarSesion(ref);if(op<7)error(ACCESO_DENEGADO,()->llamada(a,op));else errorCita(CodigoErrorAccesoCitas.SESION_INVALIDA,()->llamar(citas,op-7,d.propia,"preferencia"));assertEquals(antes,d.observar());}
        else if(op<7){Object r=llamada(a,op);switch(op){case 0->assertEquals(7,((List<?>)r).size());case 1->assertEquals(FixtureCu18.ROLES,r);case 2->assertEquals(FixtureCu18.CATALOGO,r);case 3->assertEquals(FixtureCu18.perfil(PACIENTE),r);case 4->assertEquals(MEDICO,((ResultadoRolUsuarioDto)r).usuario().rol());case 5->assertEquals(SIN_CAMBIO,((ResultadoPermisosRolDto)r).estado());case 6->assertEquals(CAMBIO_APLICADO,((ResultadoPermisosRolDto)r).estado());default->throw new AssertionError(op);}assertEquals(antes,d.observar());}
        else if(op==7)assertEquals(List.of(d.propia),citas.consultarCitas().stream().map(CitaPacienteDto::idCita).toList());else{assertEquals(true,llamar(citas,op-7,d.propia,"preferencia"));d.estado(estadoFinal(op-7));}}
    @ParameterizedTest(name="D-02 {0}") @ValueSource(ints={0,1,2,3,4,5})
    void parcial(int i){if(i<2){var d=new DespachoProtegido();d.vincular(CONSULTAR_CITAS,(ref,r,arg)->true);if(i==1)d.cerrar();assertThrows(IllegalStateException.class,()->d.vincular(i==0?CONSULTAR_CITAS:CANCELAR_CITA,(ref,r,arg)->true));return;}
        Set<RutaProtegida> rutas=switch(i){case 2->Set.of(CONFIRMAR_CITA,SOLICITAR_CAMBIO_CITA,CANCELAR_CITA);case 3->Set.of(CONSULTAR_CITAS,CONFIRMAR_CITA,SOLICITAR_CAMBIO_CITA);case 4->Set.of(CONSULTAR_CITAS,CONFIRMAR_CITA,SOLICITAR_CAMBIO_CITA,CANCELAR_CITA);default->Set.of(CONSULTAR_CITAS);};
        var m=new MontajeCu18(new RepositorioPrivilegiosEnMemoria().inicial(semilla()),proveedor(),FixtureCu18.dominioVacio(),i==4?null:rutas);var a=m.admin();String p=m.abrir("p01");var catalogo=a.consultarCatalogoPermisos();assertEquals(i==4,catalogo.stream().filter(x->x.permiso()==C).findFirst().orElseThrow().aplicado());assertEquals(i==2||i==4,catalogo.stream().filter(x->x.permiso()==G).findFirst().orElseThrow().aplicado());
        for(var permiso:List.of(CU18_CONSULTAR,CU18_GESTIONAR))assertTrue(catalogo.stream().filter(x->x.permiso()==permiso).findFirst().orElseThrow().aplicado());
        if(i==4){assertEquals(CAMBIO_APLICADO,a.retirarPermiso(PACIENTE,G,0).estado());m.revocada(p,PACIENTE);}
        else{var antes=m.observar();for(var permiso:i==2?List.of(C):List.of(C,G))for(boolean conceder:List.of(true,false))error(CAMBIO_NO_PERMITIDO,()->editar(a,conceder,PACIENTE,permiso,0));assertEquals(antes,m.observar());m.viva(p,PACIENTE);}}
    @ParameterizedTest(name="D-03 {0}") @ValueSource(ints={0,1,2,3,4,5,6})
    void esenciales(int i){var repo=new RepositorioPrivilegiosEnMemoria();var p=repo.inicial(semilla());var permisos=new HashSet<>(p.perfil(ADMINISTRADOR).permisos());permisos.remove(i<4?CU18_CONSULTAR:CU18_GESTIONAR);p=repo.prepararPerfil(p,new PerfilPermisosRol(ADMINISTRADOR,permisos,0));var m=new MontajeCu18(p,proveedor(),FixtureCu18.dominioVacio(),null);String ref=m.abrir("a01");var a=m.contrato(ref);var antes=m.observar();error(ACCESO_DENEGADO,()->llamada(a,i));assertEquals(antes,m.observar());m.viva(ref,ADMINISTRADOR);}
}

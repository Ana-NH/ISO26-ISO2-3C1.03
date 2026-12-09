package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

class CambiosRolCu18Test {
    record Transicion(String id,Rol origen,Rol destino,boolean vinculo){}
    static Stream<Transicion> transiciones(){
        var lista=new ArrayList<Transicion>(); int i=0;
        for(var o:ROLES)for(var d:ROLES){String id="R-%02d".formatted(++i);
            lista.add(new Transicion(id+"-A",o,d,true));
            if(o!=d)lista.add(new Transicion(id+"-B",o,d,false));}
        return lista.stream();
    }
    @ParameterizedTest(name="{0}") @MethodSource("transiciones")
    void transicion(Transicion t){ probar(t.origen,t.destino,t.vinculo,true,false); }
    static void probar(Rol origen,Rol destino,boolean vinculo,boolean habilitado,boolean propio){
        var clinica=new CitasProtegidasCu18Test.Clinica(es.uclm.esi.iso2.EstadoCita.PROGRAMADA,true);
        var dominioAntes=clinica.observar();
        var m=new MontajeCu18(objetivo(origen,destino,habilitado,vinculo),proveedor(),clinica.e.paciente);
        String a=m.abrir("a01"), testigo=m.abrir("a02");
        String mismoRol=m.abrir(switch(origen){case PACIENTE->"p02";case MEDICO->"m01";case ADMINISTRATIVO->"t01";case ADMINISTRADOR->"a02";});
        String u=habilitado?m.abrir("ur"):null, u2=habilitado?m.abrir("ur"):null;
        var antes=m.observar(); var contrato=m.contrato(propio?u:a); String id=FixtureCu18.id(101);
        if(!habilitado||propio||!vinculo){
            error(CAMBIO_NO_PERMITIDO,()->contrato.cambiarRolUsuario(id,destino,0));
            assertEquals(antes,m.observar());
            if(habilitado){m.viva(u,origen);m.viva(u2,origen);}
        }else{
            var r=contrato.cambiarRolUsuario(id,destino,0); boolean cambio=origen!=destino;
            assertEquals(cambio?CAMBIO_APLICADO:SIN_CAMBIO,r.estado());
            assertEquals(destino,r.usuario().rol()); assertEquals(cambio?1L:0L,r.usuario().revision());
            if(cambio){m.revocada(u,origen);m.revocada(u2,origen);}else{m.viva(u,origen);m.viva(u2,origen);}
            assertEquals(destino,m.sesiones.abrirSesion("ur",FixtureCu18.CLAVE).orElseThrow().rol());
            assertEquals(antes.privilegios().perfiles(),m.observar().privilegios().perfiles());
        }
        m.viva(testigo,ADMINISTRADOR); m.viva(a,ADMINISTRADOR);
        m.viva(mismoRol,origen);
        assertEquals(dominioAntes,clinica.observar());
    }
    @ParameterizedTest(name="R-17 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8})
    void entrada(int i){var m=new MontajeCu18();var a=m.admin();var antes=m.observar();
        String id=switch(i){case 0->"mal";case 1->"AAAAAAAA-AAAA-AAAA-AAAA-AAAAAAAAAAAA";case 4->FixtureCu18.id(99);case 5,6->FixtureCu18.id(41);case 7,8->FixtureCu18.id(1);default->FixtureCu18.id(11);};
        Rol rol=switch(i){case 2->null;case 5,7->MEDICO;case 8->ADMINISTRADOR;default->PACIENTE;};
        error(i<4?ENTRADA_INVALIDA:i==4?USUARIO_NO_ENCONTRADO:CAMBIO_NO_PERMITIDO,()->a.cambiarRolUsuario(id,rol,i==3?-1:0));assertEquals(antes,m.observar());}
    @ParameterizedTest(name="R-18 {0}") @ValueSource(ints={0,1})
    void ultimo(int i){var cuentas=new ArrayList<>(semilla().identidades());cuentas.remove(1);var sem=new SemillaSeguridad(cuentas);
        var m=new MontajeCu18(sem,proveedor(),FixtureCu18.dominioVacio());var a=m.admin();
        if(i==0){var antes=m.observar();error(CAMBIO_NO_PERMITIDO,()->a.cambiarRolUsuario(FixtureCu18.id(1),PACIENTE,0));assertEquals(antes,m.observar());}
        else{var p=m.observar().privilegios();var u=p.usuario(FixtureCu18.id(1)).orElseThrow().conRol(PACIENTE);assertFalse(m.repo.tieneAdministradorOperativo(m.repo.prepararRol(p,u)));}}
    @ParameterizedTest(name="R-19 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8,9})
    void semillas(int i){var l=new ArrayList<>(semilla().identidades());if(i!=1)l.remove(1);
        switch(i){case 2->l.remove(0);case 3->l.set(0,identidad(1,"a01",ADMINISTRADOR,false,true,null,null,false));case 4->l.set(0,identidad(1,"a01",ADMINISTRADOR,true,false,null,null,false));case 5->l.add(identidad(1,"extra",PACIENTE,true,true,"EX",null,false));case 6->l.add(identidad(88,"p01",PACIENTE,true,true,"EX",null,false));case 7->l.add(identidad(88,"extra",PACIENTE,true,true,"DP01",null,false));case 8->l.add(identidad(88,"extra",MEDICO,true,true,null,"PM01",false));case 9->l.add(identidad(88,"extra",MEDICO,true,true,null,null,false));default->{}}
        var s=new SemillaSeguridad(l);
        if(i<2){var m=new MontajeCu18(s,proveedor(),FixtureCu18.dominioVacio());assertEquals(4,m.admin().consultarRoles().size());if(i==1)assertEquals(4,m.contrato(m.abrir("a02")).consultarRoles().size());}
        else assertThrows(IllegalArgumentException.class,()->new MontajeCu18(s,proveedor(),FixtureCu18.dominioVacio()));}
    @ParameterizedTest(name="R-20 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20})
    void precedencia(int i){var m=new MontajeCu18();String a=m.abrir("a01"), p=m.abrir("p02"), t=m.abrir("a02");String ref=switch(i/3){case 0->m.abrir("p01");case 1->m.abrir("m01");case 2->m.abrir("t01");case 3->null;case 4->"mal";case 5->{String x=m.abrir("a01");m.sesiones.cerrarSesion(x);yield x;}default->a;};
        String id=switch(i%3){case 0->FixtureCu18.id(12);case 1->FixtureCu18.id(99);default->"no-es-uuid";};var antes=m.observar();var c=m.contrato(ref);
        if(i==18)assertEquals(SIN_CAMBIO,c.cambiarRolUsuario(id,PACIENTE,0).estado());else error(i<18?ACCESO_DENEGADO:i==19?USUARIO_NO_ENCONTRADO:ENTRADA_INVALIDA,()->c.cambiarRolUsuario(id,PACIENTE,0));
        assertEquals(antes.privilegios(),m.observar().privilegios());assertEquals(antes.sesiones().keySet(),m.observar().sesiones().keySet());m.viva(a,ADMINISTRADOR);m.viva(t,ADMINISTRADOR);m.viva(p,PACIENTE);}
}

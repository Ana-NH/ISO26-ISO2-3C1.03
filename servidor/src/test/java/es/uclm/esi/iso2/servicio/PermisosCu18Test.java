package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.contratos.*;

class PermisosCu18Test {
    record Edicion(Rol rol,PermisoFuncional permiso,boolean conceder){}
    static Stream<Edicion> bloqueados(){return FixtureCu18.CATALOGO.stream().filter(p->!p.aplicado()).flatMap(p->Stream.of(true,false).map(c->new Edicion(p.rolesElegibles().iterator().next(),p.permiso(),c)));}
    @ParameterizedTest(name="P-01 {0}") @MethodSource("bloqueados")
    void bloqueado(Edicion e){var m=new MontajeCu18();var a=m.admin();m.abrir("p01");var antes=m.observar();
        error(CAMBIO_NO_PERMITIDO,()->editar(a,e.conceder,e.rol,e.permiso,0));assertEquals(antes,m.observar());}
    @ParameterizedTest(name="P-02 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7})
    void efectivo(int i){var m=new MontajeCu18();String actor=m.abrir("a01");var a=m.contrato(actor);var p=i<4?C:G;boolean presente=(i%4)<2, conceder=i%2==0;
        if(!presente)a.retirarPermiso(PACIENTE,p,0);String u=m.abrir("p01"),v=m.abrir("p02"),t=m.abrir("m01");
        long r=presente?0:1;var antes=m.observar();m.nanos.set(1);var resultado=editar(a,conceder,PACIENTE,p,r);boolean cambio=presente!=conceder;
        assertEquals(cambio?CAMBIO_APLICADO:SIN_CAMBIO,resultado.estado());assertEquals(r+(cambio?1:0),resultado.perfil().revision());assertEquals(conceder,resultado.perfil().permisos().contains(p));
        assertEquals(1L,m.observar().sesiones().get(ServicioSesiones.claveDe(actor)).ultimaActividadNanos());
        assertEquals(antes.privilegios().porId(),m.observar().privilegios().porId());if(cambio){m.revocada(u,PACIENTE);m.revocada(v,PACIENTE);}else{m.viva(u,PACIENTE);m.viva(v,PACIENTE);}m.viva(t,MEDICO);}
    @ParameterizedTest(name="P-03 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19})
    void restricciones(int i){var m=new MontajeCu18();String ref=m.abrir("a01");int n=i%10;boolean conceder=i<10;
        if(n==8)ref=m.abrir("p01");if(n==9)m.sesiones.cerrarSesion(ref);
        var a=m.contrato(ref);Rol rol=switch(n){case 0,1->ADMINISTRADOR;case 3,4->MEDICO;case 5,8,9->null;default->PACIENTE;};
        PermisoFuncional p=switch(n){case 0,2->CU18_CONSULTAR;case 1,3->CU18_GESTIONAR;case 6,8,9->null;default->C;};
        var antes=m.observar();error(n<5?CAMBIO_NO_PERMITIDO:n<8?ENTRADA_INVALIDA:ACCESO_DENEGADO,()->editar(a,conceder,rol,p,n==7?-1:0));assertEquals(antes,m.observar());}
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.servicio.CitasProtegidasCu18Test.Clinica;

/** Filas exactas de docs/pruebas/CU18-matrices. Oráculos de catálogo, no de la política ejecutada. */
class MatricesCu18Test {
    record Fila(String id, List<String> niveles,String esperado){
        String n(int i){return niveles.get(i);}
        public String toString(){return id;}
    }
    static Stream<Fila> pwA() {return Stream.of(
        new Fila("PW-A-01",List.of("consulta","vigente","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-A-02",List.of("mutacion-valida","revocada","MED"),"ACCESO_DENEGADO"),
        new Fila("PW-A-03",List.of("consulta","expirada","ADM"),"ACCESO_DENEGADO"),
        new Fila("PW-A-04",List.of("consulta","malformada","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-A-05",List.of("consulta","revocada","ADMIN"),"ACCESO_DENEGADO"),
        new Fila("PW-A-06",List.of("mutacion-valida","desconocida","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-A-07",List.of("consulta","ajena","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-A-08",List.of("mutacion-valida","vigente","ADM"),"ACCESO_DENEGADO"),
        new Fila("PW-A-09",List.of("mutacion-valida","expirada","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-A-10",List.of("consulta","vigente","MED"),"ACCESO_DENEGADO"),
        new Fila("PW-A-11",List.of("mutacion-valida","vigente","ADMIN"),"SIN_CAMBIO"),
        new Fila("PW-A-12",List.of("consulta","revocada","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-A-13",List.of("consulta","revocada","ADM"),"ACCESO_DENEGADO"),
        new Fila("PW-A-14",List.of("consulta","expirada","MED"),"ACCESO_DENEGADO"),
        new Fila("PW-A-15",List.of("consulta","expirada","ADMIN"),"ACCESO_DENEGADO"),
        new Fila("PW-A-16",List.of("consulta","desconocida","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-A-17",List.of("mutacion-valida","malformada","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-A-18",List.of("mutacion-valida","ajena","NA"),"ACCESO_DENEGADO")
    );}
    static Stream<Fila> pwR() {return Stream.of(
        new Fila("PW-R-01",List.of("PAC","PAC","otro","habilitada","acreditado"),"SIN_CAMBIO"),
        new Fila("PW-R-02",List.of("MED","MED","otro","deshabilitada","ausente"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-03",List.of("ADMIN","ADM","propio","habilitada","ausente"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-04",List.of("ADM","ADMIN","otro","deshabilitada","acreditado"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-05",List.of("ADMIN","MED","propio","habilitada","acreditado"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-06",List.of("PAC","ADM","otro","deshabilitada","acreditado"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-07",List.of("ADMIN","PAC","otro","deshabilitada","ausente"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-08",List.of("PAC","ADMIN","otro","habilitada","ausente"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-09",List.of("MED","PAC","otro","habilitada","acreditado"),"CAMBIO_APLICADO"),
        new Fila("PW-R-10",List.of("ADM","PAC","otro","habilitada","ausente"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-11",List.of("ADMIN","ADMIN","propio","habilitada","acreditado"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-R-12",List.of("PAC","MED","otro","habilitada","acreditado"),"CAMBIO_APLICADO"),
        new Fila("PW-R-13",List.of("MED","ADM","otro","habilitada","acreditado"),"CAMBIO_APLICADO"),
        new Fila("PW-R-14",List.of("MED","ADMIN","otro","habilitada","acreditado"),"CAMBIO_APLICADO"),
        new Fila("PW-R-15",List.of("ADM","MED","otro","habilitada","acreditado"),"CAMBIO_APLICADO"),
        new Fila("PW-R-16",List.of("ADM","ADM","otro","habilitada","acreditado"),"SIN_CAMBIO"),
        new Fila("PW-R-17",List.of("ADMIN","PAC","propio","habilitada","acreditado"),"CAMBIO_NO_PERMITIDO")
    );}
    static Stream<Fila> pwP() {return Stream.of(
        new Fila("PW-P-01",List.of("conceder","PAC","01C","si","vigente","ADMIN"),"SIN_CAMBIO"),
        new Fila("PW-P-02",List.of("retirar","MED","01G","no","otra","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-P-03",List.of("conceder","ADM","06","no","vigente","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-P-04",List.of("retirar","ADMIN","18C","si","otra","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-05",List.of("conceder","PAC","12C","no","otra","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-06",List.of("conceder","ADMIN","17C","si","vigente","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-P-07",List.of("retirar","MED","06","si","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-08",List.of("retirar","ADM","17C","no","otra","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-09",List.of("conceder","PAC","18C","no","vigente","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-P-10",List.of("retirar","ADM","12C","si","vigente","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-P-11",List.of("retirar","ADMIN","01C","no","otra","PAC"),"ACCESO_DENEGADO"),
        new Fila("PW-P-12",List.of("conceder","PAC","01G","si","vigente","ADMIN"),"SIN_CAMBIO"),
        new Fila("PW-P-13",List.of("retirar","PAC","06","no","otra","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-14",List.of("conceder","MED","01C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-15",List.of("conceder","PAC","17C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-16",List.of("conceder","MED","12C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-17",List.of("conceder","MED","18C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-18",List.of("conceder","MED","17C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-19",List.of("conceder","ADM","01C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-20",List.of("conceder","ADM","01G","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-21",List.of("conceder","ADM","18C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-22",List.of("conceder","ADMIN","01G","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-23",List.of("conceder","ADMIN","06","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO"),
        new Fila("PW-P-24",List.of("conceder","ADMIN","12C","no","vigente","ADMIN"),"CAMBIO_NO_PERMITIDO")
    );}
    static Stream<Fila> pwV() {return Stream.of(
        new Fila("PW-V-01",List.of("rol","efectivo","-1"),"ENTRADA_INVALIDA"),
        new Fila("PW-V-02",List.of("conceder","repetido","0"),"SIN_CAMBIO"),
        new Fila("PW-V-03",List.of("retirar","efectivo","1"),"CAMBIO_APLICADO"),
        new Fila("PW-V-04",List.of("rol","repetido","2"),"SIN_CAMBIO"),
        new Fila("PW-V-05",List.of("conceder","efectivo","MAX"),"CONFLICTO"),
        new Fila("PW-V-06",List.of("retirar","repetido","-1"),"ENTRADA_INVALIDA"),
        new Fila("PW-V-07",List.of("rol","efectivo","0"),"CONFLICTO"),
        new Fila("PW-V-08",List.of("rol","repetido","1"),"SIN_CAMBIO"),
        new Fila("PW-V-09",List.of("rol","repetido","MAX"),"SIN_CAMBIO"),
        new Fila("PW-V-10",List.of("conceder","efectivo","2"),"CONFLICTO"),
        new Fila("PW-V-11",List.of("conceder","efectivo","-1"),"ENTRADA_INVALIDA"),
        new Fila("PW-V-12",List.of("conceder","efectivo","1"),"CAMBIO_APLICADO"),
        new Fila("PW-V-13",List.of("retirar","efectivo","0"),"CONFLICTO"),
        new Fila("PW-V-14",List.of("retirar","efectivo","2"),"CONFLICTO"),
        new Fila("PW-V-15",List.of("retirar","efectivo","MAX"),"CONFLICTO")
    );}
    static Stream<Fila> pwC() {return Stream.of(
        new Fila("PW-C-01",List.of("Q","no","no","vigente","NA","NA","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-02",List.of("S","si","si","revocada","propia","P","valido"),"SESION_INVALIDA"),
        new Fila("PW-C-03",List.of("F","no","si","revocada","ajena","C","NA"),"SESION_INVALIDA"),
        new Fila("PW-C-04",List.of("S","si","no","vigente","ajena","R","invalido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-05",List.of("X","no","no","vigente","propia","X","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-06",List.of("S","no","si","revocada","ausente","NA","invalido"),"SESION_INVALIDA"),
        new Fila("PW-C-07",List.of("F","si","no","vigente","propia","K","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-08",List.of("S","no","no","revocada","ajena","K","valido"),"SESION_INVALIDA"),
        new Fila("PW-C-09",List.of("X","si","si","vigente","ausente","NA","NA"),"false neutro"),
        new Fila("PW-C-10",List.of("S","si","no","vigente","propia","C","valido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-11",List.of("X","no","no","vigente","ajena","P","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-12",List.of("X","no","si","revocada","propia","R","NA"),"SESION_INVALIDA"),
        new Fila("PW-C-13",List.of("Q","si","si","revocada","NA","NA","NA"),"SESION_INVALIDA"),
        new Fila("PW-C-14",List.of("S","si","si","revocada","propia","X","invalido"),"SESION_INVALIDA"),
        new Fila("PW-C-15",List.of("F","no","no","vigente","ausente","NA","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-16",List.of("F","no","no","vigente","ajena","X","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-17",List.of("S","no","no","vigente","ausente","NA","valido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-18",List.of("S","no","si","vigente","propia","K","invalido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-19",List.of("F","no","no","vigente","propia","P","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-20",List.of("F","no","no","vigente","propia","R","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-21",List.of("S","no","no","vigente","propia","P","invalido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-22",List.of("S","no","no","vigente","propia","C","invalido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-23",List.of("S","no","no","vigente","propia","R","valido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-24",List.of("S","no","no","vigente","propia","X","valido"),"ACCESO_DENEGADO"),
        new Fila("PW-C-25",List.of("X","no","no","vigente","propia","C","NA"),"ACCESO_DENEGADO"),
        new Fila("PW-C-26",List.of("X","no","no","vigente","propia","K","NA"),"ACCESO_DENEGADO")
    );}
    static Rol rol(String x){return switch(x){case "PAC"->PACIENTE;case "MED"->MEDICO;case "ADM"->ADMINISTRATIVO;case "ADMIN"->ADMINISTRADOR;default->throw new AssertionError(x);};}
    static String login(String x){return switch(x){case "PAC"->"p01";case "MED"->"m01";case "ADM"->"t01";case "ADMIN"->"a01";default->throw new AssertionError(x);};}
    @ParameterizedTest(name="{0}") @MethodSource("pwA")
    void admision(Fila f){var m=new MontajeCu18();String ref=switch(f.n(1)){
        case "vigente"->m.abrir(login(f.n(2)));case "revocada"->{String r=m.abrir(login(f.n(2)));m.sesiones.cerrarSesion(r);yield r;}
        case "expirada"->{String r=m.abrir(login(f.n(2)));m.nanos.set(FixtureCu18.INACTIVIDAD.toNanos());yield r;}
        case "malformada"->"mal";case "desconocida"->"A".repeat(43);case "ajena"->new MontajeCu18().abrir("a01");default->throw new AssertionError(f);};
        var a=m.contrato(ref);var antes=m.observar();boolean consulta=f.n(0).equals("consulta");
        if(f.esperado.equals("SIN_CAMBIO")){
            m.nanos.set(1);
            assertEquals(SIN_CAMBIO,a.cambiarRolUsuario(FixtureCu18.id(12),PACIENTE,0).estado());
            assertEquals(1L,m.observar().sesiones().get(ServicioSesiones.claveDe(ref)).ultimaActividadNanos());
        }
        else error(ACCESO_DENEGADO,()->{if(consulta)a.consultarUsuarios();else a.cambiarRolUsuario(FixtureCu18.id(12),PACIENTE,0);});
        assertEquals(antes.privilegios(),m.observar().privilegios());assertEquals(antes.sesiones().keySet(),m.observar().sesiones().keySet());}
    @ParameterizedTest(name="{0}") @MethodSource("pwR")
    void rol(Fila f){CambiosRolCu18Test.probar(rol(f.n(0)),rol(f.n(1)),f.n(4).equals("acreditado"),f.n(3).equals("habilitada"),f.n(2).equals("propio"));}
    static PermisoFuncional permiso(String x){return switch(x){case "01C"->C;case "01G"->G;case "06"->CU06_SOLICITAR_PRUEBAS;case "12C"->CU12_CONSULTAR_PACIENTES;case "18C"->CU18_CONSULTAR;case "17C"->CU17_CONSULTAR_PARAMETROS;default->throw new AssertionError(x);};}
    @ParameterizedTest(name="{0}") @MethodSource("pwP")
    void permiso(Fila f){var m=new MontajeCu18();var admin=m.admin();var rol=rol(f.n(1));var p=permiso(f.n(2));boolean presente=f.n(3).equals("si"),conceder=f.n(0).equals("conceder");
        var inicial=admin.consultarPermisosRol(rol);if(inicial.permisos().contains(p)&&!presente)admin.retirarPermiso(rol,p,0);
        var perfil=admin.consultarPermisosRol(rol);assertEquals(presente,perfil.permisos().contains(p));long revision=perfil.revision()+(f.n(4).equals("vigente")?0:1);
        String testigo=m.abrir("p02");var a=f.n(5).equals("ADMIN")?admin:m.contrato(m.abrir("p01"));var antes=m.observar();
        if(f.esperado.equals("CAMBIO_APLICADO")||f.esperado.equals("SIN_CAMBIO")){var resultado=editar(a,conceder,rol,p,revision);var esperado=EstadoModificacion.valueOf(f.esperado);assertEquals(esperado,resultado.estado());assertEquals(conceder,resultado.perfil().permisos().contains(p));assertEquals(perfil.revision()+(esperado==CAMBIO_APLICADO?1:0),resultado.perfil().revision());if(esperado==CAMBIO_APLICADO)m.revocada(testigo,PACIENTE);else m.viva(testigo,PACIENTE);}
        else{error(CodigoErrorRolesPermisos.valueOf(f.esperado),()->editar(a,conceder,rol,p,revision));assertEquals(antes,m.observar());m.viva(testigo,PACIENTE);}}
    @ParameterizedTest(name="{0}") @MethodSource("pwV")
    void revision(Fila f){int op=switch(f.n(0)){case "rol"->0;case "conceder"->1;case "retirar"->2;default->throw new AssertionError(f);};RevisionesRevocacionCu18Test.probarRevision(op,f.n(1).equals("efectivo"),f.n(2).equals("MAX")?Long.MAX_VALUE:Long.parseLong(f.n(2)));}
    static EstadoCita estado(String x){return switch(x){case "P","NA"->EstadoCita.PROGRAMADA;case "C"->EstadoCita.CONFIRMADA;case "R"->EstadoCita.REALIZADA;case "X"->EstadoCita.CANCELADA;case "K"->EstadoCita.CAMBIO_SOLICITADO;default->throw new AssertionError(x);};}
    @ParameterizedTest(name="{0}") @MethodSource("pwC")
    void cita(Fila f){boolean propia=f.n(4).equals("propia"),ajena=f.n(4).equals("ajena");var d=new Clinica(propia?estado(f.n(5)):EstadoCita.PROGRAMADA,false);
        if(ajena){var c=d.e.citas.buscarPorId("C03");if(estado(f.n(5))==EstadoCita.CAMBIO_SOLICITADO)c.registrarSolicitudCambio("preferencia");else c.setEstado(estado(f.n(5)));d.e.citas.guardar(c);}
        var m=d.montaje();m.permisos(f.n(1).equals("si"),f.n(2).equals("si"));String ref=m.abrir("p01");if(f.n(3).equals("revocada"))m.sesiones.cerrarSesion(ref);var c=m.citas(ref);var antes=d.observar();int op="QFSX".indexOf(f.n(0));String id=propia?d.propia:ajena?"C03":"C99",motivo=f.n(6).equals("invalido")?" ":"preferencia";
        if(f.esperado.equals("SESION_INVALIDA")||f.esperado.equals("ACCESO_DENEGADO")){errorCita(CodigoErrorAccesoCitas.valueOf(f.esperado),()->CitasProtegidasCu18Test.llamar(c,op,id,motivo));assertEquals(antes,d.observar());}
        else if(f.esperado.startsWith("false")){assertEquals(false,CitasProtegidasCu18Test.llamar(c,op,id,motivo));assertEquals(antes,d.observar());}
        else throw new AssertionError("Oráculo no implementado: "+f.esperado);
        if(!f.n(3).equals("revocada"))m.viva(ref,PACIENTE);else m.revocada(ref,PACIENTE);}
}

package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorAccesoCitas.*;
import static es.uclm.esi.iso2.EstadoCita.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.*;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

class CitasProtegidasCu18Test {
    /** D0 con repositorios reales y una cita propia vinculada cuando procede. */
    static final class Clinica {
        final EntornoCitasPaciente e=new EntornoCitasPaciente();
        final String propia;
        Clinica(EstadoCita estado,boolean vinculada){
            propia=e.prepararCita(EntornoCitasPaciente.P,estado,vinculada).getIdCita();
            var ajena=new Cita("C03",EntornoCitasPaciente.OTRO,EntornoCitasPaciente.FECHA.atStartOfDay(),"RX");
            e.citas.guardar(ajena);
        }
        static SemillaSeguridad semillaClinica(){
            var l=new ArrayList<>(semilla().identidades());
            l.set(2,identidad(11,"p01",PACIENTE,true,true,EntornoCitasPaciente.P,"PM-P01",true));
            l.set(3,identidad(12,"p02",PACIENTE,true,true,EntornoCitasPaciente.OTRO,null,false));
            return new SemillaSeguridad(l);
        }
        MontajeCu18 montaje(){return new MontajeCu18(semillaClinica(),proveedor(),e.paciente);}
        List<Object> observar(){return List.of(e.instantanea(propia),EntornoCitasPaciente.campos(e.citas.buscarPorId("C03")));}
        void estado(EstadoCita esperado){assertEquals(esperado,e.citas.buscarPorId(propia).getEstado());}
    }
    static Object llamar(CitasPaciente c,int op,String id,String motivo){return switch(op){case 0->c.consultarCitas();case 1->c.confirmarCita(id);case 2->c.solicitarCambioCita(id,motivo);case 3->c.cancelarCita(id);default->throw new AssertionError(op);};}
    static EstadoCita estadoFinal(int op){return switch(op){case 1->CONFIRMADA;case 2->CAMBIO_SOLICITADO;case 3->CANCELADA;default->PROGRAMADA;};}
    @ParameterizedTest(name="C-01 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15})
    void matriz(int i){var d=new Clinica(PROGRAMADA,false);var m=d.montaje();boolean c=i/4>=2,g=(i/4)%2==1;int op=i%4;m.permisos(c,g);String ref=m.abrir("p01");var contrato=m.citas(ref);var antes=d.observar();
        if(!c||op!=0&&!g){errorCita(ACCESO_DENEGADO,()->llamar(contrato,op,d.propia,"preferencia"));assertEquals(antes,d.observar());}
        else if(op==0){assertEquals(List.of(d.propia),contrato.consultarCitas().stream().map(CitaPacienteDto::idCita).toList());assertEquals(antes,d.observar());}
        else{assertEquals(true,llamar(contrato,op,d.propia,"preferencia"));d.estado(estadoFinal(op));assertEquals(antes.get(1),d.observar().get(1));}
        m.viva(ref,PACIENTE);}
    @ParameterizedTest(name="C-02 {0}") @ValueSource(ints={0,1,2,3})
    void antigua(int op){var d=new Clinica(PROGRAMADA,false);var m=d.montaje();var c=m.citas(m.abrir("p01"));m.admin().retirarPermiso(PACIENTE,C,0);var antes=d.observar();errorCita(SESION_INVALIDA,()->llamar(c,op,null,null));assertEquals(antes,d.observar());}
    @ParameterizedTest(name="C-03 {0}") @ValueSource(ints={0,1,2,3,4,5})
    void titularidad(int i){var d=new Clinica(PROGRAMADA,false);var m=d.montaje();var c=m.citas(m.abrir("p01"));var antes=d.observar();assertEquals(false,llamar(c,i%3+1,i<3?"C03":"C99","preferencia"));assertEquals(antes,d.observar());}
    @ParameterizedTest(name="C-04 {0}") @ValueSource(ints={0,1,2,3,4,5,6,7})
    void estadoMotivo(int i){EstadoCita estado=switch(i){case 0->CONFIRMADA;case 1,6->REALIZADA;case 2->CAMBIO_SOLICITADO;case 7->CANCELADA;default->PROGRAMADA;};var d=new Clinica(estado,false);var m=d.montaje();var c=m.citas(m.abrir("p01"));var antes=d.observar();
        if(i>=3&&i<=5){String motivo=i==3?null:i==4?"":" ";assertThrows(IllegalArgumentException.class,()->c.solicitarCambioCita(d.propia,motivo));}
        else assertEquals(false,llamar(c,i<2?1:i==2?2:3,d.propia,"preferencia"));assertEquals(antes,d.observar());}
    @ParameterizedTest(name="C-05 {0}") @ValueSource(ints={0,1})
    void restauracion(int i){var d=new Clinica(PROGRAMADA,true);var m=d.montaje();var c=m.citas(m.abrir("p01"));var antes=d.observar();var privilegios=m.observar().privilegios();
        if(i==0){assertTrue(c.cancelarCita(d.propia));d.estado(CANCELADA);assertEquals(SolicitudPrueba.PENDIENTE_CITACION,d.e.solicitudes.buscarPorId(EntornoCitasPaciente.S).getEstado());assertTrue(d.e.huecoLibre(EntornoCitasPaciente.H));}
        else{ // La escritura real es cita -> solicitud -> hueco. Fallar tras la última acredita la restauración de los tres.
            d.e.escritura.fallar(EntornoCitasPaciente.H,true);assertThrows(IllegalStateException.class,()->c.cancelarCita(d.propia));assertEquals(antes,d.observar());}
        assertEquals(privilegios,m.observar().privilegios());}
}

package es.uclm.esi.iso2.servicio;
import static es.uclm.esi.iso2.servicio.MontajeCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import es.uclm.esi.iso2.contratos.*;
import java.util.*;
class FallosCu18Test {
    @ParameterizedTest(name="FP-01 {0}") @ValueSource(ints={0,1})
    void interno(int i){var m=new MontajeCu18();String a=m.abrir("a01"),p=m.abrir("p01");var antes=m.observar();
        assertThrows(IllegalStateException.class,()->m.estado.cambiarPrivilegios(actual->{if(i==1){var copia=new HashMap<>(actual.sesiones());copia.clear();var permisos=new HashSet<>(actual.privilegios().perfil(PACIENTE).permisos());permisos.remove(C);m.repo.prepararPerfil(actual.privilegios(),new PerfilPermisosRol(PACIENTE,permisos,1));}throw new IllegalStateException("fallo sintético antes de plan");}));assertEquals(antes,m.observar());m.viva(a,ADMINISTRADOR);m.viva(p,PACIENTE);}
    static EstadoModificacion cambio(GestionRolesPermisos a,int i){return i==0?a.cambiarRolUsuario(FixtureCu18.id(11),MEDICO,0).estado():a.retirarPermiso(PACIENTE,C,0).estado();}
    @ParameterizedTest(name="FP-02 {0}") @ValueSource(ints={0,1})
    void antes(int i){var m=new MontajeCu18();var a=m.admin();String p=m.abrir("p01"),q=m.abrir("p02");var previo=m.observar();m.nanos.set(1);m.reloj.siguiente.set(()->{throw new IllegalStateException("fallo sintético");});error(FALLO_PERSISTENCIA,()->cambio(a,i));assertEquals(previo,m.observar());m.viva(p,PACIENTE);m.viva(q,PACIENTE);assertEquals(CAMBIO_APLICADO,cambio(a,i));m.revocada(p,PACIENTE);}
    @ParameterizedTest(name="FP-03 {0}") @ValueSource(ints={0,1})
    void despues(int i){var m=new MontajeCu18();var a=m.admin();String p=m.abrir("p01");var observador=m.contrato(m.abrir("a02"));assertThrows(IllegalStateException.class,()->{assertEquals(CAMBIO_APLICADO,cambio(a,i));throw new IllegalStateException("respuesta perdida después de confirmar");});m.revocada(p,PACIENTE);
        if(i==0)assertEquals(1L,observador.consultarUsuarios().stream().filter(u->u.idUsuario().equals(FixtureCu18.id(11))).findFirst().orElseThrow().revision());else assertEquals(1L,observador.consultarPermisosRol(PACIENTE).revision());assertEquals(SIN_CAMBIO,cambio(a,i));m.revocada(p,PACIENTE);}
}

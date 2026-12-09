package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;
import es.uclm.esi.iso2.servicio.EstadoSeguridadEnMemoria.PlanSesiones;
import es.uclm.esi.iso2.servicio.PoliticaAutorizacion.Motivo;

/** Montajes aislados para las pruebas restantes. Sin cambios en producción. */
final class MontajeCu18 {
    static final PermisoFuncional C = CU01_CONSULTAR_CITAS, G = CU01_GESTIONAR_CITAS;
    static final Rol[] ROLES = {PACIENTE, MEDICO, ADMINISTRATIVO, ADMINISTRADOR};
    final RepositorioPrivilegiosEnMemoria repo = new RepositorioPrivilegiosEnMemoria();
    final EstadoSeguridadEnMemoria estado;
    final Reloj reloj = new Reloj();
    final AtomicLong nanos = new AtomicLong();
    final ServicioSesiones sesiones;
    final DespachoProtegido despacho = new DespachoProtegido();
    final ServicioRolesPermisos servicio;
    final CitasPacienteProtegida.Operaciones citas;

    MontajeCu18() { this(semilla(), proveedor(), FixtureCu18.dominioVacio()); }
    MontajeCu18(SemillaSeguridad semilla, ProveedorSSO sso, GestionCitasPaciente dominio) {
        this(new RepositorioPrivilegiosEnMemoria().inicial(semilla), sso, dominio, null);
    }
    MontajeCu18(InstantaneaPrivilegios inicial, ProveedorSSO sso, GestionCitasPaciente dominio,
            Set<RutaProtegida> parcial) {
        estado = new EstadoSeguridadEnMemoria(inicial);
        sesiones = new ServicioSesiones(estado, new AutenticacionSSOService(sso), reloj, nanos::get,
                new SecureRandom(), FixtureCu18.INACTIVIDAD, FixtureCu18.VIDA);
        servicio = new ServicioRolesPermisos(estado, repo, sesiones, despacho);
        if (parcial == null) citas = new CitasPacienteProtegida.Operaciones(dominio, sesiones, despacho);
        else {
            citas = null;
            // Enlaces sintéticos de prueba: verifican el cálculo de cobertura, no la autorización del dominio.
            for (var ruta : parcial) despacho.vincular(ruta, (ref, r, arg) -> sesiones.admitir(ref, r.rol(), r.permisos()));
        }
        despacho.cerrar();
    }
    static Identidad identidad(int id, String login, Rol rol, boolean habilitado, boolean sso,
            String dni, String profesional, boolean administrativo) {
        return new Identidad(FixtureCu18.id(id), "Cuenta " + login, login, habilitado, sso, rol, dni, profesional, administrativo);
    }
    static SemillaSeguridad semilla() {
        return new SemillaSeguridad(List.of(
            identidad(1,"a01",ADMINISTRADOR,true,true,"DA01","MA01",true),
            identidad(2,"a02",ADMINISTRADOR,true,true,"DA02","MA02",true),
            identidad(11,"p01",PACIENTE,true,true,"DP01","PM-P01",true),
            identidad(12,"p02",PACIENTE,true,true,"DP02",null,false),
            identidad(21,"m01",MEDICO,true,true,null,"PM01",false),
            identidad(31,"t01",ADMINISTRATIVO,true,true,null,null,true),
            identidad(41,"d01",PACIENTE,false,true,"DD01",null,false)));
    }
    static ProveedorSSO proveedor() { return (login,clave) -> FixtureCu18.CLAVE.equals(clave)
            ? ("ur".equals(login) ? PACIENTE : FixtureCu18.proveedor().autenticar(login,clave)) : null; }
    static SemillaSeguridad objetivo(Rol origen, Rol destino, boolean habilitado, boolean vinculo) {
        boolean p = origen == PACIENTE && habilitado || destino == PACIENTE && vinculo;
        boolean m = origen == MEDICO && habilitado || destino == MEDICO && vinculo;
        boolean a = origen == ADMINISTRATIVO && habilitado || destino == ADMINISTRATIVO && vinculo;
        boolean s = origen == ADMINISTRADOR || destino == ADMINISTRADOR && vinculo;
        var cuentas = new ArrayList<>(semilla().identidades());
        cuentas.add(identidad(101,"ur",origen,habilitado,s,p?"DUR":null,m?"MUR":null,a));
        return new SemillaSeguridad(cuentas);
    }
    GestionRolesPermisos contrato(String ref) { return new GestionRolesPermisosAdaptador(servicio,ref); }
    String abrir(String login) { return FixtureCu18.abrir(sesiones,login); }
    GestionRolesPermisos admin() { return contrato(abrir("a01")); }
    CitasPaciente citas(String ref) { return new CitasPacienteProtegida(citas,ref); }
    InstantaneaSeguridad observar() { return estado.operarSesiones(PlanSesiones::sinCambios); }
    void viva(String ref, Rol rol) { assertTrue(sesiones.admitir(ref,rol,Set.of()).admitida()); }
    void revocada(String ref, Rol rol) { assertEquals(Motivo.SESION_INVALIDA,sesiones.admitir(ref,rol,Set.of()).motivo()); }
    static void error(CodigoErrorRolesPermisos codigo, Runnable llamada) {
        assertEquals(codigo,assertThrows(ErrorRolesPermisos.class,llamada::run).codigo());
    }
    static void errorCita(CodigoErrorAccesoCitas codigo, Runnable llamada) {
        assertEquals(codigo,assertThrows(ErrorAccesoCitas.class,llamada::run).codigo());
    }
    void permisos(boolean c, boolean g) {
        var a = admin(); long r=0;
        if (!c) { a.retirarPermiso(PACIENTE,C,r); r++; }
        if (!g) a.retirarPermiso(PACIENTE,G,r);
    }
    static ResultadoPermisosRolDto editar(GestionRolesPermisos a, boolean conceder, Rol rol, PermisoFuncional p,long r) {
        return conceder?a.concederPermiso(rol,p,r):a.retirarPermiso(rol,p,r);
    }
    static final class Reloj extends Clock {
        final AtomicReference<Runnable> siguiente = new AtomicReference<>();
        @Override public ZoneId getZone(){return ZoneOffset.UTC;}
        @Override public Clock withZone(ZoneId z){return Clock.fixed(instant(),z);}
        @Override public Instant instant(){var tarea=siguiente.getAndSet(null); if(tarea!=null)tarea.run(); return Instant.EPOCH;}
    }
    static void esperar(CountDownLatch l) {
        try { assertTrue(l.await(5,TimeUnit.SECONDS)); }
        catch(InterruptedException ex){Thread.currentThread().interrupt();throw new AssertionError(ex);}
    }
}

package es.uclm.esi.iso2.integracion.cu16;

import static es.uclm.esi.iso2.contratos.EstadoModificacion.CAMBIO_APLICADO;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU16_GENERAR_INFORMES;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.integracion.cu16.EntornoInformesCu16.MEDICO_AGENDA;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas.ConInformesOperativos;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ComposicionSeguridad;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteService;
import es.uclm.esi.iso2.servicio.OperacionesCitas;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos;

/** Lanzador gráfico de pruebas para las comprobaciones manuales de CU16. */
public final class DemoInformesOperativosCu16 {
    private static final String USO = "Uso: DemoInformesOperativosCu16 <poblado|vacio|vacio-parcial|fallo|denegado>";

    private DemoInformesOperativosCu16() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException(USO);
        }
        preparar(args[0]).iniciar();
    }

    private static AplicacionCliente preparar(String modo) {
        if ("fallo".equals(modo)) {
            return prepararFalloDeLectura();
        }
        var entorno = new EntornoInformesCu16();
        switch (modo) {
            case "poblado" -> entorno.prepararTresBloques();
            case "vacio" -> { }
            case "vacio-parcial" -> entorno.prepararSolicitudPendiente();
            case "denegado" -> {
                entorno.prepararTresBloques();
                retirarPermiso(entorno.servidor);
            }
            default -> throw new IllegalArgumentException(USO);
        }
        var servidor = entorno.servidor;
        return AplicacionCliente.conInformesOperativos(servidor.sesiones(), servidor::informesOperativos);
    }

    private static void retirarPermiso(ConInformesOperativos servidor) {
        var sesiones = servidor.sesiones();
        var referencia = EntornoInformesCu16.abrir(sesiones, ADMINISTRADOR).referencia();
        try {
            var roles = servidor.rolesPermisos(referencia);
            var perfil = roles.consultarPermisosRol(ADMINISTRATIVO);
            var resultado = roles.retirarPermiso(ADMINISTRATIVO, CU16_GENERAR_INFORMES, perfil.revision());
            if (resultado.estado() != CAMBIO_APLICADO || resultado.perfil().permisos().contains(CU16_GENERAR_INFORMES)) {
                throw new IllegalStateException("No se pudo preparar la denegación de CU16.");
            }
        } finally {
            sesiones.cerrarSesion(referencia);
        }
    }

    private static AplicacionCliente prepararFalloDeLectura() {
        var agendas = new AgendasConFalloDeLectura();
        var solicitudes = new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "ECO"::equals);
        var operaciones = new OperacionesCitas(new RepositorioCitas(), solicitudes, agendas);
        var servidor = ComposicionSeguridad.ensamblarConInformesOperativos(
                new ProveedorSSOMock(), EntornoInformesCu16.semilla(),
                new GestionCitasPacienteService(operaciones),
                new ServicioInformesOperativos(operaciones, new RepositorioPruebasRealizadas()),
                (composicion, sesiones) -> composicion);
        new GestionAgendasMedicosImpl(agendas).habilitarHuecoAgenda(
                MEDICO_AGENDA, LocalDate.of(2030, 4, 16), LocalTime.of(8, 0), LocalTime.of(8, 15));
        return AplicacionCliente.conInformesOperativos(servidor.sesiones(), servidor::informesOperativos);
    }

    private static final class AgendasConFalloDeLectura extends RepositorioAgendasMedicos {
        private final AtomicBoolean primeraLectura = new AtomicBoolean(true);

        @Override
        public synchronized List<HuecoAgenda> listarHuecos() {
            if (primeraLectura.getAndSet(false)) {
                throw new IllegalStateException("Fallo de prueba al leer los huecos.");
            }
            return super.listarHuecos();
        }
    }
}

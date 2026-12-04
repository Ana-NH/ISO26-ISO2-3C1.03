
package es.uclm.esi.iso2.integracion.cu14;

import java.time.LocalDate;
import java.time.LocalTime;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;

import es.uclm.esi.iso2.controlador.GestionAgendasAdaptador;

import es.uclm.esi.iso2.integracion.ProveedorSSOMock;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;

import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;

import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;

public final class DemoGestionAgendasCu14 {

    private DemoGestionAgendasCu14() {
    }

    public static void main(String[] args) {

        var autenticacion = new AutenticacionSSOService(
                new ProveedorSSOMock());

        var repositorio = new RepositorioAgendasMedicos();

        cargarDatosDemostracion(repositorio);

        var servicioAgendas =
                new GestionAgendasMedicosImpl(repositorio);

        var contratosAgendas =
                new GestionAgendasAdaptador(servicioAgendas);

        AplicacionCliente.conGestionAgendas(
                autenticacion,
                contratosAgendas).iniciar();
    }

    private static void cargarDatosDemostracion(
            RepositorioAgendasMedicos repositorio) {

        LocalDate fecha = LocalDate.of(2026, 12, 4);

        guardarHueco(
                repositorio,
                "H-001",
                "MED-101",
                fecha,
                "09:00",
                "09:30",
                EstadoHueco.DISPONIBLE);

        guardarHueco(
                repositorio,
                "H-002",
                "MED-101",
                fecha,
                "09:30",
                "10:00",
                EstadoHueco.OCUPADO);

        guardarHueco(
                repositorio,
                "H-003",
                "MED-101",
                fecha,
                "10:00",
                "10:30",
                EstadoHueco.BLOQUEADO);

        guardarHueco(
                repositorio,
                "H-004",
                "MED-202",
                fecha,
                "11:00",
                "11:30",
                EstadoHueco.DISPONIBLE);
    }

    private static void guardarHueco(
            RepositorioAgendasMedicos repositorio,
            String idHueco,
            String idMedico,
            LocalDate fecha,
            String inicio,
            String fin,
            EstadoHueco estado) {

        HuecoAgenda hueco = new HuecoAgenda(
                idHueco,
                idMedico,
                fecha,
                LocalTime.parse(inicio),
                LocalTime.parse(fin));

        hueco.setEstado(estado);

        repositorio.guardar(hueco);
    }
}

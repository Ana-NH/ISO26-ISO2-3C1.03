package es.uclm.esi.iso2.persistencia;

import java.util.ArrayList;
import java.util.List;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

/** Registra las lecturas del informe y las delega en los almacenes reales. */
public final class LecturasCu16Observadas {
    private final List<String> lecturas = new ArrayList<>();

    public final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos() {
        @Override
        public synchronized List<HuecoAgenda> listarHuecos() {
            lecturas.add("agendas");
            return super.listarHuecos();
        }
    };
    public final RepositorioCitas citas = new RepositorioCitas() {
        @Override
        public synchronized List<Cita> listarCitas() {
            lecturas.add("citas");
            return super.listarCitas();
        }
    };
    public final RepositorioSolicitudesEnMemoria solicitudes =
            new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "TAC"::equals) {
                @Override
                public synchronized List<SolicitudPrueba> listarSolicitudes() {
                    lecturas.add("solicitudes");
                    return super.listarSolicitudes();
                }
            };
    public final RepositorioPruebasRealizadas realizaciones = new RepositorioPruebasRealizadas() {
        @Override
        public synchronized List<PruebaRealizada> listarRealizaciones() {
            lecturas.add("realizaciones");
            return super.listarRealizaciones();
        }
    };

    public List<String> lecturas() {
        return List.copyOf(lecturas);
    }
}

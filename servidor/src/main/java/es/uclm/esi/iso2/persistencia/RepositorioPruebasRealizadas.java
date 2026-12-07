package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.PruebaRealizada;

public class RepositorioPruebasRealizadas implements LecturaPruebasRealizadas {
    private final Map<String, PruebaRealizada> realizacionesPorCita = new LinkedHashMap<>();

    @Override
    public synchronized Optional<PruebaRealizada> buscarPorId(String idPrueba) {
        return realizacionesPorCita.values().stream()
                .filter(prueba -> prueba.getIdPrueba().equals(idPrueba))
                .findFirst();
    }

    @Override
    public synchronized Optional<PruebaRealizada> buscarPorCita(String idCita) {
        return Optional.ofNullable(realizacionesPorCita.get(idCita));
    }

    @Override
    public synchronized List<PruebaRealizada> consultarPorPaciente(String dniPaciente) {
        return realizacionesPorCita.values().stream()
                .filter(prueba -> prueba.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    @Override
    public synchronized List<PruebaRealizada> listarRealizaciones() {
        return List.copyOf(realizacionesPorCita.values());
    }

    public synchronized void insertar(PruebaRealizada prueba) {
        Objects.requireNonNull(prueba);
        if (prueba.getIdCita() == null) {
            throw new IllegalArgumentException("La realización debe estar vinculada a una cita.");
        }
        if (realizacionesPorCita.containsKey(prueba.getIdCita()) || buscarPorId(prueba.getIdPrueba()).isPresent()) {
            throw new IllegalStateException("Ya existe una realización con esa cita o identificador.");
        }
        realizacionesPorCita.put(prueba.getIdCita(), prueba);
    }

    public final synchronized void restaurarAusencia(String idCita, String idPrueba) {
        PruebaRealizada registrada = realizacionesPorCita.get(idCita);
        if (registrada != null && registrada.getIdPrueba().equals(idPrueba)) {
            realizacionesPorCita.remove(idCita);
        }
    }
}

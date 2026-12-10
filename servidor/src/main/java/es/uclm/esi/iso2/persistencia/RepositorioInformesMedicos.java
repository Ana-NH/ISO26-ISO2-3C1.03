package es.uclm.esi.iso2.persistencia;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes;
import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.modelo.InformeMedico;

public class RepositorioInformesMedicos {
    public record ResultadoInsercion(InformeMedico informe, boolean creado) { }

    private final Map<String, InformeMedico> informes = new HashMap<>();

    public synchronized Optional<InformeMedico> buscar(String idPrueba) {
        return Optional.ofNullable(informes.get(idPrueba));
    }

    public final synchronized InformeMedico insertar(InformeMedico candidato) {
        return insertarConResultado(candidato).informe();
    }

    public final synchronized ResultadoInsercion insertarConResultado(InformeMedico candidato) {
        InformeMedico anterior = informes.get(candidato.idPrueba());
        if (anterior != null) {
            if (anterior.equivale(candidato)) {
                return new ResultadoInsercion(anterior, false);
            }
            throw new ErrorInformesImagenes(CodigoErrorInformesImagenes.CONFLICTO);
        }
        antesDePublicar();
        informes.put(candidato.idPrueba(), candidato);
        return new ResultadoInsercion(candidato, true);
    }

    protected void antesDePublicar() { }
}

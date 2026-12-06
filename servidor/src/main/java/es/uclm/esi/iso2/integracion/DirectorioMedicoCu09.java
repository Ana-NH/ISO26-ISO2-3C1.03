package es.uclm.esi.iso2.integracion;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Identidades canónicas de un único directorio sintético, configurado por el servidor. */
public final class DirectorioMedicoCu09 implements ResolutorIdentidadRealizacion {
    private final Map<String, String> porDni;
    private final Set<String> claves;

    public DirectorioMedicoCu09(Map<String, String> porDni) {
        this.porDni = Map.copyOf(porDni);
        this.claves = Set.copyOf(this.porDni.values());
        if (claves.size() != this.porDni.size() || claves.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Directorio profesional incoherente.");
        }
    }

    @Override
    public Optional<String> resolverIdMedicoAutorizado(String dniAutenticado) {
        return Optional.ofNullable(porDni.get(dniAutenticado));
    }

    public boolean acredita(String clave) {
        return clave != null && claves.contains(clave);
    }
}

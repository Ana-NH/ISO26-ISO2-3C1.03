package es.uclm.esi.iso2.integracion;

@FunctionalInterface
public interface ValidadorDicom {
    String verificar(byte[] contenido, CatalogoImagenesSinteticas.Vinculo vinculo);
}

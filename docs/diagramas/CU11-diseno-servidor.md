# CU11 / RF11 — Diseño del servidor y contratos

## Alcance

Consulta agregada de solicitudes del médico autenticado: volumen y estado de solicitudes, tiempos medios hasta cita y realización, distribución de uso estimado de recursos y adherencia a prescripciones de seguimiento.

## Componentes reales

- Contrato (contratos): GestionEstadisticasMedico, FiltroEstadisticasMedicoDto, EstadisticasSolicitudesMedicoDto, DetalleTiempoEsperaMedicoDto y DetalleUsoRecursoMedicoDto.
- Adaptador: GestionEstadisticasMedicoAdaptador, implementa el contrato y recibe por constructor ServicioEstadisticasMedico, ServicioSesiones y ResolutorIdentidadProfesional.
- Servicio: ServicioEstadisticasMedico, recibe por constructor los repositorios de solicitudes, citas, pruebas realizadas y prescripciones, además de CatalogoTiposPrueba.
- Persistencia e integración: se reutilizan RepositorioSolicitudes, RepositorioCitas, RepositorioPruebasRealizadas, RepositorioPrescripcionesSeguimiento y el catálogo de tipos de prueba.

## Flujo y seguridad

1. El adaptador rechaza el filtro nulo.
2. ServicioSesiones.admitirMedico(referenciaSesion) valida sesión y rol médico.
3. ResolutorIdentidadProfesional.resolverIdMedicoAutorizado(dni) resuelve el identificador profesional.
4. Si el filtro contiene otro identificador, se rechaza; el adaptador crea un filtro efectivo ligado al médico autenticado.
5. El servicio consulta los repositorios y calcula los agregados; devuelve exclusivamente DTOs del módulo contratos.

No existe una clase PoliticaAutorizacion inyectada en el constructor actual del adaptador: la autorización observada se realiza mediante ServicioSesiones y ResolutorIdentidadProfesional. El servicio calcula tiempos en días, y el uso de recursos es una estimación por modalidad; no representa telemetría real del equipo.

## Diagramas y pruebas

- [Diseño servidor (PlantUML)](CU11-diseno-servidor.puml)
- [Secuencia servidor (PlantUML)](CU11-secuencias-servidor.puml)
- [Casos de prueba servidor](../pruebas/CU11-casos-prueba.md)

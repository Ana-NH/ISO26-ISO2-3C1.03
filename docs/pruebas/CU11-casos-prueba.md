# CU11 / RF11 · Casos de prueba del servidor

## 1. Objetivo y alcance

Verificar el cálculo agregado de estadísticas de las solicitudes del médico autenticado y la protección de la consulta mediante sesión e identidad profesional.

**Contrato:** `GestionEstadisticasMedico`.

**Componentes de producción:**
- `es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico`
- `es.uclm.esi.iso2.controlador.GestionEstadisticasMedicoAdaptador`
- `es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto`
- `es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto`

El adaptador implementa directamente el contrato Java. No se ha localizado en la implementación CU11 un `ComandoEstadisticasMedico`, una `RespuestaEstadisticasMedico` ni un despachador de comandos específico; por tanto, no se documentan como componentes implementados.

## 2. Pruebas unitarias del servicio

Clase: `servidor/src/test/java/es/uclm/esi/iso2/servicio/ServicioEstadisticasMedicoTest.java`.

| ID | Método JUnit real | Escenario y resultado esperado | Resultado CI |
|---|---|---|---|
| CP-SV-01 | `constructorRechazaDependenciasNulas` | Cada repositorio y el catálogo son obligatorios; el constructor rechaza dependencias nulas. | Superado · 6 pruebas de la clase |
| CP-SV-02 | `calcularEstadisticasValidaParametros` | Rechaza filtro nulo, identificador médico nulo/vacío y rango de fechas invertido. | Superado · incluido en CP-SV |
| CP-SV-03 | `calcularEstadisticasSinDatosDevuelveCeros` | Sin solicitudes devuelve contadores y medias a cero y desgloses vacíos. | Superado · incluido en CP-SV |
| CP-SV-04 | `calcularEstadisticasCompletasTiemposRecursosYAdherencia` | Comprueba estados, medias en días, desglose por prioridad/modalidad y adherencia con datos controlados. | Superado · incluido en CP-SV |
| CP-SV-05 | `filtrarPorModalidadPrioridadYFechasFuncionaCorrectamente` | Verifica filtros de modalidad, prioridad y extremos de fechas. | Superado · incluido en CP-SV |
| CP-SV-06 | `dtoGarantizaInmutabilidadDeColecciones` | Comprueba listas no nulas e inmutabilidad de las colecciones del DTO. | Superado · incluido en CP-SV |

## 3. Pruebas unitarias del adaptador y autorización

Clase: `servidor/src/test/java/es/uclm/esi/iso2/controlador/GestionEstadisticasMedicoAdaptadorTest.java`.

| ID | Método JUnit real | Escenario y resultado esperado | Resultado CI |
|---|---|---|---|
| CP-AD-01 | `constructorRechazaDependenciasNulas` | Rechaza servicio, sesiones o resolutor de identidad nulos. | Superado · 6 pruebas de la clase |
| CP-AD-02 | `rechazaFiltroNulo` | Rechaza la petición sin filtro antes de consultar el servicio. | Superado · incluido en CP-AD |
| CP-AD-03 | `rechazaSesionInvalidaORolNoMedico` | Rechaza una sesión no admitida o cuyo rol no sea médico. | Superado · incluido en CP-AD |
| CP-AD-04 | `rechazaMedicoSinIdentidadProfesionalAutorizada` | Rechaza una sesión médica sin identificador profesional resoluble. | Superado · incluido en CP-AD |
| CP-AD-05 | `rechazaConsultaDeOtroMedico` | Impide que el médico autenticado consulte el identificador de otro profesional. | Superado · incluido en CP-AD |
| CP-AD-06 | `permiteConsultaAutorizadaConIdExplicitoOImplicito` | Acepta el filtro sin identificador o con el identificador propio y fuerza la identidad resuelta por servidor. | Superado · incluido en CP-AD |

## 4. Técnicas, límites y cobertura del diseño

- **Clases de equivalencia verificadas por los tests:** filtro válido/nulo; identificador profesional propio/ajeno/no resoluble; sesión admitida/no admitida; datos disponibles/sin datos.
- **Valores límite:** fechas inicial y final iguales, rango invertido, identificador vacío y dependencias nulas.
- **Seguridad:** sesión inválida y rol no médico, identidad no resoluble y consulta de otro médico.
- **Sesión revocada:** se comprueba en la prueba de integración cliente-servidor `EstadisticasMedicoClienteIntegracionTest`, no en esta clase unitaria.
- **Sesión expirada:** no se ha localizado un caso de prueba CU11 que fuerce explícitamente el vencimiento temporal de una sesión.
- **Concurrencia del servicio/repositorios:** no se ha localizado una prueba CU11 específica de concurrencia del lado servidor.
- **Each-Use / Pairwise:** los catálogos existentes no contienen matrices formales ni cálculo de pares factibles. No se asigna porcentaje de cobertura combinatoria.
- **Restauración ante fallo:** se comprueban validaciones y denegaciones; no se ha localizado un escenario específico de fallo de repositorio que acredite restauración.
- **Prueba manual:** no se ha localizado recorrido MAN-XX con captura asociada.

## 5. Resultados automatizados y trazabilidad

Evidencia de GitHub Actions:

| Ejecución | Commit de la rama probada | Job | Resultado CU11 en Surefire |
|---|---|---|---|
| [PR servidor #171 · run #175](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49194665885) | [`17985ad`](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/17985adf3647878ee9b48085ff9305639db7dd7d) | [151337695082](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49194665885/job/151337695082) | Servicio 6/6 y adaptador 6/6 |
| [Último push a develop · run #182](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49282016010) | [`042cf25`](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/042cf25e11673054560580496e9703901cc6c02d) | [151627005835](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49282016010/job/151627005835) | Servicio 6/6 y adaptador 6/6 |

El job #182 terminó en `success`; el módulo servidor registró 3.047 pruebas, sin fallos, errores ni omitidas. Este total es del módulo completo, no de CU11.

La ejecución de JaCoCo `check` terminó correctamente en CI. Los logs consultados no publican los contadores por clase ni el porcentaje específico de CU11. Los porcentajes de líneas y ramas deben extraerse del CSV JaCoCo de una ejecución local reproducible; no se infieren del estado verde del job.

La workflow ejecuta `mvn -B verify`; no se ha localizado una ejecución PMD CPD en estos jobs. El porcentaje de duplicación de CU11 queda pendiente de medición.

## 6. Fuentes

- [Servicio de producción](../servidor/src/main/java/es/uclm/esi/iso2/servicio/ServicioEstadisticasMedico.java)
- [Adaptador de producción](../servidor/src/main/java/es/uclm/esi/iso2/controlador/GestionEstadisticasMedicoAdaptador.java)
- [Contrato compartido](../contratos/src/main/java/es/uclm/esi/iso2/contratos/GestionEstadisticasMedico.java)
- [Prueba del servicio](../servidor/src/test/java/es/uclm/esi/iso2/servicio/ServicioEstadisticasMedicoTest.java)
- [Prueba del adaptador](../servidor/src/test/java/es/uclm/esi/iso2/controlador/GestionEstadisticasMedicoAdaptadorTest.java)
- [Secuencia del servidor](CU11-secuencias-servidor.puml)
- [Diseño del servidor](CU11-diseno-servidor.puml)

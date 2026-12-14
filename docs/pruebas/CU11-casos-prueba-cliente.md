# CU11 / RF11 · Diseño y resultados de pruebas del cliente

## 1. Objetivo y alcance

Verificar el cliente Swing MVC para consultar estadísticas de solicitudes, tiempos de espera, uso estimado de recursos y adherencia al seguimiento del médico. La etapa cliente cubre vista, controlador asíncrono, enlace autenticado de sesión, navegación y composición de `AplicacionCliente`.

Las pruebas unitarias Swing construyen componentes sin abrir ventanas y ejecutan interacciones en el EDT. La prueba cliente-servidor está separada en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu11/EstadisticasMedicoClienteIntegracionTest.java`, donde se compone el cliente con el servidor real en una misma JVM.

El cliente envía `idMedico = null`; el adaptador resuelve la identidad profesional a partir de la referencia de sesión. El contrato Java compartido no representa por sí mismo un transporte de red.

## 2. Técnicas aplicadas y clases de equivalencia

- **Clases de equivalencia:** sesión médica válida, sesión ausente, rol distinto de médico y contrato no vinculado; filtros válidos e inválidos; resultado correcto, nulo y excepción.
- **Valores límite:** filtros vacíos, fechas iguales, límites inclusivos, rango invertido y resultados vacíos/no vacíos.
- **EDT y asincronía:** creación/interacción en EDT y ejecución del contrato fuera del EDT mediante `SwingWorker`.
- **Concurrencia cliente:** bloqueo de una segunda consulta mientras hay un trabajo activo y descarte de respuestas tardías al invalidar contexto o cambiar sesión.
- **Seguridad:** sesión/rol en el cliente como control de navegación y autorización definitiva en el adaptador servidor.

No se ha localizado una matriz formal Each-Use ni Pairwise para CU11. Tampoco hay cálculo documentado del porcentaje de pares factibles cubiertos; no se asigna un porcentaje.

## 3. Casos de prueba de vista

Clase: `cliente/src/test/java/es/uclm/esi/iso2/cliente/vista/VistaEstadisticasMedicoTest.java`.

| ID | Método JUnit real | Escenario |
|---|---|---|
| CP-VI-01 | `estadoInicial` | Componentes, filtros, indicadores, tablas y estado inicial. |
| CP-VI-02 | `leeYLimpiaFiltros` | Lectura de fechas/modalidad/prioridad y limpieza. |
| CP-VI-03 | `renderizaResumenYDesgloses` | Presentación del DTO, indicadores y tablas no editables. |
| CP-VI-04 | `diferenciaMensajesYCarga` | Mensajes informativos/de error/de éxito y estado de carga. |

## 4. Casos de prueba del controlador

Clase: `cliente/src/test/java/es/uclm/esi/iso2/cliente/controlador/ControladorEstadisticasMedicoTest.java`.

| ID | Método JUnit real | Escenario |
|---|---|---|
| CP-CO-01 | `activaMedicoYConsultaInicial` | Activa sesión médica y ejecuta la consulta inicial. |
| CP-CO-02 | `rechazaAccesosNoAutorizados` | Rechaza ausencia de sesión, rol distinto o contrato no disponible. |
| CP-CO-03 | `enviaFiltrosValidos` | Envía fechas, modalidad y prioridad, dejando identidad al servidor. |
| CP-CO-04 | `validaFechasSinLlamarAlContrato` | Rechaza formato inválido y rango invertido antes de invocar contrato. |
| CP-CO-05 | `bloqueaConsultaConcurrente` | No inicia una segunda petición mientras hay una activa. |
| CP-CO-06 | `manejaFallosYNotificaAcceso` | Gestiona fallo de consulta y denegación de seguridad. |
| CP-CO-07 | `protegeConsultaInactivaYLimpiaResultados` | Impide consultar sin contexto y limpia resultados al desactivar. |
| CP-CO-08 | `trataFalloLanzamientoCancelacionYResultadoNulo` | Trata fallo al lanzar SwingWorker, cancelación y respuesta nula. |
| CP-CO-09 | `descartaResultadoSiCambiaSesionTrasLaConsulta` | Descarta respuesta si cambia la sesión durante la consulta. |

Surefire registra 15 invocaciones para esta clase en la CI consultada; el número de invocaciones puede superar el de métodos por pruebas parametrizadas.

## 5. Navegación y composición

Clase: `cliente/src/test/java/es/uclm/esi/iso2/cliente/configuracion/NavegacionEstadisticasMedicoTest.java`.

| ID | Método JUnit real | Escenario |
|---|---|---|
| CP-NA-01 | `rechazaRegistroDuplicado` | Impide registrar dos veces la tarjeta CU11. |
| CP-NA-02 | `controlaVisibilidadPorRolYAcceso` | Muestra la opción solo en el área médica y con acceso disponible. |
| CP-NA-03 | `activaYDesactivaLaTarjeta` | Comprueba callbacks de entrada y salida. |
| CP-NA-04 | `componeAutenticacionNavegacionYConsulta` | Compone inicio de sesión, vinculación del contrato, navegación y consulta. |

## 6. Integración cliente-servidor

Clase: `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu11/EstadisticasMedicoClienteIntegracionTest.java`.

| ID | Escenario | Invocaciones CI |
|---|---|---:|
| CP-IN-01 | Inicio de sesión médica, carga inicial, filtros y lectura de resultados calculados por el servicio real. | 1 |
| CP-IN-02 | Ocultación de tarjeta y ausencia de vinculación del contrato para roles no médicos (`ADMINISTRATIVO`, `PACIENTE`). | 2 |
| CP-IN-03 | Revocación de sesión en servidor y denegación de la siguiente consulta del cliente. | 1 |
| **Total** | | **4** |

La integración se ejecuta en una única JVM mediante la interfaz compartida. No acredita comunicación por red ni integración con sistemas hospitalarios externos.

## 7. Resultados automatizados contrastados

### CI de las PR y último push a develop

| Ejecución | Commit | Job | Cliente | Servidor | Resultado |
|---|---|---|---:|---:|---|
| [PR servidor #171 · run #175](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49194665885) | [`17985ad`](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/17985adf3647878ee9b48085ff9305639db7dd7d) | [151337695082](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49194665885/job/151337695082) | 1.861 | 2.989 | Success |
| [PR cliente #172 · run #177](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49247903652) | [`a178a43`](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/a178a432bb352385fcbbacf117eacbabe879254d) | [151510370393](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49247903652/job/151510370393) | 1.884 | 2.993 | Success |
| [Push a develop · run #182](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49282016010) | [`042cf25`](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/042cf25e11673054560580496e9703901cc6c02d) | [151627005835](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49282016010/job/151627005835) | 1.884 | 3.047 | Success |

En el job #182, Surefire informa para CU11: vista 4/4, controlador 15/15, navegación 4/4, servicio 6/6, adaptador 6/6 e integración cliente-servidor 4/4. Total de invocaciones CU11 observadas en ese job: **39**, todas sin fallos, errores ni omitidas.

El total del reactor observado en el job #182 es **4.931 pruebas** (1.884 cliente + 3.047 servidor), con cero fallos, cero errores y cero omitidas. El módulo `contratos` no aporta un conjunto independiente de pruebas Surefire en este job.

### JaCoCo, PMD CPD y verificación manual

- El job #182 ejecuta `jacoco:report` y `jacoco:check` en los módulos evaluados y finaliza correctamente. No se ha recuperado un artefacto JaCoCo del job; por ello no se reproducen porcentajes exactos por clase ni globales desde CI.
- Las métricas locales previas incluidas en versiones anteriores de este catálogo no se atribuyen al commit `042cf25` sin disponer de los CSV de esa ejecución.
- No se ha localizado una ejecución PMD CPD asociada a las PR #171/#172 ni al run #182. La duplicación queda pendiente de medición.
- Existe el lanzador `DemoEstadisticasMedicoCu11` en `src/test`, pero no se ha localizado evidencia explícita de ejecución manual, acta MAN-XX ni captura gráfica. No se declara verificación manual superada.
- La integración prueba revocación; no se ha localizado un escenario CU11 específico de expiración temporal de sesión.

## 8. Versiones del corte actual

| POM | Versión en develop del commit `042cf25` |
|---|---|
| Padre | `0.6.0-SNAPSHOT` |
| `contratos/pom.xml` | `0.12.0-SNAPSHOT` |
| `servidor/pom.xml` | `1.12.0-SNAPSHOT` |
| `cliente/pom.xml` | `1.19.2-SNAPSHOT` |

La ejecución CI usa `mvn -B verify` con Java 21. El modo headless se establece para el cliente en su POM y puede forzarse desde la línea de comandos.

## 9. Fuentes

- [Vista](../cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaEstadisticasMedico.java)
- [Controlador](../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorEstadisticasMedico.java)
- [Navegación](../cliente/src/main/java/es/uclm/esi/iso2/cliente/navegacion/NavegadorAplicacion.java)
- [Composición](../cliente/src/main/java/es/uclm/esi/iso2/cliente/configuracion/AplicacionCliente.java)
- [Pruebas de vista](../cliente/src/test/java/es/uclm/esi/iso2/cliente/vista/VistaEstadisticasMedicoTest.java)
- [Pruebas de controlador](../cliente/src/test/java/es/uclm/esi/iso2/cliente/controlador/ControladorEstadisticasMedicoTest.java)
- [Pruebas de navegación](../cliente/src/test/java/es/uclm/esi/iso2/cliente/configuracion/NavegacionEstadisticasMedicoTest.java)
- [Prueba de integración](../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu11/EstadisticasMedicoClienteIntegracionTest.java)
- [Lanzador de demostración](../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu11/DemoEstadisticasMedicoCu11.java)
- [Secuencia cliente](CU11-secuencias-cliente.puml)
- [Diseño cliente](CU11-diseno-cliente.puml)

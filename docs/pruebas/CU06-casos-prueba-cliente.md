# Diseño de pruebas del cliente de CU06

## Objetivo y alcance

Verificar RF06 en la vista Swing y el controlador, desde la entrada de datos
hasta la presentación de la respuesta del contrato compartido. Se usan la vista
y el controlador reales, una referencia de sesión controlada y un doble del
contrato. Las interacciones Swing se ejecutan en el EDT y sin ventanas.

## Parámetros y matrices

En Each-Use, V significa texto válido para presentación, E vacío y B solo
espacios. U, P y O representan URGENTE, PREFERENTE y ORDINARIO. La ausencia de
prioridad se representa con N. La matriz parte de una sesión médica vigente.

| Caso | DNI | Código | Indicación | Justificación | Prioridad | Esperado |
|---|---|---|---|---|---|---|
| EU-00 / PW-01 | V | V | V | V | U | Una llamada |
| EU-01 | E | V | V | V | U | Validación local |
| EU-02 | B | V | V | V | U | Validación local |
| EU-03 | V | E | V | V | U | Validación local |
| EU-04 | V | B | V | V | U | Validación local |
| EU-05 | V | V | E | V | U | Validación local |
| EU-06 | V | V | B | V | U | Validación local |
| EU-07 | V | V | V | E | U | Validación local |
| EU-08 | V | V | V | B | U | Validación local |
| EU-09 | V | V | V | V | N | Validación local |
| EU-10 / PW-03 | V | V | V | V | P | Una llamada |
| EU-11 / PW-05 | V | V | V | V | O | Una llamada |

Cada categoría aparece en su columna. Cada fila inválida altera un solo
parámetro, conserva el borrador y realiza cero llamadas.

| Each-Use de acceso con datos completos | Esperado |
|---|---|
| Sesión médica vigente / PW-01 | Una llamada |
| Sin sesión | Cero llamadas y mensaje de acceso |
| PACIENTE | Cero llamadas y mensaje de acceso |
| ADMINISTRATIVO | Cero llamadas y mensaje de acceso |
| ADMINISTRADOR | Cero llamadas y mensaje de acceso |
| Otra instancia de MEDICO después de activar | Cero llamadas y mensaje de acceso |

Pairwise usa dos niveles por campo textual, 0 para texto simple y 1 para el
mismo texto rodeado de espacios. Ambos pasan la validación de presencia del
cliente. El doble confirma el envío para comprobar que el DTO conserva el
contenido exacto. Los espacios u otros datos del escenario no implican
aceptación por el servidor real.

| Fila | DNI | Código | Indicación | Justificación | Prioridad |
|---|---|---|---|---|---|
| PW-01 | 0 | 0 | 0 | 0 | U |
| PW-02 | 1 | 1 | 1 | 1 | U |
| PW-03 | 0 | 0 | 1 | 1 | P |
| PW-04 | 1 | 1 | 0 | 0 | P |
| PW-05 | 0 | 1 | 0 | 1 | O |
| PW-06 | 1 | 0 | 1 | 0 | O |

El verificador compara los pares observados con el producto cartesiano de
cada pareja de columnas. Espera 24 pares entre campos de texto y 24 entre
texto y prioridad, 48 en total. Esta cobertura combinatoria es independiente
de JaCoCo.

## Casos funcionales y de ciclo de vida

| Caso | Estímulo | Resultado esperado |
|---|---|---|
| VIS-01 | Construir el panel | Formulario, prioridad y mensaje vacíos. Controles habilitados. |
| VIS-02 | Escribir valores con espacios y saltos de línea | Los getters devuelven exactamente lo escrito. |
| VIS-03 | Seleccionar cada prioridad después de otra | Solo la última opción queda marcada. |
| VIS-04 | Limpiar un formulario lleno con mensaje | Se borran campos, selección y mensaje. |
| VIS-05 | Marcar la operación en curso y terminarla | Se bloquean y restauran campos, prioridades y botones. |
| VIS-06 | Mostrar validación, error y confirmación | Texto correspondiente, con el identificador y estado en la confirmación. |
| CTL-01 | Ejecutar las filas PW | Una llamada fuera del EDT, DTO exacto, formulario limpio y confirmación real. |
| CTL-02 | Ejecutar las filas EU inválidas | Cero llamadas, mensaje y borrador conservado. |
| CTL-03 | Ejecutar las filas de acceso | Se rechazan todas las sesiones sin acceso. |
| CTL-04 | Rechazo de datos, fallo de estado, otro fallo o resultado nulo | Una llamada, mensaje seguro, borrador conservado y controles restaurados. |
| CTL-05 | Limpiar manualmente | Se limpian formulario y mensaje sin registrar. |
| CTL-06 | Pulsar varias veces mientras el doble mantiene el envío pendiente | Una llamada y controles bloqueados hasta terminar. |
| CTL-07 | Desactivar antes de completar | Se limpia al salir. El resultado tardío no altera el panel. |
| CTL-08 | Eliminar la sesión o sustituirla por otra instancia médica sin desactivar y completar | Se descarta el resultado, se limpia el borrador, se sale del estado de envío y se muestra el aviso de sesión. Se rechazan nuevos envíos hasta una nueva activación. Una sola llamada al contrato. |
| CTL-09 | Salir y volver a entrar mientras la primera llamada está pendiente | Se bloquea un segundo envío. La respuesta antigua no altera el nuevo borrador, el mensaje ni los controles. Después puede enviarse otra solicitud. |
| CTL-10 | Repetir iniciar y activar | Un listener por acción y una llamada por envío. |

Los latches ordenan la entrada y salida del doble en los escenarios
concurrentes. Las esperas del EDT tienen límite. La prueba consulta en el EDT
el indicador interno del controlador para sincronizarse con la finalización,
incluidos los contextos anteriores en los que la vista no recibe ninguna
actualización que pueda usarse como señal de término.

## Hallazgos y resolución pendiente

- **CTL-08.** Corregido. Al completarse el registro en el contexto actual,
  una sesión ausente o sustituida provoca la desactivación del formulario.
  Se borra el borrador, se restaura el estado visual y se muestra que no
  se pudo confirmar el registro. El trabajo enviado al servidor no se
  cancela. Una finalización de un contexto anterior solo libera el bloqueo
  interno de envío.
- **CTL-04.** El rechazo de datos muestra un mensaje seguro pero genérico que
  no identifica el campo ni la corrección. La validación local solo indica la
  necesidad de completar el formulario. Para mejorar el rechazo del servidor,
  acordar errores de validación estructurados o mensajes explícitamente aptos
  para el usuario antes de presentar detalles del contrato.
- Las pruebas aíslan el cliente. Quedan pendientes el recorrido con la navegación
  común, CU00 y el adaptador real, así como la resolución y autorización
  efectiva de la identidad médica en producción. La navegación debe
  desactivar y retirar el panel al perderse o sustituirse la sesión. Esto
  incluye los periodos sin un registro pendiente, cuando no hay finalización
  que detecte el cambio. El escenario usa el campo
  de texto para el código de prueba y no integra CU17.

## Resultados de ejecución

Ejecución del 3 de diciembre de 2026 con Temurin 21.0.4, compilación
`release 21` y `mvn -o "-Dmaven.repo.local=C:/Users/ramos/.m2/repository" -pl cliente -am test jacoco:report`
en una copia temporal. Resultado final de Maven: `BUILD SUCCESS`.

| Suite | Ejecutadas | Superadas | Fallidas | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Vista CU06 | 8 | 8 | 0 | 0 | 0 |
| Controlador CU06 | 32 | 32 | 0 | 0 | 0 |
| Regresión existente del cliente | 176 | 176 | 0 | 0 | 0 |
| Total | 216 | 216 | 0 | 0 | 0 |

Las matrices superaron el chequeo automatizado, incluidos los 48 pares
exigidos. Las dos variantes de CTL-08 comprobaron la corrección y CTL-09
confirmó que se protege el formulario nuevo y se puede registrar después.

| Alcance JaCoCo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Vista de CU06 | 110/110 (100 %) | 8/8 (100 %) |
| Controlador de CU06, incluido SwingWorker | 73/77 (94,81 %) | 32/34 (94,12 %) |
| Total cliente CU06 | 183/187 (97,86 %) | 40/42 (95,24 %) |
| Módulo cliente completo | 696/739 (94,18 %) | 190/204 (93,14 %) |

Las cifras de CU06 corresponden a los contadores por archivo fuente del
informe XML. El total del módulo corresponde al contador raíz del informe.

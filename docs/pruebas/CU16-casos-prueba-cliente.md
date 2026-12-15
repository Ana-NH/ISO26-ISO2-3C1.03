# Diseño de casos de prueba — CU16 Cliente

## 1. Información general

- Caso de uso: CU16 — Generar informes operativos.
- Requisito funcional: RF16.
- Módulo y versión: `cliente` 1.18.1-SNAPSHOT.
- Actor: personal administrativo.
- Issues: #166 (cliente) y #164 (servidor).
- Rama: `feature/CU16-cliente`.
- Alcance: etapa 2, modelos de tabla y panel Swing.
- Decisiones: D-0012 y D-0013.
- Referencias: apartado 9 de la Guía de implementación del cliente, [casos de CU00 Cliente](CU00-casos-prueba-cliente.md) y [casos de CU16 Servidor](CU16-casos-prueba.md).

## 2. Objetivo

Verificar la presentación de los tres bloques de `InformeOperativoDto`, la sustitución de resultados, la conservación de ceros, la edición deshabilitada y la ejecución de una sola acción por pulsación.

## 3. Elementos objeto de prueba

- `ModeloTablaOcupacionAgendas`, `ModeloTablaDisponibilidadEspera` y `ModeloTablaCancelaciones`.
- `VistaInformesOperativos`.

## 4. Estrategia de pruebas

JUnit Jupiter ejecuta las clases reales de presentación con DTO ficticios. La preparación, la interacción y las aserciones Swing se ejecutan en el EDT, sin abrir ventanas. Los contadores observan la ejecución de callbacks. Los estados de carga, error y acceso denegado se aplican mediante la API pública de la vista.

## 5. Clases de equivalencia y datos de prueba

- Resultado de una sección: lista vacía o con filas. Un cero en una fila sigue siendo un dato.
- Prioridad: `ORDINARIO`, `URGENTE` y `PREFERENTE`.
- Estado global: carga, error, acceso denegado o limpieza.
- Estado previo de la vista: las tres secciones con filas, o solo espera con filas y avisos visibles en las otras dos.
- Acción: Actualizar, Volver y Cerrar sesión. Se comprueba el registro inicial y el registro repetido. Durante la carga también se intenta pulsar Actualizar.

En las pruebas de vista las filas son `(MED-001, 5, 0, 1)` para ocupación, `(ORDINARIO, 2, 2, 1, 0)` para espera y `(TAC, 0)` para cancelaciones. Los números representan los recuentos en el orden de las columnas.

## 6. Diseño Each-Use

CPC01–CPC04 comprueban todas las columnas y las tres prioridades. CPC05–CPC12 ejercitan las dos clases de lista para cada sección. CPC13–CPC20 ejercitan los cuatro estados globales. CPC21 y CPC22 pulsan las tres acciones.

## 7. Diseño Pairwise de la vista

CPC05–CPC12 usan el producto completo de tres factores binarios. Así se cubren las cuatro combinaciones de valores de cada par de secciones y se comprueba también que las tres puedan quedar vacías a la vez. Todos parten de un panel con las tres tablas pobladas.

| Caso | Entrada de ocupación | Entrada de espera | Entrada de cancelaciones | Resultado esperado |
|---|---|---|---|---|
| CPC05 | Vacía | Vacía | Vacía | Tres avisos de vacío |
| CPC06 | Vacía | Vacía | Con fila | Avisos de ocupación y espera |
| CPC07 | Vacía | Con fila | Vacía | Avisos de ocupación y cancelaciones |
| CPC08 | Vacía | Con fila | Con fila | Aviso de ocupación |
| CPC09 | Con fila | Vacía | Vacía | Avisos de espera y cancelaciones |
| CPC10 | Con fila | Vacía | Con fila | Aviso de espera |
| CPC11 | Con fila | Con fila | Vacía | Aviso de cancelaciones |
| CPC12 | Con fila | Con fila | Con fila | Todos los avisos ocultos |

Cada sección poblada mantiene una fila de solo lectura y muestra el cero del DTO. Cada sección vacía queda sin filas y muestra su aviso. El mensaje global queda en blanco y Actualizar se habilita.

## 8. Casos de prueba de los modelos

| Caso | Precondición y entrada | Resultado esperado | Técnica | Método JUnit en `ModelosTablaInformesOperativosTest` |
|---|---|---|---|---|
| CPC01 | Modelo de ocupación vacío. Cargar `(MED-B, 50, 0, 7)` y `(MED-A, 0, 3, 0)`. Vaciar la lista de origen y después el modelo. | Cuatro columnas en orden (`String` y tres `Long`), valores íntegros, edición rechazada y eventos de cambio con 2 y 0 filas. | Each-Use de columnas, límite cero y transición | `ocupacionProyectaMedicoYRecuentos` |
| CPC02 | Modelo de espera vacío. Cargar `(ORDINARIO, 14, 12, 4, 0)` y `(URGENTE, 1, 0, 0, 0)`. Vaciar la lista de origen y después el modelo. | Cinco columnas en orden (`PrioridadDto` y cuatro `Long`), valores íntegros, edición rechazada y eventos de cambio con 2 y 0 filas. | Each-Use de columnas y prioridades, límite cero y transición | `esperaProyectaPrioridadYDisponibilidadDeFechas` |
| CPC03 | Modelo de cancelaciones vacío. Cargar `(TAC, 0)` y `(ECO, 4)`. Vaciar la lista de origen y después el modelo. | Dos columnas en orden (`String` y `Long`), valores íntegros, edición rechazada y eventos de cambio con 2 y 0 filas. | Each-Use de columnas, límite cero y transición | `cancelacionesProyectaTipoYRecuento` |
| CPC04 | Modelo de espera vacío asociado a una `JTable`. Cargar `(PREFERENTE, 9, 7, 3, 1)`. | La tabla conserva el enum y los cuatro recuentos. El renderizador de la primera columna muestra «PREFERENTE». | Each-Use de prioridades y comprobación de renderizado | `esperaRepresentaPrioridadPreferente` |

## 9. Casos de cambio de estado y acciones

Para CPC13–CPC20 preparar un panel con las tres tablas pobladas (completo) o con filas solo en espera y dos avisos visibles (mixto). La entrada es una llamada al método del estado indicado. En todos los casos las tres tablas quedan sin filas, los tres avisos de vacío se ocultan y Volver y Cerrar sesión siguen habilitados.

| Caso | Estado previo | Entrada | Mensaje esperado | Actualizar |
|---|---|---|---|---|
| CPC13 | Completo | `mostrarCarga()` | Consultando informes operativos… | Deshabilitado |
| CPC14 | Mixto | `mostrarCarga()` | Consultando informes operativos… | Deshabilitado |
| CPC15 | Completo | `mostrarError()` | No se han podido consultar los informes operativos | Habilitado |
| CPC16 | Mixto | `mostrarError()` | No se han podido consultar los informes operativos | Habilitado |
| CPC17 | Completo | `mostrarAccesoDenegado()` | No tienes acceso a los informes operativos | Deshabilitado |
| CPC18 | Mixto | `mostrarAccesoDenegado()` | No tienes acceso a los informes operativos | Deshabilitado |
| CPC19 | Completo | `limpiar()` | En blanco | Deshabilitado |
| CPC20 | Mixto | `limpiar()` | En blanco | Deshabilitado |

CPC13–CPC20 cubren todas las parejas de estado global y estado previo con `VistaInformesOperativosTest.limpiaDatosYConfiguraAccionesEnEstadosGlobales(Estado, boolean)`. Las filas aparecen en el mismo orden que en `@CsvSource`, con `true` para completo y `false` para mixto. CPC05–CPC12 corresponden, en el orden de la matriz, a los argumentos de `VistaInformesOperativosTest.presentaCadaSeccionSegunSusFilas(boolean, boolean, boolean)`. «Con fila» corresponde a `true`.

| Caso | Precondición y entrada | Resultado esperado | Técnica | Método JUnit en `VistaInformesOperativosTest` |
|---|---|---|---|---|
| CPC21 | Panel recién creado y un callback por acción. Cargar un informe, pulsar Actualizar, pasar a carga y pulsar las tres acciones. | Actualizar comienza deshabilitado. Se llama una vez tras el resultado y cero veces durante la carga. Volver y Cerrar sesión se llaman una vez cada uno. | Each-Use de acciones y transición de estado | `delegaLasAccionesYBloqueaActualizarDuranteLaCarga` |
| CPC22 | Panel con resultado y un callback inicial por acción. Sustituir cada callback y volver a registrar el mismo sustituto. Pulsar cada botón una vez. | Cada callback vigente se ejecuta una vez. Ningún callback sustituido se ejecuta. | Regresión de acumulación de listeners y Each-Use de acciones | `reemplazaLosCallbacksAlRegistrarlosDeNuevo` |

## 10. Resultados de ejecución

- Fecha de finalización: 13/12/2026, 22:29:49 (Europe/Madrid).
- Rama: `feature/CU16-cliente`. Base Git `a9cd393` con los cambios locales de las etapas 1 y 2.
- Comando: `mvn -B -o -pl cliente -am clean verify`.
- Entorno: Java 21 y JUnit Jupiter 6.1.3.
- Resultado de Maven: `BUILD SUCCESS`. Se superaron los controles JaCoCo configurados.

| Casos | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| CPC01–CPC04, modelos | 4 | 4 | 0 | 0 | 0 |
| CPC05–CPC12, resultados por sección | 8 | 8 | 0 | 0 | 0 |
| CPC13–CPC20, cambios de estado | 8 | 8 | 0 | 0 | 0 |
| CPC21–CPC22, acciones | 2 | 2 | 0 | 0 | 0 |
| Total CU16, incluido en el cliente | 22 | 22 | 0 | 0 | 0 |
| Suite completa del cliente | 1823 | 1823 | 0 | 0 | 0 |

La ejecución aislada de CPC22 antes de la corrección detectó tres invocaciones de callbacks sustituidos donde se esperaban cero. CPC22 pasó en la verificación limpia posterior.

Los XML de Surefire en `cliente/target/surefire-reports/` confirman las 22 invocaciones. JaCoCo registró la siguiente cobertura en `cliente/target/site/jacoco/jacoco.xml`:

| Ámbito | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente | 7300/7753 (94,16 %) | 2540/3069 (82,76 %) |
| Los tres modelos y la vista de CU16 | 147/150 (98,00 %) | 19/22 (86,36 %) |

## 11. Observaciones y limitaciones

Los casos de esta etapa verifican la presentación y la delegación a callbacks. La autorización del servidor, la consulta real desde la tarjeta y la navegación quedan fuera del ámbito de estas pruebas. La prueba de vinculación a la sesión de la etapa 1 se conserva en su ubicación previa, en el paquete `servicio` del módulo servidor. La verificación del cliente no la ejecuta. La revisión visual manual del panel queda pendiente.

## 12. Diseño de pruebas de ControladorInformesOperativos

Los casos CPC23–CPC45 se implementan en `ControladorInformesOperativosTest`. Los resultados del apartado 10 corresponden a la ejecución histórica de CPC01–CPC22. El apartado 12.7 recoge la verificación de esta etapa.

### 12.1. Referencias y criterios observables

- [ControladorAuditoria](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorAuditoria.java) sirve de referencia para obtener la fachada de la sesión, iniciar la consulta al activar, impedir una segunda consulta en la misma activación y comprobar la vigencia de la respuesta por sesión, fachada y activación.
- [ControladorGestionAgendas](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorGestionAgendas.java) verifica el rol `ADMINISTRATIVO` y la identidad de la sesión. Ambos precedentes ejecutan la operación mediante `SwingWorker.doInBackground` y actualizan la vista en el EDT.
- [SesionUsuario](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo/SesionUsuario.java) es un record cuyo valor es el rol. Dos instancias del mismo rol son iguales por valor. Para vincular y comprobar la vigencia de la fachada se usa la identidad de la instancia, como hace [ControladorAutenticacion.informesOperativosDe](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorAutenticacion.java).
- [GestionInformesOperativos](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/GestionInformesOperativos.java) recibe un [FiltroInformeOperativoDto](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/FiltroInformeOperativoDto.java) sin campos. Cada consulta debe enviar un filtro no nulo equivalente a `new FiltroInformeOperativoDto()`. El resultado es un informe con tres resúmenes que se presentan con sus valores originales.
- La [ruta protegida de CU16](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/RutaProtegida.java) exige `ADMINISTRATIVO` y `CU16_GENERAR_INFORMES`. [ComposicionSeguridad](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/ComposicionSeguridad.java) lanza `SecurityException` cuando la admisión falla, antes de generar el informe. El [adaptador de CU16](../../servidor/src/main/java/es/uclm/esi/iso2/controlador/GestionInformesOperativosAdaptador.java) propaga esa excepción y exige un filtro no nulo. La [suite de seguridad del servidor](../../servidor/src/test/java/es/uclm/esi/iso2/servicio/GestionInformesOperativosCu16SeguridadTest.java) cubre, entre otros, rol incorrecto, retirada de permiso y revocación. CU16 carece de los códigos de error de CU19.
- El rechazo local por sesión o fachada ausente impide iniciar la llamada. En una consulta iniciada, `SecurityException` se presenta con [`mostrarAccesoDenegado()`](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaInformesOperativos.java) y un fallo técnico con `mostrarError()`. Se comprueba el tipo de la causa de la operación asíncrona y el mensaje público de la vista. Los textos internos de las excepciones se usan como marcadores para verificar que no se muestran.

### 12.2. Preparación y sincronización

[`ControladorInformesOperativosTest`](../../cliente/src/test/java/es/uclm/esi/iso2/cliente/controlador/ControladorInformesOperativosTest.java) prueba el controlador y el panel reales. Inyecta un proveedor de sesión, un resolvedor de fachada y un doble del contrato que captura los argumentos y devuelve un DTO preparado o lanza una excepción. Los callbacks de prueba registran Volver y Cerrar sesión. El de cierre deja el proveedor sin sesión para reproducir el efecto local del cierre común.

La preparación, las acciones Swing y las lecturas de la vista se ejecutan en el EDT, sin abrir ventanas. El doble registra el hilo de cada invocación. Los observadores de los tres modelos y de las propiedades del mensaje y de Actualizar registran el hilo de los cambios. Las esperas del hilo de JUnit tienen plazo acotado y se basan en señales de entrada al contrato, liberación, fin físico y estado `DONE`. Para observar `DONE` incluso si el desenlace no produce cambios visibles, la prueba obtiene el worker por reflexión, como la prueba de CU19. Las aserciones de presentación usan el panel real. El doble puede seguir bloqueado tras la cancelación, y CPC28 comprueba por separado que el EDT responde mientras la consulta espera.

Se reutilizan los datos de vista del apartado 5 como **informe A**. El **informe B** usa las filas `(MED-002, 2, 1, 0)`, `(PREFERENTE, 9, 7, 3, 1)` y `(ECO, 4)`. El **informe vacío** contiene los tres resúmenes con listas vacías. El **informe mixto** usa las filas de B en ocupación y espera y una lista de cancelaciones vacía. Para probar errores se usará una `SecurityException` y, como fallo técnico inesperado, una `IllegalStateException`.

### 12.3. Admisión, delegación y carga

| Caso | Precondiciones | Entrada | Resultado esperado | Técnica | Método JUnit |
|---|---|---|---|---|---|
| CPC23 | Sesión `ADMINISTRATIVO` activa con fachada ligada a esa instancia. | Comprobar disponibilidad sin abrir el panel. | El acceso local está disponible, el resolvedor recibe la misma instancia y el contrato registra cero consultas. | Each-Use de admisión | `disponibleConFachadaDeLaSesionAdministrativa` |
| CPC24 | Proveedor sin sesión actual. | Comprobar disponibilidad e intentar activar el panel. | Acceso local indisponible, cero resoluciones de fachada y cero consultas. La vista no entra en carga ni presenta resultados. | Each-Use de sesión ausente | `rechazaEntradaSinSesion` |
| CPC25 | Sesión de `PACIENTE`, `MEDICO` o `ADMINISTRADOR`. El resolvedor señalaría si se invocara. | Comprobar disponibilidad e intentar activar, una variante por rol. | Acceso local indisponible en las tres variantes, cero resoluciones de fachada y cero consultas. La vista no entra en carga ni presenta resultados. | Each-Use de roles distintos de `ADMINISTRATIVO` | `rechazaEntradaDeOtroRol` |
| CPC26 | Sesión administrativa válida. El resolvedor devuelve `Optional.empty()`. | Comprobar disponibilidad e intentar activar. | Acceso local indisponible, sin consulta, sin carga y sin filas anteriores. | Each-Use de fachada ausente | `rechazaEntradaSinFachadaVinculada` |
| CPC27 | El panel muestra A. La sesión o su fachada deja de estar disponible antes del clic. | Pulsar Actualizar, en una variante por cada pérdida de acceso. | Ninguna consulta adicional sobre la fachada anterior. La vista queda sin datos anteriores y sin posibilidad de refrescar esa activación. | Each-Use de pérdida de acceso y transición | `revalidaAccesoAntesDeActualizar` |
| CPC28 | Sesión administrativa y fachada vigentes. La llamada queda retenida hasta que JUnit la libere y responde A. | Activar y, con el contrato aún retenido, ejecutar una acción de control en el EDT. Liberar después la respuesta. | Una llamada con filtro no nulo equivalente al DTO vacío, fuera del EDT. Durante la espera, el EDT sigue operativo, hay mensaje de carga, las tres tablas están vacías, Actualizar está deshabilitado y Volver y Cerrar sesión siguen habilitados. Al terminar aparecen las filas de A y los cambios observados de filas, mensaje y habilitación ocurren en el EDT. | Concurrencia y delegación | `consultaFueraDelEdtYActualizaLaVistaEnElEdt` |
| CPC29 | Primera consulta de la activación retenida y estado de carga observado. | Intentar pulsar Actualizar repetidamente antes de liberar la consulta. | Una sola invocación y una sola consulta pendiente en esa activación. Al completar se presenta un único resultado y Actualizar recupera el estado correspondiente. | Límite de concurrencia y regresión | `impideConsultasSimultaneasEnLaMismaActivacion` |

### 12.4. Diseño Pairwise de disparador, desenlace y vigencia

Para **Entrada**, empezar con sesión administrativa y fachada vigentes y activar el panel. Para **Actualizar**, partir de A ya presentado y pulsar el botón. El único aumento permitido en el contador es una llamada con el filtro vacío al contrato de esa sesión. Se retiene esta nueva operación hasta que el contexto sea **vigente** o esté **desactivado** explícitamente. Las ocho filas cubren todas las parejas de disparador (2), desenlace (4) y vigencia (2). A y B pertenecen a la misma clase «informe con filas». B permite distinguir una respuesta nueva del informe anterior durante el refresco. El método JUnit es `presentaSoloDesenlacesVigentes(String, Disparador, Desenlace, Vigencia)`. Su primer argumento es el CPC y el índice de invocación sigue el orden de la tabla.

| Caso | Entrada | Respuesta del contrato | Contexto al finalizar | Resultado esperado | Técnica |
|---|---|---|---|---|---|
| CPC30 | Entrada | Informe con filas (A) | Vigente | Las tres tablas reproducen columnas y valores de A, incluidos los ceros. Avisos de vacío ocultos, mensaje global en blanco y Actualizar habilitado. | Pairwise |
| CPC31 | Entrada | Informe vacío | Desactivado | Se mantiene la vista limpia, sin avisos de vacío tardíos. | Pairwise |
| CPC32 | Entrada | `SecurityException` | Vigente | Mensaje de acceso denegado, tres tablas limpias y Actualizar deshabilitado. | Pairwise |
| CPC33 | Entrada | `IllegalStateException` | Desactivado | Se mantiene la vista limpia, sin mensaje ni habilitación tardía de Actualizar. | Pairwise |
| CPC34 | Actualizar | Informe con filas (B) | Desactivado | Tras la limpieza no aparecen filas ni avisos de B. | Pairwise |
| CPC35 | Actualizar | Informe vacío | Vigente | Desaparecen las filas de A, se muestran los tres avisos de vacío, el mensaje global queda en blanco y Actualizar se habilita. | Pairwise |
| CPC36 | Actualizar | `SecurityException` | Desactivado | Se mantiene la vista limpia, sin mensaje tardío de acceso denegado. | Pairwise |
| CPC37 | Actualizar | `IllegalStateException` | Vigente | Mensaje técnico genérico, tres tablas limpias y Actualizar habilitado para reintentar. | Pairwise |

En las filas vigentes se mantienen disponibles Volver y Cerrar sesión. En las filas desactivadas, una vez comprobada la limpieza, el desenlace tardío no modifica filas, avisos, mensaje ni disponibilidad de Actualizar. En ambos tipos de fila se comprueba que las excepciones no exponen sus detalles internos.

### 12.5. Acciones, reentrada y cambio de acceso

| Caso | Precondiciones | Entrada | Resultado esperado | Técnica | Método JUnit |
|---|---|---|---|---|---|
| CPC38 | Panel activo con A presentado y la misma sesión vigente. El siguiente refresco devuelve el informe mixto. | Pulsar Actualizar una vez. | Una consulta adicional. Ocupación y espera muestran los valores nuevos de B. Cancelaciones pierde la fila antigua y muestra su aviso de vacío. Los demás avisos permanecen ocultos. | Transición de resultado con vacío parcial | `actualizarSustituyeElInformeYPresentaElVacioParcial` |
| CPC39 | Primera consulta vigente termina con error técnico. El siguiente intento devuelve B. | Pulsar Actualizar tras observar el error. | Una consulta adicional, transición por carga y presentación de B. El mensaje de error desaparece. | Recuperación y transición | `permiteReintentarTrasErrorTecnico` |
| CPC40 | Una consulta vigente devuelve `SecurityException` y la fachada queda disponible para una nueva activación. | Intentar pulsar Actualizar en la misma activación y después activar de nuevo. | Actualizar se bloquea, se conserva la denegación y las acciones comunes siguen disponibles. La nueva activación permite una sola consulta, que en este caso devuelve y muestra B. | Regresión de reintento tras denegación | `bloqueaActualizarTrasDenegacionEnLaMismaActivacion` |
| CPC41 | Consulta retenida con el panel activo. El callback de navegación registra la salida. | Pulsar Volver una vez y terminar la consulta retenida con A. | Se delega una sola vuelta al área administrativa, sin cierre de sesión. Se limpia la vista al salir y la respuesta tardía no la repuebla. | Each-Use de salida y carrera | `volverDelegaLaSalidaYDescartaLaRespuestaPendiente` |
| CPC42 | Consulta retenida con el panel activo. El arnés de cierre común registra la salida y deja el proveedor sin sesión. | Pulsar Cerrar sesión una vez y terminar la consulta retenida con A. | Se delega una sola solicitud de cierre al mecanismo de CU00. Al salir se limpia la vista y se descarta la respuesta tardía. El cierre efectivo en servidor corresponde a la prueba de integración de la etapa 1. | Each-Use de salida y carrera | `cerrarSesionDelegaEnCu00YDescartaLaRespuestaPendiente` |
| CPC43 | Consulta A retenida. La sesión y la fachada siguen siendo las mismas. | Desactivar, reentrar e iniciar B. Completar en orden A→B y B→A, en dos variantes. | La salida limpia el panel y la reentrada inicia una sola consulta vigente. Si A acaba primero, B sigue en carga y Actualizar continúa deshabilitado. Si A acaba después, se conserva B. El único informe que llega a la vista tras reentrar es B. | Transición de activación y orden de finalización | `reentradaDescartaLaActivacionAnteriorEnAmbosOrdenes` |
| CPC44 | Consulta A retenida. La tarjeta aún no ha recibido una notificación explícita de salida. | Sustituir la sesión por otra instancia `ADMINISTRATIVO` igual por valor, o retirar la sesión. Completar A. | El resultado no se publica al dejar de coincidir la instancia. Con nueva sesión y fachada disponible, una activación posterior usa la sesión nueva y solo publica su informe B. El contador de la fachada anterior no aumenta. | Each-Use de cambio de sesión e identidad | `descartaLaRespuestaAlCambiarOPerderLaSesion` |
| CPC45 | Consulta A retenida y misma instancia de sesión. La tarjeta sigue activa. | Sustituir la fachada por otra asociada a esa sesión y completar A. | La vista no presenta A. Al activar de nuevo, se consulta la fachada sustituta con el filtro vacío y se publica B. | Regresión de cambio de fachada | `descartaLaRespuestaAlSustituirLaFachada` |

### 12.6. Decisiones de implementación y límites

- [`ControladorInformesOperativos`](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorInformesOperativos.java) recibe el panel, el proveedor de sesión, el resolvedor de fachada y los dos callbacks de salida. Al pulsar Volver o Cerrar sesión limpia e invalida el panel antes de ejecutar el callback correspondiente. El cableado y la comprobación del destino real quedan para la integración de la tarjeta.
- Una pérdida de sesión o fachada detectada antes del refresco o al terminar una consulta limpia el panel y deja Actualizar deshabilitado. La política de redirección pertenece a la navegación común.
- Una denegación bloquea el refresco durante la activación en curso. Una nueva activación con sesión y fachada disponibles vuelve a consultar. Desactivar desconecta el worker activo y llama a `cancel(true)`. Una respuesta tardía se descarta por identidad de worker, sesión o fachada según el contexto.

### 12.7. Resultados de ejecución de la etapa 3

- Fecha de finalización: 13/12/2026, 22:54:49 (Europe/Madrid).
- Rama: `feature/CU16-cliente`. Base Git `a9cd393` con los cambios locales de CU16-cliente.
- Comando: `mvn -B -o -pl cliente -am clean verify`.
- Entorno: Java 21 y JUnit Jupiter 6.1.3.
- Resultado: `BUILD SUCCESS`. Se superaron los controles JaCoCo configurados.

| Casos | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| CPC23–CPC29, admisión, delegación y carga | 10 | 10 | 0 | 0 | 0 |
| CPC30–CPC37, matriz Pairwise | 8 | 8 | 0 | 0 | 0 |
| CPC38–CPC45, acciones, reentrada y cambio de acceso | 10 | 10 | 0 | 0 | 0 |
| Total del controlador (23 casos de diseño) | 28 | 28 | 0 | 0 | 0 |
| Regresión de CU16, CPC01–CPC22 | 22 | 22 | 0 | 0 | 0 |
| Suite completa del cliente | 1851 | 1851 | 0 | 0 | 0 |

Las ejecuciones adicionales corresponden a las tres variantes de CPC25 y a dos variantes por caso en CPC27, CPC43 y CPC44. El informe de Surefire está en `cliente/target/surefire-reports/TEST-es.uclm.esi.iso2.cliente.controlador.ControladorInformesOperativosTest.xml`.

| Ámbito JaCoCo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| `ControladorInformesOperativos`, incluido su worker y record interno | 66/73 (90,41 %) | 26/30 (86,67 %) |
| Módulo cliente | 7365/7825 (94,12 %) | 2566/3099 (82,80 %) |

La cobertura procede de `cliente/target/site/jacoco/jacoco.xml`. La prueba de vinculación de etapa 1 reside en el reactor del servidor y no se ejecutó en esta verificación. Quedan fuera de la etapa 3 el cableado en `NavegadorAplicacion` y la prueba de extremo a extremo con el servicio real.

## 13. Pruebas de navegación común de CU16

Se comprueban el navegador y la composición reales del cliente en el EDT, sin abrir ventanas. Las pruebas de composición inyectan dobles de `GestionSesiones` y de `GestionInformesOperativos`. Cada fachada registra la referencia vinculada y el filtro recibido. Este alcance corresponde al apartado 8 de la guía.

| Caso | Precondiciones y entrada | Resultado esperado | Técnica | Método JUnit |
|---|---|---|---|---|
| CPC46 | Navegador con CU16 registrado. Intentar registrarlo de nuevo. | Se rechaza el segundo registro, se conserva la tarjeta original y hay un solo botón de entrada con un listener. | Regresión de registro duplicado | `rechazaRegistroDuplicadoSinCrearOtraTarjeta` |
| CPC47 | Composición con CU16 y sin sesión. Iniciar sesión con cada rol en una ejecución independiente. | Solo `ADMINISTRATIVO` ve el acceso y obtiene la fachada. Se rechazan los clics sobre el botón fuera de su área. Para el administrativo, entrar activa una única consulta con la referencia de CU00 y el filtro vacío. | Each-Use de roles y sesión ausente | `limitaElAccesoALaSesionAdministrativa` |
| CPC48 | Composición sin proveedor de CU16. Iniciar sesión administrativa. | El área común está disponible y no se registra la tarjeta ni la opción de CU16. | Each-Use de montaje | `omiteCu16CuandoNoEstaConfigurado` |
| CPC49 | Composición con CU14 y CU16, y sesión administrativa. Visitar agendas, volver, entrar en CU16, volver y reentrar. | Las dos opciones comparten el área administrativa. Volver limpia los informes y conserva la sesión. La reentrada usa el mismo panel y genera una sola consulta nueva. | Transición de tarjeta y regresión de coexistencia | `comparteElAreaAdministrativaConAgendasYUnaSolaTarjeta` |
| CPC50 | Navegador directamente en el área administrativa sin acceso a CU16 o con una vista activa. Salir por un cambio de tarjeta ajeno a sus botones. | Sin fachada no se entra. Con fachada, el cambio de tarjeta llama una sola vez al callback de desactivación. | Partición de acceso y transición | `deniegaLaEntradaSinFachadaYNotificaLaSalidaExterna` |
| CPC51 | Consulta retenida con el panel CU16 visible. Pulsar Cerrar sesión y después liberar la respuesta. | Se vuelve a la pantalla de CU00, se cierra una sola vez la referencia autenticada, se oculta la opción y no reaparecen filas tras terminar la consulta. Un nuevo inicio de sesión usa su propia referencia. | Transición de sesión y carrera | `cierraLaSesionComunYDescartaLaConsultaPendiente` |
| CPC52 | Las cinco opciones administrativas están registradas. Distribuir el panel común a 520 × 390 y mostrar el área administrativa. | El botón de CU16 queda visible y dentro de los límites de su fila y del panel. | Valor límite de presentación | `mantieneAccesiblesLosInformesConElAreaAdministrativaCompleta` |

### 13.1. Resultados de navegación

- Fecha de finalización: 13/12/2026, 23:04:32 (Europe/Madrid).
- Rama: `feature/CU16-cliente`. Base Git `a9cd393` con los cambios locales de CU16-cliente.
- Comando: `mvn -B -o -pl cliente -am clean verify` con Java 21.
- Resultado: `BUILD SUCCESS`. Se superaron los controles JaCoCo configurados.

| Ámbito | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| `NavegadorInformesOperativosTest` (CPC46, CPC50, CPC52) | 3 | 3 | 0 | 0 | 0 |
| `AplicacionClienteInformesOperativosTest` (CPC47–CPC49, CPC51) | 7 | 7 | 0 | 0 | 0 |
| Regresión de CU16 (CPC01–CPC45) | 50 | 50 | 0 | 0 | 0 |
| Suite completa del cliente | 1861 | 1861 | 0 | 0 | 0 |

CPC47 se ejecutó una vez por cada rol. Los informes Surefire están en `cliente/target/surefire-reports/`. JaCoCo registró 7415/7870 líneas (94,22 %) y 2586/3117 ramas (82,96 %) en el cliente.

Esta ejecución del apartado 8 se limitó al cliente. El apartado 14 recoge la verificación posterior con el servidor real. La comprobación de dimensiones se ejecutó sin ventana y la revisión visual manual queda pendiente.

## 14. Integración cliente-servidor de CU16

Las pruebas del apartado 10 se sitúan en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu16/`. Conforme a D-0013, montan en una JVM la aplicación Swing común, la vista y el controlador reales, la sesión protegida, el adaptador y el servicio real de informes. Usan la composición de citación en memoria para preparar los informes por sus contratos, y el proveedor SSO de pruebas. Un observador de la fachada registra la referencia, el filtro y el hilo, y devuelve el resultado real o propaga su excepción. El caso técnico usa el ensamblaje real de seguridad y un repositorio de agendas que falla en una única lectura y delega las demás en el repositorio en memoria.

[`EntornoInformesCu16`](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu16/EntornoInformesCu16.java) llama al montaje interno de `AplicacionCliente` por reflexión para probar el panel sin abrir el `JFrame`, como en la integración de CU19. Las acciones y lecturas Swing se ejecutan en el EDT y las esperas tienen un plazo acotado. La prueba principal compara tanto el DTO obtenido del adaptador como las celdas que muestra la vista con los valores esperados del escenario.

| Caso | Precondiciones y entrada | Resultado esperado | Técnica | Método JUnit en `Cu16InformesOperativosSwingIntegracionTest` |
|---|---|---|---|---|
| CPC53 | Sesión administrativa. Preparar tres solicitudes citadas, una pendiente, una realización, una cancelación y un hueco bloqueado por los contratos del montaje real. Abrir CU16. | Las tres tablas reproducen el DTO calculado por el servidor, con ceros donde faltan huecos o fechas. El servicio se invoca fuera del EDT y los cambios de las tres tablas y del estado ocurren en el EDT. | Recorrido satisfactorio y valores límite | `presentaLosTresBloquesRealesYConservaLosCeros` |
| CPC54 | Montaje sin datos o con una solicitud ordinaria pendiente sin citas ni huecos. Abrir CU16 una vez por variante. | Con el montaje vacío se muestran tres avisos. Con la solicitud pendiente aparece la fila `(ORDINARIO, 1, 1, 0, 0)` y quedan visibles solo los avisos de ocupación y cancelaciones. | Each-Use de vacío completo y parcial | `distingueLasListasVaciasDelInformeReal` |
| CPC55 | La sesión administrativa muestra un informe. Otro usuario, con rol `ADMINISTRADOR`, retira el permiso real de CU16. Pulsar Actualizar. | El servidor lanza `SecurityException`. La vista limpia las tres tablas, presenta acceso denegado y deshabilita Actualizar. | Transición de autorización y error funcional | `muestraLaDenegacionRealAlRetirarElPermiso` |
| CPC56 | Sesión administrativa y un hueco disponible. La primera lectura de agendas falla en la infraestructura inyectada. Abrir y reintentar. | El fallo sale del servicio protegido y la vista presenta un mensaje genérico, con tablas limpias y opción de reintento. El segundo intento consulta el mismo servicio y muestra el hueco disponible y los recuentos cero. | Inyección de fallo y recuperación | `permiteReintentarTrasUnFalloDelRepositorio` |
| CPC57 | Autenticar por CU00 como `PACIENTE`, `MEDICO` o `ADMINISTRADOR`. Intentar abrir CU16 y consultar directamente la ruta protegida con la misma referencia. | La opción permanece oculta, el cliente no consulta y la fachada real devuelve `SecurityException` para cada rol. | Each-Use de roles excluidos | `deniegaLaRutaRealYLaEntradaDesdeOtrosRoles` |
| CPC58 | Sesión administrativa con informe poblado. Abrir, pulsar Volver, reentrar y pulsar Cerrar sesión. Iniciar una sesión nueva. | Volver limpia el panel y conserva la primera referencia. Cerrar sesión devuelve a CU00 y revoca la fachada anterior en servidor. La nueva sesión consulta con una referencia distinta. | Transiciones de tarjeta y sesión | `vuelveYRevocaLaFachadaAlCerrarSesion` |

### 14.1. Resultados de ejecución

La ejecución específica de CU16 del 13/12/2026 a las 23:11:27 (Europe/Madrid) acabó con `BUILD SUCCESS`. Pasaron las 9 invocaciones de [`Cu16InformesOperativosSwingIntegracionTest`](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu16/Cu16InformesOperativosSwingIntegracionTest.java) y 23 de vinculación, integración, seguridad y coherencia de CU16 servidor. CPC54 tiene una invocación por variante y CPC57 se ejecuta una vez por cada rol excluido. Hubo cero fallos, errores u omisiones.

La verificación limpia del reactor terminó el 13/12/2026 a las 23:15:09 (Europe/Madrid) con `BUILD SUCCESS`. Se ejecutó `mvn -B -o -pl servidor -am clean verify` con Java 21 en `feature/CU16-cliente`, base Git `a9cd393` y los cambios locales de CU16. Se superaron los controles JaCoCo configurados.

| Ámbito | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Integración CU16, CPC53–CPC58 (incluida en servidor) | 9 | 9 | 0 | 0 | 0 |
| Cliente | 1861 | 1861 | 0 | 0 | 0 |
| Servidor | 2977 | 2977 | 0 | 0 | 0 |
| Total del reactor | 4838 | 4838 | 0 | 0 | 0 |

| Ámbito JaCoCo de la suite completa | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente | 7415/7870 (94,22 %) | 2586/3117 (82,96 %) |
| Servidor | 3485/3577 (97,43 %) | 1651/1820 (90,71 %) |
| `ServicioInformesOperativos` | 39/39 (100 %) | 8/12 (66,67 %) |
| `GestionInformesOperativosAdaptador` | 16/16 (100 %) | Sin ramas |

Las cifras proceden de los XML de Surefire y JaCoCo generados en los directorios `target` de ambos módulos. Son datos de la verificación completa del reactor. La integración usa repositorios en memoria y llamadas Java dentro de la misma JVM. La verificación excluye la comunicación de red, el SSO externo real y la demostración gráfica del apartado 11.

## Regresión de transición 1.0.1

La extracción de `CabeceraInforme` conserva la cabecera de acciones y la conservación de filas, tipos de columnas y notificaciones de ModeloTablaInforme. La selección Surefire `*InformesOperativos*,*EstadisticasGlobales*` cubre las vistas afectadas. Véanse la [matriz del lanzador](Transicion-1.0.1.md) y las [mediciones de la PR #202](../Informe-1.0.1.md) para distinguir la validación local de la revisión humana pendiente.

# Diseño de casos de prueba — CU12 Cliente

## 1. Identificación

| Campo | Valor |
|---|---|
| Caso de uso | CU12 — Gestionar la modificación, alta y baja de pacientes |
| Requisito | RF12 |
| Actor principal | Personal administrativo |
| Fase e iteración | Elaboración, iteración 1 |
| Release objetivo | `v0.1.0` |
| Módulo y versión | `cliente`, `1.1.0-SNAPSHOT` |
| Rama y base de diseño | `feature/CU12-cliente`, commit `8421674` |
| Implementación de referencia | `12eddee` contratos y adaptador, `c462d1c` cliente Swing, `8421674` navegación común |
| Entorno previsto | Java 21, JUnit Jupiter 6 y JaCoCo |
| Estado | Diseño para revisión humana. Pruebas específicas pendientes de implementación y ejecución. |

RF12 asigna la gestión de pacientes al personal administrativo. El issue #76 incluye la consulta por DNI, la integración con CU00, la validación de entradas y la confirmación de los resultados. El contrato y los casos del servidor precisan las reglas de duplicidad, modificación de pacientes activos y baja lógica. La confirmación previa a la baja forma parte de la interfaz implementada. [RF12 en la Wiki](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Requisitos-y-casos-de-uso) · [Issue #76](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/76) · [PR del servidor #65](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/65)

## 2. Objetivo y alcance

Verificar que el personal administrativo puede consultar, dar de alta, modificar y dar de baja lógicamente a un paciente desde la aplicación Swing común. Las pruebas deben comprobar la presentación de los resultados, la conservación de las reglas del servidor y el manejo de operaciones pendientes cuando se abandona CU12 o cambia la sesión.

El diseño sigue D-0012 para ejercitar el servicio real y D-0013 para componer cliente y servidor mediante contratos Java en una JVM. Las pruebas de CU00 aportan el patrón de integración, sincronización con el EDT y uso del SSO simulado. Las 108 pruebas del servidor CU12 aportan las expectativas de negocio y se conservan como regresión. [DECISIONS.md](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/8421674/DECISIONS.md) · [Diseño de pruebas de CU00 cliente](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/8421674/docs/pruebas/CU00-casos-prueba-cliente.md) · [Diseño de pruebas de CU12 servidor](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/8421674/docs/pruebas/CU12-casos-prueba.md)

## 3. Clases y métodos objeto de prueba

| Componente | Métodos o comportamiento observable |
|---|---|
| `EstadoGestionPacientes` | `modo()`, `pacienteSeleccionado()`, `operacionEnCurso()`, `prepararAlta()`, `seleccionar(...)`, `limpiar()` y `establecerOperacionEnCurso(...)`. |
| `VistaGestionPacientes` | `leerDniBusqueda()`, `leerFormulario()`, registro de listeners, `mostrarPaciente(...)`, `prepararFormularioAlta(...)`, `limpiarFicha()`, `limpiarFormulario()`, `actualizarControles(...)`, `confirmarBaja(...)`, `mostrarMensaje(...)` y `mostrarError(...)`. |
| `ControladorGestionPacientes` | Constructor, `iniciar()`, `activar()`, `desactivar()` y acciones disparadas desde los controles. Se observa la delegación al contrato y el resultado del `SwingWorker` a través de la vista. |
| `GestionPacientes`, `DatosPacienteDto`, `PacienteDto` | Las cuatro operaciones públicas, ausencia mediante `Optional`, componentes de los records y estabilidad de las fichas devueltas. |
| `GestionPacientesAdaptador` | Constructor y las cuatro operaciones. El mapeo privado se verifica mediante la respuesta pública. |
| `NavegadorAplicacion` | Constructor, `registrarGestionPacientes(...)`, `mostrarInicioSesion()`, `mostrarVistaSegunRol(...)`, tarjeta visible y callbacks de entrada y salida. |
| `AplicacionCliente` | Constructores de uno y dos argumentos, composición de CU00 y CU12, e inyección de la instancia `GestionPacientes`. |
| Colaboradores reales | `ControladorAutenticacion`, `SesionUsuario`, `AutenticacionSSOService`, `GestionPacientesAdministrativoImpl` y `RepositorioPacientes`. |

## 4. Datos y particiones de equivalencia

Cada caso usa datos ficticios y parte de un estado conocido. Las pruebas que usan el servicio real disponen de un repositorio nuevo por caso o fila.

| Dato | Valor de referencia |
|---|---|
| DNI objetivo | `TEST001` |
| Otro DNI | `TEST002` |
| Datos iniciales | `Ana`, `Prueba Uno`, `1990-05-14`, `600000001`, `ana@example.test` |
| Datos de alta o modificación | `Bea`, `Prueba Dos`, `2000-02-29`, `600000002`, `bea@example.test` |
| Ficha inactiva | Paciente registrado y dado de baja mediante el servicio real |
| Sesiones | Administrativa, paciente, médico, administrador y ausente. Para detectar cambios entre dos sesiones administrativas se crean dos instancias distintas de `SesionUsuario`. |

### 4.1 Entradas de Swing y de la frontera Java

| Variable | Clases Swing | Clases del contrato y representantes |
|---|---|---|
| DNI | `V` texto no blanco, `E` vacío, `B` blanco. La modificación usa el DNI fijo de la ficha. | `V`, `E`, `B` y `N` nulo. Representantes `TEST001`, `""`, `" "` y `null`. |
| Nombre, apellidos, teléfono y correo | `V`, `E`, `B`, por separado para cada campo. | `V`, `E`, `B`, `N`, por separado para cada componente. `V` usa el valor de referencia de cada campo. |
| Fecha de nacimiento | `V` ISO válida (`2000-02-29`), `E` (`""`), `B` (`" "`), `F` forma ilegible para el parser (`29/02/2000`) e `I` fecha imposible con forma ISO (`1900-02-29`). | `V` (`LocalDate.of(2000, 2, 29)`) y `N` (`null`). Una fecha imposible o un texto mal formado se rechazan durante la conversión y carecen de representación como `LocalDate`. |
| Objeto `DatosPacienteDto` | El controlador lo construye al superar la validación local. | Presente o nulo. Un objeto nulo es un caso de la frontera y produce `NullPointerException` antes de delegar. Los componentes nulos de un objeto presente llegan al servicio. |
| Estado del dato persistido | Para una búsqueda o alta con DNI utilizable, `I` inexistente, `A` activo, `D` dado de baja. Editar o dar de baja desde el panel requiere una ficha activa. | `I`, `A` y `D`, preparados con el servicio real. Con un DNI inválido se representa como `-` porque la operación se rechaza antes de consultar estado. |

`E` y `B` se prueban por separado aunque ambos satisfacen `isBlank()`. En Swing, un `JTextField` entrega texto. Los nulos se ejercitan en las fronteras que los pueden recibir. La fecha `2000-02-29` y el rechazo de `1900-02-29` comprueban un límite del calendario. El formato que aplica el cliente es el de `LocalDate.parse`. Su comportamiento con años ISO extendidos, por ejemplo `+10000-01-01`, es un caso de caracterización del parser. No hay una regla de edad ni un máximo de longitud especificados para CU12.

Se comprueban también cadenas no blancas de un carácter, y un DNI con espacios externos y mezcla de mayúsculas y minúsculas. Se espera que los valores lleguen tal como se escribieron y que el servicio mantenga su búsqueda exacta.

### 4.2 Estado, resultados y contexto

| Variable | Clases aplicables | Casos que las ejercitan |
|---|---|---|
| Modo del formulario | Vacío, alta, ficha activa, ficha inactiva. El modelo representa las dos fichas mediante el modo `FICHA` y el `activo` del DTO. | `MOD-01` a `MOD-07`, `VIS-03` a `VIS-08`. |
| Actividad | Disponible, operación en curso, panel desactivado. | `VIS-04`, `CTL-15` a `CTL-18`. |
| Respuesta del contrato | Ficha activa, ficha inactiva, ausencia en consulta, rechazo `IllegalArgumentException`, fallo técnico. | `CTL-01` a `CTL-03`, `CTL-06`, `CTL-11` a `CTL-13`. |
| Contexto de sesión | Mismo objeto de sesión, nuevo objeto del mismo rol, otro rol, sesión ausente. | `CTL-15` a `CTL-18`, `CTL-21`, `NAV-02`, `NAV-03`. |
| Confirmación | Sí, No, cierre del diálogo. | `VIS-10`, `CTL-09`, `CTL-10`, `MAN-04`. |
| Navegación | Administrativa, otro destino válido, inicio de sesión, rol nulo. | `NAV-01` a `NAV-05`, `REG-02`. |

## 5. Diseño Each-Use

En `EU-SW-01`, `EU-SW-02`, `EU-CT-01` y `EU-CT-02`, el sufijo del caso parametrizado será `campo-clase`, por ejemplo `EU-SW-01-email-B`. Se parte de una fila válida y se sustituye un único factor. La fila válida se ejecuta una vez por operación. Así, cada clase inválida se prueba sin que quede oculta por un rechazo anterior.

| ID base | Variables, clases y preparación | Resultado esperado |
|---|---|---|
| `EU-SW-01` | Alta en modo `ALTA`, DNI sin registrar. DNI, nombre, apellidos, teléfono y correo con `V/E/B` por campo. Fecha con `V/E/B/F/I`. | Fila válida, una alta con valores exactos y fecha convertida. Una clase inválida, mensaje local, borrador conservado y cero llamadas de alta. |
| `EU-SW-02` | Modificación de ficha activa. Nombre, apellidos, teléfono y correo con `V/E/B` por campo. Fecha con `V/E/B/F/I`. | Mismo criterio de validación local. En la fila válida se delega con el DNI de la ficha. |
| `EU-SW-03` | Consulta por DNI `V/E/B`. Para `V`, preparar por separado ficha inexistente, activa e inactiva. | Ficha correcta o aviso de ausencia en `V`. Mensaje local y cero consultas en `E/B`. |
| `EU-SW-04` | Baja de ficha activa con confirmación afirmativa, negativa o cierre. Repetir el intento con vista vacía e inactiva. | Una baja con Sí. Cero bajas con No, cierre o ficha no activa. |
| `EU-CT-01` | Alta con DTO presente y DNI inicialmente inexistente. Cada cadena con `V/E/B/N`. Fecha con `V/N`. | Alta activa en la fila válida. Cualquier otro valor produce `IllegalArgumentException` y conserva el repositorio. |
| `EU-CT-02` | Modificación con DTO presente y DNI de ficha activa. Cada cadena con `V/E/B/N`. Fecha con `V/N`. | Actualización completa en la fila válida. Cualquier otro valor produce `IllegalArgumentException` y deja intacta la ficha. |
| `EU-CT-03` | Consulta y baja parametrizadas por DNI `V/E/B/N`. Con `V`, probar `I/A/D` para ambas operaciones. | Consulta vacía en `I` y presente con estado correcto en `A/D`. Baja correcta solo en `A`. DNI inválido produce `IllegalArgumentException` en ambas operaciones. |
| `EU-CT-04` | Alta y modificación con DTO nulo. DNI válido con estado `I/A/D`, y DNI `E/B/N`. | `NullPointerException` y cero delegaciones para cada operación y entrada. Los componentes de un DTO ausente carecen de valor. |
| `EU-CT-05` | Alta y modificación con DTO presente, campos válidos y DNI en `I/A/D`. | Alta correcta solo en `I`. Modificación correcta solo en `A`. Identidad, datos y estado se conservan ante rechazo. |
| `EU-LIM-01` | Alta con una letra por cada campo de texto. Consulta posterior por ese DNI. | Se aceptan las cadenas no blancas y se recuperan sin cambios. |
| `EU-LIM-02` | DNI ` TeSt001 ` y otros campos válidos. Consultar el valor exacto y el texto recortado sin haberlo registrado. | El DNI viaja intacto. La consulta exacta encuentra la ficha y la recortada informa ausencia. |
| `EU-LIM-03` | Fecha `2000-02-29`, `1900-02-29` y `+10000-01-01`, en altas independientes con el resto válido. | Se convierten las fechas válidas según el parser actual. La imposible se rechaza localmente. El caso extendido documenta el comportamiento actual para revisión. |

## 6. Diseño Pairwise y comprobación de cobertura

Las matrices usan las clases detalladas de la sección 4. Se lee un carácter por columna y el número de línea se incorpora al identificador JUnit, por ejemplo `PW-SA-01`. En cada matriz de alta o modificación, el estado persistido es una condición de preparación cuando tiene sentido. La fecha imposible usa `I` en la columna de fecha. En la columna final de estado, `I` significa inexistente.

### 6.1 Alta desde Swing — `PW-SA`

Orden de columnas: DNI, nombre, apellidos, fecha, teléfono, correo, estado persistido.

```text
01 VVVVVVI
02 VEEEEEA
03 VBBBBBD
04 VVVFEED
05 VVVIBBA
06 EEEFVB-
07 EBBIEV-
08 BEEVBV-
09 BBBEVE-
10 VVEBEEI
11 EVVEBE-
12 VEVBVVA
13 VEEIVVD
14 VEBVEBI
15 VBVFBVI
16 BVBFEB-
17 VBEVVEA
18 BVVIVE-
19 VVVEVVI
20 VVVEVBD
21 VVBFVVA
22 VVVVVVD
23 VVVIVVI
24 EVVVVV-
25 EVVBVV-
26 BVVBVV-
27 VVVVVVA
```

**Oráculo.** Un campo distinto de `V` produce rechazo local y cero llamadas. Con todos los campos `V`, se delega una vez. El estado `I` permite el alta. `A` y `D` producen rechazo funcional de duplicado. En todos los rechazos se conserva el estado inicial. Para este bloque, el estado y los rechazos se verifican con el adaptador y servicio reales en el módulo `servidor`.

### 6.2 Modificación desde Swing — `PW-SM`

Orden de columnas: nombre, apellidos, fecha, teléfono, correo. Todas las filas parten de una ficha activa seleccionada con DNI `TEST001`.

```text
01 VVVVV
02 VEEEE
03 VBBBB
04 EVFEB
05 EEIBV
06 BBFVE
07 BVVBE
08 BEEVB
09 BBBEV
10 EVBVE
11 EBVEB
12 VVIVE
13 VEFBV
14 EVEBV
15 BBIEB
16 VEVVV
17 VEBVV
18 VBEVV
```

**Oráculo.** La fila válida guarda y usa el DNI de la ficha. Cualquier otra fila muestra error local, conserva el borrador y no llama a modificar. Un DNI editable o una ficha inactiva como punto de partida serían combinaciones ajenas al flujo normal de edición. El bloqueo gráfico de la ficha inactiva se comprueba en `CTL-08`. El rechazo de una ficha que pasa a inactiva después de seleccionarla se comprueba en `INT-05`.

### 6.3 Alta y modificación en la frontera Java — `PW-CA` y `PW-CM`

Se ejecuta la misma matriz dos veces con repositorios independientes. Orden de columnas: DNI, nombre, apellidos, fecha, teléfono, correo, estado persistido. Todas las filas construyen un `DatosPacienteDto` presente.

```text
01 VVVVVVI
02 VEENEEA
03 VBBVBBD
04 VNNVNNA
05 EVVNBN-
06 BEBNNV-
07 NENNVB-
08 EBEVVE-
09 BNVVEB-
10 VBBNENI
11 VNENBVD
12 NVVVNE-
13 VENVBEI
14 VVEVNBI
15 VVNVEVD
16 VEVVVND
17 VNBVVEA
18 VBVVBVA
19 EBNVNV-
20 BVEVVN-
21 EVBVEB-
22 BBNVBE-
23 NBEVEV-
24 NNBVBN-
25 VVVVVBA
26 VVVVNED
27 VNVVVVI
28 EEVVVV-
29 ENVVVV-
30 VVVVVVA
31 VVVVVVD
```

**Oráculo.** Cualquier campo inválido produce `IllegalArgumentException`. Con todos los campos válidos, el alta solo prospera en `I` y la modificación solo en `A`. Cada rechazo debe conservar los datos, el DNI y el estado previos, o la ausencia original. Así se comprueba también que una modificación rechazada no deja cambios parciales.

### 6.4 Restricciones y recuento verificado

- `-` indica estado inaplicable y se excluye al proyectar una pareja. Con DNI inválido no existe un estado objetivo significativo. Con DNI válido, cada estado se combina con cada clase de los demás campos.
- En modificación Swing, DNI y ficha activa son condiciones fijas. Los demás estados y el DNI inválido se prueban en la frontera Java y en los escenarios de navegación y rechazo.
- Un DTO nulo carece de componentes observables. `EU-CT-04` cruza esa variante con las seis situaciones aplicables de DNI y estado por operación. `EU-CT-01` y `EU-CT-02` cubren la variante presente. La cobertura de las matrices de campos se declara para DTO presente.
- Consulta y baja tienen un solo argumento en el contrato. Su interacción con el estado persistido y, para la baja gráfica, con la confirmación se cubre en `EU-SW-03`, `EU-SW-04` y `EU-CT-03`.

| Matriz | Filas | Pares teóricos aplicables | Pares distintos cubiertos | Cobertura | Pendientes |
|---|---:|---:|---:|---:|---|
| `PW-SA` | 27 | 219 | 219 | 100 % | 0 |
| `PW-SM` | 18 | 114 | 114 | 100 % | 0 |
| `PW-CA` | 31 | 257 | 257 | 100 % | 0 |
| `PW-CM` | 31 | 257 | 257 | 100 % | 0 |

El recuento identifica cada pareja por **las dos columnas y sus respectivos valores**. Para verificarlo se enumeró el producto de clases, se filtraron las filas según las restricciones y se proyectaron las filas válidas sobre cada par de columnas. La unión de las proyecciones de las matrices cubre ese mismo universo. Las filas válidas adicionales de control completan los oráculos de éxito y rechazo por estado sin cambiar el recuento de pares.

La verificación aritmética independiente es la siguiente.

- **`PW-SA`.** Cinco textos de tres clases dan `10 × 9` pares texto–texto. Texto–fecha da `5 × 15`. DNI–estado da `3`, los otros cuatro textos–estado dan `4 × 9`, y fecha–estado da `15`. Total `90 + 75 + 3 + 36 + 15 = 219`.
- **`PW-SM`.** Cuatro textos de tres clases y una fecha de cinco clases dan `6 × 9 + 4 × 15 = 114`.
- **`PW-CA` y `PW-CM`.** Cinco textos de cuatro clases dan `10 × 16`. Texto–fecha da `5 × 8`. DNI–estado da `3`, los otros cuatro textos–estado dan `4 × 12`, y fecha–estado da `6`. Total `160 + 40 + 3 + 48 + 6 = 257` por operación.

Estos porcentajes describen el diseño combinatorio. La cobertura de líneas y ramas se medirá después con JaCoCo.

## 7. Casos unitarios de estado y vista

### 7.1 Estado de presentación — `EstadoGestionPacientesTest`

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto |
|---|---|---|---|
| `MOD-01` | Construir el estado. | `VACIO`, selección nula, operación en curso falsa. | `iniciaVacioYSinOperacion` |
| `MOD-02` | Desde vacío o ficha, preparar alta. | Modo `ALTA` y selección nula. | `preparaAltaYDescartaSeleccion` |
| `MOD-03` | Seleccionar DTO activo. | Modo `FICHA`, mismo DTO y `activo=true`. | `seleccionaFichaActiva` |
| `MOD-04` | Seleccionar DTO inactivo. | Modo `FICHA`, mismo DTO y `activo=false`. | `seleccionaFichaInactiva` |
| `MOD-05` | Limpiar desde alta, ficha activa o ficha inactiva. | Modo `VACIO` y selección nula. | `limpiaDesdeCadaModo` |
| `MOD-06` | Marcar operación en curso, limpiar o cambiar de modo y finalizar. | El indicador permanece activo durante el cambio de modo y solo se restablece explícitamente. | `mantieneOperacionEnCursoAlCambiarModo` |
| `MOD-07` | Ejecutar `VACIO → ALTA → FICHA activa → FICHA inactiva → VACIO`. | Modo y ficha coherentes en cada paso. | `recorreTransicionesDelFormulario` |
| `MOD-08` | Seleccionar `null` desde un estado válido. | `NullPointerException` y estado previo intacto. | `rechazaSeleccionNula` |

### 7.2 Vista Swing — `VistaGestionPacientesTest`

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto |
|---|---|---|---|
| `VIS-01` | Construir el panel y revisar los componentes. | DNI de búsqueda, seis campos de ficha, estado, cinco botones y área de mensajes. Los controles empiezan bloqueados hasta disponer de acceso. | `presentaCamposYAccionesEsperados` |
| `VIS-02` | Rellenar los campos, leer la entrada y usar botón y Enter para consultar. | Lectura exacta de los textos. Cada acción despacha una vez el listener. | `leeFormularioYEnviaConsulta` |
| `VIS-03` | Mostrar una ficha activa y otra inactiva. | DNI y cinco datos exactos, fecha ISO y etiqueta «Activo» o «Dado de baja». | `muestraTodosLosDatosYElEstado` |
| `VIS-04` | Actualizar controles con y sin acceso, y con operación en curso. | Búsqueda, nueva alta, limpieza, guardado y baja se bloquean cuando corresponde. Los campos de ficha quedan sin edición. | `aplicaDisponibilidadDelPanel` |
| `VIS-05` | Representar vacío, alta y ficha activa con acceso. | Vacío permite consulta y nueva alta. Alta permite editar DNI y datos y muestra «Guardar alta». Ficha activa permite editar los cinco datos, mantiene fijo el DNI y habilita «Guardar cambios» y baja. | `aplicaControlesSegunModo` |
| `VIS-06` | Representar una ficha dada de baja. | Ficha visible de solo lectura, guardado y baja deshabilitados, consulta y nueva alta disponibles. | `muestraFichaInactivaEnSoloLectura` |
| `VIS-07` | Preparar alta tras mostrar una ficha e indicar un DNI inicial. | DNI inicial, campos restantes vacíos y estado «Pendiente de alta». | `preparaUnaFichaNueva` |
| `VIS-08` | Informar búsqueda, ficha y mensaje. Limpiar ficha y luego formulario. | La limpieza parcial conserva la búsqueda. La total borra búsqueda, ficha y mensaje y restablece la etiqueta de estado. | `limpiaDatosSegunElAlcance` |
| `VIS-09` | Mostrar éxito, error y un mensaje largo. | El texto sustituye al anterior, conserva su contenido y el área cuenta con ajuste de línea. | `muestraMensajesDeExitoYError` |
| `VIS-10` | Solicitar baja con un confirmador controlado que represente Sí, No o cierre. | Se transmite el DNI de la ficha. Solo Sí devuelve confirmación afirmativa. | `solicitaConfirmacionSinAbrirVentana` |

**Adaptación aceptada para la futura implementación de pruebas.** `VistaGestionPacientes` es `final` y `confirmarBaja(...)` invoca directamente `JOptionPane`. Se ha acordado conservar el constructor original e inyectar una función de confirmación mediante una variante del constructor, por ejemplo `BiPredicate<Component, String>`. El constructor actual seguiría conectando el diálogo real y el test suministraría respuestas controladas. `VIS-10`, `CTL-09`, `CTL-10` e `INT-01` dependen de esta adaptación para ejecutar la acción de baja en modo headless. El diálogo real se comprobará manualmente con Sí, No y cierre.

## 8. Casos unitarios del controlador — `ControladorGestionPacientesTest`

Se usa el panel real. Un doble del contrato permite capturar argumentos y controlar respuestas, errores y bloqueo del worker. Cada acción indica qué operación se verifica con su contador. Una consulta usada para preparar la ficha se cuenta aparte.

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto |
|---|---|---|---|
| `CTL-01` | Sesión administrativa. Consultar `TEST001` y devolver DTO activo. | Una consulta exacta, ficha activa y mensaje de resultado. | `consultaYPresentaFichaActiva` |
| `CTL-02` | Con ficha previa, consultar `TEST002` y devolver `Optional.empty()`. | Se elimina la ficha anterior. Se muestra ausencia y no se habilitan modificación ni baja. | `limpiaFichaAnteriorCuandoNoHayResultado` |
| `CTL-03` | Consultar `TEST001` y devolver DTO inactivo. | Ficha visible con estado de baja y controles de escritura bloqueados. | `consultaYPresentaFichaInactiva` |
| `CTL-04` | Consultar con `""` o `" "`, incluida la variante que parte de una ficha previa. | Cero consultas, aviso de DNI requerido y ficha sin objetivo editable. | `rechazaDniDeBusquedaVacioOBlanco` |
| `CTL-05` | Preparar alta, introducir datos válidos y guardar. | Una alta con DNI exacto y `LocalDate`, ficha devuelta y mensaje de éxito. | `registraAltaYPintaLaRespuesta` |
| `CTL-06` | En alta válida localmente, devolver rechazo de duplicado. | Un intento, aviso funcional de alta, borrador conservado y controles restaurados. | `presentaRechazoDeAltaDuplicada` |
| `CTL-07` | Cargar ficha activa, cambiar los datos editables y escribir otro DNI en la búsqueda sin consultarlo. Guardar. | Una modificación con el DNI seleccionado y los cinco nuevos datos. Se presenta la respuesta del contrato. | `modificaConElDniDeLaFicha` |
| `CTL-08` | Cargar ficha inactiva. Accionar Guardar o Baja, comprobando también las guardas ante entrega directa al listener. | Cero escrituras y ficha intacta. | `impideEscriturasDesdeFichaInactiva` |
| `CTL-09` | Cargar ficha activa, escribir otro DNI en búsqueda y confirmar la baja. | La confirmación y la llamada usan el DNI de la ficha. Se muestra el DTO inactivo y quedan bloqueadas las escrituras. | `confirmaBajaConElDniSeleccionado` |
| `CTL-10` | Cargar ficha activa y cancelar la baja mediante No o cierre. | Cero llamadas de baja, ficha y controles conservados. | `conservaFichaAlCancelarBaja` |
| `CTL-11` | Parametrizar consulta, alta, modificación y baja con `IllegalArgumentException` del contrato. | Mensaje funcional de la operación, con independencia del texto de la excepción. Se restaura disponibilidad y cada intento se ejecuta una vez. | `distingueRechazoPorTipoDeExcepcion` |
| `CTL-12` | Lanzar un fallo técnico durante consulta. | Mensaje técnico en el EDT, controles restaurados y ninguna ficha previa presentada como resultado actual. | `restauraControlesTrasFalloDeConsulta` |
| `CTL-13` | Parametrizar fallos técnicos de alta, modificación y baja. | Mensaje que pide consultar el DNI antes de repetir. Un intento por acción, sin reintento automático al terminar el worker. | `noReintentaEscriturasTrasFalloTecnico` |
| `CTL-14` | Ejecutar `EU-SW-01`, `EU-SW-02` y los casos de fecha. | Rechazo local o delegación exacta según entrada. | `validaYConvierteLosDatosDelFormulario` |
| `CTL-15` | Bloquear una consulta en el contrato. Intentar consultar o escribir otra vez, incluso mediante el listener. Liberar la primera. | Una llamada, ejecutada fuera del EDT. Bloqueo mientras está pendiente y restauración en EDT. | `evitaSolicitudesSimultaneasYUsaElEdt` |
| `CTL-16` | Iniciar una operación, desactivar el panel, comprobar su limpieza y liberar una respuesta exitosa o errónea. | La respuesta anterior no presenta ficha ni mensaje tras la salida. | `descartaRespuestaAlAbandonarElPanel` |
| `CTL-17` | Desactivar y reactivar antes de liberar la operación anterior. Intentar otra solicitud. Liberar la anterior y lanzar una nueva. | Reentrada con formulario vacío y bloqueo aún activo. La primera respuesta se descarta, se habilitan controles al terminar, y solo entonces puede ejecutarse la segunda solicitud. | `mantieneElBloqueoAlReentrar` |
| `CTL-18` | Con operación pendiente, sustituir la sesión por otra instancia administrativa del mismo rol, por otro rol o por ausencia. Liberar sin reactivar. | La comparación identifica el cambio incluso con el mismo rol. No se toca la ficha con el resultado anterior, el panel se limpia y queda sin acceso para el contexto anterior. | `descartaRespuestaDeOtraSesion` |
| `CTL-19` | Activar, desactivar y activar varias veces. Luego consultar. | Una sola delegación por acción, con listeners instalados una vez. | `registraListenersUnaSolaVez` |
| `CTL-20` | Desde alta preparada o ficha activa, pulsar Limpiar. | Se borran datos y mensajes, se vuelve al formulario vacío y no hay llamada al contrato. | `limpiaElFormularioSinDelegar` |
| `CTL-21` | Activar con sesión ausente o con cada uno de los otros tres roles. | Mensaje de acceso, controles bloqueados y cero llamadas. | `requiereSesionAdministrativaEnLaVista` |
| `CTL-22` | Construir con vista, contrato o proveedor de sesión nulo, uno por variante. | `NullPointerException`. | `rechazaDependenciasNulas` |
| `CTL-23` | Durante una confirmación simulada, desactivar o cambiar el contexto antes de devolver Sí. | La confirmación obsoleta no envía la baja. | `ignoraConfirmacionDeUnContextoAnterior` |

## 9. Contrato y adaptador — `GestionPacientesAdaptadorTest`

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto |
|---|---|---|---|
| `ADP-01` | Consultar DNI conocido a través del adaptador. Usar un colaborador registrador que delegue al servicio real. | Una llamada con el DNI exacto y `Optional` con todos los componentes y estado. | `delegaConsultaYMapeaLaEntidad` |
| `ADP-02` | Consultar DNI inexistente con repositorio vacío. | El `null` del servicio interno se transforma en `Optional.empty()`. | `devuelveOptionalVacioSiNoExiste` |
| `ADP-03` | Alta con los cinco campos distintos de los iniciales. | Una delegación con cada argumento en su posición, ficha activa y registro consultable. | `delegaAltaYDevuelveFichaActiva` |
| `ADP-04` | Modificar una ficha activa. | Una delegación exacta, mismo DNI y los cinco datos actualizados en la respuesta. | `delegaModificacionYConservaDni` |
| `ADP-05` | Dar de baja a un paciente activo y consultarlo después. | Una delegación de baja. Ambas fichas muestran el paciente conservado e inactivo. | `delegaBajaSinEliminarLaFicha` |
| `ADP-06` | Parametrizar duplicado activo e inactivo, modificación ausente e inactiva, baja ausente y repetida, y entradas inválidas. | `IllegalArgumentException` y estado previo conservado. La prueba se apoya en el tipo de excepción y en el estado observable. | `conservaRechazosFuncionales` |
| `ADP-07` | Ejercitar constructor con servicio nulo y las dos operaciones de escritura con DTO nulo. | Constructor y escrituras rechazan los nulos con `NullPointerException`. El DTO nulo no llega al servicio. | `rechazaServicioYDatosNulos` |
| `ADP-08` | Capturar ficha de alta y ficha de consulta. Modificar después el paciente y darlo de baja por el servicio real. | Los DTO capturados conservan valores y estado originales. La consulta nueva devuelve los valores actualizados e inactivos. | `mantieneInstantaneasIndependientesDelDominio` |
| `ADP-09` | Construir DTO equivalentes con `String`, `LocalDate` y el mismo estado. | Sus accesores entregan los valores esperados y los records equivalentes se comparan por valor. | `conservaValoresEnRecordsInmutables` |

La comprobación de inmutabilidad combina la estructura de los records y los tipos inmutables de sus componentes con la prueba de independencia observable `ADP-08`. Se evita basar la prueba en la identidad de objetos `String` o `LocalDate`.

## 10. Navegación y composición

| ID | Preparación y acción | Resultado esperado | Clase y método JUnit previstos |
|---|---|---|---|
| `NAV-01` | Registrar CU12 y mostrar área administrativa con permiso gráfico. Pulsar «Gestionar pacientes». | Una sola tarjeta visible, contiene la vista CU12, y la acción de entrada se invoca una vez. | `NavegadorGestionPacientesTest.abreCu12DesdeAreaAdministrativa` |
| `NAV-02` | Mostrar los destinos paciente, médico y administrador. Buscar la acción en su tarjeta visible e intentar disparar el botón del área oculta. | Sus pantallas carecen de acceso y el evento fuera del área administrativa no cambia la tarjeta ni activa CU12. | `NavegadorGestionPacientesTest.impideAccesoDesdeOtrosDestinos` |
| `NAV-03` | Mostrar el destino administrativo con el proveedor de acceso devolviendo falso. | El botón no abre CU12 ni invoca la entrada. Mostrar una tarjeta por rol y tener una sesión válida son condiciones distintas. | `NavegadorGestionPacientesTest.requiereAccesoAlAbrirCu12` |
| `NAV-04` | Abrir CU12, cargar una ficha y salir mediante Volver, inicio o cambio a otro rol válido. | Cada salida invoca `desactivar()` una vez, limpia datos y muestra el destino esperado. Una llamada con rol nulo no cambia el destino. | `NavegadorGestionPacientesTest.limpiaAlSalirPorCadaRuta` |
| `NAV-05` | Abrir CU12, retirar el acceso gráfico y pulsar Volver. | Se muestra el inicio de sesión y se limpia el panel CU12. | `NavegadorGestionPacientesTest.vuelveAlInicioSiYaNoHayAcceso` |
| `NAV-06` | Intentar registrar CU12 por segunda vez con otra vista. | `IllegalStateException`. El primer panel y su acción permanecen operativos y únicos. | `NavegadorGestionPacientesTest.rechazaRegistroDuplicado` |
| `NAV-07` | Construir `AplicacionCliente` con el constructor original y componer CU00. Acceder como administrativo. | El flujo CU00 conserva su destino y el área administrativa carece del botón CU12. | `AplicacionClienteCu12Test.conservaComposicionOriginal` |
| `NAV-08` | Construir con autenticación y contrato inyectados. Autenticar como administrativo y consultar desde CU12. | El mismo login abre el área administrativa. La instancia de contrato inyectada recibe una consulta y su respuesta llega al panel. | `AplicacionClienteCu12Test.inyectaContratoEnLaComposicionComun` |
| `NAV-09` | Crear la aplicación con autenticación nula, o con contrato nulo en el constructor de dos argumentos. | Se conservan las comprobaciones de dependencias con `NullPointerException`. | `AplicacionClienteCu12Test.rechazaDependenciasNulas` |

**Adaptación aceptada para la futura implementación de pruebas, previa coordinación con el equipo.** La composición real de `AplicacionCliente` es privada y crea un `JFrame` en el mismo método. Se ha acordado extraer la composición del panel principal a un método de paquete, por ejemplo `crearPanelPrincipal()`, para permitir pruebas headless y conservar el comportamiento y los constructores existentes. Los casos `NAV-07` y `NAV-08` podrían ejercerla en el mismo paquete y en el EDT sin abrir ventanas. La integración en `servidor` puede seguir el patrón actual de CU00 y montar las clases reales por sus APIs existentes. Si se aplaza la extracción, el constructor se prueba en headless y la composición ejecutable se verifica manualmente. No se propone cambiar la visibilidad de métodos privados de negocio o de coordinación para incrementar cobertura.

## 11. Integración cliente-servidor

Las pruebas futuras residirán en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu12/GestionPacientesCu12IntegracionTest.java`. La composición conecta `VistaInicioSesion`, `ControladorAutenticacion`, `NavegadorAplicacion`, `VistaGestionPacientes`, `ControladorGestionPacientes`, el contrato `GestionPacientes`, `GestionPacientesAdaptador`, `GestionPacientesAdministrativoImpl` y un `RepositorioPacientes` nuevo. `AutenticacionSSOService` emplea el `ProveedorSSOMock` existente para simular la dependencia hospitalaria. Los casos headless de baja usan la respuesta controlada del diálogo. Los servicios de CU12 son reales.

| ID | Preparación y recorrido | Resultado esperado | Método JUnit previsto |
|---|---|---|---|
| `INT-01` | Repositorio vacío. Autenticar como administrativo, abrir CU12, consultar `TEST001`, darlo de alta, volver a consultar, modificar los cinco datos, darlo de baja y consultarlo otra vez. | Ausencia inicial, alta activa, ficha recuperada, datos modificados con el mismo DNI, estado de baja y última ficha inactiva con los datos modificados. Los mensajes y controles siguen cada transición. | `recorreConsultaAltaModificacionBajaYConsultaFinal` |
| `INT-02` | Registrar `TEST001` y parametrizar que esté activo o inactivo. Intentar alta con los mismos DNI y nuevos datos. | Mensaje de rechazo funcional y ficha original intacta. | `rechazaDuplicadosSinSobrescribirPacientes` |
| `INT-03` | Autenticar por separado como paciente, médico y administrador con el proveedor existente. | Cada rol llega a su destino CU00. CU12 no es accesible desde su pantalla. | `restringeElAccesoGraficoPorRol` |
| `INT-04` | Cargar un paciente activo y cancelar la confirmación. Consultarlo después. | El paciente sigue activo y conserva sus datos. | `conservaPacienteActivoAlCancelarBaja` |
| `INT-05` | Cargar una ficha activa. Antes de guardar la modificación, darla de baja con el servicio real como parte de la preparación. | El servidor rechaza la edición de la ficha desactualizada. Una nueva consulta devuelve los datos originales y estado inactivo. | `rechazaEdicionDeFichaDadaDeBajaEnServidor` |
| `INT-06` | Cargar una ficha, salir al área administrativa y volver a abrir CU12. Repetir pasando por inicio y autenticando otra sesión administrativa. | El panel vuelve vacío en ambos recorridos y solo muestra datos al realizar una nueva consulta. | `limpiaDatosAlNavegarYAlReautenticar` |

Los casos `CTL-15` a `CTL-18` controlan el momento de finalización para reproducir solicitudes obsoletas de forma determinista. La integración comprueba el recorrido con las implementaciones reales. La restricción de rol probada en `INT-03` corresponde a la navegación gráfica. La autorización efectiva deberá verificarse en el servidor cuando el equipo defina el contexto autenticado común.

## 12. Trazabilidad y ejecución prevista con JUnit

| Grupo | Clase o método previsto | Ubicación |
|---|---|---|
| `MOD-*`, `VIS-*`, `CTL-*` | Clases y métodos de las tablas anteriores | `cliente/src/test/java/es/uclm/esi/iso2/cliente/{modelo,vista,controlador}/` |
| `NAV-*` | `NavegadorGestionPacientesTest`, `AplicacionClienteCu12Test` | `cliente/src/test/java/es/uclm/esi/iso2/cliente/{navegacion,configuracion}/` |
| `ADP-*`, `EU-CT-*`, `PW-CA-*`, `PW-CM-*` | `GestionPacientesAdaptadorTest`. Parametrizados `validaCadaClaseDelContrato`, `verificaPairwiseAlta` y `verificaPairwiseModificacion`. | `servidor/src/test/java/es/uclm/esi/iso2/controlador/` |
| `EU-SW-*`, `EU-LIM-*`, `PW-SM-*` | `ControladorGestionPacientesTest`. Parametrizados `validaYConvierteLosDatosDelFormulario`, `verificaLimitesDeEntrada` y `verificaPairwiseModificacionSwing`. | `cliente/src/test/java/es/uclm/esi/iso2/cliente/controlador/` |
| `PW-SA-*` | `GestionPacientesCu12IntegracionTest.verificaPairwiseAltaSwing` | `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu12/` |
| `INT-*` | `GestionPacientesCu12IntegracionTest`, métodos de la sección 11 | `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu12/` |

- Aplicar **Arrange, Act, Assert**, con `@ParameterizedTest` y `@MethodSource` donde haya clases o matrices. Usar el ID y el campo o fila en el nombre mostrado por Surefire.
- Crear y manipular Swing en el EDT y ejecutar en modo headless. Localizar controles por sus etiquetas asociadas o texto de acción. Verificar cambios observables en lugar de leer estado privado.
- Coordinar los trabajadores con `CountDownLatch` y `CompletableFuture` o con eventos observables como la restauración de `enabled`. La espera ocurre en el hilo de JUnit con un plazo acotado y la liberación del doble se garantiza en `finally`. Si el panel sigue oculto y no hay evento de restauración, la comprobación puede observar el estado al reactivar el panel, con plazo acotado en el EDT mediante un temporizador. No usar `Thread.sleep`.
- Para comprobar que un resultado antiguo fue descartado, liberar deliberadamente una respuesta con datos o errores identificables y observar el panel después de que este recupere disponibilidad. Verificar además el contador de llamadas, el estado de los campos y el mensaje.
- Registrar en el doble si el contrato se llamó fuera del EDT y observar en el EDT los cambios de vista. La secuencia de integración espera la finalización de cada acción antes de iniciar la siguiente, excepto en los casos diseñados para comprobar el bloqueo.
- Ejecutar `mvn clean verify` desde la raíz con JDK 21. Revisar informes Surefire y JaCoCo por módulo.

## 13. Regresión

| ID | Alcance | Resultado esperado y trazabilidad |
|---|---|---|
| `REG-01` | Ejecutar `GestionPacientesAdministrativoTest`, `PacienteTest` y `RepositorioPacientesTest`. | Se mantienen los 69, 35 y 4 casos existentes del servidor CU12. Incluye modificación sin cambios parciales, baja lógica, consulta de inactivos y matrices binarias originales. |
| `REG-02` | Ejecutar las 53 pruebas del cliente CU00 y `AutenticacionCu00IntegracionTest`. | Se mantienen el inicio, destinos por rol, credenciales incorrectas, navegación con rol nulo y las 6 integraciones. `CPC46` conserva la corrección del mensaje residual de autenticación. |
| `REG-03` | Ejecutar la suite completa con los escenarios nuevos. | Cada prueba previa sigue superándose. Registrar por separado el subtotal de las incorporaciones CU12 y explicar cualquier diferencia de recuento. |
| `REG-04` | Repetir `CTL-07`, `CTL-15` a `CTL-18` e `INT-06` ante cambios en navegación o sesión. | Se preservan el DNI seleccionado, el bloqueo de solicitudes simultáneas y el descarte de respuestas antiguas. |

## 14. Demostración gráfica manual

Se prevé usar la aplicación común con el constructor de dos argumentos y una composición de demostración en el entorno de pruebas, siguiendo CU00. Las comprobaciones requieren escritorio y datos ficticios.

| ID | Comprobación manual | Resultado esperado |
|---|---|---|
| `MAN-01` | Iniciar CU00, entrar como administrativo y abrir CU12. | Una sola ventana. El formulario es legible y el regreso al área administrativa es visible. |
| `MAN-02` | Acceder por separado con los otros tres roles. | Cada usuario ve su área y carece del acceso «Gestionar pacientes». |
| `MAN-03` | Consultar ausente, dar de alta, modificar, dar de baja y volver a consultar. | Los controles, mensajes y estado corresponden a cada operación. El DNI de la ficha permanece fijo al editar. |
| `MAN-04` | Abrir el diálogo de baja. Cerrar, repetir con No, y finalmente repetir con Sí. | El diálogo identifica el DNI correcto. Las dos primeras acciones conservan la ficha activa. La última muestra el estado de baja. |
| `MAN-05` | Mantener pendiente una operación controlada, salir y volver antes de que termine. | Swing sigue respondiendo. La ficha se limpia al salir, las operaciones están bloqueadas al volver y la respuesta antigua no reaparece. Si se usa un depurador, suspender únicamente el hilo del worker. |
| `MAN-06` | Comprobar textos, navegación por teclado y tamaño mínimo del área. | Etiquetas y mensajes legibles, Enter en búsqueda, acceso a las acciones y campos mediante desplazamiento si hace falta. |

## 15. Criterios de aceptación, limitaciones y resultados

### Criterios de aceptación

- Los casos funcionales, de navegación, integración y regresión especificados se ejecutan con **cero fallos y cero errores**, sin omisiones sin justificar.
- Each-Use cubre las clases de cada frontera. La ejecución de las matrices conserva el recuento verificado de parejas aplicables y los oráculos de cada fila.
- La integración utiliza el servicio real y verifica que la baja conserva una ficha inactiva consultable. Las pruebas del cliente demuestran el uso del EDT, el bloqueo de operaciones simultáneas y el descarte de resultados obsoletos.
- **Umbral mínimo de cobertura de líneas configurado en Maven:** 75 %. El POM actual emite un aviso si no se alcanza el umbral y continúa la ejecución.
- **Objetivo de cobertura de líneas de la planificación:** superior al 80 %.
- **Cobertura de ramas:** al menos 65 %.
- **Duplicación de código:** inferior al 3 %.
- Registrar la cobertura real de líneas y ramas en JaCoCo y documentar la medición de duplicación.
- Completar la demostración manual.
- La revisión humana del diseño, la implementación de las pruebas y sus evidencias es obligatoria.
- La integración continua debe completarse correctamente.

### Limitaciones y decisiones pendientes

- La integración transcurre en una JVM, con repositorio volátil y proveedor SSO simulado. La persistencia permanente, el SSO hospitalario, las comunicaciones entre procesos y la autorización efectiva del servidor quedan fuera de la evidencia de esta etapa.
- Las pruebas headless de confirmación y composición dependen de las adaptaciones aceptadas para la fase de implementación de pruebas. La extracción de la composición requiere coordinación previa con el equipo. El diálogo real y la ventana se comprueban en la demostración manual.
- CU00 carece de un flujo de cierre de sesión en el alcance revisado. Las pruebas representan salida por navegación y nueva autenticación, y simulan el reemplazo de la sesión en los casos unitarios que necesitan aislar ese evento.
- Una operación ya delegada puede terminar después de abandonar la pantalla. Los casos de concurrencia verifican el bloqueo del panel y el descarte visual del resultado. Para una escritura, el efecto que ya haya aplicado el servidor se comprueba por consulta.
- La documentación disponible verifica el requisito y el comportamiento descrito en #76. El contraste con una ficha narrativa formal de CU12 queda pendiente si el equipo dispone de ella. La variante de año ISO extendido caracteriza el código existente y queda abierta a revisión de presentación.

### Resultados reales

| Evidencia | Resultado |
|---|---|
| Línea base comunicada de `mvn clean verify` con Java 21 | 561 pruebas superadas. Cliente: 53. Servidor: 508, incluidas las 108 del servidor CU12 y las 6 de integración CU00. Cero fallos, errores y omisiones. |
| Cobertura de líneas del cliente en la línea base comunicada | 32 %. |
| Ejecución de los nuevos casos | Pendiente. |
| Desglose de Surefire con los nuevos casos | Pendiente. |
| JaCoCo de líneas y ramas tras implementar los nuevos casos | Pendiente. |
| Demostración gráfica CU12 | Pendiente. |
| Revisión y aprobación del diseño | Pendiente. |

Las matrices Pairwise se verificaron de forma independiente durante la revisión del diseño. La implementación y ejecución de los nuevos casos quedan pendientes.

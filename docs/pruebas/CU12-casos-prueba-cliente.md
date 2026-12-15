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
| Estado | Pruebas unitarias e integración de CU12 ejecutadas con resultados registrados. Pendientes de cierre en el apartado 15. |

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

| ID base | Variables, clases y preparación | Resultado esperado | Resultado de ejecución |
|---|---|---|---|
| `EU-SW-01` | Alta en modo `ALTA`, DNI sin registrar. DNI, nombre, apellidos, teléfono y correo con `V/E/B` por campo. Fecha con `V/E/B/F/I`. | Fila válida, una alta con valores exactos y fecha convertida. Una clase inválida, mensaje local, borrador conservado y cero llamadas de alta. | Superado, 15 invocaciones en CTL-14. |
| `EU-SW-02` | Modificación de ficha activa. Nombre, apellidos, teléfono y correo con `V/E/B` por campo. Fecha con `V/E/B/F/I`. | Mismo criterio de validación local. En la fila válida se delega con el DNI de la ficha. | Superado, 13 invocaciones en CTL-14. |
| `EU-SW-03` | Consulta por DNI `V/E/B`. Para `V`, preparar por separado ficha inexistente, activa e inactiva. | Ficha correcta o aviso de ausencia en `V`. Mensaje local y cero consultas en `E/B`. | Superado mediante CTL-01 a CTL-04. |
| `EU-SW-04` | Baja de ficha activa con confirmación afirmativa, negativa o cierre. Repetir el intento con vista vacía e inactiva. | Una baja con Sí. Cero bajas con No, cierre o ficha no activa. | Superado mediante CTL-08 a CTL-10. |
| `EU-CT-01` | Alta con DTO presente y DNI inicialmente inexistente. Cada cadena con `V/E/B/N`. Fecha con `V/N`. | Alta activa en la fila válida. Cualquier otro valor produce `IllegalArgumentException` y conserva el repositorio. | Superado, 17 invocaciones por operación. |
| `EU-CT-02` | Modificación con DTO presente y DNI de ficha activa. Cada cadena con `V/E/B/N`. Fecha con `V/N`. | Actualización completa en la fila válida. Cualquier otro valor produce `IllegalArgumentException` y deja intacta la ficha. | Superado, 17 invocaciones por operación. |
| `EU-CT-03` | Consulta y baja parametrizadas por DNI `V/E/B/N`. Con `V`, probar `I/A/D` para ambas operaciones. | Consulta vacía en `I` y presente con estado correcto en `A/D`. Baja correcta solo en `A`. DNI inválido produce `IllegalArgumentException` en ambas operaciones. | Superado, 12 invocaciones por grupo. |
| `EU-CT-04` | Alta y modificación con DTO nulo. DNI válido con estado `I/A/D`, y DNI `E/B/N`. | `NullPointerException` y cero delegaciones para cada operación y entrada. Los componentes de un DTO ausente carecen de valor. | Superado, 12 invocaciones por grupo. |
| `EU-CT-05` | Alta y modificación con DTO presente, campos válidos y DNI en `I/A/D`. | Alta correcta solo en `I`. Modificación correcta solo en `A`. Identidad, datos y estado se conservan ante rechazo. | Superado, 6 invocaciones. |
| `EU-LIM-01` | Alta con una letra por cada campo de texto. Consulta posterior por ese DNI. | Se aceptan las cadenas no blancas y se recuperan sin cambios. | Superado. |
| `EU-LIM-02` | DNI ` TeSt001 ` y otros campos válidos. Consultar el valor exacto y el texto recortado sin haberlo registrado. | El DNI viaja intacto. La consulta exacta encuentra la ficha y la recortada informa ausencia. | Superado. |
| `EU-LIM-03` | Fecha `2000-02-29`, `1900-02-29` y `+10000-01-01`, en altas independientes con el resto válido. | Se convierten las fechas válidas según el parser actual. La imposible se rechaza localmente. El caso extendido documenta el comportamiento actual para revisión. | Superado en las variantes bisiesta, imposible e ISO extendida. |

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

Estos porcentajes describen el diseño combinatorio. La cobertura de líneas y ramas medida con JaCoCo se recoge en el apartado 15.

## 7. Casos unitarios de estado y vista

### 7.1 Estado de presentación — `EstadoGestionPacientesTest`

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto | Resultado de ejecución |
|---|---|---|---|---|
| `MOD-01` | Construir el estado. | `VACIO`, selección nula, operación en curso falsa. | `iniciaVacioYSinOperacion` | Superado. |
| `MOD-02` | Desde vacío o ficha, preparar alta. | Modo `ALTA` y selección nula. | `preparaAltaYDescartaSeleccion` | Superado. |
| `MOD-03` | Seleccionar DTO activo. | Modo `FICHA`, mismo DTO y `activo=true`. | `seleccionaFichaActiva` | Superado. |
| `MOD-04` | Seleccionar DTO inactivo. | Modo `FICHA`, mismo DTO y `activo=false`. | `seleccionaFichaInactiva` | Superado. |
| `MOD-05` | Limpiar desde alta, ficha activa o ficha inactiva. | Modo `VACIO` y selección nula. | `limpiaDesdeCadaModo` | Superado. |
| `MOD-06` | Marcar operación en curso, limpiar o cambiar de modo y finalizar. | El indicador permanece activo durante el cambio de modo y solo se restablece explícitamente. | `mantieneOperacionEnCursoAlCambiarModo` | Superado. |
| `MOD-07` | Ejecutar `VACIO → ALTA → FICHA activa → FICHA inactiva → VACIO`. | Modo y ficha coherentes en cada paso. | `recorreTransicionesDelFormulario` | Superado. |
| `MOD-08` | Seleccionar `null` desde un estado válido. | `NullPointerException` y estado previo intacto. | `rechazaSeleccionNula` | Superado. |

### 7.2 Vista Swing — `VistaGestionPacientesTest`

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto | Resultado de ejecución |
|---|---|---|---|---|
| `VIS-01` | Construir el panel y revisar los componentes. | DNI de búsqueda, seis campos de ficha, estado, cinco botones y área de mensajes. Los controles empiezan bloqueados hasta disponer de acceso. | `presentaCamposYAccionesEsperados` | Superado. |
| `VIS-02` | Rellenar los campos, leer la entrada y usar botón y Enter para consultar. | Lectura exacta de los textos. Cada acción despacha una vez el listener. | `leeFormularioYEnviaConsulta` | Superado. |
| `VIS-03` | Mostrar una ficha activa y otra inactiva. | DNI y cinco datos exactos, fecha ISO y etiqueta «Activo» o «Dado de baja». | `muestraTodosLosDatosYElEstado` | Superado. |
| `VIS-04` | Actualizar controles con y sin acceso, y con operación en curso. | Búsqueda, nueva alta, limpieza, guardado y baja se bloquean cuando corresponde. Los campos de ficha quedan sin edición. | `aplicaDisponibilidadDelPanel` | Superado. |
| `VIS-05` | Representar vacío, alta y ficha activa con acceso. | Vacío permite consulta y nueva alta. Alta permite editar DNI y datos y muestra «Guardar alta». Ficha activa permite editar los cinco datos, mantiene fijo el DNI y habilita «Guardar cambios» y baja. | `aplicaControlesSegunModo` | Superado. |
| `VIS-06` | Representar una ficha dada de baja. | Ficha visible de solo lectura, guardado y baja deshabilitados, consulta y nueva alta disponibles. | `muestraFichaInactivaEnSoloLectura` | Superado. |
| `VIS-07` | Preparar alta tras mostrar una ficha e indicar un DNI inicial. | DNI inicial, campos restantes vacíos y estado «Pendiente de alta». | `preparaUnaFichaNueva` | Superado. |
| `VIS-08` | Informar búsqueda, ficha y mensaje. Limpiar ficha y luego formulario. | La limpieza parcial conserva la búsqueda. La total borra búsqueda, ficha y mensaje y restablece la etiqueta de estado. | `limpiaDatosSegunElAlcance` | Superado. |
| `VIS-09` | Mostrar éxito, error y un mensaje largo. | El texto sustituye al anterior, conserva su contenido y el área cuenta con ajuste de línea. | `muestraMensajesDeExitoYError` | Superado. |
| `VIS-10` | Solicitar baja con un confirmador controlado que represente Sí, No o cierre. | Se transmite el DNI de la ficha. Solo Sí devuelve confirmación afirmativa. | `solicitaConfirmacionSinAbrirVentana` | Superado. |

**Adaptación implementada.** `VistaGestionPacientes` conserva el constructor original, que conecta el diálogo real de `JOptionPane`. El segundo constructor recibe un `ToIntBiFunction<Component, String>` para controlar la confirmación en las pruebas headless. Las respuestas Sí, No y cierre de las pruebas automatizadas se inyectaron. La evidencia individual del diálogo real se recoge en el apartado 14.

## 8. Casos unitarios del controlador — `ControladorGestionPacientesTest`

Se usa el panel real. Un doble del contrato permite capturar argumentos y controlar respuestas, errores y bloqueo del worker. Cada acción indica qué operación se verifica con su contador. Una consulta usada para preparar la ficha se cuenta aparte.

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto | Resultado de ejecución |
|---|---|---|---|---|
| `CTL-01` | Sesión administrativa. Consultar `TEST001` y devolver DTO activo. | Una consulta exacta, ficha activa y mensaje de resultado. | `consultaYPresentaFichaActiva` | Superado. |
| `CTL-02` | Con ficha previa, consultar `TEST002` y devolver `Optional.empty()`. | Se elimina la ficha anterior. Se muestra ausencia y no se habilitan modificación ni baja. | `limpiaFichaAnteriorCuandoNoHayResultado` | Superado. |
| `CTL-03` | Consultar `TEST001` y devolver DTO inactivo. | Ficha visible con estado de baja y controles de escritura bloqueados. | `consultaYPresentaFichaInactiva` | Superado. |
| `CTL-04` | Consultar con `""` o `" "`, incluida la variante que parte de una ficha previa. | Cero consultas, aviso de DNI requerido y ficha sin objetivo editable. | `rechazaDniDeBusquedaVacioOBlanco` | Superado. |
| `CTL-05` | Preparar alta, introducir datos válidos y guardar. | Una alta con DNI exacto y `LocalDate`, ficha devuelta y mensaje de éxito. | `registraAltaYPintaLaRespuesta` | Superado. |
| `CTL-06` | En alta válida localmente, devolver rechazo de duplicado. | Un intento, aviso funcional de alta, borrador conservado y controles restaurados. | `presentaRechazoDeAltaDuplicada` | Superado. |
| `CTL-07` | Cargar ficha activa, cambiar los datos editables y escribir otro DNI en la búsqueda sin consultarlo. Guardar. | Una modificación con el DNI seleccionado y los cinco nuevos datos. Se presenta la respuesta del contrato. | `modificaConElDniDeLaFicha` | Superado. |
| `CTL-08` | Cargar ficha inactiva. Accionar Guardar o Baja, comprobando también las guardas ante entrega directa al listener. | Cero escrituras y ficha intacta. | `impideEscriturasDesdeFichaInactiva` | Superado. |
| `CTL-09` | Cargar ficha activa, escribir otro DNI en búsqueda y confirmar la baja. | La confirmación y la llamada usan el DNI de la ficha. Se muestra el DTO inactivo y quedan bloqueadas las escrituras. | `confirmaBajaConElDniSeleccionado` | Superado. |
| `CTL-10` | Cargar ficha activa y cancelar la baja mediante No o cierre. | Cero llamadas de baja, ficha y controles conservados. | `conservaFichaAlCancelarBaja` | Superado. |
| `CTL-11` | Parametrizar consulta, alta, modificación y baja con `IllegalArgumentException` del contrato. | Mensaje funcional de la operación, con independencia del texto de la excepción. Se restaura disponibilidad y cada intento se ejecuta una vez. | `distingueRechazoPorTipoDeExcepcion` | Superado. |
| `CTL-12` | Lanzar un fallo técnico durante consulta. | Mensaje técnico en el EDT, controles restaurados y ninguna ficha previa presentada como resultado actual. | `restauraControlesTrasFalloDeConsulta` | Superado. |
| `CTL-13` | Parametrizar fallos técnicos de alta, modificación y baja. | Mensaje que pide consultar el DNI antes de repetir. Un intento por acción, sin reintento automático al terminar el worker. | `noReintentaEscriturasTrasFalloTecnico` | Superado. |
| `CTL-14` | Ejecutar `EU-SW-01`, `EU-SW-02` y los casos de fecha. | Rechazo local o delegación exacta según entrada. | `validaYConvierteLosDatosDelFormulario` | Superado. |
| `CTL-15` | Bloquear una consulta en el contrato. Intentar consultar o escribir otra vez, incluso mediante el listener. Liberar la primera. | Una llamada, ejecutada fuera del EDT. Bloqueo mientras está pendiente y restauración en EDT. | `evitaSolicitudesSimultaneasYUsaElEdt` | Superado. |
| `CTL-16` | Iniciar una operación, desactivar el panel, comprobar su limpieza y liberar una respuesta exitosa o errónea. | La respuesta anterior no presenta ficha ni mensaje tras la salida. | `descartaRespuestaAlAbandonarElPanel` | Superado. |
| `CTL-17` | Desactivar y reactivar antes de liberar la operación anterior. Intentar otra solicitud. Liberar la anterior y lanzar una nueva. | Reentrada con formulario vacío y bloqueo aún activo. La primera respuesta se descarta, se habilitan controles al terminar, y solo entonces puede ejecutarse la segunda solicitud. | `mantieneElBloqueoAlReentrar` | Superado. |
| `CTL-18` | Con operación pendiente, sustituir la sesión por otra instancia administrativa del mismo rol, por otro rol o por ausencia. Liberar sin reactivar. | La comparación identifica el cambio incluso con el mismo rol. No se toca la ficha con el resultado anterior, el panel se limpia y queda sin acceso para el contexto anterior. | `descartaRespuestaDeOtraSesion` | Superado. |
| `CTL-19` | Activar, desactivar y activar varias veces. Luego consultar. | Una sola delegación por acción, con listeners instalados una vez. | `registraListenersUnaSolaVez` | Superado. |
| `CTL-20` | Desde alta preparada o ficha activa, pulsar Limpiar. | Se borran datos y mensajes, se vuelve al formulario vacío y no hay llamada al contrato. | `limpiaElFormularioSinDelegar` | Superado. |
| `CTL-21` | Activar con sesión ausente o con cada uno de los otros tres roles. | Mensaje de acceso, controles bloqueados y cero llamadas. | `requiereSesionAdministrativaEnLaVista` | Superado. |
| `CTL-22` | Construir con vista, contrato o proveedor de sesión nulo, uno por variante. | `NullPointerException`. | `rechazaDependenciasNulas` | Superado. |
| `CTL-23` | Durante una confirmación simulada, desactivar o cambiar el contexto antes de devolver Sí. | La confirmación obsoleta no envía la baja. | `ignoraConfirmacionDeUnContextoAnterior` | Superado. |

## 9. Contrato y adaptador — `GestionPacientesAdaptadorTest`

| ID | Preparación y acción | Resultado esperado | Método JUnit previsto | Resultado de ejecución |
|---|---|---|---|---|
| `ADP-01` | Consultar DNI conocido a través del adaptador. Usar un colaborador registrador que delegue al servicio real. | Una llamada con el DNI exacto y `Optional` con todos los componentes y estado. | `delegaConsultaYMapeaLaEntidad` | Superado. |
| `ADP-02` | Consultar DNI inexistente con repositorio vacío. | El `null` del servicio interno se transforma en `Optional.empty()`. | `devuelveOptionalVacioSiNoExiste` | Superado. |
| `ADP-03` | Alta con los cinco campos distintos de los iniciales. | Una delegación con cada argumento en su posición, ficha activa y registro consultable. | `delegaAltaYDevuelveFichaActiva` | Superado. |
| `ADP-04` | Modificar una ficha activa. | Una delegación exacta, mismo DNI y los cinco datos actualizados en la respuesta. | `delegaModificacionYConservaDni` | Superado. |
| `ADP-05` | Dar de baja a un paciente activo y consultarlo después. | Una delegación de baja. Ambas fichas muestran el paciente conservado e inactivo. | `delegaBajaSinEliminarLaFicha` | Superado. |
| `ADP-06` | Parametrizar duplicado activo e inactivo, modificación ausente e inactiva, baja ausente y repetida, y entradas inválidas. | `IllegalArgumentException` y estado previo conservado. La prueba se apoya en el tipo de excepción y en el estado observable. | `conservaRechazosFuncionales` | Superado. |
| `ADP-07` | Ejercitar constructor con servicio nulo y las dos operaciones de escritura con DTO nulo. | Constructor y escrituras rechazan los nulos con `NullPointerException`. El DTO nulo no llega al servicio. | `rechazaServicioYDatosNulos` | Superado. |
| `ADP-08` | Capturar ficha de alta y ficha de consulta. Modificar después el paciente y darlo de baja por el servicio real. | Los DTO capturados conservan valores y estado originales. La consulta nueva devuelve los valores actualizados e inactivos. | `mantieneInstantaneasIndependientesDelDominio` | Superado. |
| `ADP-09` | Construir DTO equivalentes con `String`, `LocalDate` y el mismo estado. | Sus accesores entregan los valores esperados y los records equivalentes se comparan por valor. | `conservaValoresEnRecordsInmutables` | Superado. |

La comprobación de inmutabilidad combina la estructura de los records y los tipos inmutables de sus componentes con la prueba de independencia observable `ADP-08`. Se evita basar la prueba en la identidad de objetos `String` o `LocalDate`.

## 10. Navegación y composición

| ID | Preparación y acción | Resultado esperado | Clase y método JUnit previstos | Resultado de ejecución |
|---|---|---|---|---|
| `NAV-01` | Registrar CU12 y mostrar área administrativa con permiso gráfico. Pulsar «Gestionar pacientes». | Una sola tarjeta visible, contiene la vista CU12, y la acción de entrada se invoca una vez. | `NavegadorGestionPacientesTest.abreCu12DesdeAreaAdministrativa` | Superado. |
| `NAV-02` | Mostrar los destinos paciente, médico y administrador. Buscar la acción en su tarjeta visible e intentar disparar el botón del área oculta. | Sus pantallas carecen de acceso y el evento fuera del área administrativa no cambia la tarjeta ni activa CU12. | `NavegadorGestionPacientesTest.impideAccesoDesdeOtrosDestinos` | Superado. |
| `NAV-03` | Mostrar el destino administrativo con el proveedor de acceso devolviendo falso. | El botón no abre CU12 ni invoca la entrada. Mostrar una tarjeta por rol y tener una sesión válida son condiciones distintas. | `NavegadorGestionPacientesTest.requiereAccesoAlAbrirCu12` | Superado. |
| `NAV-04` | Abrir CU12, cargar una ficha y salir mediante Volver, inicio o cambio a otro rol válido. | Cada salida invoca `desactivar()` una vez, limpia datos y muestra el destino esperado. Una llamada con rol nulo no cambia el destino. | `NavegadorGestionPacientesTest.limpiaAlSalirPorCadaRuta` | Superado. |
| `NAV-05` | Abrir CU12, retirar el acceso gráfico y pulsar Volver. | Se muestra el inicio de sesión y se limpia el panel CU12. | `NavegadorGestionPacientesTest.vuelveAlInicioSiYaNoHayAcceso` | Superado. |
| `NAV-06` | Intentar registrar CU12 por segunda vez con otra vista. | `IllegalStateException`. El primer panel y su acción permanecen operativos y únicos. | `NavegadorGestionPacientesTest.rechazaRegistroDuplicado` | Superado. |
| `NAV-07` | Construir `AplicacionCliente` con el constructor original y componer CU00. Acceder como administrativo. | El flujo CU00 conserva su destino y el área administrativa carece del botón CU12. | `AplicacionClienteCu12Test.conservaComposicionOriginal` | Pendiente. |
| `NAV-08` | Construir con autenticación y contrato inyectados. Autenticar como administrativo y consultar desde CU12. | El mismo login abre el área administrativa. La instancia de contrato inyectada recibe una consulta y su respuesta llega al panel. | `AplicacionClienteCu12Test.inyectaContratoEnLaComposicionComun` | Pendiente. |
| `NAV-09` | Crear la aplicación con autenticación nula, o con contrato nulo en el constructor de dos argumentos. | Se conservan las comprobaciones de dependencias con `NullPointerException`. | `AplicacionClienteCu12Test.rechazaDependenciasNulas` | Pendiente. |

**Adaptación aceptada para la futura implementación de pruebas, previa coordinación con el equipo.** La composición real de `AplicacionCliente` es privada y crea un `JFrame` en el mismo método. Se ha acordado extraer la composición del panel principal a un método de paquete, por ejemplo `crearPanelPrincipal()`, para permitir pruebas headless y conservar el comportamiento y los constructores existentes. Los casos `NAV-07` y `NAV-08` podrían ejercerla en el mismo paquete y en el EDT sin abrir ventanas. La integración en `servidor` puede seguir el patrón actual de CU00 y montar las clases reales por sus APIs existentes. Si se aplaza la extracción, el constructor se prueba en headless y la composición ejecutable se verifica manualmente. No se propone cambiar la visibilidad de métodos privados de negocio o de coordinación para incrementar cobertura.

## 11. Integración cliente-servidor

Las pruebas residen en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu12/GestionPacientesCu12IntegracionTest.java`. La composición conecta `VistaInicioSesion`, `ControladorAutenticacion`, `NavegadorAplicacion`, `VistaGestionPacientes`, `ControladorGestionPacientes`, el contrato `GestionPacientes`, `GestionPacientesAdaptador`, `GestionPacientesAdministrativoImpl` y un `RepositorioPacientes` nuevo. `AutenticacionSSOService` emplea el `ProveedorSSOMock` existente para simular la dependencia hospitalaria. Los casos headless de baja usan la respuesta controlada del diálogo. Los servicios de CU12 son reales.

| ID | Preparación y recorrido | Resultado esperado | Método JUnit previsto | Resultado de ejecución |
|---|---|---|---|---|
| `INT-01` | Repositorio vacío. Autenticar como administrativo, abrir CU12, consultar `TEST001`, darlo de alta, volver a consultar, modificar los cinco datos, darlo de baja y consultarlo otra vez. | Ausencia inicial, alta activa, ficha recuperada, datos modificados con el mismo DNI, estado de baja y última ficha inactiva con los datos modificados. Los mensajes y controles siguen cada transición. | `recorreConsultaAltaModificacionBajaYConsultaFinal` | Superado. |
| `INT-02` | Registrar `TEST001` y parametrizar que esté activo o inactivo. Intentar alta con los mismos DNI y nuevos datos. | Mensaje de rechazo funcional y ficha original intacta. | `rechazaDuplicadosSinSobrescribirPacientes` | Superado. |
| `INT-03` | Autenticar por separado como paciente, médico y administrador con el proveedor existente. | Cada rol llega a su destino CU00. CU12 no es accesible desde su pantalla. | `restringeElAccesoGraficoPorRol` | Superado. |
| `INT-04` | Cargar un paciente activo y cancelar la confirmación. Consultarlo después. | El paciente sigue activo y conserva sus datos. | `conservaPacienteActivoAlCancelarBaja` | Superado. |
| `INT-05` | Cargar una ficha activa. Antes de guardar la modificación, darla de baja con el servicio real como parte de la preparación. | El servidor rechaza la edición de la ficha desactualizada. Una nueva consulta devuelve los datos originales y estado inactivo. | `rechazaEdicionDeFichaDadaDeBajaEnServidor` | Superado. |
| `INT-06` | Cargar una ficha, salir al área administrativa y volver a abrir CU12. Repetir pasando por inicio y autenticando otra sesión administrativa. | El panel vuelve vacío en ambos recorridos y solo muestra datos al realizar una nueva consulta. | `limpiaDatosAlNavegarYAlReautenticar` | Superado. |

Los casos `CTL-15` a `CTL-18` controlan el momento de finalización para reproducir solicitudes obsoletas de forma determinista. La integración comprueba el recorrido con las implementaciones reales. La restricción de rol probada en `INT-03` corresponde a la navegación gráfica. La autorización efectiva deberá verificarse en el servidor cuando el equipo defina el contexto autenticado común.

## 12. Trazabilidad y ejecución con JUnit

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

| ID | Alcance | Resultado esperado y trazabilidad | Resultado de ejecución |
|---|---|---|---|
| `REG-01` | Ejecutar `GestionPacientesAdministrativoTest`, `PacienteTest` y `RepositorioPacientesTest`. | Se mantienen los 69, 35 y 4 casos existentes del servidor CU12. Incluye modificación sin cambios parciales, baja lógica, consulta de inactivos y matrices binarias originales. | Ejecutada y superada. |
| `REG-02` | Ejecutar las 53 pruebas del cliente CU00 y `AutenticacionCu00IntegracionTest`. | Se mantienen el inicio, destinos por rol, credenciales incorrectas, navegación con rol nulo y las 6 integraciones. `CPC46` conserva la corrección del mensaje residual de autenticación. | Ejecutada y superada. |
| `REG-03` | Ejecutar la suite completa con los escenarios nuevos. | Cada prueba previa sigue superándose. Registrar por separado el subtotal de las incorporaciones CU12 y explicar cualquier diferencia de recuento. | Ejecutada y superada. |
| `REG-04` | Repetir `CTL-07`, `CTL-15` a `CTL-18` e `INT-06` ante cambios en navegación o sesión. | Se preservan el DNI seleccionado, el bloqueo de solicitudes simultáneas y el descarte de respuestas antiguas. | Casos asociados ejecutados en esta verificación. Regresión aplicable a cambios futuros. |

## 14. Demostración gráfica manual

La desarrolladora comunicó que ejecutó la demostración gráfica, comprobó el funcionamiento de CU12 y tomó una captura de pantalla. No se dispone de un registro individual de los pasos manuales. Las comprobaciones de esta tabla requieren escritorio y datos ficticios.

| ID | Comprobación manual | Resultado esperado | Resultado de ejecución |
|---|---|---|---|
| `MAN-01` | Iniciar CU00, entrar como administrativo y abrir CU12. | Una sola ventana. El formulario es legible y el regreso al área administrativa es visible. | Sin evidencia individual en el registro manual disponible. |
| `MAN-02` | Acceder por separado con los otros tres roles. | Cada usuario ve su área y carece del acceso «Gestionar pacientes». | Sin evidencia individual en el registro manual disponible. |
| `MAN-03` | Consultar ausente, dar de alta, modificar, dar de baja y volver a consultar. | Los controles, mensajes y estado corresponden a cada operación. El DNI de la ficha permanece fijo al editar. | Sin evidencia individual en el registro manual disponible. |
| `MAN-04` | Abrir el diálogo de baja. Cerrar, repetir con No, y finalmente repetir con Sí. | El diálogo identifica el DNI correcto. Las dos primeras acciones conservan la ficha activa. La última muestra el estado de baja. | Sin evidencia individual en el registro manual disponible. |
| `MAN-05` | Mantener pendiente una operación controlada, salir y volver antes de que termine. | Swing sigue respondiendo. La ficha se limpia al salir, las operaciones están bloqueadas al volver y la respuesta antigua no reaparece. Si se usa un depurador, suspender únicamente el hilo del worker. | Sin evidencia individual en el registro manual disponible. |
| `MAN-06` | Comprobar textos, navegación por teclado y tamaño mínimo del área. | Etiquetas y mensajes legibles, Enter en búsqueda, acceso a las acciones y campos mediante desplazamiento si hace falta. | Sin evidencia individual en el registro manual disponible. |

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
- Las pruebas headless de confirmación utilizan la adaptación implementada. La extracción de la composición de `AplicacionCliente` sigue pendiente de coordinación con el equipo. El diálogo real y la ventana se comprueban en el entorno de demostración.
- CU00 carece de un flujo de cierre de sesión en el alcance revisado. Las pruebas representan salida por navegación y nueva autenticación, y simulan el reemplazo de la sesión en los casos unitarios que necesitan aislar ese evento.
- Una operación ya delegada puede terminar después de abandonar la pantalla. Los casos de concurrencia verifican el bloqueo del panel y el descarte visual del resultado. Para una escritura, el efecto que ya haya aplicado el servidor se comprueba por consulta.
- La documentación disponible verifica el requisito y el comportamiento descrito en #76. El contraste con una ficha narrativa formal de CU12 queda pendiente si el equipo dispone de ella. La variante de año ISO extendido caracteriza el código existente y queda abierta a revisión de presentación.

### Resultados reales

La verificación de referencia corresponde al código guardado hasta `1234f6b`. Se ejecutó `mvn clean verify` desde la raíz con Temurin **Java 21.0.13.1** y Swing en modo headless. El resultado comunicado fue **`BUILD SUCCESS`**. Los XML de Surefire en `cliente/target/surefire-reports` y `servidor/target/surefire-reports` confirman la versión de Java y los recuentos. Esta actualización documental se basa en los informes existentes.

| Módulo | Unitarias nuevas CU12 | Integración nueva CU12 | Total de pruebas | Fallos | Errores | Omisiones |
|---|---:|---:|---:|---:|---:|---:|
| Contratos | 0 | 0 | 0 | 0 | 0 | 0 |
| Cliente | 123 | 0 | 176 | 0 | 0 | 0 |
| Servidor | 140 | 38 | 686 | 0 | 0 | 0 |
| **Total** | **263** | **38** | **862** | **0** | **0** | **0** |

| Clase nueva | Ejecuciones superadas |
|---|---:|
| `EstadoGestionPacientesTest` | 11 |
| `VistaGestionPacientesTest` | 13 |
| `ControladorGestionPacientesTest` | 89 |
| `NavegadorGestionPacientesTest` | 10 |
| `GestionPacientesAdaptadorTest` | 140 |
| `GestionPacientesCu12IntegracionTest` | 38 |

Los contadores `LINE` y `BRANCH` se contrastaron con `target/site/jacoco/jacoco.xml` de cada módulo con informe. Los subconjuntos CU12 se calcularon sumando los contadores de las clases indicadas.

| Alcance | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente global | 513/552 · 92,93 % | 150/162 · 92,59 % |
| Servidor global | 595/651 · 91,40 % | 300/354 · 84,75 % |
| Cliente CU12, estado, vista y controlador, incluidas sus clases anidadas | 301/306 · 98,37 % | 97/102 · 95,10 % |
| Servidor CU12, adaptador, servicio, entidad y repositorio | 128/128 · 100 % | 58/58 · 100 % |
| Contratos | Sin informe | Sin informe |

Cliente y servidor cumplen el mínimo Maven de líneas del **75 %**, el objetivo de líneas **superior al 80 %** y el mínimo de ramas del **65 %**. La suite cumple el criterio de cero fallos y errores. La duplicación inferior al **3 %** queda sin medir. La revisión de los POM, los archivos de configuración versionados y `.github/workflows/maven.yml` no encontró un mecanismo de medición configurado. El flujo de CI ejecuta `mvn -B verify`. La evidencia de esta sección corresponde a la verificación local.

### Trazabilidad de las ejecuciones

Las tablas de diseño indican el estado de cada caso. Para los casos parametrizados, la correspondencia se verificó entre los identificadores y variantes del código JUnit y las invocaciones registradas en Surefire. Un mismo resultado puede cubrir varios identificadores de diseño. Por ejemplo, `CTL-04` cubre las variantes de DNI vacío y blanco de `EU-SW-03`.

| ID | Variantes de integración superadas | Ejecuciones |
|---|---|---:|
| `INT-01` | Consulta ausente, alta, nueva consulta, modificación, baja lógica y consulta del inactivo en el mismo recorrido. | 1 |
| `INT-02` | Alta duplicada con ficha activa y con ficha inactiva. | 2 |
| `INT-03` | Restricción gráfica para paciente, médico y administrador. | 3 |
| `INT-04` | Cancelación con No y con cierre del diálogo simulado. | 2 |
| `INT-05` | Rechazo de edición cuando el servidor dio de baja la ficha después de seleccionarla. | 1 |
| `INT-06` | Volver al área administrativa con la misma sesión y pasar por el inicio para autenticarse de nuevo. | 2 |

Surefire registró las siguientes invocaciones Pairwise sin fallos, errores ni omisiones. La cobertura de parejas se refiere a las matrices aplicables del diseño.

| Matriz | Filas superadas | Parejas cubiertas |
|---|---:|---:|
| `PW-SA` | 27/27 | 219/219 · 100 % |
| `PW-SM` | 18/18 | 114/114 · 100 % |
| `PW-CA` | 31/31 | 257/257 · 100 % |
| `PW-CM` | 31/31 | 257/257 · 100 % |

**Identificadores de las filas ejecutadas**

- **PW-SA:** `PW-SA-01`, `PW-SA-02`, `PW-SA-03`, `PW-SA-04`, `PW-SA-05`, `PW-SA-06`, `PW-SA-07`, `PW-SA-08`, `PW-SA-09`, `PW-SA-10`, `PW-SA-11`, `PW-SA-12`, `PW-SA-13`, `PW-SA-14`, `PW-SA-15`, `PW-SA-16`, `PW-SA-17`, `PW-SA-18`, `PW-SA-19`, `PW-SA-20`, `PW-SA-21`, `PW-SA-22`, `PW-SA-23`, `PW-SA-24`, `PW-SA-25`, `PW-SA-26`, `PW-SA-27`.
- **PW-SM:** `PW-SM-01`, `PW-SM-02`, `PW-SM-03`, `PW-SM-04`, `PW-SM-05`, `PW-SM-06`, `PW-SM-07`, `PW-SM-08`, `PW-SM-09`, `PW-SM-10`, `PW-SM-11`, `PW-SM-12`, `PW-SM-13`, `PW-SM-14`, `PW-SM-15`, `PW-SM-16`, `PW-SM-17`, `PW-SM-18`.
- **PW-CA:** `PW-CA-01`, `PW-CA-02`, `PW-CA-03`, `PW-CA-04`, `PW-CA-05`, `PW-CA-06`, `PW-CA-07`, `PW-CA-08`, `PW-CA-09`, `PW-CA-10`, `PW-CA-11`, `PW-CA-12`, `PW-CA-13`, `PW-CA-14`, `PW-CA-15`, `PW-CA-16`, `PW-CA-17`, `PW-CA-18`, `PW-CA-19`, `PW-CA-20`, `PW-CA-21`, `PW-CA-22`, `PW-CA-23`, `PW-CA-24`, `PW-CA-25`, `PW-CA-26`, `PW-CA-27`, `PW-CA-28`, `PW-CA-29`, `PW-CA-30`, `PW-CA-31`.
- **PW-CM:** `PW-CM-01`, `PW-CM-02`, `PW-CM-03`, `PW-CM-04`, `PW-CM-05`, `PW-CM-06`, `PW-CM-07`, `PW-CM-08`, `PW-CM-09`, `PW-CM-10`, `PW-CM-11`, `PW-CM-12`, `PW-CM-13`, `PW-CM-14`, `PW-CM-15`, `PW-CM-16`, `PW-CM-17`, `PW-CM-18`, `PW-CM-19`, `PW-CM-20`, `PW-CM-21`, `PW-CM-22`, `PW-CM-23`, `PW-CM-24`, `PW-CM-25`, `PW-CM-26`, `PW-CM-27`, `PW-CM-28`, `PW-CM-29`, `PW-CM-30`, `PW-CM-31`.

### Pendientes de cierre

- `NAV-07`, `NAV-08` y `NAV-09`. La prueba previa `CPC45` sigue ejecutándose como regresión de CU00.
- Autorización efectiva del servidor, pendiente del acuerdo arquitectónico común.
- Revisión independiente del código.
- Medición de duplicación inferior al 3 %, sin mecanismo configurado en la revisión del repositorio.
- Evidencia individual de `MAN-01`, `MAN-02`, `MAN-03`, `MAN-04`, `MAN-05` y `MAN-06`. La desarrolladora comunicó que realizó la demostración general, comprobó el funcionamiento de CU12 y tomó una captura de pantalla. Ese registro general no detalla los pasos verificados de cada caso.
## 16. Actualización de resultados — 03/12/2026

Tras la incorporación de la corrección del CU20 mediante
el PR #80, se ha repetido la verificación completa del proyecto.

- Rama: `feature/CU12-cliente`.
- Commit verificado: `a0ddf76`.
- Versión cliente: `1.2.0-SNAPSHOT`.
- Versión servidor: `1.0.0-SNAPSHOT`.
- Comando: `mvn clean verify`.
- Resultado: BUILD SUCCESS.
- Tiempo de ejecución: 23,907 s.

### Resultados de Surefire

| Alcance | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Cliente global | 176 | 176 | 0 | 0 | 0 |
| Servidor global | 683 | 683 | 0 | 0 | 0 |
| Total proyecto | 859 | 859 | 0 | 0 | 0 |
| Total CU12 | 409 | 409 | 0 | 0 | 0 |

Las 409 pruebas asociadas al CU12 mantienen sus
resultados satisfactorios.

### Resultados de JaCoCo

| Alcance | Líneas | Ramas |
|---|---:|---:|
| Cliente global | 513/552 (92,93 %) | 150/162 (92,59 %) |
| Servidor global | 595/651 (91,40 %) | 300/354 (84,75 %) |
| Cliente CU12, sin clases internas | 283/285 (99,30 %) | 91/96 (94,79 %) |
| Servidor CU12 y adaptador | 128/128 (100 %) | 58/58 (100 %) |

Se superan los umbrales de cobertura de líneas y ramas
establecidos.

La cobertura específica del cliente se ha calculado
sobre las tres clases principales, sin incluir sus
clases anidadas. Por tanto, su alcance difiere del
registrado en el apartado 15.

Los resultados anteriores se conservan como evidencia
histórica. La incidencia de compilación del CU20
queda resuelta mediante el PR #80.

### Pendientes de cierre

- Casos NAV-07, NAV-08 y NAV-09.
- Evidencias individuales de las comprobaciones manuales.
- Medición de duplicación de código.
- Autorización efectiva del servidor.
- Actualización de Visual Paradigm.
- Validación del renderizado de PlantUML.
- Revisión humana independiente.
- Verificación de la integración continua.

## Regresión de transición 1.0.1

La extracción de `CamposFormulario` conserva la distribución de los campos, sus etiquetas y la lectura del formulario. La selección Surefire `*GestionPacientes*,*GestionIntegraciones*` cubre las vistas afectadas. Véanse la [matriz del lanzador](Transicion-1.0.1.md) y las [mediciones de la PR #202](../Informe-1.0.1.md) para distinguir la validación local de la revisión humana pendiente.

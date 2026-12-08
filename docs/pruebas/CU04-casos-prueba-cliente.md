
# CU04 — Diseño de pruebas del cliente

## 1. Identificación

| Elemento | Información |
|---|---|
| Caso de uso | CU04 — Comunicar incidencias y completar encuestas |
| Requisito funcional | RF04 |
| Actor principal | Paciente |
| Fase | Construcción |
| Iteración | 5 |
| Release objetivo | v0.5.0 |
| Módulo | Cliente |
| Versión de partida | 1.15.0-SNAPSHOT |
| Versión de integración propuesta | 1.16.0-SNAPSHOT |
| Rama | feature/CU04-cliente |
| Issue cliente | #146 |
| Issue servidor | #145 |
| Pull Request servidor | #147 |
| Decisiones aplicables | D-010, D-0012 y D-0013 |
| Estado | Implementado y verificado. Pendiente de revisión independiente e integración en develop. |

## 2. Objetivo

Verificar el funcionamiento del cliente del CU04, comprobando que un paciente autenticado puede comunicar incidencias, completar encuestas de satisfacción y consultar sus registros mediante los contratos compartidos con el servidor.

Se comprobarán la presentación de los datos, la validación de entradas, la delegación de operaciones, la gestión de errores, la navegación, el tratamiento asíncrono de las solicitudes y la protección de los datos asociados a la sesión.

## 3. Elementos bajo prueba

- EstadoIncidenciasEncuestasPaciente.
- VistaIncidenciasEncuestasPaciente.
- ControladorIncidenciasEncuestasPaciente.
- ControladorAutenticacion.
- NavegadorAplicacion.
- AplicacionCliente.
- Integración con IncidenciasEncuestasPaciente y los servicios reales del servidor.

## 4. Técnicas de diseño de pruebas

Se utilizarán las siguientes técnicas:

- Particiones de equivalencia.
- Análisis de valores límite.
- Each-Use.
- Pairwise.
- Pruebas de transición de estados.
- Pruebas de errores y excepciones.
- Pruebas de concurrencia.
- Pruebas de integración.
- Pruebas de regresión.

Las pruebas unitarias utilizarán los componentes reales del cliente y dobles de prueba del contrato cuando sea necesario controlar las respuestas y excepciones.

Las pruebas de integración utilizarán los servicios reales del servidor, conforme a D-0012 y D-0013.

## 5. Particiones de equivalencia y valores límite

### 5.1. Descripción de la incidencia

| ID | Clase | Valor representativo | Validez |
|---|---|---|---|
| D1 | Texto no vacío | Error al consultar una cita | Válida |
| D2 | Un carácter | A | Válida |
| D3 | Texto con espacios exteriores | " Error de acceso " | Válida |
| D4 | Cadena vacía | "" | Inválida |
| D5 | Solo espacios | "   " | Inválida |
| D6 | Valor nulo | null | Inválida, no accesible normalmente desde JTextArea |

No se establece una longitud máxima porque no existe dicha restricción en el contrato.

### 5.2. Puntuación de la encuesta

| ID | Clase | Valor | Validez |
|---|---|---|---|
| P1 | Inferior al mínimo | 0 | Inválida |
| P2 | Límite inferior | 1 | Válida |
| P3 | Valor intermedio | 3 | Válida |
| P4 | Límite superior | 5 | Válida |
| P5 | Superior al máximo | 6 | Inválida |

La interfaz permite seleccionar únicamente puntuaciones entre 1 y 5.

Los valores 0 y 6 se comprobarán mediante pruebas defensivas del controlador si son reproducibles sin modificar la visibilidad de sus métodos. Su rechazo por el servidor ya forma parte de las pruebas del módulo servidor.

### 5.3. Comentario de la encuesta

| ID | Clase | Valor | Validez |
|---|---|---|---|
| C1 | Comentario con contenido | Buena atención | Válida |
| C2 | Comentario vacío | "" | Válida |
| C3 | Comentario con espacios | "   " | Válida |
| C4 | Valor nulo | null | Inválida, no accesible normalmente desde JTextArea |

El comentario es opcional, pero no puede ser nulo, conforme a D-010.

### 5.4. Sesión y autorización

| ID | Clase | Resultado esperado |
|---|---|---|
| S1 | Paciente autenticado con contrato | Acceso permitido |
| S2 | Paciente sin contrato disponible | Acceso no permitido |
| S3 | Sin sesión | Acceso no permitido |
| S4 | Médico | Acceso no permitido |
| S5 | Administrativo | Acceso no permitido |
| S6 | Administrador | Acceso no permitido |
| S7 | Sesión revocada o caducada | Cierre del acceso autenticado |
| S8 | Sesión anterior | Descarte de resultados obsoletos |

### 5.5. Resultado del contrato

| ID | Clase | Resultado esperado |
|---|---|---|
| R1 | Consulta con lista vacía | Tabla sin registros |
| R2 | Consulta con registros | Presentación correcta de datos |
| R3 | Registro satisfactorio | Confirmación y actualización |
| R4 | IllegalArgumentException | Error de validación |
| R5 | SecurityException | Gestión común de cierre de sesión |
| R6 | Excepción técnica | Mensaje de error y recuperación controlada |

### 5.6. Estado de las operaciones

| ID | Clase | Resultado esperado |
|---|---|---|
| O1 | Consulta inicial pendiente | Controles de registro deshabilitados |
| O2 | Listados actualizados | Operaciones permitidas |
| O3 | Operación en ejecución | No iniciar otra operación |
| O4 | Error técnico | Actualización obligatoria antes de registrar |
| O5 | Pantalla desactivada | Limpieza de datos |
| O6 | Nueva activación de la misma sesión | Esperar operación anterior y recargar |
| O7 | Nueva sesión | Descartar respuestas de la sesión anterior |

## 6. Cobertura Each-Use

Cada valor representativo aplicable deberá utilizarse al menos una vez en los casos de prueba.

| Variable | Clases identificadas | Cobertura prevista |
|---|---|---|
| Descripción | D1-D6 | D1-D5 en cliente; D6 defensiva o servidor |
| Puntuación | P1-P5 | P2-P4 en interfaz; P1 y P5 defensivas o servidor |
| Comentario | C1-C4 | C1-C3 en cliente; C4 defensiva o servidor |
| Sesión | S1-S8 | Todas |
| Resultado | R1-R6 | Todas |
| Operación | O1-O7 | Todas |

La cobertura efectiva se calculará después de ejecutar las pruebas, diferenciando los valores accesibles desde la interfaz de los comprobados exclusivamente en el servidor.

### 6.1. Resultados efectivos de cobertura Each-Use

Tras la ejecución satisfactoria de las pruebas, se establece
la siguiente correspondencia entre las clases de equivalencia
identificadas y los casos de prueba implementados.

| Clase | Caso de prueba asociado | Resultado |
|---|---|---|
| D1 | CT17 | Cubierta |
| D2 | CT18 | Cubierta |
| D3 | CT21 | Cubierta |
| D4 | CT19 | Cubierta |
| D5 | CT20 | Cubierta |
| D6 | Pruebas del servidor | No aplicable desde la interfaz |
| P1 | Prueba defensiva de puntuación 0 | Cubierta |
| P2 | CT30 | Cubierta |
| P3 | CT32 | Cubierta |
| P4 | CT34 | Cubierta |
| P5 | Pruebas del servidor | No seleccionable desde la interfaz |
| C1 | CT35 | Cubierta |
| C2 | CT36 | Cubierta |
| C3 | CT37 | Cubierta |
| C4 | Pruebas del servidor | No aplicable desde la interfaz |
| S1 | CT08 | Cubierta |
| S2 | CT07 | Cubierta |
| S3 | CT03 | Cubierta |
| S4 | CT04 | Cubierta |
| S5 | CT05 | Cubierta |
| S6 | CT06 | Cubierta |
| S7 | I13, I14, I15 | Cubierta |
| S8 | CT50, CT51, CT52 | Cubierta |
| R1 | CT09 | Cubierta |
| R2 | CT10 | Cubierta |
| R3 | CT22, CT38 | Cubierta |
| R4 | CT25, CT41, REG01 | Cubierta |
| R5 | CT27, CT43 | Cubierta |
| R6 | CT26, CT42 | Cubierta |
| O1 | CT16 | Cubierta |
| O2 | CT09 | Cubierta |
| O3 | CT28, CT44, CT54, CT55 | Cubierta |
| O4 | CT57 | Cubierta |
| O5 | CT46, CT47 | Cubierta |
| O6 | CT48, CT49 | Cubierta |
| O7 | CT50, CT51, CT64 | Cubierta |

Resumen:

- Clases de equivalencia identificadas: 36.
- Clases aplicables y cubiertas en el cliente: 33.
- Clases comprobadas exclusivamente en el servidor: 3.
- Cobertura Each-Use aplicable al cliente: 33/33 (100 %).

Los valores nulos de descripción y comentario y la puntuación
superior a 5 se comprueban en el servidor, puesto que no
son entradas accesibles normalmente desde la interfaz gráfica.

Las pruebas de la vista también comprueban la disponibilidad
y selección de todas las puntuaciones válidas entre 1 y 5.

## 7. Cobertura Pairwise

### 7.1. Registro de encuestas

Se combinan las puntuaciones representativas válidas con las clases de comentarios válidos.

Precondición: paciente autenticado, contrato disponible, listados actualizados y ninguna operación pendiente.

| ID | Puntuación | Comentario | Resultado esperado |
|---|---|---|---|
| PW01 | 1 | Buena atención | Registro correcto |
| PW02 | 1 | "" | Registro correcto |
| PW03 | 1 | "   " | Registro correcto |
| PW04 | 3 | Buena atención | Registro correcto |
| PW05 | 3 | "" | Registro correcto |
| PW06 | 3 | "   " | Registro correcto |
| PW07 | 5 | Buena atención | Registro correcto |
| PW08 | 5 | "" | Registro correcto |
| PW09 | 5 | "   " | Registro correcto |

Se cubren las nueve parejas posibles entre las tres puntuaciones representativas y las tres clases de comentarios válidos.

Los valores inválidos se comprobarán mediante pruebas específicas.

### 7.2. Consulta de listados

Precondición: paciente autenticado con contrato disponible.

| ID | Incidencias | Encuestas | Resultado esperado |
|---|---|---|---|
| PW10 | Vacía | Vacía | Ambas tablas vacías |
| PW11 | Vacía | Con registros | Solo encuestas visibles |
| PW12 | Con registros | Vacía | Solo incidencias visibles |
| PW13 | Con registros | Con registros | Ambas tablas muestran datos |

Se cubren las cuatro parejas posibles entre los estados de ambos listados.

### 7.3. Operaciones y respuestas del contrato

Precondición: paciente autenticado y listados actualizados.

| ID | Operación | Respuesta | Resultado esperado |
|---|---|---|---|
| PW14 | Registrar incidencia | Correcta | Añadir incidencia y confirmar |
| PW15 | Registrar incidencia | Error funcional | Mostrar error y conservar formulario |
| PW16 | Registrar incidencia | Error técnico | Conservar formulario y exigir actualización |
| PW17 | Registrar incidencia | Error de autorización | Cerrar acceso autenticado |
| PW18 | Registrar encuesta | Correcta | Añadir encuesta y confirmar |
| PW19 | Registrar encuesta | Error funcional | Mostrar error y conservar formulario |
| PW20 | Registrar encuesta | Error técnico | Conservar formulario y exigir actualización |
| PW21 | Registrar encuesta | Error de autorización | Cerrar acceso autenticado |

Se cubren las ocho parejas posibles entre las dos operaciones de registro y los cuatro tipos de respuesta.

Cobertura Pairwise prevista: 21 de 21 parejas en las tres matrices independientes.

### 7.4. Resultados efectivos de cobertura Pairwise

| Matriz | Parejas previstas | Parejas cubiertas | Cobertura |
|---|---:|---:|---:|
| Puntuación y comentario | 9 | 9 | 100 % |
| Consulta de listados | 4 | 4 | 100 % |
| Operaciones y respuestas | 8 | 8 | 100 % |
| Total | 21 | 21 | 100 % |

Las 21 combinaciones previstas se han ejecutado
satisfactoriamente mediante las pruebas del controlador.

Estas ejecuciones están incluidas en las 170 pruebas
unitarias del cliente y no se contabilizan nuevamente.

## 8. Casos de prueba del modelo

Clase JUnit prevista: EstadoIncidenciasEncuestasPacienteTest.

| ID | Precondición y entrada | Resultado esperado | Técnica |
|---|---|---|---|
| M01 | Crear modelo | Listas vacías y fase INICIAL | Equivalencia |
| M02 | Establecer lista de incidencias vacía | Lista vacía | Equivalencia |
| M03 | Establecer incidencias con datos | Datos almacenados correctamente | Equivalencia |
| M04 | Establecer lista de encuestas vacía | Lista vacía | Equivalencia |
| M05 | Establecer encuestas con datos | Datos almacenados correctamente | Equivalencia |
| M06 | Modificar lista original de incidencias | Modelo no alterado | Encapsulación |
| M07 | Modificar lista original de encuestas | Modelo no alterado | Encapsulación |
| M08 | Intentar modificar lista devuelta de incidencias | No permitir modificación | Encapsulación |
| M09 | Intentar modificar lista devuelta de encuestas | No permitir modificación | Encapsulación |
| M10 | Agregar incidencia a lista vacía | Incidencia incorporada | Equivalencia |
| M11 | Agregar incidencia a lista existente | Conservar registros anteriores | Equivalencia |
| M12 | Agregar encuesta a lista vacía | Encuesta incorporada | Equivalencia |
| M13 | Agregar encuesta a lista existente | Conservar registros anteriores | Equivalencia |
| M14 | Cambiar a cada fase disponible | Fase correctamente almacenada | Each-Use |
| M15 | Limpiar modelo con datos | Listas vacías y fase INICIAL | Transición |
| M16 | Limpiar modelo vacío | Estado inicial conservado | Regresión |
| M17 | Establecer lista de incidencias nula | Rechazo controlado | Error |
| M18 | Establecer lista de encuestas nula | Rechazo controlado | Error |
| M19 | Agregar incidencia nula | Rechazo controlado | Error |
| M20 | Agregar encuesta nula | Rechazo controlado | Error |
| M21 | Cambiar fase a null | Rechazo controlado | Error |

## 9. Casos de prueba de la vista

Clase JUnit prevista: VistaIncidenciasEncuestasPacienteTest.

Todas las operaciones gráficas se realizarán en el EDT.

| ID | Precondición y entrada | Resultado esperado | Técnica |
|---|---|---|---|
| V01 | Crear vista | Componentes gráficos disponibles | Equivalencia |
| V02 | Consultar puntuaciones disponibles | Valores 1, 2, 3, 4 y 5 | Valores límite |
| V03 | Introducir descripción | Lectura correcta | Equivalencia |
| V04 | Seleccionar puntuación | Lectura correcta | Each-Use |
| V05 | Introducir comentario | Lectura correcta | Equivalencia |
| V06 | Comentario vacío | Cadena vacía, no null | Equivalencia |
| V07 | Presentar incidencias vacías | Tabla sin filas | Equivalencia |
| V08 | Presentar incidencias con datos | Columnas y valores correctos | Equivalencia |
| V09 | Presentar encuestas vacías | Tabla sin filas | Equivalencia |
| V10 | Presentar encuestas con datos | Columnas y valores correctos | Equivalencia |
| V11 | Presentar estados de incidencia | ABIERTA, EN_REVISION y RESUELTA correctamente representados | Each-Use |
| V12 | Presentar fechas conocidas | Formato de fecha correcto | Equivalencia |
| V13 | Intentar editar tabla de incidencias | Edición no permitida | Error |
| V14 | Intentar editar tabla de encuestas | Edición no permitida | Error |
| V15 | Pulsar Registrar incidencia | Ejecutar acción asociada | Funcional |
| V16 | Pulsar Enviar encuesta | Ejecutar acción asociada | Funcional |
| V17 | Pulsar Actualizar | Ejecutar acción asociada | Funcional |
| V18 | Pulsar Volver | Ejecutar acción asociada | Funcional |
| V19 | Mostrar mensaje satisfactorio | Mensaje visible | Equivalencia |
| V20 | Mostrar mensaje de error | Mensaje visible y diferenciado | Error |
| V21 | Deshabilitar controles | Registro y actualización bloqueados | Transición |
| V22 | Habilitar controles | Registro y actualización disponibles | Transición |
| V23 | Habilitar solo actualización | Registro bloqueado | Transición |
| V24 | Limpiar formulario de incidencia | Descripción vacía | Transición |
| V25 | Limpiar formulario de encuesta | Comentario vacío y puntuación inicial | Transición |
| V26 | Limpiar vista con datos | Formularios y tablas limpios | Seguridad |
| V27 | Mostrar texto con etiquetas HTML | Presentación literal sin interpretación HTML | Seguridad |
| V28 | Sustituir datos de las tablas | No duplicar registros anteriores | Regresión |

## 10. Casos de prueba del controlador

Clase JUnit prevista: ControladorIncidenciasEncuestasPacienteTest.

Salvo indicación contraria, se utilizará una sesión de paciente autenticado con contrato disponible.

### 10.1. Activación y consultas

| ID | Precondición y entrada | Resultado esperado | Técnica |
|---|---|---|---|
| CT01 | Iniciar controlador | Acciones de vista conectadas | Funcional |
| CT02 | Iniciar dos veces | No duplicar escuchadores | Regresión |
| CT03 | Activar sin sesión | No consultar contrato | Seguridad |
| CT04 | Activar como médico | Acceso rechazado | Equivalencia |
| CT05 | Activar como administrativo | Acceso rechazado | Equivalencia |
| CT06 | Activar como administrador | Acceso rechazado | Equivalencia |
| CT07 | Paciente sin contrato | No iniciar consultas | Error |
| CT08 | Activar con contrato válido | Consultar ambos listados | Funcional |
| CT09 | Consultas vacías | Tablas vacías y controles habilitados | Equivalencia |
| CT10 | Consultas con datos | Presentación correcta | Equivalencia |
| CT11 | Actualizar listados | Nuevas consultas al contrato | Funcional |
| CT12 | Fallo al consultar incidencias | Error y registro bloqueado | Error |
| CT13 | Fallo al consultar encuestas | Error sin presentar una actualización parcial | Error |
| CT14 | Actualizar después de un error | Recuperar estado operativo | Transición |
| CT15 | Pulsar Actualizar durante una operación | No duplicar solicitudes | Concurrencia |
| CT16 | Consulta en ejecución | Operaciones de registro bloqueadas | Transición |

### 10.2. Registro de incidencias

Precondición: listados actualizados, salvo indicación contraria.

| ID | Entrada | Resultado esperado | Técnica |
|---|---|---|---|
| CT17 | Descripción válida | Delegación correcta al contrato | Equivalencia |
| CT18 | Descripción de un carácter | Registro permitido | Valor límite |
| CT19 | Descripción vacía | Error sin invocar registro | Equivalencia |
| CT20 | Descripción con espacios únicamente | Error sin invocar registro | Equivalencia |
| CT21 | Descripción con espacios exteriores | Envío del valor según el contrato | Equivalencia |
| CT22 | Registro satisfactorio | Añadir DTO al listado | Funcional |
| CT23 | Registro satisfactorio | Limpiar formulario de incidencia | Funcional |
| CT24 | Registro satisfactorio | Mostrar confirmación | Funcional |
| CT25 | IllegalArgumentException | Mostrar error y conservar formulario | Error |
| CT26 | Excepción técnica | Conservar formulario y bloquear registro | Error |
| CT27 | SecurityException | Cerrar acceso autenticado | Seguridad |
| CT28 | Doble pulsación durante registro | Una sola invocación | Concurrencia |
| CT29 | Registro sin consulta inicial correcta | No invocar contrato | Transición |

### 10.3. Registro de encuestas

Precondición: listados actualizados, salvo indicación contraria.

| ID | Entrada | Resultado esperado | Técnica |
|---|---|---|---|
| CT30 | Puntuación 1 | Registro permitido | Valor límite |
| CT31 | Puntuación 2 | Registro permitido | Each-Use |
| CT32 | Puntuación 3 | Registro permitido | Equivalencia |
| CT33 | Puntuación 4 | Registro permitido | Each-Use |
| CT34 | Puntuación 5 | Registro permitido | Valor límite |
| CT35 | Comentario con texto | Delegación correcta | Equivalencia |
| CT36 | Comentario vacío | Registro permitido | Equivalencia |
| CT37 | Comentario con espacios | Registro permitido | Equivalencia |
| CT38 | Registro satisfactorio | Añadir DTO al listado | Funcional |
| CT39 | Registro satisfactorio | Limpiar formulario de encuesta | Funcional |
| CT40 | Registro satisfactorio | Mostrar confirmación | Funcional |
| CT41 | IllegalArgumentException | Mostrar error y conservar formulario | Error |
| CT42 | Excepción técnica | Conservar formulario y bloquear registro | Error |
| CT43 | SecurityException | Cerrar acceso autenticado | Seguridad |
| CT44 | Doble pulsación durante registro | Una sola invocación | Concurrencia |
| CT45 | Registro sin consulta inicial correcta | No invocar contrato | Transición |

### 10.4. Concurrencia y protección de la sesión

| ID | Precondición y entrada | Resultado esperado | Técnica |
|---|---|---|---|
| CT46 | Consulta pendiente y desactivación | Limpiar vista y modelo | Seguridad |
| CT47 | Registro pendiente y desactivación | No presentar resultado obsoleto | Seguridad |
| CT48 | Regreso con operación pendiente de la misma sesión | Esperar finalización | Concurrencia |
| CT49 | Finalizar operación de activación anterior | Recargar ambos listados | Concurrencia |
| CT50 | Cambiar de paciente durante una consulta | Descartar resultado anterior | Seguridad |
| CT51 | Cambiar de paciente durante un registro | No mostrar datos del paciente anterior | Seguridad |
| CT52 | SecurityException de sesión anterior | No cerrar sesión nueva | Seguridad |
| CT53 | SecurityException de activación anterior con misma sesión | Cerrar acceso vigente | Seguridad |
| CT54 | Registrar encuesta durante registro de incidencia | No iniciar segunda operación | Concurrencia |
| CT55 | Registrar incidencia durante registro de encuesta | No iniciar segunda operación | Concurrencia |
| CT56 | Actualizar después de registro con resultado incierto | Recuperar datos sin repetir envío | Error |
| CT57 | Intentar registrar después de error técnico sin actualizar | Registro bloqueado | Transición |
| CT58 | Fallo al lanzar trabajo asíncrono | Liberar bloqueo y mostrar error | Error |
| CT59 | Ejecutar consulta o registro | Contrato invocado fuera del EDT | Concurrencia |
| CT60 | Completar trabajo asíncrono | Actualización gráfica en EDT | Concurrencia |
| CT61 | Pulsar Volver | Regresar al área del paciente | Funcional |
| CT62 | Desactivar repetidamente | Limpieza segura | Regresión |
| CT63 | Regreso tras fallo técnico de operación anterior | Recargar sin repetir el registro | Concurrencia |
| CT64 | Nueva sesión con operación antigua pendiente | No bloquear indebidamente la nueva sesión | Seguridad |

## 11. Casos de prueba de autenticación

Clase JUnit prevista: ControladorAutenticacionCu04Test.

| ID | Precondición y entrada | Resultado esperado | Técnica |
|---|---|---|---|
| A01 | Autenticación correcta como paciente | Vincular contrato CU04 | Funcional |
| A02 | Autenticación como médico | No vincular contrato CU04 | Seguridad |
| A03 | Autenticación como administrativo | No vincular contrato CU04 | Seguridad |
| A04 | Autenticación como administrador | No vincular contrato CU04 | Seguridad |
| A05 | Consultar contrato sin sesión | Optional vacío | Seguridad |
| A06 | Consultar contrato con sesión vigente | Contrato disponible | Funcional |
| A07 | Consultar contrato con sesión diferente | Optional vacío | Seguridad |
| A08 | Cerrar sesión | Contrato no disponible | Seguridad |
| A09 | Proveedor de contrato devuelve null | Rechazar acceso y revocar sesión provisional | Error |
| A10 | Proveedor lanza excepción | Rechazar acceso y revocar sesión provisional | Error |
| A11 | Autenticación sin proveedor CU04 | Mantener comportamiento anterior | Regresión |
| A12 | Autenticación fallida | No vincular contrato | Seguridad |

## 12. Casos de prueba de navegación

Clase JUnit prevista: NavegadorAplicacionCu04Test.

| ID | Precondición y entrada | Resultado esperado | Técnica |
|---|---|---|---|
| N01 | Registrar pantalla CU04 | Pantalla incorporada | Funcional |
| N02 | Paciente con contrato disponible | Opción visible | Funcional |
| N03 | Paciente sin contrato disponible | Opción no disponible | Seguridad |
| N04 | Médico autenticado | Opción no disponible | Seguridad |
| N05 | Administrativo autenticado | Opción no disponible | Seguridad |
| N06 | Administrador autenticado | Opción no disponible | Seguridad |
| N07 | Pulsar opción CU04 | Activar pantalla | Funcional |
| N08 | Volver al área del paciente | Ejecutar desactivación | Transición |
| N09 | Cerrar sesión desde CU04 | Ejecutar limpieza y cierre común | Seguridad |
| N10 | Registrar pantalla dos veces | Rechazar registro duplicado | Error |
| N11 | Cambiar disponibilidad del contrato | Actualizar visibilidad | Transición |
| N12 | Utilizar pantallas anteriores | Mantener navegación existente | Regresión |

## 13. Casos de prueba de integración cliente-servidor

Clase JUnit implementada:

`servidor/src/test/java/es/uclm/esi/iso2/cliente/configuracion/IncidenciasEncuestasPacienteClienteIntegracionTest.java`

La demostración gráfica se encuentra en:

`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu04/`

Se utilizarán la vista y el controlador reales, los contratos compartidos, el adaptador real, los servicios reales y los repositorios en memoria del servidor.

Solo se simularán las dependencias externas necesarias para la autenticación.

| ID | Precondición y entrada | Resultado esperado |
|---|---|---|
| I01 | Paciente autenticado sin registros | Listados vacíos |
| I02 | Registrar incidencia válida | Incidencia almacenada y presentada |
| I03 | Consultar incidencia registrada | Estado inicial ABIERTA |
| I04 | Registrar varias incidencias | Todas disponibles con identificadores propios |
| I05 | Registrar encuesta con comentario | Encuesta almacenada y presentada |
| I06 | Registrar encuesta sin comentario | Registro correcto |
| I07 | Registrar encuesta con puntuación 1 | Registro correcto |
| I08 | Registrar encuesta con puntuación 5 | Registro correcto |
| I09 | Registrar descripción vacía | No almacenar incidencia |
| I10 | Actualizar listados | Recuperar registros del servidor |
| I11 | Dos pacientes con incidencias distintas | Aislamiento de incidencias |
| I12 | Dos pacientes con encuestas distintas | Aislamiento de encuestas |
| I13 | Revocar sesión antes de consultar | Acceso rechazado y cierre local |
| I14 | Revocar sesión antes de registrar incidencia | No almacenar incidencia |
| I15 | Revocar sesión antes de registrar encuesta | No almacenar encuesta |
| I16 | Autenticación con rol no autorizado | No habilitar CU04 |
| I17 | Cerrar sesión y acceder como otro paciente | No mostrar datos anteriores |
| I18 | Volver a acceder con el mismo paciente | Recuperar sus registros |
| I19 | Composición independiente de CU04 | Integración correcta con autenticación y navegación |
| I20 | Composición conjunta con otros casos de uso | Mantener compatibilidad |

La integración se realizará dentro de una misma JVM. No acredita comunicación de red ni conexión con sistemas hospitalarios reales.

## 14. Demostración gráfica y pruebas manuales

| ID | Acción | Resultado esperado |
|---|---|---|
| PM01 | Iniciar sesión como paciente | Mostrar opción Incidencias y encuestas |
| PM02 | Acceder al CU04 | Mostrar formularios y listados |
| PM03 | Registrar incidencia válida | Confirmación y nueva fila |
| PM04 | Registrar incidencia vacía | Mensaje de validación |
| PM05 | Completar encuesta con comentario | Confirmación y nueva fila |
| PM06 | Completar encuesta sin comentario | Registro correcto |
| PM07 | Actualizar listados | Mostrar datos almacenados |
| PM08 | Volver y acceder nuevamente | Recuperar datos del paciente |
| PM09 | Cerrar sesión y acceder como otro paciente | No mostrar registros anteriores |
| PM10 | Acceder con un rol diferente | No mostrar opción CU04 |

Se utilizarán datos ficticios y se conservarán capturas representativas.

## 15. Correspondencia con las pruebas JUnit

| Grupo | Clase implementada | Estado |
|---|---|---|
| M01-M21 | EstadoIncidenciasEncuestasPacienteTest | 26/26 superadas |
| V01-V28 | VistaIncidenciasEncuestasPacienteTest | 32/32 superadas |
| CT01-CT64 | ControladorIncidenciasEncuestasPacienteTest | Superadas |
| A01-A12 | ControladorAutenticacionCu04Test | 13/13 superadas |
| N01-N12 | NavegadorAplicacionCu04Test | 12/12 superadas |
| PW01-PW21 | Pruebas parametrizadas del controlador | 21/21 superadas |
| REG01 | ControladorIncidenciasEncuestasPacienteTest | Superada tras corrección |
| I01-I20 | IncidenciasEncuestasPacienteClienteIntegracionTest | 20/20 superadas |
| PM01-PM10 | DemoIncidenciasEncuestasCu04 | 10/10 realizadas correctamente |

La clase ControladorIncidenciasEncuestasPacienteTest contiene
87 ejecuciones, incluyendo las pruebas funcionales, las pruebas
parametrizadas, la cobertura Pairwise y la prueba de regresión REG01.

El total de pruebas unitarias del cliente es de 170 ejecuciones.
Las pruebas Pairwise y de regresión están incluidas en dicho total
y no deben contabilizarse nuevamente.

Los identificadores se incorporarán a los nombres o DisplayName de las pruebas para garantizar la trazabilidad.

Un caso de diseño puede corresponder a varias ejecuciones parametrizadas. Las matrices Pairwise pueden reutilizar pruebas funcionales existentes sin duplicar innecesariamente código.

## 16. Criterios de ejecución

- Utilizar JUnit 6.
- Ejecutar las operaciones gráficas en el EDT.
- Ejecutar las pruebas unitarias sin abrir ventanas.
- Utilizar esperas controladas para las operaciones asíncronas.
- No utilizar Thread.sleep como mecanismo de sincronización.
- No modificar la visibilidad de métodos privados para aumentar la cobertura.
- Comprobar las invocaciones al contrato y los resultados observables.
- Ejecutar las pruebas de regresión de todos los módulos.

Comando de verificación final:

```powershell
mvn clean verify
```

## 17. Criterios de aceptación

| Indicador | Objetivo |
|---|---|
| Compilación | BUILD SUCCESS |
| Pruebas fallidas | 0 |
| Errores | 0 |
| Cobertura de líneas | Superior al 80 % |
| Cobertura de ramas | Al menos 65 % |
| Duplicación | Inferior al 3 % |
| Revisión humana | Obligatoria |
| Integración continua | Correcta |

## 18. Resultados de ejecución

### 18.1. Resultados de las pruebas automatizadas

Las pruebas del cliente CU04 se han ejecutado el 08/12/2026
mediante Maven, JUnit 6 y Java 21, en la rama
feature/CU04-cliente.

| Componente | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Modelo | 26 | 26 | 0 | 0 | 0 |
| Vista | 32 | 32 | 0 | 0 | 0 |
| Controlador | 87 | 87 | 0 | 0 | 0 |
| Autenticación | 13 | 13 | 0 | 0 | 0 |
| Navegación | 12 | 12 | 0 | 0 | 0 |
| Total pruebas unitarias | 170 | 170 | 0 | 0 | 0 |
| Integración cliente-servidor | 20 | 20 | 0 | 0 | 0 |
| Total cliente CU04 | 190 | 190 | 0 | 0 | 0 |

La ejecución conjunta de las 170 pruebas unitarias finalizó
correctamente a las 23:08:45.

Las 20 pruebas de integración finalizaron correctamente a las
23:12:37, con un tiempo de ejecución de las pruebas de 6,831 segundos.

Considerando también las 208 pruebas específicas del servidor
CU04 verificadas anteriormente, se han superado 398 ejecuciones
automatizadas específicas del caso de uso.

Los resultados corresponden a las ejecuciones finales, tras
corregir el defecto DEF-CU04-CLI-01.

### 18.2. Resultados de la demostración gráfica

La demostración se ha realizado el 08/12/2026 mediante la clase
DemoIncidenciasEncuestasCu04, utilizando los componentes reales
del cliente y del servidor, repositorios en memoria y un
proveedor externo de autenticación simulado.

Se han utilizado exclusivamente usuarios y datos ficticios.

| ID | Resultado obtenido | Estado |
|---|---|---|
| PM01 | Se muestra el área del paciente con acceso al CU04. | Superada |
| PM02 | Se muestran los formularios y listados inicialmente vacíos. | Superada |
| PM03 | Se registra INC-001 con estado Abierta y mensaje de confirmación. | Superada |
| PM04 | Se muestra un mensaje de validación y no se crea otra incidencia. | Superada |
| PM05 | Se registra ENC-001 con puntuación 5/5 y comentario. | Superada |
| PM06 | Se registra ENC-002 con puntuación 3/5 sin comentario. | Superada |
| PM07 | Se actualizan los listados sin duplicar registros. | Superada |
| PM08 | Se recuperan los registros al volver a acceder al CU04. | Superada |
| PM09 | El segundo paciente no visualiza los registros del primero. | Superada |
| PM10 | El área del médico no muestra la opción de acceso al CU04. | Superada |

Resultado: 10 pruebas manuales realizadas correctamente y
11 evidencias gráficas conservadas.

### 18.3. Evidencias gráficas

Las capturas se encuentran en el directorio
`docs/pruebas/evidencias/CU04-cliente/`.

| ID | Evidencia |
|---|---|
| PM01 | [Área del paciente](evidencias/CU04-cliente/PM01-area-paciente.png) |
| PM02 | [Pantalla inicial](evidencias/CU04-cliente/PM02-pantalla-inicial.png) |
| PM03 | [Incidencia registrada](evidencias/CU04-cliente/PM03-incidencia-registrada.png) |
| PM04 | [Validación de incidencia](evidencias/CU04-cliente/PM04-validacion-incidencia.png) |
| PM05 | [Encuesta registrada](evidencias/CU04-cliente/PM05-encuesta-registrada.png) |
| PM06 | [Encuesta sin comentario](evidencias/CU04-cliente/PM06-encuesta-sin-comentario.png) |
| PM07 | [Listados actualizados](evidencias/CU04-cliente/PM07-listados-actualizados.png) |
| PM08 | [Recuperación de registros](evidencias/CU04-cliente/PM08-recuperacion-registros.png) |
| PM09 | [Aislamiento de incidencias](evidencias/CU04-cliente/PM09-aislamiento-incidencias.png) |
| PM09 | [Aislamiento de encuestas](evidencias/CU04-cliente/PM09-aislamiento-encuestas.png) |
| PM10 | [Restricción de acceso al médico](evidencias/CU04-cliente/PM10-acceso-medico.png) |

### 18.4. Observaciones y limitaciones

Durante la demostración no se han observado fallos funcionales.

Como posible mejora de usabilidad, se ha observado que las
descripciones y comentarios extensos pueden aparecer recortados
visualmente en las tablas.

Las evidencias gráficas muestran los estados obtenidos durante
las pruebas manuales, complementando las comprobaciones
automatizadas.

La persistencia se realiza en memoria y la integración se
ejecuta dentro de una misma JVM. Estas pruebas no acreditan
persistencia en una base de datos, comunicación por red ni
integración con sistemas hospitalarios externos reales.

### 18.5. Resumen de indicadores

| Indicador | Resultado real |
|---|---|
| Fecha de ejecución | 08/12/2026 |
| Rama | feature/CU04-cliente |
| Commit verificado | Pendiente de commit |
| Versión del proyecto | 0.5.0-SNAPSHOT |
| Versión del cliente en la ejecución inicial | 1.15.0-SNAPSHOT |
| Versión del cliente propuesta para integración | 1.16.0-SNAPSHOT |
| Pruebas unitarias del cliente CU04 | 170/170 |
| Pruebas de integración CU04 | 20/20 |
| Pruebas específicas del servidor CU04 | 208/208 |
| Total pruebas específicas CU04 | 398/398 |
| Pruebas globales del cliente | 1485/1485 |
| Pruebas globales del servidor | 2038/2038 |
| Pruebas globales del proyecto | 3523/3523 |
| Fallos | 0 |
| Errores | 0 |
| Pruebas omitidas | 0 |
| Cobertura global de líneas del cliente | 94,32 % |
| Cobertura global de ramas del cliente | 82,46 % |
| Cobertura global de líneas del servidor | 97,22 % |
| Cobertura global de ramas del servidor | 90,84 % |
| Cobertura de líneas MVC del CU04 | 95,29 % |
| Cobertura de ramas MVC del CU04 | 84,16 % |
| Cobertura Each-Use efectiva | 33/33 clases aplicables al cliente (100 %). Las 3 restantes se comprueban en el servidor. |
| Cobertura Pairwise efectiva | 21/21 casos ejecutados correctamente |
| Duplicación | CPD: 2 bloques ajenos al CU04 en el cliente y 0 en el servidor. Estimación por tokens del cliente: 0,89 %. SonarQube pendiente. |
| Pruebas manuales | 10/10 |
| Evidencias gráficas | 11 capturas |
| Defectos detectados | 1, corregido y verificado |
| Regresión global | BUILD SUCCESS |
| Comprobaciones JaCoCo | Superadas |
| Revisión independiente | Pendiente |
| Integración continua | Pendiente |

### 18.6. Análisis de duplicación de código

El análisis de duplicación se ha realizado el 08/12/2026
mediante Maven PMD Plugin 3.28.0 y CPD 7.17.0.

En el módulo cliente se han detectado dos bloques duplicados:

- ControladorConfiguracionParametros y
  ControladorHistorialPruebasPaciente: 33 líneas y 172 tokens.
- VistaGestionIntegraciones y VistaGestionPacientes:
  19 líneas y 112 tokens.

Ninguno de los bloques detectados afecta a las clases
implementadas o modificadas para el CU04.

El análisis del cliente comprende 52 archivos y 63.625 tokens.
La proporción estimada de tokens afectados por duplicación
es del 0,89 %, contando ambas apariciones de cada bloque.

El análisis CPD del cliente devuelve BUILD FAILURE debido
a los dos bloques detectados en otros casos de uso.

El análisis del servidor finaliza con BUILD SUCCESS,
sin bloques duplicados detectados.

Se decide no modificar componentes ajenos al CU04 y dejar
constancia de estas duplicaciones como deuda técnica del
proyecto.

La comprobación oficial del porcentaje de duplicación
mediante SonarQube queda pendiente.

### 18.7. Cobertura de código

La cobertura se ha obtenido mediante JaCoCo 0.8.16 tras
ejecutar mvn clean verify el 08/12/2026.

#### Cobertura global

| Módulo | Líneas cubiertas | Cobertura de líneas | Ramas cubiertas | Cobertura de ramas |
|---|---:|---:|---:|---:|
| Cliente | 6292/6671 | 94,32 % | 2101/2548 | 82,46 % |
| Servidor | 2376/2444 | 97,22 % | 1081/1190 | 90,84 % |

Ambos módulos cumplen los objetivos globales establecidos
en el Plan de Gestión de la Calidad: cobertura de líneas
superior al 80 % y cobertura de ramas igual o superior al 65 %.

#### Cobertura específica del CU04

| Clase | Líneas cubiertas | Cobertura de líneas | Ramas cubiertas | Cobertura de ramas |
|---|---:|---:|---:|---:|
| EstadoIncidenciasEncuestasPaciente | 35/35 | 100 % | No aplicable | No aplicable |
| VistaIncidenciasEncuestasPaciente | 184/184 | 100 % | 13/13 | 100 % |
| ControladorIncidenciasEncuestasPaciente | 186/206 | 90,29 % | 72/88 | 81,82 % |
| Total MVC, clases principales | 405/425 | 95,29 % | 85/101 | 84,16 % |

#### Cobertura de componentes comunes modificados

| Clase | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|
| ControladorAutenticacion | 88,73 % | 85,33 % |
| NavegadorAplicacion | 95,52 % | 78,44 % |
| AplicacionCliente | 79,78 % | 75 % |

La clase compartida AplicacionCliente presenta una cobertura
individual de líneas ligeramente inferior al 80 %. Se deja
constancia de este resultado, aunque los objetivos globales
del módulo y los de las clases MVC principales del CU04
se cumplen.

Los informes completos se encuentran en:

- cliente/target/site/jacoco/index.html
- servidor/target/site/jacoco/index.html

### 18.8. Regresión global

La ejecución de mvn clean verify finalizó el 08/12/2026
a las 23:37:21, con una duración total de 3 minutos y
37 segundos.

| Módulo | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Cliente | 1485 | 1485 | 0 | 0 | 0 |
| Servidor | 2038 | 2038 | 0 | 0 | 0 |
| Total | 3523 | 3523 | 0 | 0 | 0 |

Todos los módulos del reactor Maven finalizaron correctamente.

Resultado final: BUILD SUCCESS.

Las comprobaciones de cobertura configuradas en Maven
también se han superado.

No se han detectado regresiones en las pruebas automatizadas
existentes del proyecto.

### 18.9. Verificación tras el incremento de versión

Se ha incrementado la versión del módulo cliente de
1.15.0-SNAPSHOT a 1.16.0-SNAPSHOT y se ha actualizado
la dependencia de pruebas correspondiente en servidor/pom.xml.

Tras realizar estos cambios se ha ejecutado nuevamente
mvn clean verify.

La ejecución ha finalizado el 08/12/2026 a las 23:58:52,
con una duración de 3 minutos y 34 segundos.

Todos los módulos han finalizado correctamente y se han
superado las comprobaciones de cobertura configuradas
en Maven.

Resultado: BUILD SUCCESS.

Las versiones del proyecto padre, servidor y contratos
se mantienen sin cambios.

### 18.10. Evidencias de calidad

| Evidencia | Captura |
|---|---|
| Resultados globales de Surefire | [QA01](evidencias/CU04-cliente/QA01-surefire-regresion-global.png) |
| Cobertura global del cliente | [QA02](evidencias/CU04-cliente/QA02-jacoco-cliente.png) |
| Cobertura global del servidor | [QA03](evidencias/CU04-cliente/QA03-jacoco-servidor.png) |
| Cobertura del modelo CU04 | [QA04](evidencias/CU04-cliente/QA04-jacoco-modelo.png) |
| Cobertura de la vista CU04 | [QA05](evidencias/CU04-cliente/QA05-jacoco-vista.png) |
| Cobertura del controlador CU04 | [QA06](evidencias/CU04-cliente/QA06-jacoco-controlador.png) |

La ejecución con la versión 1.16.0-SNAPSHOT confirma los
resultados obtenidos anteriormente:

- Pruebas del cliente: 1485/1485.
- Pruebas del servidor: 2038/2038.
- Total de pruebas: 3523/3523.
- Fallos: 0.
- Errores: 0.
- Pruebas omitidas: 0.

Los porcentajes de cobertura de líneas y ramas se mantienen
respecto a la ejecución anterior.

Se dispone de 11 capturas de las pruebas manuales y
6 capturas de los resultados de calidad.

## 19. Revisión humana

El diseño de pruebas deberá revisarse y aprobarse antes de implementar los tests.

Estado de aprobación: aprobado mediante revisión humana el 08/12/2026, antes de implementar las pruebas JUnit.

Los resultados reales, las incidencias detectadas y las posibles modificaciones del diseño se documentarán después de la ejecución.

## Registro de defectos detectados durante las pruebas

### DEF-CU04-CLI-01. Gestion incorrecta de errores durante la actualizacion

- **Fecha de deteccion:** 08/12/2026.
- **Fecha de correccion:** 08/12/2026.
- **Componente:** ControladorIncidenciasEncuestasPaciente.
- **Prueba asociada:** REG01.
- **Descripcion:** Una IllegalArgumentException durante la
  actualizacion se interpretaba como un error de validacion
  del formulario.
- **Resultado esperado:** Conservar los listados anteriores,
  bloquear los registros, informar del error y permitir
  una nueva actualizacion.
- **Resultado obtenido:** Los controles de registro
  permanecian habilitados.
- **Causa:** El tratamiento de IllegalArgumentException no
  diferenciaba las consultas de los registros.
- **Correccion:** Limitar el tratamiento de los errores
  de validacion a las fases REGISTRANDO_INCIDENCIA y
  REGISTRANDO_ENCUESTA.
- **Resultado inicial:** 87 pruebas, 86 superadas,
  1 fallo, 0 errores y 0 omitidas.
- **Resultado tras la correccion:** 87 pruebas superadas,
  0 fallos, 0 errores y 0 omitidas.
- **Estado:** Corregido y verificado mediante JUnit.
  Pendiente de revision independiente.

# Diseño de casos de prueba — CU00 Cliente

## 1. Información general

- Caso de uso: CU00 — Iniciar sesión en el sistema.
- Requisito funcional asociado: RF00.
- Módulo: Cliente.
- Versión actual: 1.1.0-SNAPSHOT.
- Iteración: 1.
- Fase: Elaboración.
- Fecha de diseño: 02/12/2026.
- Issue: #64.
- Rama: feature/CU00-cliente.
- Decisiones arquitectónicas: D-0012 y D-0013.
- Commit de implementación: 28c42b1.
- Estado: pruebas automatizadas superadas y comprobaciones manuales parcialmente realizadas.

## 2. Objetivo

Verificar el comportamiento del cliente de autenticación
SSO, comprobando la validación de entradas, la delegación
de la autenticación, el tratamiento de los resultados,
la navegación según el rol y la gestión de la sesión.

Las pruebas deben comprobar el comportamiento de las clases
reales del cliente, sin duplicar la lógica de negocio
implementada en el servidor.

## 3. Elementos objeto de prueba

- SesionUsuario.
- VistaInicioSesion.
- ControladorAutenticacion.
- NavegadorAplicacion.
- AplicacionCliente.

El contrato AutenticacionSSO constituye la frontera
entre el cliente y el servidor.

## 4. Estrategia de pruebas

Se utilizarán:

- Pruebas unitarias con JUnit Jupiter 6.1.3.
- Clases de equivalencia.
- Criterio Each-Use.
- Criterio Pairwise.
- Pruebas de tratamiento de excepciones.
- Pruebas de navegación.
- Pruebas de asincronía.
- Pruebas de integración.
- Comprobaciones visuales manuales.
- Medición de cobertura mediante JaCoCo.

Los dobles de prueba se utilizarán exclusivamente
para controlar las respuestas de las dependencias.

No se sustituirá el controlador real por un mock.

## 5. Clases de equivalencia

### 5.1. DNI

- D1: DNI nulo.
- D2: DNI vacío.
- D3: DNI compuesto únicamente por espacios.
- D4: DNI no vacío ni compuesto únicamente por espacios.

### 5.2. Contraseña

- C1: Contraseña nula.
- C2: Contraseña vacía.
- C3: Contraseña compuesta únicamente por espacios.
- C4: Contraseña no vacía ni compuesta únicamente por espacios.

D4 y C4 representan entradas admisibles para solicitar
la autenticación, pero no garantizan que las credenciales
sean correctas.

Los valores nulos se comprobarán mediante una vista
controlada de prueba, puesto que los campos Swing
normalmente devuelven valores no nulos.

### 5.3. Resultado del contrato de autenticación

- R1: Rol PACIENTE.
- R2: Rol MEDICO.
- R3: Rol ADMINISTRATIVO.
- R4: Rol ADMINISTRADOR.
- R5: Resultado null.
- R6: IllegalArgumentException.
- R7: Excepción técnica no prevista por el contrato.

## 6. Diseño Each-Use

El criterio Each-Use exige que cada clase de equivalencia
de entrada aparezca al menos una vez.

Casos seleccionados:

- CPC01: D1 + C1.
- CPC06: D2 + C2.
- CPC11: D3 + C3.
- CPC16: D4 + C4.

Con estos cuatro casos se cubren las cuatro clases
de equivalencia del DNI y las cuatro de la contraseña.

Los resultados posibles del contrato se cubren
mediante los casos CPC16 a CPC22.

## 7. Diseño Pairwise

Se consideran dos factores:

- DNI: cuatro clases de equivalencia.
- Contraseña: cuatro clases de equivalencia.

Al existir únicamente dos factores, la cobertura de todas
las parejas requiere las 16 combinaciones posibles.

### Matriz de casos de prueba

| DNI / Contraseña | C1 | C2 | C3 | C4 |
|---|---|---|---|---|
| D1 | CPC01 | CPC02 | CPC03 | CPC04 |
| D2 | CPC05 | CPC06 | CPC07 | CPC08 |
| D3 | CPC09 | CPC10 | CPC11 | CPC12 |
| D4 | CPC13 | CPC14 | CPC15 | CPC16 |

### Resultado esperado de CPC01 a CPC15

- Mostrar un error de validación.
- No invocar AutenticacionSSO.
- No crear una sesión.
- Permanecer en la pantalla de inicio de sesión.
- Limpiar la contraseña.
- Mantener habilitado el formulario.

### Resultado esperado de CPC16

Se configurará el doble del contrato para devolver PACIENTE.

- Invocar AutenticacionSSO una única vez.
- Delegar las entradas sin modificarlas.
- Crear una sesión con el rol PACIENTE.
- Mostrar la pantalla inicial del paciente.
- Limpiar la contraseña.

## 8. Casos de prueba adicionales del controlador

### CPC17 — Autenticación como médico

- Entrada: DNI y contraseña no vacíos.
- Respuesta del contrato: MEDICO.
- Resultado esperado: sesión con rol MEDICO y
  navegación a la pantalla inicial del médico.

### CPC18 — Autenticación como administrativo

- Entrada: DNI y contraseña no vacíos.
- Respuesta del contrato: ADMINISTRATIVO.
- Resultado esperado: sesión con rol ADMINISTRATIVO
  y navegación a su pantalla inicial.

### CPC19 — Autenticación como administrador

- Entrada: DNI y contraseña no vacíos.
- Respuesta del contrato: ADMINISTRADOR.
- Resultado esperado: sesión con rol ADMINISTRADOR
  y navegación a su pantalla inicial.

### CPC20 — Credenciales incorrectas

- Entrada: DNI y contraseña no vacíos.
- Respuesta del contrato: null.
- Resultado esperado:
  - Mostrar error de autenticación.
  - No crear sesión.
  - Permanecer en el inicio de sesión.
  - Limpiar la contraseña.
  - Habilitar nuevamente el formulario.

### CPC21 — Excepción de validación del contrato

- Entrada: DNI y contraseña no vacíos.
- Respuesta: IllegalArgumentException.
- Resultado esperado:
  - Mostrar error de validación.
  - No crear sesión.
  - Permanecer en el inicio de sesión.
  - Restaurar el formulario.

### CPC22 — Error técnico durante la autenticación

- Entrada: DNI y contraseña no vacíos.
- Respuesta: IllegalStateException como fallo simulado.
- Resultado esperado:
  - Mostrar un mensaje técnico genérico.
  - No mostrar trazas ni información sensible.
  - No crear sesión.
  - Restaurar el formulario.

### CPC23 — Delegación sin modificar las entradas

- Entrada: valores no vacíos con espacios adicionales.
- Resultado esperado: el contrato recibe exactamente
  los valores introducidos por el usuario.
- No se recortan ni transforman las credenciales.

### CPC24 — Autenticación en segundo plano

- Configurar una respuesta controlada que tarde
  en finalizar.
- Resultado esperado:
  - La autenticación no se ejecuta en el EDT.
  - El EDT permanece operativo.
  - El resultado se procesa en el EDT.

### CPC25 — Evitar solicitudes simultáneas

- Solicitar autenticación mientras existe otra petición.
- Resultado esperado:
  - No iniciar una segunda autenticación.
  - Invocar el contrato una única vez.

### CPC26 — Estado del formulario durante la autenticación

- Iniciar una autenticación controlada.
- Resultado esperado durante la petición:
  - DNI deshabilitado.
  - Contraseña deshabilitada.
  - Botón deshabilitado.
  - Mensaje de autenticación en curso.

Al finalizar, comprobar que se restaura el estado
del formulario.

### CPC27 — Limpieza de contraseña

- Introducir una contraseña de prueba.
- Solicitar autenticación.
- Resultado esperado:
  - Campo de contraseña vacío.
  - Array de trabajo limpiado al terminar.
  - La sesión no almacena la contraseña.

Comprobar la limpieza en entradas inválidas,
autenticaciones correctas y errores.

No se garantiza el borrado en memoria de la cadena
String requerida por el contrato vigente.

### CPC28 — Inicialización repetida del controlador

- Invocar iniciar() dos veces.
- Realizar una solicitud de autenticación.
- Resultado esperado:
  - No registrar listeners duplicados.
  - Invocar el contrato una única vez.

### CPC29 — Reintento después de un error

- Realizar una autenticación incorrecta.
- Esperar a que termine.
- Realizar una autenticación correcta.
- Resultado esperado:
  - El formulario permite reintentar.
  - Se elimina el mensaje de error anterior.
  - Se crea la sesión correspondiente al rol.
  - Se realizan dos invocaciones al contrato en total.

### CPC46 — Limpieza del mensaje tras una autenticación correcta

Prueba de regresión del defecto #74.

- Introducir un DNI y una contraseña admisibles (D4 y C4).
- Configurar el doble de `AutenticacionSSO` para devolver `PACIENTE`.
- Solicitar la autenticación y esperar a que finalice.
- Comprobar que se crea una sesión `PACIENTE` y se muestra su pantalla inicial.
- Comprobar que el área de mensajes del formulario queda vacía y ya no
  contiene «Validando credenciales...».

## 9. Pruebas del modelo

### CPC30 — Creación de una sesión válida

- Entrada: cada uno de los cuatro roles existentes.
- Resultado esperado: la sesión conserva el rol recibido.

### CPC31 — Creación de sesión con rol nulo

- Entrada: null.
- Resultado esperado: NullPointerException.
- No se crea una sesión inválida.

## 10. Pruebas de navegación

### CPC32 — Pantalla inicial

- Crear NavegadorAplicacion.
- Resultado esperado: mostrar VistaInicioSesion.

### CPC33 — Navegación como paciente

- Entrada: PACIENTE.
- Resultado esperado: mostrar el destino del paciente.

### CPC34 — Navegación como médico

- Entrada: MEDICO.
- Resultado esperado: mostrar el destino del médico.

### CPC35 — Navegación como administrativo

- Entrada: ADMINISTRATIVO.
- Resultado esperado: mostrar el destino administrativo.

### CPC36 — Navegación como administrador

- Entrada: ADMINISTRADOR.
- Resultado esperado: mostrar el destino del administrador.

### CPC37 — Navegación con rol nulo

- Entrada: null.
- Resultado esperado:
  - Devolver false.
  - No cambiar la pantalla actual.

### CPC38 — Regreso a la pantalla inicial

- Navegar previamente a un destino válido.
- Invocar mostrarInicioSesion().
- Resultado esperado: mostrar el formulario de acceso.

Este caso verifica el navegador, no implementa
una funcionalidad de cierre de sesión.

## 11. Pruebas de la vista

### CPC39 — Recogida de datos

- Introducir DNI y contraseña.
- Resultado esperado: los métodos de consulta
  devuelven los valores introducidos.

### CPC40 — Limpieza del campo de contraseña

- Introducir una contraseña.
- Invocar limpiarContrasena().
- Resultado esperado: campo vacío.

### CPC41 — Presentación de mensajes

Comprobar la presentación de:

- Error de validación.
- Error de autenticación.
- Error técnico.
- Estado de autenticación en curso.

Resultado esperado: cada operación muestra
el mensaje correspondiente.

### CPC42 — Limpieza de mensajes

- Mostrar previamente un mensaje.
- Invocar limpiarMensaje().
- Resultado esperado: ausencia de mensaje visible.

### CPC43 — Habilitación y deshabilitación

- Activar el estado de autenticación en curso.
- Comprobar los campos y el botón deshabilitados.
- Desactivar dicho estado.
- Comprobar que vuelven a estar habilitados.

### CPC44 — Mensajes largos

- Mostrar un mensaje que supere el ancho disponible.
- Resultado esperado:
  - El área de texto permite el ajuste de línea.
  - El contenido permanece accesible.
  - No se pierde información.

La apariencia final se comprobará también manualmente.

## 12. Pruebas de configuración

### CPC45 — Dependencia de autenticación nula

- Crear AplicacionCliente con null.
- Resultado esperado: NullPointerException.

El arranque gráfico completo se comprobará
en un entorno con interfaz gráfica disponible.

## 13. Pruebas de integración

### Composición y ejecución automática

Las pruebas residen en `servidor/src/test/java` y utilizan JUnit Jupiter
6.1.3, la versión configurada en el POM padre. El módulo `servidor`
depende de `cliente` únicamente con alcance `test`.

El formulario real `VistaInicioSesion` entrega la solicitud a
`ControladorAutenticacion`. El controlador llama a
`AutenticacionSSOService` a través de `AutenticacionSSO` y actualiza
la sesión y la tarjeta visible mediante `NavegadorAplicacion`. El servicio
delega en el `ProveedorSSOMock` existente en `servidor/src/mock/java`.
Las pruebas registran las llamadas en ambas fronteras y delegan a los
componentes indicados.

| Caso | DNI | Contraseña | Resultado esperado | Método en `AutenticacionCu00IntegracionTest` |
|---|---|---|---|---|
| CPI01 | `12345678A` | `paciente123` | Sesión PACIENTE y pantalla inicial del paciente visible. | `autenticaYNavegaAlDestinoDelRol` |
| CPI02 | `87654321B` | `medico123` | Sesión MEDICO y pantalla inicial del médico visible. | `autenticaYNavegaAlDestinoDelRol` |
| CPI03 | `11223344C` | `administrativo123` | Sesión ADMINISTRATIVO y pantalla inicial correspondiente visible. | `autenticaYNavegaAlDestinoDelRol` |
| CPI04 | `44332211D` | `administrador123` | Sesión ADMINISTRADOR y pantalla inicial correspondiente visible. | `autenticaYNavegaAlDestinoDelRol` |
| CPI05 | `12345678A` | `incorrecta` | Error de credenciales, formulario visible y habilitado, sesión ausente. | `cpi05RechazaCredencialesIncorrectas` |
| CPI06 | Vacío | `paciente123` | Error de validación local, formulario visible y habilitado, sesión ausente y cero llamadas al servicio y al proveedor. | `cpi06RechazaEntradasInvalidasAntesDeInvocarElServicio` |

Los seis casos comprueban que el campo de contraseña se vacía.
CPI01–CPI05 verifican una llamada al servicio y la entrega exacta de
las credenciales al proveedor. CPI01–CPI04 también verifican que el
área de mensajes queda vacía tras el éxito (regresión de #74).

Las operaciones Swing se realizan en el EDT, sin crear ventanas.
En CPI01–CPI05 el hilo de JUnit espera con tiempo límite a que el
botón vuelva a habilitarse. CPI06 verifica el rechazo síncrono.
Surefire ejecuta los seis casos con `mvn -pl servidor -am test`
y `mvn verify` desde la raíz.

### Demostración gráfica

`DemoAplicacionCliente` vive en el mismo paquete de pruebas. Su método
`main` conecta `ProveedorSSOMock`, `AutenticacionSSOService` y
`AplicacionCliente`. Se inicia manualmente y queda fuera de Surefire y
de los JAR de producción.

**VS Code.** Abrir la raíz como espacio de trabajo Java/Maven y ejecutar
`mvn -pl servidor -am test-compile` en la terminal integrada. Abrir
`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu00/DemoAplicacionCliente.java`
y pulsar **Run** sobre `main`. Si se configura el depurador manualmente,
usar el proyecto `servidor`, la clase principal
`es.uclm.esi.iso2.integracion.cu00.DemoAplicacionCliente` y el
classpath `$Test`.

**PowerShell.** Desde la raíz, en una sesión con escritorio y Java 21
compatible, compilar y lanzar con el classpath de pruebas:

```powershell
mvn -pl servidor -am test-compile
if ($LASTEXITCODE -eq 0) {
    $classpathCu00 = 'servidor/target/test-classes;servidor/target/classes;cliente/target/classes;contratos/target/classes'
    java -cp $classpathCu00 es.uclm.esi.iso2.integracion.cu00.DemoAplicacionCliente
}
```

Para abrir la ventana, usar una JVM sin la opción
`-Djava.awt.headless=true`. Probar los roles con los datos anteriores.
Después de un acceso correcto, cerrar y relanzar la demostración para
probar otro rol. Para CPM05, se puede suspender solo el hilo del worker
en un punto de interrupción de `ProveedorSSOMock.autenticar`, observar
el formulario y reanudar el hilo.

### Limitaciones

La integración y la demostración conectan las clases mediante llamadas
Java dentro de una JVM. El proveedor es una simulación en memoria.
Quedan fuera la comunicación entre procesos, una conexión al SSO
corporativo y la composición ejecutable de producción.

## 14. Comprobaciones visuales manuales

### CPM01 — Arranque de la ventana

Comprobar que la ventana se abre correctamente,
aparece centrada y contiene los elementos previstos.

### CPM02 — Campo de contraseña

Comprobar que los caracteres de la contraseña no aparecen visibles durante su introducción.

### CPM03 — Mensajes de error

Comprobar que los mensajes son legibles y no quedan recortados.

### CPM04 — Navegación visual

Comprobar que cada rol accede a su pantalla inicial.

### CPM05 — Autenticación en curso

Comprobar que la interfaz permanece operativa
mientras se procesa la autenticación.

La demostración gráfica confirmó la apertura de la ventana (CPM01)
y el acceso como administrativo (CPM04). Queda pendiente comprobar
el centrado y los elementos previstos de la ventana en CPM01, la
navegación visual de los otros tres roles en CPM04 y la ejecución
de CPM02, CPM03 y CPM05.

## 15. Implementación de las pruebas

Las pruebas unitarias se almacenarán bajo:

cliente/src/test/java/es/uclm/esi/iso2/cliente/

Se propone la siguiente organización:

- modelo/SesionUsuarioTest.java
- vista/VistaInicioSesionTest.java
- controlador/ControladorAutenticacionTest.java
- navegacion/NavegadorAplicacionTest.java
- configuracion/AplicacionClienteTest.java

Las pruebas Swing deberán:

- Ejecutar las operaciones gráficas en el EDT.
- Poder ejecutarse en modo headless.
- No abrir ventanas JFrame durante los tests unitarios.
- Utilizar esperas controladas con tiempo límite.
- No depender de pausas arbitrarias mediante Thread.sleep.
- No modificar la visibilidad de métodos privados
  únicamente para aumentar la cobertura.
- Utilizar dobles de prueba solo cuando sean necesarios.

## 16. Criterios de aceptación

- Superación de las pruebas unitarias del cliente.
- Cobertura Each-Use de las entradas definidas.
- Cobertura Pairwise de las 16 combinaciones.
- Navegación correcta para los cuatro roles.
- Ausencia de sesión ante errores de autenticación.
- Ausencia de contraseñas almacenadas en la sesión.
- Ausencia de solicitudes simultáneas.
- Ejecución de autenticación fuera del EDT.
- Superación de las pruebas de regresión del servidor.
- Cumplimiento de los criterios de calidad acordados.
- Cobertura de ramas igual o superior al 65 %,
  conforme al criterio comunicado por la profesora.
- Registro de la cobertura real de líneas y ramas.
- Revisión humana del código y de las pruebas.

## 17. Resultados de ejecución

- Fecha de ejecución: 02/12/2026, 16:55:01.
- Rama: `feature/CU00-cliente`.
- Commit verificado: `2775bd0`.
- Comando: `mvn verify`.
- Resultado de Maven: `BUILD SUCCESS`.
- Versión de pruebas: JUnit Jupiter 6.1.3.

| Ámbito | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Cliente | 53 | 53 | 0 | 0 | 0 |
| Servidor (432 pruebas previas y 6 de integración CU00) | 438 | 438 | 0 | 0 | 0 |
| **Total** | **491** | **491** | **0** | **0** | **0** |

Las seis pruebas de integración CU00 (CPI01–CPI06) se superaron y
están incluidas en el recuento del servidor.

| Módulo | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|
| Cliente | 88,78 % | 97,50 % |
| Servidor | 89,59 % | 80,20 % |

El defecto #74 se corrigió en el commit `a85fe71`. La prueba de
regresión CPC46 confirma que el mensaje de autenticación en curso
desaparece tras un acceso correcto.

Las evidencias de Surefire y JaCoCo están disponibles en la Wiki,
en **Informes de pruebas**, apartados **5.4** y **7.1**.

## Composición con todas las dependencias

`AplicacionClienteTest.creaAplicacionConTodasLasDependencias` comprueba la
construcción mediante la fábrica `completa` con dobles de los contratos.
No verifica la integración real de los casos de uso ni el arranque gráfico.

## 18. Observaciones y limitaciones

El diseño contempla 46 casos de prueba unitarios
y de componentes, 6 casos de integración y
5 comprobaciones visuales manuales.

El número de ejecuciones JUnit podrá ser diferente
debido al uso de pruebas parametrizadas.

Las pruebas del cliente no sustituyen las pruebas
del servicio real de autenticación del servidor.

La sesión local representa únicamente el rol recibido
y no constituye un mecanismo de autorización.

Queda pendiente definir la composición ejecutable
entre cliente y servidor.

Quedan pendientes la actualización de los diagramas en Visual Paradigm,
la compilación limpia con JDK 21 y la revisión independiente del código
y las pruebas.

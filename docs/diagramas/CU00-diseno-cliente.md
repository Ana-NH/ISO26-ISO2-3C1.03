# CU00 · Análisis y diseño del cliente Swing

> **Reconstrucción retrospectiva pendiente de revisión y aprobación humana.** Se describe la ruta de CU00 en [a4301d4](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/a4301d450dbaf66deb1c3ad7ae290849b9aa325b) y se contrasta con [813314f](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/813314f), integración original del cliente. Los modelos no constituyen evidencia de diseño previo ni certifican una ejecución nueva de las pruebas.

[Análisis BCE y secuencias AC1–AC3](CU00-analisis-cliente.puml) · [Diseño MVC y secuencias DC1–DC5](CU00-diseno-cliente.puml) · [Servidor](CU00-diseno-servidor.md) · [Catálogo de pruebas](../pruebas/CU00-casos-prueba-cliente.md)

## 1. Objetivo y alcance

[RF00](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Requisitos-y-casos-de-uso) permite iniciar sesión a pacientes, médicos, administrativos y administradores. El cliente solicita autenticación al servidor lógico mediante [AutenticacionSSO](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/AutenticacionSSO.java). El servidor delega en el proveedor simulado según D-003 y D-0012. CU00 fue la primera aplicación prevista del cliente común MVC de [D-0013](../../DECISIONS.md). Véanse [issue #64](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/64) y [PR #75](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/75).

**Precondiciones.** Se ha inyectado una implementación no nula del contrato y se presenta el formulario inicial. El recorrido parte de un usuario sin sesión. No se requiere que las credenciales sean correctas para iniciar la interacción.

**Postcondiciones.** Tras el éxito, el cliente conserva un usuario local con rol y muestra su área. Ante rechazo o error del intento vigente, permanece disponible el formulario sin conceder acceso. El intento concurrente se descarta sin interrumpir la consulta original.

## 2. Del análisis BCE al diseño MVC

| AC1 · concepto | DC1 · realización y responsabilidad |
|---|---|
| Formulario de acceso · boundary | [VistaInicioSesion](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaInicioSesion.java), JPanel con DNI, JPasswordField, botón y zona de estado. Expone lectura, eventos y presentación de avisos |
| Control de acceso · control | [ControladorAutenticacion](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorAutenticacion.java) coordina validación, exclusión de solicitudes simultáneas, SwingWorker y selección de destino |
| Sesión local · entity | [SesionUsuario](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo/SesionUsuario.java), record inmutable con un [Rol](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/Rol.java) obligatorio. No almacena la contraseña |
| Área del perfil · boundary | [NavegadorAplicacion](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/navegacion/NavegadorAplicacion.java) utiliza CardLayout y un mapa de roles a tarjetas |
| Acceso al servidor · boundary | Una referencia a AutenticacionSSO en la ruta directa. No hay dependencia de producción de las clases internas del servidor |
| Composición técnica | [AplicacionCliente](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/configuracion/AplicacionCliente.java) crea la vista y el navegador e inyecta ambos y el contrato en el controlador |

DC1 proyecta únicamente los miembros que intervienen en RF00. Cada controlador de esta ruta utiliza una vista, un navegador y un contrato. Su acceso activo es opcional (0..1). Cada acceso creado contiene un SesionUsuario. El mismo contrato inyectado en AplicacionCliente se transmite al controlador.

## 3. Flujo principal

1. **DC2 · Inicio.** En el montaje de prueba, [DemoAplicacionCliente](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu00/DemoAplicacionCliente.java) crea el servicio con el doble y lo pasa a AplicacionCliente. La aplicación programa la ventana en el hilo de eventos de Swing (EDT). El controlador registra una sola vez el listener y muestra el inicio.
2. **DC3 · Solicitud.** Al pulsar «Iniciar sesión», el controlador lee DNI y contraseña. Comprueba presencia, limpia el mensaje y el campo de contraseña, bloquea la entrada y presenta el progreso.
3. **DC4 · Consulta.** Fuera del EDT, el trabajador invoca el contrato con las cadenas sin recortar. La operación devuelve un rol o `null`. El array temporal de contraseña se sobrescribe en finally. La conversión a String que requiere la firma no permite garantizar el borrado de todas las copias en memoria.
4. **DC4 · Destino.** Con rol válido se crea el estado local. En done(), si el intento sigue vigente, procesarResultado asigna el acceso y solicita mostrarVistaSegunRol. El mapa resuelve PACIENTE, MEDICO, ADMINISTRATIVO o ADMINISTRADOR. Se limpia el aviso de progreso, corrección documentada en [#74](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/74) y [a85fe71](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/a85fe71).
5. **Finalización.** El controlador desmarca la operación en curso y recalcula la disponibilidad. En CU00 aislado, sin salida ni revocaciones pendientes, habilita la entrada para futuros intentos.

## 4. Alternativas y trazabilidad

| Situación | Respuesta | Catálogo |
|---|---|---|
| DNI o contraseña nulos, vacíos o en blanco | Limpiar contraseña y mostrar «Introduzca el DNI y la contraseña.» sin delegar | CPC01–15, CPI06 |
| Cuatro roles reconocidos | Conservar el rol y abrir su tarjeta | CPC16–19, CPC30, CPC33–36, CPI01–04 |
| Credenciales rechazadas | El resultado nulo produce el aviso de credenciales, sin revelar qué campo falló | CPC20, CPI05 |
| Excepción de validación | Si la causa de ExecutionException es IllegalArgumentException se presenta el error de campos obligatorios | CPC21 |
| Fallo técnico | Mostrar el aviso genérico sin el detalle interno del proveedor. Si se interrumpe get(), restaurar la interrupción del hilo | CPC22 simula una IllegalStateException. La interrupción es una defensa observada en código |
| Entradas con espacios periféricos | Preservar el contenido original | CPC23 |
| Consulta en curso o inicialización repetida | Ejecutar en segundo plano, impedir duplicados y limpiar el campo y el array | CPC24–28 |
| Reintento y limpieza | Permitir un nuevo envío tras error y retirar el mensaje residual al autenticar | CPC29, CPC46 |
| Rol ausente o tarjeta no disponible | El modelo rechaza rol nulo. Si falla la navegación, descartar acceso y volver al inicio con error técnico | CPC31 y CPC37 prueban modelo y navegador por separado. CPC38 verifica el regreso al inicio |
| Vista y configuración | Verificar formulario inicial, lectura, mensajes, habilitación y rechazo de dependencia nula | CPC32, CPC39–45 |

AC2 y AC3 describen la interacción de usuario. DC3–DC5 distinguen validación local, retorno nulo, excepciones y reintento. El camino de tarjeta ausente es defensivo. Un `null` devuelto por el contrato sigue el rechazo de credenciales antes de construir SesionUsuario.

**Fuentes de prueba.** [Controlador](../../cliente/src/test/java/es/uclm/esi/iso2/cliente/controlador/ControladorAutenticacionTest.java), [modelo](../../cliente/src/test/java/es/uclm/esi/iso2/cliente/modelo/SesionUsuarioTest.java), [vista](../../cliente/src/test/java/es/uclm/esi/iso2/cliente/vista/VistaInicioSesionTest.java), [navegación](../../cliente/src/test/java/es/uclm/esi/iso2/cliente/navegacion/NavegadorAplicacionTest.java), [configuración](../../cliente/src/test/java/es/uclm/esi/iso2/cliente/configuracion/AplicacionClienteTest.java) e [integración CPI01–06](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu00/AutenticacionCu00IntegracionTest.java). Los recorridos visuales CPM01–05 del catálogo son una comprobación separada.

## 5. Evolución y límites

- En 813314f el controlador conservaba directamente sesionActual y trabajaba con SwingWorker de Rol. En la revisión actual usa el record interno Acceso y SwingWorker de Acceso. En la ruta directa, `sesiones == null`, solo se informa el usuario. La referencia de servidor y las vinculaciones de otros CU quedan nulas. Las secuencias DC4 y DC5 suponen un intento vigente. Si cambia el contexto, el trabajador descarta el resultado y no navega por él.
- [CU01](CU01-diseno-cliente.puml) incorporó sesiones autenticadas y revocación mediante [GestionSesiones](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/GestionSesiones.java), con [cambios de servidor](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/734a663) y [cliente](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/b7910eb). D-0014 sigue identificada como propuesta. El registro del cierre se condiciona a disponer de sesiones. CPC38 prueba la navegación de vuelta, no un cierre de sesión de RF00.
- [CU18](CU18-diseno-cliente.puml) añade la gestión de roles y permisos. Mostrar el área de un rol no demuestra autorización para cada operación. La demo integra objetos en una JVM, sin probar transporte de red ni SSO hospitalario.

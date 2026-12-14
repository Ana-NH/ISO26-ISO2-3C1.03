# CU01 · Consultar y gestionar citas programadas · Cliente

**RF01 · Paciente.** Reconstrucción retrospectiva basada en requisitos, contratos, implementación Swing y pruebas. Pendiente de revisión y aprobación de la responsable del CU.

[Análisis BCE y secuencias AC1–AC4](CU01-analisis-cliente.puml) · [Diseño MVC, secuencias, estados y boceto](CU01-diseno-cliente.puml) · [Contrato, reglas y transiciones del servidor](CU01-diseno-servidor.md)

## Responsabilidades y flujo

| Análisis | Diseño MVC | Comportamiento verificable |
| --- | --- | --- |
| AC1 · Frontera | `VistaCitasPaciente` | Presenta filas, mensajes, acciones y diálogos de motivo y cancelación. |
| AC1 · Control | [ControladorCitasPaciente](../../cliente/src/main/java/es/uclm/esi/iso2/cliente/controlador/ControladorCitasPaciente.java) | Vincula sesión y contrato, ejecuta el trabajo en segundo plano y aplica resultados vigentes en el hilo de eventos. |
| AC1 · Entidad de presentación | `EstadoCitasPaciente` | Conserva las citas recibidas y la selección. La autoridad sobre el estado corresponde al servidor. |

1. **AC2.** Con sesión de paciente y contrato disponible, entrar o actualizar invoca `consultarCitas()`. Una lista vacía se distingue de un fallo de lectura. La selección usa los datos recibidos en `CitaPacienteDto` (ID, fecha, tipo de prueba y estado). No hay operación independiente de detalle.
2. **AC3.** Con listado vigente y selección compatible, confirmar invoca `confirmarCita`. Solicitar cambio pide un motivo antes de llamar a `solicitarCambioCita`. Cancelar requiere confirmación antes de `cancelarCita`. Se omite el envío al desistir, dejar el motivo vacío o perder la vigencia del diálogo.
3. **AC3.** Tras la respuesta booleana se actualiza el listado y se recupera la selección por ID si permanece disponible. Un fallo de refresco se comunica por separado del resultado de escritura. El usuario puede actualizar sin repetir el cambio.
4. **AC4.** La ampliación de CU18 distingue sesión inválida (delegar el fin de acceso), consulta denegada (limpiar datos) y gestión denegada (deshabilitar la gestión de esa sesión). Salir invalida el contexto visible. El controlador comprueba la vigencia antes de presentar datos tardíos.

## Evidencias y límites

El [catálogo del cliente](../pruebas/CU01-casos-prueba-cliente.md) relaciona autenticación y consulta con `AutenticacionCitasPacienteTest`, selección y acciones con `ControladorCitasPacienteTest` e integración local con `CitasPacienteSwingIntegracionTest`. Véase también la [regresión de acceso de CU18](../pruebas/CU18-casos-prueba-regresion-cliente-CU01.md). La integración en una JVM conserva la separación lógica cliente-servidor. No acredita transporte por red.

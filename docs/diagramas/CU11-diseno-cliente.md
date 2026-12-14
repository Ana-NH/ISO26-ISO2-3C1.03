# CU11 / RF11 — Diseño del cliente Swing

## Alcance

Panel Swing integrado en el área médica existente para consultar estadísticas del médico autenticado, con filtros opcionales de fecha, modalidad y prioridad, indicadores agregados y tablas de desglose.

## Componentes reales

- VistaEstadisticasMedico: panel JPanel, captura filtros y presenta indicadores, estado y tablas no editables.
- ControladorEstadisticasMedico: ciclo de vida iniciar()/activar()/desactivar(), validación de filtros, bloqueo de consultas concurrentes y ejecución mediante SwingWorker.
- ControladorAutenticacion: mantiene la referencia de sesión encapsulada en el acceso autenticado y proporciona la función de consulta vinculada a esa sesión.
- NavegadorAplicacion: registra la tarjeta de estadísticas en el área médica.
- AplicacionCliente: compone vista, controlador, autenticación y navegación sin crear una ventana adicional.

## Flujo, sesión y concurrencia

La activación exige una sesión vigente con rol MEDICO y una función de consulta asociada. El cliente envía idMedico = null; el servidor obtiene la identidad profesional a partir de la sesión. La petición se ejecuta fuera del EDT; la vista se actualiza en el EDT. Al abandonar la tarjeta o cambiar la sesión, el controlador invalida el contexto y descarta resultados obsoletos. Mientras existe un trabajo visible, no admite una segunda consulta.

La interfaz Java compartida no equivale por sí misma a transporte de red. La prueba de integración disponible compone cliente y servidor en la misma JVM.

## Diagramas y pruebas

- [Diseño cliente (PlantUML)](CU11-diseno-cliente.puml)
- [Secuencia cliente (PlantUML)](CU11-secuencias-cliente.puml)
- [Casos de prueba cliente](../pruebas/CU11-casos-prueba-cliente.md)

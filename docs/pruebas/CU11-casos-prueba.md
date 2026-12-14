# Casos de prueba - CU11: Estadísticas de servicio por médico

## 1. Alcance y trazabilidad
- **Caso de uso:** CU11 - Consultar estadísticas de servicio por médico.
- **Requisitos funcionales asociados:** RF11.1, RF11.2, RF11.3, RF11.4, RF11.5.
- **Componentes verificados (Servidor):**
  - `es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico`
  - `es.uclm.esi.iso2.controlador.GestionEstadisticasMedicoAdaptador`
  - `es.uclm.esi.iso2.protocolo.ComandoEstadisticasMedico` / `RespuestaEstadisticasMedico`

---

## 2. Casos de prueba unitarios y de integración de servidor

| ID | Clase de prueba | Método de prueba | Objetivo y escenario | Resultado esperado | Estado |
|---|---|---|---|---|---|
| CP-CU11-01 | `ServicioEstadisticasMedicoTest` | `calculaIndicadoresBasicosYDesglosePorEspecialidadYTipo` | Verificar el cálculo de totales (solicitudes, citas agendadas, realizadas, canceladas, pruebas con resultado/informe, listas de espera activas), tasa de cumplimiento y desgloses por especialidad y tipo de prueba en el rango indicado. | Los contadores globales, el porcentaje de cumplimiento y los desgloses coinciden exactamente con los registros del repositorio dentro del rango. | PASA |
| CP-CU11-02 | `ServicioEstadisticasMedicoTest` | `filtraPorMedicoYSolicitaTodosCuandoIdentificadorVacio` | Comprobar el filtrado por identificador de médico concreto frente a la consulta global (`idMedico` vacío o en blanco). | Con identificador específico devuelve únicamente datos de ese médico; con cadena vacía/blancos agrega los datos de todos los médicos. | PASA |
| CP-CU11-03 | `ServicioEstadisticasMedicoTest` | `retornaCerosCuandoNoHayDatosEnRango` | Verificar el comportamiento cuando no existen solicitudes ni citas en el intervalo consultado. | Devuelve métricas inicializadas a `0`, tasa de cumplimiento `0.0` y listas de desglose vacías sin lanzar excepciones. | PASA |
| CP-CU11-04 | `ServicioEstadisticasMedicoTest` | `calculaTiemposMediosEnHoras` | Validar el cálculo de tiempo medio de espera hasta cita y tiempo medio de entrega de informe. | Los promedios en horas reflejan la diferencia temporal exacta entre creación/cita/realización e informe. | PASA |
| CP-CU11-05 | `ServicioEstadisticasMedicoTest` | `rechazaParametrosNulosORangoInvertido` | Probar las validaciones de entrada ante consulta nula o fecha de inicio posterior a fecha de fin. | Lanza `IllegalArgumentException` con mensaje descriptivo. | PASA |
| CP-CU11-06 | `ServicioEstadisticasMedicoTest` | `detectaCitasYSolicitudesSinMedicoAsignado` | Comprobar el tratamiento de registros cuya solicitud asociada no tiene médico asignado o no existe. | Contabiliza correctamente las métricas generales sin fallar por referencias ausentes. | PASA |
| CP-CU11-07 | `GestionEstadisticasMedicoAdaptadorTest` | `rechazaComandoNuloOSesionInvalida` | Verificar el control de acceso y validación de protocolo en el adaptador ante comando nulo, sesión vacía o token inexistente. | Devuelve respuesta de error (`esExito() == false`) indicando sesión inválida o parámetro requerido. | PASA |
| CP-CU11-08 | `GestionEstadisticasMedicoAdaptadorTest` | `deniegaAccesoARolesNoAutorizados` | Comprobar que usuarios con rol no autorizado (ej. `ADMINISTRADOR` o `PACIENTE`) no pueden consultar estadísticas médicas. | Devuelve respuesta denegada por falta de permisos (`esExito() == false`). | PASA |
| CP-CU11-09 | `GestionEstadisticasMedicoAdaptadorTest` | `permiteConsultaAMedicoYResponsable` | Verificar que los roles autorizados (`MEDICO` y `RESPONSABLE`) ejecutan la consulta correctamente. | Devuelve `esExito() == true` con los datos estadísticos correspondientes. | PASA |
| CP-CU11-10 | `GestionEstadisticasMedicoAdaptadorTest` | `medicoSoloConsultaSusPropiasEstadisticasSalvoFiltroVacio` | Verificar la restricción de privacidad para un médico autenticado que intenta consultar el identificador de otro facultativo. | Rechaza la consulta cuando `idMedico` pertenece a otro médico; permite consultar sus propios datos o su ámbito asignado. | PASA |
| CP-CU11-11 | `GestionEstadisticasMedicoAdaptadorTest` | `propagaErrorDeRangoInvalidoDesdeServicio` | Comprobar que una excepción de validación (`fechaDesde > fechaHasta`) se traduce en una respuesta controlada de protocolo. | Devuelve `esExito() == false` informando del rango de fechas inválido. | PASA |
| CP-CU11-12 | `GestionEstadisticasMedicoAdaptadorTest` | `despachaCorrectamenteDesdeDespachadorComandos` | Probar la integración de extremo a extremo a través del despachador de comandos del servidor (`DespachadorComandos`). | El despachador enruta `ComandoEstadisticasMedico` al adaptador y devuelve `RespuestaEstadisticasMedico` válida. | PASA |
# Evidencias de pruebas — CU11

Este directorio recoge las capturas de cobertura **JaCoCo** incorporadas como evidencias visuales en `docs/pruebas/evidencias/CU11/`, contrastadas frente a los informes HTML generados por Maven en `1.1.0-SNAPSHOT`.

## 1. Inventario de capturas incorporadas

| Archivo PNG | Tipo y alcance | Clase contrastada en JaCoCo | Resultado verificado |
| :--- | :--- | :--- | :--- |
| [`CU11-jacoco-servidor-estadisticas.png`](./CU11-jacoco-servidor-estadisticas.png) | JaCoCo **específica** (`servidor`) | `es.uclm.esi.iso2.servicio.ServicioEstadisticasGlobales` | **97 %** instrucciones (`5/209` sin cubrir), **80 %** ramas (`2/10`), **55/56** líneas, **11/11** métodos |
| [`CU11-jacoco-servidor-listas-espera.png`](./CU11-jacoco-servidor-listas-espera.png) | JaCoCo **específica** (`servidor`) | `es.uclm.esi.iso2.servicio.ServicioListasEspera` | **100 %** instrucciones (`0/103` sin cubrir), **100 %** ramas (`0/12`), **27/27** líneas, **7/7** métodos |
| [`CU11-jacoco-cliente-controlador-estadisticas.png`](./CU11-jacoco-cliente-controlador-estadisticas.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.controlador.ControladorEstadisticasGlobales` | **99 %** instrucciones (`1/214` sin cubrir), **83 %** ramas (`4/24`), **61/62** líneas, **15/15** métodos |
| [`CU11-jacoco-cliente-vista-estadisticas.png`](./CU11-jacoco-cliente-vista-estadisticas.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales` | **99 %** instrucciones (`3/707` sin cubrir), **75 %** ramas (`5/20`), **160/160** líneas, **22/25** métodos |
| [`CU11-jacoco-cliente-controlador-listas-espera.png`](./CU11-jacoco-cliente-controlador-listas-espera.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.controlador.ControladorGestionListasEspera` | **99 %** instrucciones (`8/841` sin cubrir), **87 %** ramas (`13/108`), **189/192** líneas, **49/49** métodos |
| [`CU11-jacoco-cliente-vista-listas-espera.png`](./CU11-jacoco-cliente-vista-listas-espera.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera` | **99 %** instrucciones (`4/838` sin cubrir), **96 %** ramas (`1/28`), **143/143** líneas, **30/31** métodos |

> **Nota de trazabilidad:** Las 6 capturas anteriores muestran la cobertura detallada por método de las clases de estadísticas globales y gestión de listas de espera (`*EstadisticasGlobales*` y `*ListasEspera*`). Las pruebas específicas del caso de uso **CU11** (*Consultar estadísticas de uso de recursos y tiempos de espera por médico*: `ServicioEstadisticasMedicoTest`, `GestionEstadisticasMedicoAdaptadorTest`, `EstadisticasMedicoClienteIntegracionTest`, `ControladorEstadisticasMedicoTest`, `VistaEstadisticasMedicoTest` y `NavegacionEstadisticasMedicoTest`) se detallan en [`CU11-casos-prueba.md`](../../CU11-casos-prueba.md) y [`CU11-casos-prueba-cliente.md`](../../CU11-casos-prueba-cliente.md).

## 2. Vista previa de las evidencias

### Servidor
![JaCoCo Servidor - ServicioEstadisticasGlobales](./CU11-jacoco-servidor-estadisticas.png)
![JaCoCo Servidor - ServicioListasEspera](./CU11-jacoco-servidor-listas-espera.png)

### Cliente
![JaCoCo Cliente - ControladorEstadisticasGlobales](./CU11-jacoco-cliente-controlador-estadisticas.png)
![JaCoCo Cliente - VistaEstadisticasGlobales](./CU11-jacoco-cliente-vista-estadisticas.png)
![JaCoCo Cliente - ControladorGestionListasEspera](./CU11-jacoco-cliente-controlador-listas-espera.png)
![JaCoCo Cliente - VistaGestionListasEspera](./CU11-jacoco-cliente-vista-listas-espera.png)

## 3. Evidencias pendientes

- **Capturas JaCoCo específicas de estadísticas por médico:** Capturas individuales de `ServicioEstadisticasMedico`, `GestionEstadisticasMedicoAdaptador`, `ControladorEstadisticasMedico` y `VistaEstadisticasMedico` si se desea complementar las anteriores con las clases nominales de CU11.
- **Capturas Surefire:** Capturas del informe Surefire de servidor y cliente para CU11.
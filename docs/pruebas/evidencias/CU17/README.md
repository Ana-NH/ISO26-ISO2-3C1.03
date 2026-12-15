# Evidencias de pruebas — CU17 (Configurar parámetros del sistema)

Este directorio contiene las capturas de pantalla verificadas para el caso de uso **CU17** (*Configurar parámetros del sistema*), contrastadas frente a los informes HTML de Maven Surefire y JaCoCo generados en `1.1.0-SNAPSHOT`.

## 1. Inventario de capturas incorporadas

| Archivo PNG | Tipo y alcance | Clase o informe contrastado | Resultado verificado |
| :--- | :--- | :--- | :--- |
| [`CU17-jacoco-servidor-servicio.png`](./CU17-jacoco-servidor-servicio.png) | JaCoCo **específica** (`servidor`) | `es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl` | **95 %** instrucciones (`6/121` sin cubrir), **91 %** ramas (`2/24`), **27/28** líneas, **7/7** métodos |
| [`CU17-jacoco-servidor-adaptador.png`](./CU17-jacoco-servidor-adaptador.png) | JaCoCo **específica** (`servidor`) | `es.uclm.esi.iso2.controlador.GestionParametrosSistemaAdaptador` | **100 %** instrucciones (`0/50` sin cubrir), ramas `n/a` (`0/0`), **15/15** líneas, **6/6** métodos |
| [`CU17-jacoco-cliente-controlador.png`](./CU17-jacoco-cliente-controlador.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.controlador.ControladorConfiguracionParametros` | **99 %** instrucciones (`3/364` sin cubrir), **77 %** ramas (`11/48`), **93/96** líneas, **19/19** métodos |
| [`CU17-jacoco-cliente-vista.png`](./CU17-jacoco-cliente-vista.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros` | **99 %** instrucciones (`2/733` sin cubrir), **91 %** ramas (`2/24`), **164/164** líneas, **40/40** métodos |
| [`CU17-surefire-servidor.png`](./CU17-surefire-servidor.png) | Surefire **global de módulo** (`servidor`) | `target/staging/servidor/surefire.html` (*Summary*) | **3.055** tests ejecutados en el módulo (`0` errores, `0` fallos, `0` omitidos, `100 %` éxito, `35,08 s`) |
| [`CU17-surefire-cliente.png`](./CU17-surefire-cliente.png) | Surefire **global de módulo** (`cliente`) | `target/staging/cliente/surefire.html` (*Summary*) | **1.952** tests ejecutados en el módulo (`0` errores, `0` fallos, `0` omitidos, `100 %` éxito, `111,9 s`) |

> **Nota sobre alcance:** Las capturas `CU17-surefire-servidor.png` y `CU17-surefire-cliente.png` muestran el bloque *Summary* global de cada módulo (`3.055` pruebas en servidor y `1.952` en cliente, `0` fallos). Dentro de dicha ejecución se incluyen las 8 clases de prueba específicas de CU17 (`ParametroSistemaTest`, `RepositorioParametrosSistemaTest`, `GestionParametrosSistemaTest`, `GestionParametrosSistemaAdaptadorTest`, `ConfiguracionParametrosCu17IntegracionTest`, `ControladorConfiguracionParametrosTest`, `VistaConfiguracionParametrosTest` y `NavegadorConfiguracionParametrosTest`), documentadas en [`CU17-casos-prueba.md`](../../CU17-casos-prueba.md) y [`CU17-casos-prueba-cliente.md`](../../CU17-casos-prueba-cliente.md).

## 2. Vista previa de las evidencias

### Cobertura JaCoCo (Servidor y Cliente)
![JaCoCo Servidor - GestionParametrosSistemaImpl](./CU17-jacoco-servidor-servicio.png)
![JaCoCo Servidor - GestionParametrosSistemaAdaptador](./CU17-jacoco-servidor-adaptador.png)
![JaCoCo Cliente - ControladorConfiguracionParametros](./CU17-jacoco-cliente-controlador.png)
![JaCoCo Cliente - VistaConfiguracionParametros](./CU17-jacoco-cliente-vista.png)

### Resumen Surefire (Módulos Servidor y Cliente)
![Surefire Global Servidor](./CU17-surefire-servidor.png)
![Surefire Global Cliente](./CU17-surefire-cliente.png)

## 3. Evidencias pendientes

- **Captura Surefire filtrada por clase:** Opcionalmente, captura de la sección `Package List` / `Test Cases` de Surefire mostrando las filas concretas de las 8 clases de prueba de CU17 (actualmente acreditadas en los informes XML/HTML generados por Maven).
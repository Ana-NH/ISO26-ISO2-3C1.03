# Evidencias de pruebas — CU03 (Consultar historial de pruebas realizadas)

Este directorio contiene las capturas de pantalla verificadas para el caso de uso **CU03** (*Consultar historial de pruebas diagnósticas realizadas del paciente*), contrastadas frente a los informes HTML de Maven Surefire y JaCoCo generados en `1.1.0-SNAPSHOT`.

## 1. Inventario de nuevas capturas incorporadas

| Archivo PNG | Tipo y alcance | Clase o informe contrastado | Resultado verificado |
| :--- | :--- | :--- | :--- |
| [`CU03-jacoco-servidor-servicio.png`](./CU03-jacoco-servidor-servicio.png) | JaCoCo **específica** (`servidor`) | `es.uclm.esi.iso2.servicio.GestionHistorialPruebasPacienteService` | **100 %** instrucciones (`0/85` sin cubrir), **100 %** ramas (`0/8`), **19/19** líneas, **7/7** métodos |
| [`CU03-jacoco-servidor-adaptador.png`](./CU03-jacoco-servidor-adaptador.png) | JaCoCo **específica** (`servidor`) | `es.uclm.esi.iso2.controlador.HistorialPruebasPacienteAdaptador` | **100 %** instrucciones (`0/121` sin cubrir), **100 %** ramas (`0/8`), **33/33** líneas, **8/8** métodos |
| [`CU03-jacoco-cliente-controlador.png`](./CU03-jacoco-cliente-controlador.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.controlador.ControladorHistorialPruebasPaciente` | **96 %** instrucciones (`10/276` sin cubrir), **73 %** ramas (`8/30`), **73/78** líneas, **16/16** métodos |
| [`CU03-jacoco-cliente-vista.png`](./CU03-jacoco-cliente-vista.png) | JaCoCo **específica** (`cliente`) | `es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente` | **98 %** instrucciones (`9/638` sin cubrir), **77 %** ramas (`8/36`), **136/136** líneas, **31/31** métodos |
| [`CU03-surefire-servidor.png`](./CU03-surefire-servidor.png) | Surefire **global de módulo** (`servidor`) | `target/staging/servidor/surefire.html` (*Summary*) | **3.055** tests ejecutados en el módulo (`0` errores, `0` fallos, `0` omitidos, `100 %` éxito, `35,08 s`) |
| [`CU03-surefire-cliente.png`](./CU03-surefire-cliente.png) | Surefire **global de módulo** (`cliente`) | `target/staging/cliente/surefire.html` (*Summary*) | **1.952** tests ejecutados en el módulo (`0` errores, `0` fallos, `0` omitidos, `100 %` éxito, `111,9 s`) |

> **Nota sobre alcance:** Las capturas `CU03-surefire-servidor.png` y `CU03-surefire-cliente.png` muestran la tabla *Summary* agregada del módulo completo (`3.055` y `1.952` pruebas respectivamente), por lo que acreditan la ausencia total de regresiones en el reactor. Las suites específicas de CU03 que forman parte de dicha ejecución (`GestionHistorialPruebasPacienteServiceTest`, `HistorialPruebasPacienteAdaptadorTest`, `HistorialPruebasCu03IntegracionTest`, `ControladorHistorialPruebasPacienteTest`, `NavegadorHistorialPruebasPacienteTest` y `VistaHistorialPruebasPacienteTest`) se documentan en [`CU03-casos-prueba.md`](../../CU03-casos-prueba.md) y [`CU03-casos-prueba-cliente.md`](../../CU03-casos-prueba-cliente.md).

## 2. Capturas históricas conservadas

Se mantienen intactas las evidencias previas de iteraciones anteriores:
- `QA01-surefire-servidor.png`
- `QA02-jacoco-servidor.png`
- `QA03-surefire-cliente (1).png` a `QA03-surefire-cliente (4).png`

## 3. Vista previa de las nuevas evidencias

### Cobertura JaCoCo (Servidor y Cliente)
![JaCoCo Servidor - GestionHistorialPruebasPacienteService](./CU03-jacoco-servidor-servicio.png)
![JaCoCo Servidor - HistorialPruebasPacienteAdaptador](./CU03-jacoco-servidor-adaptador.png)
![JaCoCo Cliente - ControladorHistorialPruebasPaciente](./CU03-jacoco-cliente-controlador.png)
![JaCoCo Cliente - VistaHistorialPruebasPaciente](./CU03-jacoco-cliente-vista.png)

### Resumen Surefire (Módulos Servidor y Cliente)
![Surefire Global Servidor](./CU03-surefire-servidor.png)
![Surefire Global Cliente](./CU03-surefire-cliente.png)

## 4. Evidencias pendientes

- **Captura Surefire filtrada por clase:** Opcionalmente, captura de la sección `Package List` / `Test Cases` de Surefire 
mostrando exclusivamente las filas individuales de las 6 clases de prueba de CU03 (actualmente respaldadas por los informes XML/HTML generados por Maven).
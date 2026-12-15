# Informe de transición · candidato 1.0.1

## A. Auditoría local

Ruta de trabajo `C:\Users\fjrod\OneDrive - Universidad de Castilla-La Mancha\PRIMER CUATRI\ISO II\laboratorio\Repositorio\ISO26-ISO2-3C1.03-6`. El entorno se abrió inicialmente en la copia -10, donde solo se consultó el estado Git. Las operaciones del proyecto se realizaron en -6. Tras comprobar la raíz, el árbol limpio en `docs/completar-diagramas-CU00-CU01-CU09-CU18` y el remoto, se ejecutó `git fetch --all --tags`. No había una rama de lanzador local o remota. Se creó `hotfix/1.0.1-lanzador` sin seguimiento automático a partir de origin/main.

| Referencia al auditar | Commit |
|---|---|
| origin/main, v1.0.0 y base del hotfix | 2b8645ae85fda7fb0d43f05ef977a91a4703da5a |
| origin/develop | 1362505f0d350ef8ed78a3c859416eb32fda4b4f |
| main local | 2fc0199b36d69f1a5bcdc426861f23cfc7460257 |
| develop local | a4301d450dbaf66deb1c3ad7ae290849b9aa325b |

El delta de origin/develop respecto a v1.0.0 comprendía 41 archivos y ningún cambio Java. La reintegración debe reconciliar los POM de desarrollo y la documentación posterior. La [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106) se consultó en estado cerrado. No se crearon commits ni se publicaron cambios.

La [PR #202 de Ana-NH](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/202) está abierta en borrador, de `hotfix/1.0.1-lanzador` a `main`. Su descripción y los dos commits citan la [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106), creada por LuciaVilloldo y ya cerrada. No se identificó otra issue de Ana específica del lanzador. Mantener la referencia sin solicitar el cierre.

Los commits de Ana `35a9624` y `49b132a` están incorporados en la base local `eddd274`. Las cifras finales incluyen la corrección de compatibilidad y la prueba de construcción de Ana. La firma de 21 parámetros no recibe historial. El lanzador utiliza `completa(Servicios)` con el historial real de CU03. La comprobación externa verificó una fila en la tabla de pruebas del paciente. Mantener el borrador hasta completar revisión manual, capturas y CI.

**26 archivos modificados en el hotfix respecto a 49b132a**

- `DECISIONS.md`
- `README.md`
- `cliente/pom.xml`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/configuracion/AplicacionCliente.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo/ModeloTablaCancelaciones.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo/ModeloTablaDisponibilidadEspera.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo/ModeloTablaOcupacionAgendas.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/navegacion/NavegadorAplicacion.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaEstadisticasGlobales.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaGestionIntegraciones.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaGestionPacientes.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/VistaInformesOperativos.java`
- `contratos/pom.xml`
- `docs/diagramas/CU12-diseno-cliente.puml`
- `docs/diagramas/CU16-diseno-cliente.puml`
- `docs/diagramas/CU20-diseno-cliente.puml`
- `docs/diagramas/CU21-diseno-cliente.puml`
- `docs/pruebas/CU12-casos-prueba-cliente.md`
- `docs/pruebas/CU16-casos-prueba-cliente.md`
- `docs/pruebas/CU20-casos-prueba-cliente.md`
- `docs/pruebas/CU21-casos-prueba-cliente.md`
- `pom.xml`
- `servidor/pom.xml`
- `servidor/src/main/java/es/uclm/esi/iso2/configuracion/ComposicionCitasAdministrativas.java`
- `servidor/src/main/java/es/uclm/esi/iso2/servicio/ComposicionSeguridad.java`
- `servidor/src/main/java/es/uclm/esi/iso2/servicio/ServicioSesiones.java`

**17 archivos añadidos en el hotfix respecto a 49b132a**

- `aplicacion/pom.xml`
- `aplicacion/src/main/java/es/uclm/esi/iso2/aplicacion/Datos.java`
- `aplicacion/src/main/java/es/uclm/esi/iso2/aplicacion/Entorno.java`
- `aplicacion/src/main/java/es/uclm/esi/iso2/aplicacion/Lanzador.java`
- `aplicacion/src/main/java/es/uclm/esi/iso2/aplicacion/SesionEscritorio.java`
- `aplicacion/src/main/resources/META-INF/TERCEROS.txt`
- `aplicacion/src/test/java/es/uclm/esi/iso2/aplicacion/EntornoTest.java`
- `aplicacion/src/test/java/es/uclm/esi/iso2/aplicacion/NavegacionTest.java`
- `aplicacion/src/test/java/es/uclm/esi/iso2/aplicacion/SimuladoresTest.java`
- `aplicacion/src/test/java/es/uclm/esi/iso2/cliente/configuracion/PanelIntegrado.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo/ModeloTablaInforme.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/CabeceraInforme.java`
- `cliente/src/main/java/es/uclm/esi/iso2/cliente/vista/CamposFormulario.java`
- `docs/Entrega-1.0.1.md`
- `docs/Informe-1.0.1.md`
- `docs/diagramas/Transicion-1.0.1.puml`
- `docs/pruebas/Transicion-1.0.1.md`

El hotfix contiene 43 archivos respecto a la base remota. La corrección posterior al rebase solo afecta a AplicacionCliente.java y a los tres informes con mediciones. Se conservan las 5.015 pruebas previas y se añade la prueba de Ana.

## B. Implementación

El [diagrama](diagramas/Transicion-1.0.1.puml) y [D-0018](../DECISIONS.md) documentan el montaje. Lanzador crea Entorno y programa el arranque en el EDT mediante AplicacionCliente.iniciar. La fábrica completa recibe un registro inmutable ordenado por CU. El cliente depende exclusivamente de contratos entre los módulos de producción. El reactor construye contratos, cliente, servidor y aplicación en ese orden porque servidor también usa el cliente en pruebas.

El flujo de citación comparte pacientes, huecos, solicitudes, citas y realizaciones. Las prescripciones respaldan las consultas y las estadísticas. La autorización, la auditoría y los informes operativos y globales usan la misma composición de seguridad. Las referencias de sesión se revocan al salir. El programador se cierra con la ventana. El ejecutable incorpora ProveedorSSOMock, AlmacenNotificacionesDoble e IntegracionHospitalariaDoble y un origen de imagen sintético en memoria.

## C. Casos conectados

La [matriz CU00–CU21](pruebas/Transicion-1.0.1.md) detalla contratos, servicios, estado, controladores, vistas, datos, acciones y resultados por rol. La prueba Swing automatizada recorre la ventana y los servicios se prueban también de forma directa. La comprobación humana de cada operación sigue pendiente.

| CU | Entrada | Conectado | Servicio JUnit | Navegación automatizada | Revisión visual humana |
|---|---|---|---|---|---|
| CU00 | Inicio de sesión | Sí | Sí | Sí | Pendiente |
| CU01 | Mis citas | Sí | Sí | Sí | Pendiente |
| CU02 | Notificaciones | Sí | Sí | Sí | Pendiente |
| CU03 | Historial de pruebas | Sí | Sí | Sí | Pendiente |
| CU04 | Incidencias y encuestas | Sí | Sí | Sí | Pendiente |
| CU05 | Seguimientos | Sí | Sí | Sí | Pendiente |
| CU06 | Solicitar prueba diagnóstica | Sí | Sí | Sí | Pendiente |
| CU07 | Prescribir seguimiento periódico | Sí | Sí | Sí | Pendiente |
| CU08 | Consultar solicitudes y agendas | Sí | Sí | Sí | Pendiente |
| CU09 | Informes e imágenes | Sí | Sí | Sí | Pendiente |
| CU10 | Registrar realización de pruebas | Sí | Sí | Sí | Pendiente |
| CU11 | Consultar estadísticas | Sí | Sí | Sí | Pendiente |
| CU12 | Gestionar pacientes | Sí | Sí | Sí | Pendiente |
| CU13 | Gestionar citas | Sí | Sí | Sí | Pendiente |
| CU14 | Gestionar agendas | Sí | Sí | Sí | Pendiente |
| CU15 | Listas de espera | Sí | Sí | Sí | Pendiente |
| CU16 | Generar informes operativos | Sí | Sí | Sí | Pendiente |
| CU17 | Configurar parámetros | Sí | Sí | Sí | Pendiente |
| CU18 | Gestionar roles y permisos | Sí | Sí | Sí | Pendiente |
| CU19 | Auditar actividades y accesos | Sí | Sí | Sí | Pendiente |
| CU20 | Gestionar integraciones | Sí | Sí | Sí | Pendiente |
| CU21 | Estadísticas globales | Sí | Sí | Sí | Pendiente |

## D. Calidad

Se utilizó Temurin 21.0.4 y Maven 3.10.0 con MAVEN_ARGS=-o y la caché local. La última verificación completa ejecutó `mvn -B "-Djava.awt.headless=true" clean verify`. Se conservaron los umbrales de JaCoCo del 80 % y la configuración de PMD CPD 3.26.0. Los informes Surefire, JaCoCo y CPD corresponden a esta ejecución. El sitio Maven de la fase anterior no se regeneró en esta comprobación.

| Módulo | Versión del reactor | Pruebas | Fallos | Errores | Omitidas | Líneas | Ramas | Duplicadas / analizadas | CPD |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| contratos | 1.0.0 | 0 | 0 | 0 | 0 | — | — | 0 / 1349 | 0,00 % |
| contratos | 1.0.1 | 0 | 0 | 0 | 0 | — | — | 0 / 1349 | 0,00 % |
| cliente | 1.0.0 | 1952 | 0 | 0 | 0 | 94,45 % | 83,04 % | 538 / 14609 | 3,68 % |
| cliente | 1.0.1 | 1953 | 0 | 0 | 0 | 93,70 % | 82,92 % | 433 / 14741 | 2,94 % |
| servidor | 1.0.0 | 3055 | 0 | 0 | 0 | 97,45 % | 90,50 % | 74 / 8833 | 0,84 % |
| servidor | 1.0.1 | 3055 | 0 | 0 | 0 | 97,43 % | 90,50 % | 74 / 8846 | 0,84 % |
| aplicacion | 1.0.1 | 8 | 0 | 0 | 0 | 92,13 % | 95,83 % | 0 / 309 | 0,00 % |
| global | 1.0.0 | 5007 | 0 | 0 | 0 | 95,39 % | 85,83 % | 612 / 24791 | 2,47 % |
| global | 1.0.1 | 5016 | 0 | 0 | 0 | 94,81 % | 85,80 % | 507 / 25245 | 2,01 % |

Ambas construcciones finalizaron con **BUILD SUCCESS**. Cobertura global ponderada por los contadores de JaCoCo de los módulos medidos. Contratos no genera datos de ejecución.

### Reducción de duplicación en 1.0.1

Se compara el hotfix anterior a las extracciones con la versión tras incorporar la fábrica de Ana. Los pasos focalizados inferiores son históricos y preceden al rebase. El informe de 1.0.0 de la tabla anterior es una referencia histórica distinta.

| Módulo | Estado | Grupos | Tokens | Líneas no vacías (CU07) | Líneas físicas totales |
|---|---|---:|---:|---:|---:|
| contratos | Inicial | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| contratos | Final | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| cliente | Inicial | 22 | 3138 / 84834 (3,70 %) | 541 / 14717 (3,68 %) | 541 / 17279 (3,13 %) |
| cliente | Final | 21 | 2480 / 84870 (2,92 %) | 433 / 14741 (2,94 %) | 433 / 17298 (2,50 %) |
| servidor | Inicial | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| servidor | Final | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| aplicacion | Inicial | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| aplicacion | Final | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| global | Inicial | 23 | 3398 / 141816 (2,40 %) | 615 / 25221 (2,44 %) | 615 / 29594 (2,08 %) |
| global | Final | 22 | 2740 / 141852 (1,93 %) | 507 / 25245 (2,01 %) | 507 / 29613 (1,71 %) |

Cada XML de PMD CPD 3.26.0 aporta los intervalos inclusivos de cada aparición. Se cuenta una vez cada pareja archivo y posición, incluso si hay grupos solapados. Para tokens se usa la unión de `begintoken..endtoken` y la suma de `totalNumberOfTokens`. Para líneas se usa la unión de `line..endline`. El criterio de CU07 divide por líneas no vacías de src/main/java, incluidos los comentarios. La columna de líneas físicas totales incluye además las vacías en el denominador, como referencia para la PR. Si una línea contiene varios tokens repetidos solo cuenta una vez en la métrica por líneas. El global suma numeradores y denominadores de los XML por módulo, sin detectar clones entre módulos. Aplicación incluye en su XML los once archivos de simulación añadidos por Build Helper, sin coincidencias. Su denominador histórico de líneas se limita a las fuentes propias.

| Paso en cliente | Pruebas focalizadas superadas | Grupos | Tokens únicos / analizados | Líneas únicas / no vacías |
|---|---:|---:|---:|---:|
| Inicial | — | 22 | 3138 / 84834 | 541 / 14717 |
| ModeloTablaInforme | 60 | 21 | 2796 / 84751 | 496 / 14716 |
| CabeceraInforme | 128 | 20 | 2462 / 84606 | 440 / 14706 |
| CamposFormulario | 161 | 19 | 2238 / 84533 | 402 / 14697 |

Las selecciones de pruebas se solapan y se ejecutaron con Maven y el objetivo CPD después de cada cambio. Las posiciones siguientes corresponden al XML inicial.

- **CU16**. ModeloTablaCancelaciones 15–29, ModeloTablaDisponibilidadEspera 18–32 y ModeloTablaOcupacionAgendas 15–29. ModeloTablaInforme conserva la copia inmutable de las filas, los metadatos de columnas y el evento de actualización. Cada subtipo extrae sus valores del DTO. Se eliminaron 342 tokens duplicados y 45 líneas duplicadas.
- **CU16 y CU21**. VistaEstadisticasGlobales 78–113 y VistaInformesOperativos 50–69. CabeceraInforme agrupa título, botones y acciones conservando los métodos públicos de las vistas. Se eliminaron 334 tokens duplicados y 56 líneas duplicadas.
- **CU12 y CU20**. VistaGestionIntegraciones 110–128 y VistaGestionPacientes 114–132. CamposFormulario reutiliza las restricciones GridBag y la asociación accesible de etiqueta y campo. Se eliminaron 224 tokens duplicados y 38 líneas duplicadas.

Se mantuvieron las firmas de AplicacionCliente y ControladorAutenticacion. El registro inmutable Servicios ya agrupa los contratos del montaje completo. Cambiar las sobrecargas históricas aumentaría el riesgo de incompatibilidad con la PR. Se conservaron también los ciclos asíncronos de configuración e historial y de estadísticas e informes, con distintos mensajes y reglas de sesión. El objetivo se alcanzó mediante cambios de presentación sin tocar las políticas de seguridad, los repositorios, las pruebas ni la configuración de análisis.

## E. Ejecutable

`C:\Users\fjrod\OneDrive - Universidad de Castilla-La Mancha\PRIMER CUATRI\ISO II\laboratorio\Repositorio\ISO26-ISO2-3C1.03-6\aplicacion\target\radiodiagnostico-1.0.1.jar`

| Propiedad | Valor |
|---|---|
| Tamaño | 2.338.703 bytes |
| SHA-256 | `ee576df0fd064359ee15d6ef8e5592701ee367c632f8370cd85f5b750dd707c3` |
| Ejecución aislada | Se copió solo el JAR a una carpeta temporal ajena al repositorio y se ejecutó el comando siguiente con Temurin 21. La ventana «Sistema de Radiodiagnóstico» se abrió y el proceso terminó al cerrarla. |
| Recorrido gráfico automatizado | Una segunda ejecución con un auxiliar Java temporal sobre el JAR abrió sesión con cada rol, pulsó las 21 opciones, volvió a cada menú y cerró sesión. Se comprobó el proveedor DICOM de ImageIO, el desplazamiento horizontal y vertical a 900 × 600 y el cierre con Mis citas abierto. El proceso terminó dentro del plazo. |

El auxiliar de comprobación se ejecutó fuera del repositorio y no se distribuye. El recorrido automatizado prueba la navegación y el ciclo de vida. La comprobación de operaciones se detalla en la matriz.

```powershell
java -jar radiodiagnostico-1.0.1.jar
```

Java 21 con entorno gráfico es el único requisito de ejecución. El manifiesto apunta a `es.uclm.esi.iso2.aplicacion.Lanzador`. Shade resuelve el solapamiento de manifiestos. Se comprobó la integridad ZIP, el diccionario DICOM, los proveedores de servicios, la licencia de SLF4J y los avisos incluidos. No se encontraron clases Demo, JUnit ni pruebas empaquetadas. SLF4J advierte que no tiene proveedor y usa registro inactivo. La auditoría funcional de CU19 se persiste por separado en memoria.

Las sesiones son locales a una ventana. No existe almacenamiento permanente, transporte de red ni integración hospitalaria real. El aviso inicial es sintético, la imagen IMAGEN1 corresponde a la radiografía inicial y CU18 solo aplica permisos granulares en las rutas implementadas por el servidor.

## F. Pruebas manuales pendientes

Seguir los cinco [recorridos de aceptación](pruebas/Transicion-1.0.1.md) y registrar evidencias por CU. Revisar la lectura y distribución visual de las pantallas, la visualización DICOM, los mensajes al denegar operaciones y el cierre con actividad en curso. No se ha realizado validación manual humana.

## G. Entrega

El [borrador de entrega](Entrega-1.0.1.md) incluye PR, revisión de IA, notas de release, carga del JAR, reintegración en develop y textos de Wiki. Quedan pendientes revisión independiente, aprobación, CI remota y publicación manual.

# Recorridos manuales y evidencias

Estado de MAN-01 a MAN-12: **pendientes de ejecución**. Técnica de diseño: recorrido manual de aceptación, con comprobación por observación y escenario real. Nivel: Swing con servidor en JVM de pruebas. Los números RN remiten a RN-CU18-xx y el flujo remite a RF18.

| ID | Flujo | RN | Objetivo | Precondiciones | Entradas | Pasos | Resultado esperado | Archivos previstos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| MAN-01 | F1 | 01,02,11 | Autenticación protegida | Demo limpia | a01 / cu18-demo | Abrir demo, introducir credenciales y pulsar Iniciar sesión | Área del administrador abierta mediante sesión protegida | MAN-01-area-administrador.png |
| MAN-02 | F1 | 02 | Acceso desde menú | MAN-01 completado | Gestionar roles y permisos | Pulsar la opción y esperar que termine la carga | Aparece una tarjeta con ambas pestañas y retorno | MAN-02-acceso-cu18.png |
| MAN-03 | F1 | 03,04 | Consultar usuarios y roles | Tarjeta abierta | Cuentas sintéticas habilitadas y P04 deshabilitada | Observar tabla, ordenar, pulsar Actualizar y abrir selector destino | Estado y rol coinciden con la semilla; selector contiene cuatro roles | MAN-03-usuarios-roles.png |
| MAN-04 | F1/F2 | 03 | Distinguir homónimos | P01 y P02 comparten etiqueta | ID opaco visible de P02 | Ordenar y seleccionar P02, elegir destino y abrir confirmación; cancelar para restaurar el estado inicial | La tabla y el diálogo identifican P02 de forma inequívoca; no aparecen DNI, login ni referencias | MAN-04-homonimos.png; MAN-04-confirmacion-id.png |
| MAN-05 | F2 | 03,04,09,10,11 | Cambiar rol y confirmar | P02 en PAC con vínculo profesional y sesión testigo abierta | P02 → Médico | Elegir por ID, confirmar y observar tabla; consultar testigo y reautenticar P02 | Solo P02 cambia de rol, aparece aviso de revocación y el nuevo login usa MED | MAN-05-confirmacion-rol.png; MAN-05-rol-aplicado.png |
| MAN-06 | F2/F3 | 08,10 | Cancelar sin efectos | Objetivo elegible; perfil PAC editable | Cambio de P01 y retirada de G | Abrir confirmación de rol y cancelar; repetir con retirada de permiso | Mismos valores y sesiones; sin escritura ni anuncio de revocación | MAN-06-cancelacion.png |
| MAN-07 | F3 | 04,06 | Consultar catálogo | Tarjeta abierta con perfil PAC | Selector de roles y 26 permisos | Elegir Paciente, recorrer la tabla completa y comparar sus estados con la semilla | 26 filas, cuatro permisos aplicados, 22 pendientes; indicadores concedido, compatible y esencial visibles | MAN-07-catalogo-inicio.png; MAN-07-catalogo-final.png |
| MAN-08 | F3 | 06,09,10,12 | Retirar permiso editable | C y G concedidos a PAC; paciente abierto en segunda ventana | Retirar Cu01 G y confirmar | Seleccionar G, retirar, confirmar y reautenticar paciente | G queda sin conceder; aviso por rol; en nueva sesión paciente conserva consulta propia y no puede gestionar | MAN-08-retirada-permiso.png; MAN-08-citas-solo-consulta.png |
| MAN-09 | F3 | 06,09,10,12 | Restituir edición | MAN-08 completado | Conceder Cu01 G | Seleccionar G, conceder y confirmar; consultar perfil y volver a autenticar paciente | G queda concedido y el paciente vuelve a gestionar solo sus citas | MAN-09-restitucion.png |
| MAN-10 | F3 | 04,06 | Bloqueos y perfil fijo | Tarjeta abierta | PAC con CU02; ADMIN con ambos CU18 | Seleccionar cada ejemplo y comprobar ambas acciones | Pendiente bloqueado en PAC; en ADMIN ambos esenciales y perfil fijo sin ediciones | MAN-10-pendiente.png; MAN-10-perfil-fijo.png |
| MAN-11 | F2/F3 | 02,05,09,10,13 | Recuperación ante rechazo y conflicto | Dos administradores; PAC con C y G; A01 ve revisión inicial | A01 intenta editarse; A02 retira G externamente; A01 intenta retirar C | Verificar rechazo propio, pasar a permisos antes de que A02 cambie G, confirmar C y observar refresco; decidir y confirmar nuevamente | Rechazo seguro; conflicto, nueva revisión, C se conserva hasta nueva decisión y G aparece retirado | MAN-11-rechazo.png; MAN-11-conflicto.png; MAN-11-recuperacion.png |
| MAN-12 | F1–F3 | 01,02,11 | Salida y cierre de sesión | Tarjeta abierta | Volver; cerrar sesión; p01 / cu18-demo | Volver al área, cerrar, autenticar paciente y comprobar menú | Se vuelve al área correcta, aparece inicio y paciente carece del menú CU18 | MAN-12-retorno.png; MAN-12-cierre.png |

## Lanzador propuesto

Clase `DemoGestionRolesPermisosCu18` en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu18/`, como los lanzadores de CU01, CU04 y CU05. Instanciar un dominio de citas en memoria, un proveedor SSO local de datos sintéticos y una sola `ComposicionSeguridad`. Abrir dos instancias Swing CU18 mediante `AplicacionCliente.conRolesPermisos(composicion.sesiones(), composicion::rolesPermisos)`. Para los recorridos CU01, abrir una instancia Swing con la fábrica protegida `conCitasPaciente` y la misma composición. Separar las ventanas en capturas por rol. Reiniciar el proceso para restablecer la semilla al cambiar de recorrido, salvo dependencias expresas entre recorridos.

| Cuenta | Clave de demostración | Perfil inicial y fixture |
| --- | --- | --- |
| a01 | cu18-demo | Administrador principal, habilitado y acreditado |
| a02 | cu18-demo | Segundo administrador, habilitado y acreditado |
| p01 | cu18-demo | Paciente habilitado, etiqueta «Cuenta de ejemplo», cita propia |
| p02 | cu18-demo | Paciente habilitado con la misma etiqueta y otro UUID, cita propia y vínculo profesional válido |
| p03 | cu18-demo | Paciente habilitado con etiqueta única y sin vínculo profesional |
| p04 | — | Cuenta deshabilitada, visible para el administrador |

Preparar UUID, vínculos y asignaciones sintéticos válidos conforme a SemillaSeguridad. Registrar dos citas programadas y distinguir propietarios. Para MAN-11, cargar ambas vistas PAC antes de que A02 retire G. A01 conserva su revisión previa hasta pulsar la modificación de C. Para MAN-08 y MAN-09, usar la ventana CU01 y reapertura de sesión para observar revocación y restauración.

### Ejecución prevista

Una vez se implemente el lanzador, compilar el reactor en el entorno acordado con interfaz gráfica. Generar el classpath de ámbito test del módulo servidor siguiendo el procedimiento de los demos del repositorio. Lanzar desde ese classpath, que debe incluir `servidor/target/test-classes`, `servidor/target/classes`, cliente, contratos y las dependencias de prueba requeridas.

```powershell
java "-Djava.awt.headless=false" -cp $classpathDemo es.uclm.esi.iso2.integracion.cu18.DemoGestionRolesPermisosCu18
```

Antes de guardar una evidencia, anotar fecha, commit, recorrido, rol, semilla, resultado e incidencia en el acta de ejecución. Guardar solo la evidencia observada bajo `docs/pruebas/evidencias/CU18-cliente/`, con los nombres MAN propuestos. En la futura Wiki incluir un índice con la captura y sus pasos, usando las mismas referencias MAN. Ocultar campos de credenciales, referencias de sesión y datos clínicos. Mantener el ID opaco sintético visible solo donde se necesita acreditar un homónimo. Los resultados que requieran contrastar sesiones o revisiones se acompañan de un registro anonimizado. Las capturas se obtendrán al ejecutar los recorridos.

## Observación visual pendiente

Registrar como mejora menor que el encabezado «Compatibilidad» puede aparecer cortado y que queda espacio horizontal aprovechable. Durante la implementación autorizada de pruebas, comprobar la ventana mínima y una ventana ampliada con ambos catálogos y una etiqueta duplicada. Una futura mejora debe mantener el estilo Swing y la legibilidad del ID opaco. La revisión de diseño de pruebas deja esa observación pendiente.

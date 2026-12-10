# CU18 cliente · Verificación gráfica

Los recorridos MAN-01 a MAN-12 están **superados (12/12)** según confirmación humana del 10 de diciembre de 2026. Los nombres de captura que aparecen en la guía son los previstos en el catálogo. Esta guía desarrolla el [catálogo aprobado](CU18-matrices-cliente/Pruebas-manuales-y-evidencias.md). La [carpeta de evidencias](evidencias/CU18-cliente/) indica los formatos de publicación en la Wiki.

## Lanzamiento en PowerShell

Desde la copia `ISO26-ISO2-3C1.03-6` en la rama `feature/CU18-cliente`, con Maven y un JDK compatible con Java 21 en PATH, ejecutar:

```powershell
Set-Location -LiteralPath 'C:\Users\fjrod\OneDrive - Universidad de Castilla-La Mancha\PRIMER CUATRI\ISO II\laboratorio\Repositorio\ISO26-ISO2-3C1.03-6'
mvn "-DskipTests" test-compile
if ($LASTEXITCODE -ne 0) { throw 'No se pudo compilar el lanzador CU18' }
$classpathCu18 = 'servidor\target\test-classes;servidor\target\classes;cliente\target\classes;contratos\target\classes'
java "-Djava.awt.headless=false" -cp $classpathCu18 es.uclm.esi.iso2.integracion.cu18.DemoGestionRolesPermisosCu18
```

Se abren tres ventanas Swing con el mismo título. Dos permiten abrir CU18 con administradores distintos. La tercera, que se abre en último lugar, permite comprobar **Mis citas**. Usar Alt+Tab y mover las ventanas para identificarlas. Si se usa la ventana de citas con un administrador, el área de ese rol carecerá del botón de CU18. Si se usa una ventana CU18 con un paciente, su área carecerá del botón Mis citas.

Cerrar todas las ventanas para terminar el proceso. Para restaurar la semilla, volver a ejecutar la línea `java` desde la misma consola. La composición vive en memoria y cada proceso nuevo restaura perfiles, cuentas, citas y revisiones. Conservar el proceso entre MAN-08 y MAN-09. Reiniciar antes de MAN-11 para que PAC tenga los dos permisos iniciales.

## Semilla y credenciales

La clave sintética de todas las cuentas habilitadas es `cu18-demo`. La cuenta `p04` queda deshabilitada incluso con esa clave.

| Cuenta | Etiqueta | Rol inicial | Particularidad |
| --- | --- | --- | --- |
| a01 | Administradora principal | Administrador | Puede abrir CU18. El cambio del propio rol se rechaza aunque exista vínculo profesional. |
| a02 | Administrador de apoyo | Administrador | Segunda sesión para provocar un cambio concurrente. |
| p01 | Cuenta de ejemplo | Paciente | ID visible termina en 011. Es titular de C01 y C03. |
| p02 | Cuenta de ejemplo | Paciente | ID visible termina en 012. Es titular de C02 y tiene vínculo acreditado para pasar a Médico. |
| p03 | Paciente sin vínculo profesional | Paciente | La propuesta de cambio a Médico se ofrece y el servidor la rechaza al confirmar. |
| p04 | Cuenta deshabilitada | Paciente | Visible en la tabla. El cambio de rol está bloqueado. |
| m01 | Profesional de ejemplo | Médico | Área médica sin CU18. |
| t01 | Administrativo de ejemplo | Administrativo | Área administrativa sin CU18. |

Las citas de prueba están programadas para el 10 de enero de 2099. Paciente empieza con **Consultar citas** y **Gestionar citas** concedidos. El catálogo incluye 26 permisos, de los que cuatro se aplican. El perfil Administrador es fijo.

## MAN-01 · Inicio de sesión

1. Abrir la demostración y escoger una de las ventanas CU18. Introducir `a01` y la clave sintética.
2. Pulsar **Iniciar sesión** y esperar a que aparezca **Área inicial: ADMINISTRADOR**.
3. Comprobar que aparecen **Gestionar roles y permisos** y **Cerrar sesión**.

Resultado esperado: acceso al área administrativa con una sesión protegida. Captura `MAN-01-area-administrador.png` después del login.

## MAN-02 · Entrar en CU18

1. Desde MAN-01, pulsar **Gestionar roles y permisos**.
2. Esperar la carga inicial. Localizar ambas pestañas y el botón de regreso.

Resultado esperado: tarjeta única con **Usuarios y roles** y **Permisos por rol**. Captura `MAN-02-acceso-cu18.png`.

## MAN-03 · Consultar y actualizar usuarios

1. En **Usuarios y roles**, comprobar los estados de las cuentas, incluida **Cuenta deshabilitada**.
2. Ordenar por **Rol actual**. Pulsar **Actualizar** y esperar la recarga.
3. Seleccionar una cuenta habilitada y abrir **Rol de destino**. Comprobar los cuatro roles.

Resultado esperado: roles y estados de la semilla, con selector de Paciente, Médico, Administrativo y Administrador. Captura `MAN-03-usuarios-roles.png`.

## MAN-04 · Distinguir cuentas con etiqueta repetida

1. Ordenar por **Identificador de cuenta**. Localizar las dos filas con etiqueta **Cuenta de ejemplo**.
2. Seleccionar el UUID terminado en 012, elegir Médico y pulsar **Cambiar rol**.
3. En el diálogo, confirmar visualmente el UUID, la etiqueta y los roles de origen y destino. Pulsar **No**.

Resultado esperado: ambos UUID sintéticos son inequívocos en la tabla y el diálogo identifica al 012. Capturas `MAN-04-homonimos.png` y `MAN-04-confirmacion-id.png`.

## MAN-05 · Cambiar rol y observar la revocación

1. Abrir **Mis citas** de `p02` en la tercera ventana y comprobar que figura C02.
2. Con `a01`, seleccionar el UUID terminado en 012 en CU18, elegir Médico y pulsar **Cambiar rol**. Capturar el diálogo antes de aceptar.
3. Pulsar **Sí**. Comprobar que solo cambia la fila del 012 y aparece el aviso de revocación.
4. Volver a la ventana CU01 y pulsar **Actualizar**. Comprobar la pérdida de acceso de la sesión anterior. Volver a iniciar sesión como `p02` y comprobar el área Médico.

Resultado esperado: cambio efectivo de P02, P01 sigue como paciente y la reapertura usa el rol local Médico. Capturas `MAN-05-confirmacion-rol.png` y `MAN-05-rol-aplicado.png`. Se puede adjuntar `MAN-05-reapertura-medico.png`.

## MAN-06 · Cancelar una propuesta

1. Seleccionar P01, elegir un destino distinto y pulsar **Cambiar rol**. Responder **No**.
2. En **Permisos por rol**, elegir Paciente. Seleccionar **Gestionar citas**, pulsar **Retirar permiso** y responder **No**.
3. Actualizar ambas pestañas y comprobar los valores originales.

Resultado esperado: P01 sigue como paciente y Gestionar citas sigue concedido. No aparece un aviso nuevo de aplicación. Captura `MAN-06-cancelacion.png`.

## MAN-07 · Revisar el catálogo y su legibilidad

1. Seleccionar Paciente en **Permisos por rol**. Localizar asignación, aplicación, compatibilidad y esencialidad.
2. Recorrer la tabla hasta el final. Contar 26 filas y comprobar cuatro aplicadas y 22 pendientes.
3. Reducir y ampliar la ventana. Comprobar el rótulo completo de **Compatibilidad**, la expansión de la tabla y el desplazamiento horizontal cuando sea necesario.

Resultado esperado: catálogo completo, encabezados legibles y estado de las acciones coherente al redimensionar. Capturas `MAN-07-catalogo-inicio.png` y `MAN-07-catalogo-final.png`.

## MAN-08 · Retirar Gestionar citas

1. Con perfiles iniciales, iniciar sesión como P01 en CU01 y abrir **Mis citas**. Dejar esa ventana conectada.
2. Con A01, seleccionar Paciente y **Gestionar citas**. Pulsar **Retirar permiso** y confirmar.
3. En la ventana de P01, pulsar **Actualizar** para observar la revocación. Reautenticar P01 y abrir de nuevo sus citas.

Resultado esperado: permiso sin conceder con aviso de revocación por rol. En la sesión nueva, P01 ve C01 y C03 y la gestión está denegada cuando intente una acción. Capturas `MAN-08-retirada-permiso.png` y `MAN-08-citas-solo-consulta.png`.

## MAN-09 · Restituir Gestionar citas

1. En el mismo proceso de MAN-08, seleccionar de nuevo **Gestionar citas** sin conceder.
2. Pulsar **Conceder permiso** y confirmar. Comprobar **Concedido**.
3. Reautenticar P01 y abrir **Mis citas**. Probar una acción sobre C01 y verificar que C02 nunca figura en su tabla.

Resultado esperado: permiso restituido, sesión renovada y titularidad conservada. Captura `MAN-09-restitucion.png`.

## MAN-10 · Comprobar bloqueos

1. Con Paciente seleccionado, elegir **Gestionar notificaciones** y comprobar **Pendiente**.
2. Seleccionar Administrador y elegir **Consultar roles y permisos** y **Gestionar roles y permisos**.
3. Comprobar que ambos permisos CU18 están marcados como esenciales y los dos botones de modificación quedan deshabilitados.

Resultado esperado: permiso pendiente bloqueado y perfil fijo protegido. Capturas `MAN-10-pendiente.png` y `MAN-10-perfil-fijo.png`.

## MAN-11 · Rechazo y conflicto entre dos administradores

1. Reiniciar la demo. En la primera ventana CU18, entrar como `a01`. Intentar cambiar **Administradora principal** a Médico y confirmar. Comprobar el rechazo. Si se desea comprobar el requisito del destino por separado, repetir con `p03` a Médico.
2. Abrir **Permisos por rol** para Paciente en esa primera ventana. Seleccionar **Consultar citas** y mantener la pantalla abierta.
3. Entrar como `a02` en la segunda ventana CU18. Seleccionar Paciente y retirar **Gestionar citas**. Confirmar.
4. Volver a la primera ventana sin pulsar **Actualizar**. Intentar retirar **Consultar citas** y confirmar. Esperar el aviso de conflicto y la reconsulta.
5. Constatar que **Consultar citas** sigue concedido y **Gestionar citas** ya está sin conceder. Elegir de nuevo **Consultar citas** y confirmar una nueva decisión si se desea aplicar el cambio.

Resultado esperado: rechazo controlado, conflicto sin escritura y datos recuperados con una nueva confirmación. Capturas `MAN-11-rechazo.png`, `MAN-11-conflicto.png` y `MAN-11-recuperacion.png`.

## MAN-12 · Volver, cerrar sesión y cerrar la aplicación

1. En la tarjeta CU18, pulsar **Volver al área de administrador**.
2. Pulsar **Cerrar sesión** y esperar al formulario de inicio.
3. Autenticar `p01` en esa misma ventana. Comprobar que el área Paciente carece de CU18.
4. Cerrar sesión y, al terminar, cerrar las tres ventanas.

Resultado esperado: navegación correcta y acceso reservado al administrador. Capturas `MAN-12-retorno.png` y `MAN-12-cierre.png`. Para la segunda, capturar el formulario vacío después del cierre.

## Preparación de la Wiki

Guardar PNG reales en `docs/pruebas/evidencias/CU18-cliente/`. Registrar fecha, commit, resultado y comentario de cada MAN en el informe individual, y enlazar las imágenes por ID desde Verificación gráfica. Mantener fuera de las capturas los campos con credenciales, las referencias de sesión y los datos clínicos. Conservar como evidencia los UUID sintéticos de las filas homónimas.

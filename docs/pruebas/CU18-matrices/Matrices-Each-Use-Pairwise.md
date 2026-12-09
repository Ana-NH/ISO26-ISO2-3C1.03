# CU18 · Each-Use y Pairwise

Verificación matemática de diseño. Las filas están pendientes de JUnit. El producto incluye todas las elecciones independientes; las exclusiones son la unión de las condiciones de cada familia.

| Familia | Producto | Excluidas | Factibles | Filas | Niveles | Niveles cubiertos | Pares | Pares cubiertos | Pendientes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| PW-R | 128 | 62 | 66 | 17 | 14 | 14 | 72 | 72 | 0 |
| PW-A | 60 | 30 | 30 | 18 | 13 | 13 | 37 | 37 | 0 |
| PW-P | 384 | 176 | 208 | 24 | 18 | 18 | 128 | 128 | 0 |
| PW-V | 30 | 0 | 30 | 15 | 10 | 10 | 31 | 31 | 0 |
| PW-C | 2304 | 1944 | 360 | 26 | 23 | 23 | 188 | 188 | 0 |
| PW-S | 60 | 0 | 60 | 20 | 12 | 12 | 47 | 47 | 0 |

El verificador reconstruye el producto factible desde factores.json, comprueba que las filas CSV son legales y verifica cada nivel y par por búsquedas independientes. Each-Use.tsv identifica sus filas testigo. Los CSV conservan el oráculo y estado por fila.

## PW-R

UUID y revisión válidos. Actor propio requiere origen ADMIN y cuenta habilitada. La diagonal habilitada sin requisito de destino es semilla inválida. El vínculo de destino puede estar ausente en otros destinos o en cuentas deshabilitadas. Para degradar un ADMIN objetivo usar otro administrador operativo. También es inválida como semilla la diagonal ADMIN deshabilitada sin evidencia SSO, porque la provisión exige esa evidencia para todo ADMIN inicial.

| Factor | Niveles |
| --- | --- |
| origen | PAC, MED, ADM, ADMIN |
| destino | PAC, MED, ADM, ADMIN |
| actor | otro, propio |
| cuenta | habilitada, deshabilitada |
| vinculo | acreditado, ausente |

Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión.

| ID | origen | destino | actor | cuenta | vinculo | Oráculo | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PW-R-01 | PAC | PAC | otro | habilitada | acreditado | SIN_CAMBIO; misma revisión y sesiones | Pendiente |
| PW-R-02 | MED | MED | otro | deshabilitada | ausente | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-03 | ADMIN | ADM | propio | habilitada | ausente | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-04 | ADM | ADMIN | otro | deshabilitada | acreditado | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-05 | ADMIN | MED | propio | habilitada | acreditado | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-06 | PAC | ADM | otro | deshabilitada | acreditado | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-07 | ADMIN | PAC | otro | deshabilitada | ausente | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-08 | PAC | ADMIN | otro | habilitada | ausente | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-09 | MED | PAC | otro | habilitada | acreditado | CAMBIO_APLICADO; rol destino, r+1; revoca solo al objetivo | Pendiente |
| PW-R-10 | ADM | PAC | otro | habilitada | ausente | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-11 | ADMIN | ADMIN | propio | habilitada | acreditado | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-R-12 | PAC | MED | otro | habilitada | acreditado | CAMBIO_APLICADO; rol destino, r+1; revoca solo al objetivo | Pendiente |
| PW-R-13 | MED | ADM | otro | habilitada | acreditado | CAMBIO_APLICADO; rol destino, r+1; revoca solo al objetivo | Pendiente |
| PW-R-14 | MED | ADMIN | otro | habilitada | acreditado | CAMBIO_APLICADO; rol destino, r+1; revoca solo al objetivo | Pendiente |
| PW-R-15 | ADM | MED | otro | habilitada | acreditado | CAMBIO_APLICADO; rol destino, r+1; revoca solo al objetivo | Pendiente |
| PW-R-16 | ADM | ADM | otro | habilitada | acreditado | SIN_CAMBIO; misma revisión y sesiones | Pendiente |
| PW-R-17 | ADMIN | PAC | propio | habilitada | acreditado | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |

## PW-A

Actor previo al vencimiento o revocación, si el registro objetivo emitió la referencia. NA cuando el registro objetivo no emitió una referencia reconocible. Mutación válida = cambiarRolUsuario de tercero a su propio rol actual, con revisión vigente y sin autoedición.

| Factor | Niveles |
| --- | --- |
| operacion | consulta, mutacion-valida |
| sesion | vigente, revocada, expirada, malformada, desconocida, ajena |
| actor | PAC, MED, ADM, ADMIN, NA |

Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión.

| ID | operacion | sesion | actor | Oráculo | Estado |
| --- | --- | --- | --- | --- | --- |
| PW-A-01 | consulta | vigente | PAC | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-02 | mutacion-valida | revocada | MED | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-03 | consulta | expirada | ADM | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-04 | consulta | malformada | NA | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-05 | consulta | revocada | ADMIN | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-06 | mutacion-valida | desconocida | NA | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-07 | consulta | ajena | NA | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-08 | mutacion-valida | vigente | ADM | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-09 | mutacion-valida | expirada | PAC | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-10 | consulta | vigente | MED | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-11 | mutacion-valida | vigente | ADMIN | SIN_CAMBIO; actividad renovada | Pendiente |
| PW-A-12 | consulta | revocada | PAC | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-13 | consulta | revocada | ADM | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-14 | consulta | expirada | MED | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-15 | consulta | expirada | ADMIN | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-16 | consulta | desconocida | NA | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-17 | mutacion-valida | malformada | NA | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |
| PW-A-18 | mutacion-valida | ajena | NA | ACCESO_DENEGADO; sin exposición ni escritura | Pendiente |

## PW-P

Incompatibles ausentes; los perfiles se inicializan con sus permisos elegibles. Los elegibles no editables se mantienen presentes, incluso los del perfil fijo. Solo 01C/01G pueden estar ausentes en PAC mediante operaciones públicas. Revisión otra = r+1 para poder construir todos los perfiles sin saltos artificiales. Los 26 permisos se enumeran aparte con una prueba dirigida.

| Factor | Niveles |
| --- | --- |
| operacion | conceder, retirar |
| rol | PAC, MED, ADM, ADMIN |
| permiso | 01C, 01G, 06, 12C, 18C, 17C |
| presencia | si, no |
| revision | vigente, otra |
| actor | ADMIN, PAC |

Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión.

| ID | operacion | rol | permiso | presencia | revision | actor | Oráculo | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| PW-P-01 | conceder | PAC | 01C | si | vigente | ADMIN | SIN_CAMBIO; misma revisión y sesiones | Pendiente |
| PW-P-02 | retirar | MED | 01G | no | otra | PAC | ACCESO_DENEGADO; estado intacto | Pendiente |
| PW-P-03 | conceder | ADM | 06 | no | vigente | PAC | ACCESO_DENEGADO; estado intacto | Pendiente |
| PW-P-04 | retirar | ADMIN | 18C | si | otra | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-05 | conceder | PAC | 12C | no | otra | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-06 | conceder | ADMIN | 17C | si | vigente | PAC | ACCESO_DENEGADO; estado intacto | Pendiente |
| PW-P-07 | retirar | MED | 06 | si | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-08 | retirar | ADM | 17C | no | otra | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-09 | conceder | PAC | 18C | no | vigente | PAC | ACCESO_DENEGADO; estado intacto | Pendiente |
| PW-P-10 | retirar | ADM | 12C | si | vigente | PAC | ACCESO_DENEGADO; estado intacto | Pendiente |
| PW-P-11 | retirar | ADMIN | 01C | no | otra | PAC | ACCESO_DENEGADO; estado intacto | Pendiente |
| PW-P-12 | conceder | PAC | 01G | si | vigente | ADMIN | SIN_CAMBIO; misma revisión y sesiones | Pendiente |
| PW-P-13 | retirar | PAC | 06 | no | otra | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-14 | conceder | MED | 01C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-15 | conceder | PAC | 17C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-16 | conceder | MED | 12C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-17 | conceder | MED | 18C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-18 | conceder | MED | 17C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-19 | conceder | ADM | 01C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-20 | conceder | ADM | 01G | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-21 | conceder | ADM | 18C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-22 | conceder | ADMIN | 01G | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-23 | conceder | ADMIN | 06 | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |
| PW-P-24 | conceder | ADMIN | 12C | no | vigente | ADMIN | CAMBIO_NO_PERMITIDO; estado intacto | Pendiente |

## PW-V

Administrador, objetivo editable y elegible, revisión actual 1. Para cada estado precargar la revisión mediante una operación legítima, en fixture fresco. MAX enviado es una revisión superior; el desbordamiento real es un caso interno separado.

| Factor | Niveles |
| --- | --- |
| operacion | rol, conceder, retirar |
| estado | efectivo, repetido |
| revision | -1, 0, 1, 2, MAX |

Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión.

| ID | operacion | estado | revision | Oráculo | Estado |
| --- | --- | --- | --- | --- | --- |
| PW-V-01 | rol | efectivo | -1 | ENTRADA_INVALIDA; estado intacto | Pendiente |
| PW-V-02 | conceder | repetido | 0 | SIN_CAMBIO; r=1, sin revocación, renueva actor | Pendiente |
| PW-V-03 | retirar | efectivo | 1 | CAMBIO_APLICADO; r=2 y revocación correspondiente | Pendiente |
| PW-V-04 | rol | repetido | 2 | SIN_CAMBIO; r=1, sin revocación, renueva actor | Pendiente |
| PW-V-05 | conceder | efectivo | MAX | CONFLICTO; r=1 y referencias conservadas | Pendiente |
| PW-V-06 | retirar | repetido | -1 | ENTRADA_INVALIDA; estado intacto | Pendiente |
| PW-V-07 | rol | efectivo | 0 | CONFLICTO; r=1 y referencias conservadas | Pendiente |
| PW-V-08 | rol | repetido | 1 | SIN_CAMBIO; r=1, sin revocación, renueva actor | Pendiente |
| PW-V-09 | rol | repetido | MAX | SIN_CAMBIO; r=1, sin revocación, renueva actor | Pendiente |
| PW-V-10 | conceder | efectivo | 2 | CONFLICTO; r=1 y referencias conservadas | Pendiente |
| PW-V-11 | conceder | efectivo | -1 | ENTRADA_INVALIDA; estado intacto | Pendiente |
| PW-V-12 | conceder | efectivo | 1 | CAMBIO_APLICADO; r=2 y revocación correspondiente | Pendiente |
| PW-V-13 | retirar | efectivo | 0 | CONFLICTO; r=1 y referencias conservadas | Pendiente |
| PW-V-14 | retirar | efectivo | 2 | CONFLICTO; r=1 y referencias conservadas | Pendiente |
| PW-V-15 | retirar | efectivo | MAX | CONFLICTO; r=1 y referencias conservadas | Pendiente |

## PW-C

Q consulta sin ID; F confirma, S solicita cambio, X cancela. Estado P programada, C confirmada, R realizada, X cancelada, K cambio solicitado. Objetivo ausente o NA carece de estado. Solo S recibe motivo. Para revocada, preparar los permisos deseados antes de abrir y cerrar la referencia, sin alterar los permisos.

| Factor | Niveles |
| --- | --- |
| operacion | Q, F, S, X |
| consulta | no, si |
| gestion | no, si |
| referencia | vigente, revocada |
| objetivo | NA, propia, ajena, ausente |
| estado | NA, P, C, R, X, K |
| motivo | NA, valido, invalido |

Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión.

| ID | operacion | consulta | gestion | referencia | objetivo | estado | motivo | Oráculo | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| PW-C-01 | Q | no | no | vigente | NA | NA | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-02 | S | si | si | revocada | propia | P | valido | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-03 | F | no | si | revocada | ajena | C | NA | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-04 | S | si | no | vigente | ajena | R | invalido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-05 | X | no | no | vigente | propia | X | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-06 | S | no | si | revocada | ausente | NA | invalido | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-07 | F | si | no | vigente | propia | K | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-08 | S | no | no | revocada | ajena | K | valido | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-09 | X | si | si | vigente | ausente | NA | NA | false neutro; dominio intacto | Pendiente |
| PW-C-10 | S | si | no | vigente | propia | C | valido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-11 | X | no | no | vigente | ajena | P | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-12 | X | no | si | revocada | propia | R | NA | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-13 | Q | si | si | revocada | NA | NA | NA | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-14 | S | si | si | revocada | propia | X | invalido | SESION_INVALIDA; dominio intacto | Pendiente |
| PW-C-15 | F | no | no | vigente | ausente | NA | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-16 | F | no | no | vigente | ajena | X | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-17 | S | no | no | vigente | ausente | NA | valido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-18 | S | no | si | vigente | propia | K | invalido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-19 | F | no | no | vigente | propia | P | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-20 | F | no | no | vigente | propia | R | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-21 | S | no | no | vigente | propia | P | invalido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-22 | S | no | no | vigente | propia | C | invalido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-23 | S | no | no | vigente | propia | R | valido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-24 | S | no | no | vigente | propia | X | valido | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-25 | X | no | no | vigente | propia | C | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |
| PW-C-26 | X | no | no | vigente | propia | K | NA | ACCESO_DENEGADO; sesión vigente, dominio intacto | Pendiente |

## PW-S

Resultados inyectados al contrato, no al EDT. En refresco la escritura ya devolvió true. En trabajador reemplazado la sesión nueva ya lanzó su consulta; en sesión anterior se ha iniciado sesión con otro objeto y aún no hay trabajador nuevo. La mutación ok incluye refresco exitoso cuando la etapa seleccionada es mutacion.

| Factor | Niveles |
| --- | --- |
| etapa | consulta, mutacion, refresco-tras-exito |
| respuesta | ok, sesion-invalida, acceso-denegado, tecnico |
| contexto | vigente, misma-inactiva, misma-reentrada, sesion-anterior, trabajador-reemplazado |

Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión.

| ID | etapa | respuesta | contexto | Oráculo | Estado |
| --- | --- | --- | --- | --- | --- |
| PW-S-01 | consulta | ok | vigente | aplica listado de la sesión | Pendiente |
| PW-S-02 | mutacion | sesion-invalida | misma-inactiva | sin efecto visual del trabajador obsoleto; vista limpia | Pendiente |
| PW-S-03 | refresco-tras-exito | acceso-denegado | misma-reentrada | sin efecto visual del trabajador obsoleto; consulta fresca, sin reintentar escritura | Pendiente |
| PW-S-04 | consulta | tecnico | sesion-anterior | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-05 | consulta | sesion-invalida | trabajador-reemplazado | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-06 | consulta | acceso-denegado | misma-inactiva | sin efecto visual del trabajador obsoleto; vista limpia | Pendiente |
| PW-S-07 | mutacion | ok | misma-reentrada | sin efecto visual del trabajador obsoleto; consulta fresca, sin reintentar escritura | Pendiente |
| PW-S-08 | mutacion | acceso-denegado | vigente | bloquea gestión, conserva sesión y lectura | Pendiente |
| PW-S-09 | mutacion | tecnico | trabajador-reemplazado | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-10 | refresco-tras-exito | ok | misma-inactiva | sin efecto visual del trabajador obsoleto; vista limpia | Pendiente |
| PW-S-11 | refresco-tras-exito | sesion-invalida | vigente | conserva confirmación; cierra solo contexto vigente; ninguna repetición | Pendiente |
| PW-S-12 | consulta | sesion-invalida | misma-reentrada | sin efecto visual del trabajador obsoleto; consulta fresca, sin reintentar escritura | Pendiente |
| PW-S-13 | mutacion | ok | sesion-anterior | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-14 | refresco-tras-exito | ok | trabajador-reemplazado | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-15 | refresco-tras-exito | sesion-invalida | sesion-anterior | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-16 | refresco-tras-exito | tecnico | vigente | conserva confirmación; aviso técnico; sesión intacta, ninguna repetición | Pendiente |
| PW-S-17 | consulta | acceso-denegado | sesion-anterior | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-18 | consulta | acceso-denegado | trabajador-reemplazado | descarta efectos del trabajador anterior; sesión nueva intacta | Pendiente |
| PW-S-19 | consulta | tecnico | misma-inactiva | sin efecto visual del trabajador obsoleto; vista limpia | Pendiente |
| PW-S-20 | consulta | tecnico | misma-reentrada | sin efecto visual del trabajador obsoleto; consulta fresca, sin reintentar escritura | Pendiente |

## Montaje previsto por familia

Cada fila de los CSV es una variante de diseño, con fixture nuevo, oráculo y estado propios. Su RF, flujo, reglas, hallazgo, operación y clase JUnit prevista se encuentran en [trazabilidad-cu18.tsv](trazabilidad-cu18.tsv). Los casos dirigidos complementan estas matrices.

| Familia | Preparar y ejecutar cada fila | Observación posterior |
|---|---|---|
| PW-A | Construir referencia en el registro propio según el rol previo o usar el origen externo indicado por NA. Revocar por cierre o adelantar el reloj en T0 antes de invocar. La consulta elegida es consultarUsuarios; la mutación válida repite rol de un tercero habilitado. | Código o resultado y observador independiente para detectar exposición o efectos. Para SIN_CAMBIO, usar un reloj controlado si se acredita actividad. |
| PW-R | Aprovisionar objetivo y testigo con UUID de R-01 a R-16 y los requisitos de origen. Habilitar o retirar solo el requisito de destino según la fila. Si actor=propio, el administrador autenticado es el objetivo. Llamar cambiarRolUsuario con r=0. | Rol y revisión final, testigos del mismo y distinto rol y dominio intacto. A-01 es una revisión Swing y no se confunde con la cuenta sintética A01. |
| PW-P | Usar los 6 permisos representantes de las particiones 01C=C, 01G=G, 06=CU06_SOLICITAR_PRUEBAS, 12C=CU12_CONSULTAR_PACIENTES, 18C=CU18_CONSULTAR, 17C=CU17_CONSULTAR_PARAMETROS. Preparar presencia efectiva mediante CU18, y para un permiso bloqueado usar su semilla como figura en factores.json. | Comparar código, revisión, conjunto y referencias previas. P-01 cubre la población de 22 permisos bloqueados. |
| PW-V | Para obtener r=1, puede cambiarse el otro permiso editable del perfil si se quiere conservar presente el permiso objetivo. Para ausente, retirarlo como paso previo. En cambio de rol preparar r=1 mediante transición legítima. Enviar el valor de revisión de la fila. | Probar estado real tras llamada y no confundir petición MAX con estado interno MAX de V-03. |
| PW-C | Usar D0. Antes de abrir referencia, preparar C/G a través de CU18. Sembrar únicamente los objetos y estados de la fila. Motivo inválido representativo = un blanco; los demás inválidos se prueban en C-04. Revocar con cerrarSesion después de montar el perfil de la fila. | Códigos, listado, resultado booleano y estado clínico. Esperado por operación, sin campos ficticios de cita en Q. |
| PW-S | Emplear montaje Swing del segundo catálogo. Coordinar con barreras el orden de respuesta y la identidad de sesión. En caso de trabajador reemplazado, lanzar consulta de sesión nueva antes de soltar a la anterior. | Verificar filas, botones, cierre, recuento de escrituras y semántica del aviso que corresponda. Los escenarios dirigidos SW ganan en precisión temporal. |

Quedan pendientes las pruebas de cada nivel y par en JUnit, con identificador de fila y evidencia Surefire. El porcentaje de diseño no mide código cubierto.

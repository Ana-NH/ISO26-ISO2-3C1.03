# CU01 · Consultar y gestionar citas programadas · Servidor

**RF01 · Paciente.** Reconstrucción retrospectiva a partir de requisitos, contratos, código y pruebas. Pendiente de revisión y aprobación de la responsable del CU.

[Análisis BCE y secuencias AS1–AS4](CU01-analisis-servidor.puml) · [Diseño original, secuencias y estados](CU01-diseno-servidor.puml) · [Cliente](CU01-diseno-cliente.md)

## Acceso y consulta

El paciente abre sesión mediante `GestionSesiones.abrirSesion(String dni, String contrasena)`. Un resultado vacío impide el acceso. La referencia de sesión permite vincular el contrato y cerrar la sesión mediante `cerrarSesion(String referencia)`. [D-0014](../../DECISIONS.md) continúa como propuesta pendiente de ratificación.

En AS1–AS2, la frontera corresponde a `CitasPacienteAdaptador`. `IdentidadPaciente.identidadActual()` aporta el principal con DNI y rol. El control corresponde a `GestionCitasPacienteService` y `OperacionesCitas`. El estado de la cita reside en el dominio del servidor y se consulta mediante `RepositorioCitas`. El cliente nunca determina el DNI del titular en las operaciones de citas.

En la ampliación posterior de CU18, [CitasPacienteProtegida](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/CitasPacienteProtegida.java) comprueba por petición las [rutas protegidas](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/RutaProtegida.java). Se exige PACIENTE y CU01_CONSULTAR_CITAS. Las escrituras requieren además CU01_GESTIONAR_CITAS. Una sesión inválida, expirada o revocada produce SESION_INVALIDA. La insuficiencia de autorización produce ACCESO_DENEGADO.

## Contrato y efectos

| Operación de [CitasPaciente](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/CitasPaciente.java) | Condición y resultado | Modelo |
| --- | --- | --- |
| `consultarCitas()` | Devuelve `List<CitaPacienteDto>` del titular, posiblemente vacía. | AS2 |
| `confirmarCita(String idCita)` | PROGRAMADA pasa a CONFIRMADA. | AS3 |
| `solicitarCambioCita(String idCita, String motivo)` | PROGRAMADA o CONFIRMADA pasa a CAMBIO_SOLICITADO y conserva el motivo. La solicitud no asigna otra fecha. | AS3 |
| `cancelarCita(String idCita)` | Desde cualquiera de esos tres estados pasa a CANCELADA y borra el motivo. Si hay vínculos de CU13, la solicitud vuelve a PENDIENTE_CITACION y el hueco a DISPONIBLE. | AS4 |

Las escrituras devuelven `true` al aplicarse. Una cita inexistente, ajena o en estado incompatible devuelve `false` sin modificación. CANCELADA y REALIZADA son terminales para CU01. El [servicio](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/GestionCitasPacienteService.java) rechaza con `IllegalArgumentException` el DNI, identificador o motivo requerido nulo o en blanco.

## Trazabilidad

El [catálogo de servidor](../pruebas/CU01-casos-prueba.md) cubre el adaptador y la titularidad en AS2, validaciones y transiciones en AS3–AS4. Véanse `CitasPacienteAdaptadorTest`, `GestionCitasPacienteServiceTest`, `ConcurrenciaCitasPacienteTest` y `GestionCitasPacienteIntegracionTest`. La [regresión CU18](../pruebas/CU18-casos-prueba-regresion-cliente-CU01.md) complementa el diseño original de la iteración 2.

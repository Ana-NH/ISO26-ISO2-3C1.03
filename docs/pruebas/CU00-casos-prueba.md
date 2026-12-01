# Diseno de pruebas - CU00 Autenticacion SSO

## Objetivo

Verificar el servicio real AutenticacionSSOService,
aislando la dependencia externa ProveedorSSO.

## Tecnicas empleadas

- Clases de equivalencia.
- Each-use.
- Pairwise.
- Conjetura de errores.
- Cobertura de lineas y ramas.

## Matriz de combinaciones

E = IllegalArgumentException.
R = Rol PACIENTE.

| DNI / Contrasena | Nula | Vacia | Espacios | No vacia |
|---|---|---|---|---|
| Nulo | CP-01: E | CP-02: E | CP-03: E | CP-04: E |
| Vacio | CP-05: E | CP-06: E | CP-07: E | CP-08: E |
| Espacios | CP-09: E | CP-10: E | CP-11: E | CP-12: E |
| No vacio | CP-13: E | CP-14: E | CP-15: E | CP-16: R |

## Each-use

CP-01, CP-06, CP-11 y CP-16.

## Pairwise

CP-01 a CP-16.

Se cubren las 16 combinaciones de las clases
de equivalencia de los dos parametros.

## Casos adicionales

| ID | Escenario | Resultado esperado |
|---|---|---|
| CP-17 | Medico | MEDICO |
| CP-18 | Administrativo | ADMINISTRATIVO |
| CP-19 | Administrador | ADMINISTRADOR |
| CP-20 | DNI inexistente | null |
| CP-21 | Contrasena incorrecta | null |
| CP-22 | Credenciales no coincidentes | null |
| CP-23 | Contrasena con espacio final | null |
| CP-24 | DNI con espacio inicial | null |
| CP-25 | DNI de longitud 8 no registrado | null |
| CP-26 | DNI de longitud 10 no registrado | null |
| CP-27 | Proveedor nulo | NullPointerException |
| CP-28 | Entrada invalida | No se invoca al proveedor |
| CP-29 | Entradas no vacias | Delegacion sin modificaciones |

CP-28 se comprueba conjuntamente con las 15
combinaciones invalidas de la matriz.

## Dependencia externa

ProveedorSSOMock simula exclusivamente las respuestas
del SSO corporativo.

La clase bajo prueba es AutenticacionSSOService.

## Decision arquitectonica

D-0012.

## Trazabilidad entre casos de prueba y tests JUnit

| Casos | Test |
|---|---|
| CP-01 a CP-15 | rechazaEntradasInvalidasSinDelegar |
| CP-16 a CP-19 | autenticaCadaRol |
| CP-20 a CP-26 | devuelveNullParaCredencialesIncorrectas |
| CP-27 | rechazaProveedorNulo |
| CP-28 | rechazaEntradasInvalidasSinDelegar |
| CP-29 | delegaEntradasSinModificarlas |

## Validación de las técnicas de prueba

- Each-use: CP-01, CP-06, CP-11 y CP-16.
- Pairwise: CP-01 a CP-16.
- Se conservan los 19 escenarios del test anterior.
- Los 29 casos documentados se cubren mediante
  28 ejecuciones de pruebas.
- CP-28 se verifica conjuntamente con las
  combinaciones de entradas inválidas.

## Observaciones

La documentación de pruebas se completó después
de la implementación inicial de los tests.

Se ha revisado posteriormente la correspondencia
entre los casos documentados y los tests JUnit.
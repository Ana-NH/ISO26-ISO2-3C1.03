# CU00 · Análisis y diseño del servidor de autenticación SSO

> **Reconstrucción retrospectiva pendiente de revisión y aprobación humana.** Referencia de código [a4301d4](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/a4301d450dbaf66deb1c3ad7ae290849b9aa325b). El diagrama de clases procede de [b672cc6](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/b672cc6). Su actualización, el análisis y las secuencias documentan el comportamiento observado. No acreditan diseño previo ni una nueva ejecución de pruebas.

[Análisis BCE y secuencias AS1–AS3](CU00-analisis-servidor.puml) · [Diseño DS1–DS3](CU00-diseno-servidor.puml) · [Cliente](CU00-diseno-cliente.md) · [Catálogo](../pruebas/CU00-casos-prueba.md)

## 1. Objetivo y alcance

[RF00](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Requisitos-y-casos-de-uso) permite iniciar sesión a todos los perfiles. El servicio responde a la [petición original #7](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/7) comprobando las credenciales mediante una abstracción del SSO corporativo. El paciente, médico, administrativo o administrador inicia la interacción desde el cliente. El proveedor es el actor externo de apoyo. D-003 acuerda su simulación y D-0012 separa servicio real y doble de prueba. Véase [DECISIONS.md](../../DECISIONS.md).

**Precondición técnica.** El consumidor dispone del contrato y el servicio ha recibido un proveedor no nulo. La validez de los campos se comprueba dentro del caso de uso. La construcción sin proveedor falla antes de atender solicitudes.

**Postcondición.** En caso de éxito se devuelve exactamente un rol. El rechazo normal devuelve `null`. Las entradas inválidas y los fallos de ejecución tienen canales distintos del rechazo. Esta operación no crea una sesión de servidor, no persiste credenciales ni concede permisos específicos de CU18.

## 2. Flujo y reglas

1. El cliente llama a `AutenticacionSSO.autenticar(String dni, String contrasena)`.
2. El servicio rechaza si cualquiera de las cadenas es nula, vacía o cumple `isBlank()`. Lanza `IllegalArgumentException` sin invocar al proveedor.
3. Para dos valores presentes delega una vez en `ProveedorSSO.autenticar`. No recorta espacios, normaliza caracteres ni impone una longitud de DNI. Un dato con espacios periféricos sigue llegando sin cambios.
4. Si el proveedor reconoce el par devuelve PACIENTE, MEDICO, ADMINISTRATIVO o ADMINISTRADOR. El servicio transmite el resultado al cliente, que decide la navegación.

**Alternativas.** Un DNI desconocido, una contraseña incorrecta o una combinación no coincidente producen `null` en el doble usado. Si la implementación del proveedor lanza una excepción de ejecución, el servicio la propaga. AS3 y DS3 representan esa posibilidad por inspección del código. El catálogo del servidor no identifica un ensayo específico de caída del proveedor. CPC22 del cliente simula un error en la interfaz de autenticación.

## 3. Del análisis BCE al diseño

| Elemento de AS1 | Responsabilidad conceptual | Realización en DS1 |
|---|---|---|
| Acceso al sistema · boundary | Recibir credenciales y devolver un resultado al consumidor | [AutenticacionSSO](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/AutenticacionSSO.java) del módulo contratos |
| Validación de acceso · control | Comprobar presencia y delegar la identidad | [AutenticacionSSOService](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/AutenticacionSSOService.java) implementa la interfaz |
| Enlace con SSO · boundary | Aislar el proveedor externo | [ProveedorSSO](../../servidor/src/main/java/es/uclm/esi/iso2/integracion/ProveedorSSO.java) inyectado por constructor |
| Rol reconocido · entity | Valor de perfil devuelto cuando hay coincidencia | [Rol](../../contratos/src/main/java/es/uclm/esi/iso2/contratos/Rol.java), enumerado compartido sin identidad persistente |
| SSO corporativo · actor secundario | Resolver el par de credenciales | [ProveedorSSOMock](../../servidor/src/mock/java/es/uclm/esi/iso2/integracion/ProveedorSSOMock.java) en fuentes auxiliares de prueba |

Cada servicio conserva una referencia obligatoria a un proveedor. El proveedor puede ser compartido y no depende del ciclo de vida del servicio. La multiplicidad del resultado es cero o un rol. La interfaz compartida y la interfaz del proveedor tienen la misma firma, pero el consumidor solo depende de la primera.

La [refactorización #60](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/60) quedó incorporada en [#62](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/62). DS1 conserva las clases y relaciones del modelo histórico y corrige la ubicación actual de Rol y AutenticacionSSO en contratos y el delimitador final. [CU01](CU01-diseno-servidor.puml) amplía el acceso mediante GestionSesiones. D-0014 figura como propuesta pendiente de ratificación. [CU18](CU18-diseno-servidor.puml) administra roles y permisos. Ni la revocación ni la autorización por operación forman parte de RF00.

## 4. Trazabilidad de las comprobaciones

| Escenario | Modelo | Catálogo y comprobación |
|---|---|---|
| Datos ausentes | AS2, DS2 | CP-01–15 y CP-28, rechazo sin delegación |
| Cuatro perfiles reconocidos | AS2, DS2 | CP-16–19, correspondencia entre credenciales y rol |
| Rechazo normal y valores frontera | AS2, DS2 | CP-20–26, resultado nulo con los datos del proveedor simulado |
| Inyección y delegación | DS1, DS2 | CP-27, NullPointerException al construir sin proveedor. CP-29, preservación de entradas |
| Fallo técnico | AS3, DS3 | Propagación deducida. Ver [CPC21 y CPC22](../pruebas/CU00-casos-prueba-cliente.md) para el tratamiento en cliente |

[AutenticacionSSOServiceTest](../../servidor/src/test/java/es/uclm/esi/iso2/servicio/AutenticacionSSOServiceTest.java) incluye pruebas parametrizadas, proveedor nulo y control de delegación. [AutenticacionCu00IntegracionTest](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu00/AutenticacionCu00IntegracionTest.java) comprueba el recorrido con cliente y servicio en una JVM. La [demo](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu00/DemoAplicacionCliente.java) inyecta el doble en el servicio y pasa este al cliente. No se acredita un protocolo de red, alta disponibilidad ni conexión con el SSO hospitalario.

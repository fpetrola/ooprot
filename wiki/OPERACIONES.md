# Catálogo de operaciones del OOP Protocol

Detalle de cada operación del servidor MCP. Resumen en [mcp2.md](mcp2.md); decisiones en [DECISIONS.md](DECISIONS.md); evasiones en [EVASIONS.md](EVASIONS.md).

Este documento se escribió en la Fase 0 a partir de `mcp2.md` (**reconstruido**: el `OPERACIONES.md` original no está en el repositorio, pregunta abierta P-2). Cada fase que implementa una operación completa su sección y actualiza la columna "Disponible desde".

## Índice

| Operación | Familia | Disponible desde |
|---|---|---|
| [describeModel](#describemodel) | consulta | Fase 0 (mínima: `classes: []`); completa desde la Fase 2 |
| [readSource](#readsource) | consulta | Fase 2 |
| [smells](#smells) | consulta | Fase 2 (métricas); hallazgos de las reglas base desde la Fase 3; de diseño desde la Fase 4 |
| [defineConcept](#defineconcept) | modelado | Fase 4 |
| [defineValueObject](#definevalueobject) | modelado | Fase 4 |
| [addCollaborator](#addcollaborator) | modelado | Fase 4 |
| [defineMessage](#definemessage) | comportamiento | Fase 4 |
| [redefineMessage](#redefinemessage) | comportamiento | Versión 2, tramo 12a (D-156 a D-158) |
| [exposeForBoundary](#exposeforboundary) | frontera | Fase 10 (opcional); no está en esta versión (D-151, pendiente del usuario) |
| [defineRole](#definerole) | polimorfismo | Fase 9a |
| [addImplementor](#addimplementor) | polimorfismo | Fase 9a |
| [generalizeCollaborator](#generalizecollaborator) | refactoring | Fase 9a |
| [removeMethod](#removemethod) | refactoring | Fase 9a |
| [removeClass](#removeclass) | refactoring | Versión 2, tramo 12b (D-166) |
| [moveMethod](#movemethod) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [extractClass](#extractclass) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [replaceConditionalWithPolymorphism](#replaceconditionalwithpolymorphism) | refactoring | Fase 9b (hacia un rol existente) |
| [replacePrimitiveWithObject](#replaceprimitivewithobject) | refactoring | D-153 (campo de texto) |
| [replaceTypeCodeWithState](#replacetypecodewithstate) | refactoring | Fase 9b |
| [parameterizeClasses](#parameterizeclasses) | refactoring | Versión 2, tramo 12f (D-168) |
| [validateSession](#validatesession) | control | Fase 5 |
| [escalate](#escalate) | control | Fase 5 |
| [requestApproval](#requestapproval) | control | Fase 10 (opcional); no está en esta versión |

---

## 1. Convenciones

- Cada operación es una herramienta MCP con el mismo nombre. Los argumentos son un objeto JSON; su esquema se publica en `tools/list`.
- El SDK no valida los argumentos (D-012): los valida el pipeline y, si son inválidos, responde `rejected` con `INVALID_INPUT`.
- Un `tools/call` sin `arguments` equivale a `arguments: {}`.
- Un `tools/call` de una herramienta que no existe no llega al protocolo: el SDK responde un error JSON-RPC `-32602` (`"Unknown tool: invalid_tool_name"`, con el nombre en `data`) (D-019).
- Por stdio, cada mensaje es una línea JSON-RPC. Las líneas vacías, las que no son mensajes JSON-RPC y las de más de 4 MiB se descartan (se registran en stderr) y la sesión sigue (D-017, D-023).
- Los nombres de clase en los argumentos son **simples** (`Carrito`): un identificador Java que empieza con mayúscula, sin paquete ni caracteres de control; el paquete lo pone el servidor (D-024). Las respuestas usan el nombre calificado.
- Los cuerpos de método son strings con **solo las sentencias** del cuerpo. Se parsean con JavaParser exigiendo consumo total del texto (un cuerpo que cierra la llave y abre otro método no parsea).
- Ningún fragmento (cuerpo, tipo, selector, nombre) puede contener escapes Unicode (`\uXXXX`): `INVALID_INPUT` con subcódigo `UNICODE_ESCAPE` (D-030, E-025). Los tipos no admiten anotaciones, `void` ni `var` (una operación que acepte `void` como tipo de retorno lo pide aparte).
- Toda escritura recorre el pipeline *guarda → parseo → precondición → transformación AST → reglas y métricas → javac en memoria → escritura atómica + bitácora*. Si algo falla, no se escribe nada.
- Las escrituras se procesan de a una (D-007). Las consultas no escriben ni agregan entradas a la bitácora.
- Los argumentos de una escritura se validan contra el esquema publicado: faltan obligatorios, sobran argumentos no declarados o un valor no es del tipo declarado → `rejected` con `INVALID_INPUT` y una violación por problema (D-028).
- Cada escritura, aplicada, rechazada o con error interno, agrega una línea a `.oop-protocol/audit.jsonl` (ver §2, "Bitácora").
- Ejemplos con el dominio TusLibros, paquete `com.empresa.proyecto.domain`.

## 2. Formas de respuesta

Cada respuesta viaja como texto JSON (`content[0].text`) y como `structuredContent` (D-018).

### `ok`

Respuesta de una consulta o de un `validateSession` que pasa. `isError: false`. Un `validateSession` que cierra puede traer `signals[]`, con la misma forma que en `applied`.

```json
{ "op": "describeModel", "status": "ok", "classes": [] }
```

### `applied`

La escritura se aplicó. `isError: false`.

- `files[]`: archivos escritos, relativos al workspace.
- `metrics.before` / `metrics.after`: por clase calificada **tocada por la escritura**, `tcc`, `woc`, `wmc`, `atfd` (definiciones en [D-036](DECISIONS.md#d-036--definición-reproducible-de-las-métricas); `null` = no aplica). Una clase nueva solo aparece en `after`; una borrada, solo en `before` (D-042). Si una clase de la foto de partida no se puede medir (el analizador no resuelve una expresión), sus cuatro métricas van en `null` y se agrega `unmeasurable` con la expresión y la línea; eso nunca rechaza la escritura.
- `timings`: milisegundos por etapa del pipeline: `guard`, `parse`, `precondition`, `transform`, `rules`, `compile`, `commit`.
- `session`: el estado de la sesión después de la escritura, `{"open": true, "pending": N}` (cuántas clases tocadas faltan validar con `validateSession`; con la sesión desconocida, además `"known": false`, D-085, D-086).
- `signals[]` (opcional, solo si hay): violaciones de severidad `warning` o `human_review` que no bloquearon, con la misma forma que los elementos de `violations[]` de un rechazo (`rule`, `subcode`, `severity`, `evidence`, `reason`, `required`, `not_valid`). Hoy: `ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS`, `ANTI_FRAGMENTATION/STATELESS_COORDINATOR` y `GOD_CLASS/WITHOUT_FOREIGN_DATA` (D-071 a D-073, provisorias).

### `rejected`

No se escribió nada. `isError: true` (D-009).

- `rule`, `evidence[]`, `reason`, `required`, `not_valid[]`: los de la violación principal (la primera de severidad `error` en el orden del pipeline).
- Las reglas (Fase 3, D-047) se evalúan sobre la foto resultante, en las clases que toca la escritura y en las que las mencionan; tocar una clase que ya viola obliga a dejarla bien (la violación anterior lleva la propiedad `preexisting: true`, en su elemento de `violations[]` y, si es la principal, en la respuesta; y `required` ofrece `escalate` si no se puede saldar con el protocolo, D-074, D-083), y de las que solo la mencionan cuenta lo que la escritura introduce (D-068). Si una regla no puede resolver un símbolo, el veredicto espera a javac: `COMPILE_FAILED` si no compila; si compila, las violaciones encontradas más `UNRESOLVED_TYPE/ANALYZER_LIMIT`.
- `violations[]`: todas las violaciones, cada una con los mismos campos más `subcode` y `severity`.

```json
{ "op": "defineMessage", "status": "rejected", "rule": "FEATURE_ENVY",
  "evidence": [ {"class": "Cajero", "method": "total", "LAA": 0.0, "ATFD": 4} ],
  "reason": "El método usa 4 datos de 'Carrito' y ninguno propio.",
  "required": "moveMethod(Cajero, total, Carrito) o defineMessage(Carrito, 'total', ...)",
  "not_valid": ["pasar los datos como parámetros sueltos o como Map/DTO", "crear otra clase sin estado"],
  "violations": [ ... ] }
```

### `error`

Falla interna del servidor (una excepción inesperada). No es un rechazo del protocolo y **no escribe nada**. `isError: true` (D-009).

```json
{ "op": "defineConcept", "status": "error", "rule": "INTERNAL_ERROR",
  "reason": "Falla interna del servidor; no se escribió nada. El detalle quedó en el log del servidor y en la bitácora con opId 3c2f41ce-....",
  "opId": "3c2f41ce-..." }
```

El mensaje de la excepción no viaja al cliente (puede tener rutas del host): queda en stderr y en el campo `detail` de la bitácora (D-031).

### Bitácora

`.oop-protocol/audit.jsonl`, una línea JSON por escritura y por operación de control (D-026, D-082):

```json
{ "opId": "3c2f41ce-...", "at": "2026-12-12T10:15:30Z", "op": "defineConcept",
  "args": { "name": "Catalogo", "...": "..." }, "status": "applied", "rule": null,
  "files": ["src/main/java/com/empresa/proyecto/domain/Catalogo.java"],
  "metrics": { "before": {}, "after": { "com.empresa.proyecto.domain.Catalogo": { "tcc": null, "woc": 1.0, "wmc": 2, "atfd": 0 } } },
  "timings": { "guard": 0, "parse": 4, "precondition": 24, "transform": 26, "rules": 3, "compile": 119 } }
```

- `opId` identifica la **ejecución** (UUID), no la operación; `op` es el nombre de la operación (D-022).
- `status` es `applied`, `ok` (un `validateSession` que cerró), `rejected` o `error`; `rule` es la regla principal del rechazo (o `INTERNAL_ERROR`), nula si no hubo rechazo.
- `metrics` (solo con `status: "applied"`): las mismas métricas antes/después que la respuesta.
- `signals` (solo si hubo): las violaciones que no bloquearon, como en la respuesta (D-082).
- `touched` y `scope` (solo en un `validateSession` que cerró; `scope: "domain"` si validó todo el dominio) y `file` (solo en `escalate`): como en la respuesta.
- La línea no guarda `session`: se deduce de la propia bitácora.
- `validateSession`, `escalate` y los refactorings no disponibles también escriben su línea (también si rechazan); sus `timings` tienen una sola entrada, `control`.
- La sesión (las clases tocadas desde el último `validateSession` exitoso) se reconstruye leyendo esta bitácora al arrancar; no tiene archivo propio (D-078).
- `detail` (solo con `status: "error"`): clase y mensaje de la excepción.
- Las consultas no escriben en la bitácora, ni cuando responden ni cuando rechazan (D-039).
- La línea de una escritura aplicada es el último paso del commit atómico: si no se puede escribir, la escritura se deshace y la respuesta es `INTERNAL_ERROR`. Sus `timings` no incluyen `commit`.

### Reglas de sistema

No son de diseño: `INVALID_INPUT`, `PRECONDITION_FAILED` (con `subcode`), `COMPILE_FAILED` (el `reason` trae el primer error de javac, `Clase (línea N): mensaje`, sin rutas del host; todos van en `evidence`, D-092), `NOT_AVAILABLE_IN_PHASE`, `UNRESOLVED_TYPE` (un símbolo que el servidor no puede resolver al medir o al aplicar reglas; falla cerrado, D-002. En una escritura, si javac tampoco compila el resultado la respuesta es `COMPILE_FAILED`; si javac compila, es `UNRESOLVED_TYPE` con subcódigo `ANALYZER_LIMIT`: el código es válido, el límite es del analizador, y `required` sugiere reescribir la expresión o `escalate`, D-042), `INTERNAL_ERROR` (este último con `status: "error"`; nunca escribe). Con la Fase 11: `CONFIG_TAMPERED`, `AUDIT_TAMPERED`, `EXTERNAL_WRITE_DETECTED`.

---

## 3. Consultas

Las tres consultas son de solo lectura: leen una foto del dominio tomada en el momento del pedido (nunca un commit a medias, D-037), no escriben nada y no dejan línea en la bitácora. Validan sus argumentos como las escrituras (D-028, D-039): un argumento no declarado, de otro tipo o con escapes Unicode es `INVALID_INPUT`, y la evidencia nombra el argumento (`{"argument": "class", "value": "..."}`).

### describeModel

Lista los conceptos del dominio, sus responsabilidades, colaboradores y mensajes (D-038).

- **Entrada**: `package` — string — opcional — nombre calificado del paquete de dominio o de un subpaquete; limita la lista a las clases de **ese** paquete (sin subpaquetes).
- **Salida**: `ok` con `classes[]`, una por archivo del dominio, en orden de ruta:
  - `class` (nombre calificado), `name`, `package`;
  - `kind`: `CLASS`, `INTERFACE`, `ENUM` o `RECORD`;
  - `stereotype`: `CONCEPT`, `VALUE_OBJECT` (record, enum, o clase con campos de instancia todos `final` y `equals`) o `ROLE` (interfaz);
  - `responsibility`: primera oración del Javadoc de la clase (`""` si no tiene);
  - `extends`, `implements`: listas de tipos tal como se escriben;
  - `collaborators[{name, type}]`: campos de instancia y componentes de record;
  - `messages[{selector, arity, params, returns, static}]`: métodos públicos (en una interfaz, los no privados), en orden de declaración; en un record, antes, sus accesores implícitos (componentes sin accesor explícito).
  - y `session`: `{"open": ..., "pending": N}`, cuántas clases tocadas faltan validar con `validateSession` (D-086).
- **Rechazos típicos**: `INVALID_INPUT` (paquete mal formado o fuera del dominio, argumento no declarado).

Solicitud: `{}`

```json
{ "op": "describeModel", "status": "ok", "classes": [
    { "class": "com.empresa.proyecto.domain.Cajero", "name": "Cajero", "package": "com.empresa.proyecto.domain",
      "kind": "CLASS", "stereotype": "CONCEPT", "responsibility": "Cobra el total de un carrito con un medio de pago.",
      "extends": [], "implements": [], "collaborators": [{ "name": "cobrado", "type": "Dinero" }],
      "messages": [{ "selector": "cobrar", "arity": 2, "params": ["Carrito", "MedioDePago"], "returns": "Dinero", "static": false }] },
    ... ] }
```

### readSource

Devuelve el código de una clase del dominio.

- **Entrada**: `class` — string — obligatorio — nombre simple de una clase del paquete de dominio (no una ruta ni un nombre calificado).
- **Salida**: `ok` con `class` (nombre calificado) y `source` (el texto del archivo tal como está en disco).
- **Rechazos típicos**: `INVALID_INPUT` (clase inexistente o fuera del dominio, nombre que no es un identificador simple, falta `class`, argumento no declarado).

Solicitud: `{ "class": "SesionDeCarrito" }` → `{ "op": "readSource", "status": "ok", "class": "com.empresa.proyecto.domain.SesionDeCarrito", "source": "package com.empresa.proyecto.domain;\n..." }`

### smells

Lista los problemas de una clase y el refactoring que resuelve cada uno, con las métricas que los sustentan (D-041).

- **Entrada**: `class` — string — obligatorio — nombre simple de una clase del paquete de dominio.
- **Salida**: `ok` con:
  - `class`: nombre calificado;
  - `smells[]`: un hallazgo por regla activa que detecta algo: `smell` (la regla), `subcode`, `member` (`selector/aridad`, o `""` si es la clase), `evidence[]`, `reason`, `suggestion{refactoring, target, hint}`. Desde la Fase 3, los de las reglas base del perfil de dominio (`NAMING`, `RESERVED_SELECTOR`, `PRIMITIVE_COLLABORATOR`, `EMPTY_VALUE_OBJECT`, `LAW_OF_DEMETER`, `BODY_SUBSET`; definiciones en D-050, refinadas en D-054 y D-055), uno por violación, en el orden de las reglas; desde la Fase 4, también las de diseño (`FEATURE_ENVY`, `DATA_CLASS`, `GOD_CLASS`, `ANTI_FRAGMENTATION`; D-061 a D-063); desde la Fase 6, `TYPE_CODE` (D-090); desde la Fase 7, `INTERNAL_LOOKUP_AS_COLLABORATION` y `DISGUISED_IDENTITY`; desde la Fase 9a, `TYPE_FLAG`; desde el tramo 8a, `TYPE_DISPATCH`; desde el tramo 8b, `DISGUISED_ACCESSOR` (solo señales); desde D-152, `PRIMITIVE_RECOGNITION`. El catálogo completo de esta versión, con severidades y subcódigos, está en el plan, §5.6, y en `CHANGELOG.md`. Los léxicos y listas salen de la sección `rules` de la config protegida (D-048);
  - `metrics` (agregado respecto de `mcp2.md`): `tcc`, `woc`, `wmc`, `atfd` de la clase y `methods[{member, cyclo, atfd, laa, fdp, foreignData[{class, attribute}]}]`, con `member` = `selector/aridad` (o `medir/1(int)` si hay sobrecargas de igual aridad) (definiciones en [D-036](DECISIONS.md#d-036--definición-reproducible-de-las-métricas); `null` = no aplica).
- **Rechazos típicos**: `INVALID_INPUT` (clase inexistente o fuera del dominio; `AMBIGUOUS_CLASS_NAME` si el nombre simple está en dos subpaquetes, D-045); `UNRESOLVED_TYPE` (la clase usa un símbolo que el analizador no resuelve; el `required` no afirma si falta un tipo o es un límite del analizador). Un enum o una interfaz local no deja la consulta en error interno: es el hallazgo `BODY_SUBSET/LOCAL_CLASS` (D-052).

Ejemplo de hallazgo (Fase 3, salida real del jar), para un método con `Catalogo catalogo = carrito.catalogo(); return catalogo.precioDe(libro);`:

```json
{ "smell": "LAW_OF_DEMETER", "subcode": "MESSAGE_TO_STRANGER", "member": "cobrar/3",
  "evidence": [{ "class": "com.empresa.proyecto.domain.CobroService", "member": "cobrar/3", "line": 10,
                 "expression": "catalogo.precioDe(libro)" },
               { "receiver": "catalogo", "receiverType": "com.empresa.proyecto.domain.Catalogo",
                 "receiverKind": "un objeto que devolvió otro objeto", "message": "precioDe" }],
  "reason": "El mensaje 'precioDe' va a catalogo (Catalogo), un objeto que devolvió otro objeto: el método conoce la estructura interna de sus colaboradores.",
  "suggestion": { "refactoring": "defineMessage", "target": "Catalogo", "hint": "El colaborador directo ofrece el mensaje y delega en su Catalogo." } }
```

Solicitud: `{ "class": "Cajero" }`

```json
{ "op": "smells", "status": "ok", "class": "com.empresa.proyecto.domain.Cajero", "smells": [],
  "metrics": { "tcc": null, "woc": 1.0, "wmc": 2, "atfd": 1,
    "methods": [{ "member": "cobrar/2", "cyclo": 1, "atfd": 1, "laa": 0.5, "fdp": 1,
                  "foreignData": [{ "class": "com.empresa.proyecto.domain.Carrito", "attribute": "total" }] }] } }
```

(`cobrar` lee `cobrado`, propio, y `total` de `Carrito` a través del accesor `total()`: LAA = 1/2. TCC no aplica con un solo método visible; el constructor suma 1 a WMC.)

---

## 4. Modelado

### defineConcept

Crea un concepto: una clase final con una responsabilidad, sus colaboradores y sus mensajes.

- **Entrada**:
  - `name` — string — obligatorio — sustantivo del dominio (no "Service", "Manager", "Helper").
  - `responsibility` — string — obligatorio — una oración corta, sin conectores.
  - `collaborators` — `[{name, type, internal?, initial?}]` — obligatorio (puede ser `[]`) — tipos del dominio, `java.time.*` o colecciones de ellos. `internal` lo hace estado propio, no parámetro del constructor. Con `initial` (un tipo que no es colección) el campo se genera sin `final`, para que los mensajes del concepto lo reemplacen (`estado = estado.siguiente()`, D-091); las colecciones internas y los colaboradores de constructor son `final`.
  - `messages` — `[{selector, params, returnType, body, visibility?}]` — opcional. Sin mensajes, el concepto queda incompleto.
  - `package` — string — opcional.
- **Salida**: `applied` con el archivo nuevo.
- **Rechazos típicos**: `NAMING`, `PRIMITIVE_COLLABORATOR`, `ANTI_FRAGMENTATION` (`STATELESS_CONCEPT`), `PRECONDITION_FAILED` (`CLASS_EXISTS`, `PACKAGE_OUTSIDE_DOMAIN`, `ACCESSOR`: un mensaje que devuelve un campo propio por procedencia —alias, envoltorios, identidades neutras—, D-058 y D-069), `COMPILE_FAILED`, `INVALID_INPUT` (responsabilidad con `*/`, saltos de línea o más de 500 caracteres; tipos o cuerpos que no parsean; dos mensajes con el mismo selector y aridad; `null` en `initial`, subcódigo `NULL_VALUE`).
- **Señales** (`signals[]`, no bloquean): `ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS` y `ANTI_FRAGMENTATION/STATELESS_COORDINATOR` con severidad `human_review` (D-071, D-072).
- **Implementación (Fase 4)**: genera una clase `final` con la responsabilidad como Javadoc, campos `private final`, un constructor con los colaboradores no internos (en orden) y los internos inicializados (`Map` → `HashMap`, `List` → `ArrayList`...; un interno que no es colección pide `initial`). Los imports los completa el servidor (D-057). `visibility` es `public` (por defecto) o `private`.

```json
{ "name": "Catalogo", "responsibility": "Conoce el precio de cada libro que vende la librería.",
  "collaborators": [{ "name": "precios", "type": "Map<Libro, Dinero>", "internal": true }],
  "messages": [{ "selector": "registrar", "params": ["Libro", { "name": "precio", "type": "Dinero" }], "returnType": "void", "body": "precios.put(libro, precio);" },
               { "selector": "precioDe", "params": [{ "name": "libro", "type": "Libro" }], "returnType": "Dinero", "body": "return precios.get(libro);" }] }
```

### defineValueObject

Crea un value object inmutable, con igualdad por valor, invariantes y al menos una operación real.

- **Entrada**:
  - `name` — string — obligatorio.
  - `fields` — `[{name, type}]` — obligatorio — pueden ser primitivos, `String`, `BigDecimal`.
  - `invariants` — `[string]` — obligatorio (puede ser `[]`) — expresiones booleanas que valida el constructor.
  - `operations` — `[{selector, params, returnType, body, visibility?}]` — obligatorio — al menos una que no sea accesor ni comparación.
  - `constants` — `[{name, args}]` — opcional — constantes `public static final`.
  - `factories` — `[{selector, params, body}]` — opcional — métodos de fábrica estáticos.
  - `package` — string — opcional.
- **Salida**: `applied` con el archivo nuevo.
- **Señales** (`signals[]`, no bloquean): `TYPE_CODE` (`ORDINAL_CONSTANTS`: un único dato entero, instanciado solo en sus constantes, que se compara por igualdad consigo mismo o con un literal, se ordena contra un literal o va en un `switch`; `human_review` hasta la Fase 9b, D-090; desde la Fase 9a su `required` y su sugerencia llevan a la forma manual de State: `defineRole` + `addImplementor` y el estado interno reasignable, D-095).
- **Rechazos típicos**: `EMPTY_VALUE_OBJECT`, `NAMING`, `PRECONDITION_FAILED` (`MUTABLE_VO_FIELD`: un campo que no es de un tipo inmutable conocido —primitivos y envoltorios, `String`, `BigDecimal`, `BigInteger`, `java.time`, `UUID`, `Currency`, value objects, records y enums del dominio; un nombre calificado, un genérico, un arreglo o un concepto no lo son, D-070—, o una operación que asigna un campo; `CLASS_EXISTS`, `ACCESSOR`), `INVALID_INPUT` (invariante que no es una expresión booleana, constante que no es `MAYUSCULAS`, dos operaciones con el mismo selector y aridad).
- **Implementación (Fase 4)**: el servidor genera el constructor que valida las invariantes (`IllegalArgumentException`), `equals` y `hashCode` por valor (D-059); la LLM no los escribe.

```json
{ "name": "Dinero", "fields": [{ "name": "monto", "type": "BigDecimal" }], "invariants": ["monto.signum() >= 0"],
  "operations": [{ "selector": "sumar", "params": [{ "name": "otro", "type": "Dinero" }], "returnType": "Dinero",
                 "body": "return new Dinero(monto.add(otro.monto));" }],
  "constants": [{ "name": "CERO", "args": ["BigDecimal.ZERO"] }] }
```

### addCollaborator

Agrega un colaborador a una clase y reescribe los `new Clase(...)` que la construyen.

- **Entrada**:
  - `class` — string — obligatorio.
  - `name` — string — obligatorio — nombre del campo.
  - `type` — string — obligatorio — mismas reglas que en `defineConcept`.
  - `constructorArgs` — `{dueño: expresión}` — opcional — argumento para cada punto de llamada; la clave es la clase (o el archivo) que contiene el `new`.
  - `internal` — boolean — opcional — estado propio, sin parámetro de constructor.
  - `initial` — string — opcional — solo con `internal` sobre un tipo del dominio (`Tipo.CONSTANTE` o `new Tipo(literales)`); el campo queda sin `final` (D-091). En una colección, `List.of(...)` o `Set.of(...)` de esos valores, y sigue `final` (D-161).
- **Salida**: `applied` con la clase y los archivos de los puntos de llamada.
- **Rechazos típicos**: `PRIMITIVE_COLLABORATOR`, `PRECONDITION_FAILED` (`MISSING_CONSTRUCTOR_ARGS` con los dueños que faltan, `UNKNOWN_CONSTRUCTOR_ARGS`, `CONSTRUCTION_OUTSIDE_DOMAIN` con los `archivo:línea` de los `new Clase(` o `Clase::new` fuera del paquete de dominio —aplicación, tests—, `UNSUPPORTED_CONSTRUCTION` con los `Clase::new`, subclases anónimas y subclases con `super(...)` del dominio, `CLASS_NOT_FOUND`, `NOT_A_CONCEPT`, `FIELD_EXISTS`), `INVALID_INPUT` (`NULL_VALUE`: `null` en `constructorArgs` o `initial`, también envuelto en casts, ternarios o llamadas, E-079), `COMPILE_FAILED`.
- **Implementación (Fase 4)**: agrega el campo junto a los demás campos y el parámetro al final de cada constructor (o crea uno), pasa el argumento en las delegaciones `this(...)` y reescribe cada `new Clase(...)` del dominio con la expresión de su dueño (validada con `SnippetParser`). Antes busca construcciones en todo `src/` (D-070): el servidor no escribe fuera del dominio, así que si las hay rechaza listando los sitios.
- **Límite**: un argumento por clase dueña. Todos los `new Clase(...)` de una misma clase reciben la misma expresión; si cada sitio necesita un argumento distinto, hay que reescribirlos antes (o agregar el colaborador como `internal`) o pedir `escalate`.

Solicitud: `{ "class": "SesionDeCarrito", "name": "cajero", "type": "Cajero", "constructorArgs": {"Libreria": "cajero"} }`

---

## 5. Comportamiento y frontera

### defineMessage

Agrega un mensaje (método) a una clase. El cuerpo pasa por toda la validación. No existe una operación para agregar getters o setters.

- **Entrada**:
  - `class` — string — obligatorio.
  - `selector` — string — obligatorio — verbo de negocio (no `get*`/`set*`/`is*`, `equals`, `hashCode`, `toString`).
  - `params` — `[{name, type}]` — obligatorio (puede ser `[]`).
  - `returnType` — string — obligatorio — `void` o un tipo.
  - `body` — string — obligatorio — solo las sentencias del cuerpo.
  - `visibility` — `public` | `private` — obligatorio.
- **Salida**: `applied` con la clase modificada.
- **Rechazos típicos**: `RESERVED_SELECTOR`, `LAW_OF_DEMETER`, `FEATURE_ENVY`, `BODY_SUBSET` (`FOREIGN_FIELD_ASSIGNMENT`: asignar el campo de otro objeto, D-091), `COMPILE_FAILED`, `PRECONDITION_FAILED` (`MESSAGE_EXISTS` con el mismo selector y aridad, `ACCESSOR` —también la vista entera de una colección propia: ordenada, al revés o en un tramo que no descarta elementos como `limit(size())` o `subList(0, size())`; con la vista ordenada el `reason` lo dice y la evidencia trae `ordered: true`, D-088—, `CLASS_NOT_FOUND`, `NOT_A_CLASS` para interfaces).
- **Implementación (Fase 4)**: `params` acepta también `"Tipo"` (nombre derivado). Agrega mensajes a clases, records y enums del dominio.

```json
{ "class": "Carrito", "selector": "total", "params": [], "returnType": "Dinero", "visibility": "public",
  "body": "Dinero total = Dinero.CERO;\nfor (Libro libro : cantidades.keySet()) {\n    total = total.sumar(cantidades.get(libro).totalPara(catalogo.precioDe(libro)));\n}\nreturn total;" }
```

### redefineMessage

Reemplaza el cuerpo de un método existente del dominio. El cuerpo nuevo pasa por toda la validación, como una escritura nueva.

Disponible desde la versión 2, tramo 12a (D-156 a D-158). Cierra la falta de E-173 (el mensaje paralelo `addBToAWithFlags` por no poder corregir `addBToA`).

- **Entrada**:
  - `class` — string — obligatorio.
  - `method` — string — obligatorio — selector, o `selector/aridad` si está sobrecargado (`decode/1`).
  - `body` — string — obligatorio — solo las sentencias del cuerpo nuevo.
  - `intent` — `refactor` | `change` — obligatorio. `refactor` es una **declaración no verificada** de que el comportamiento no cambia (D-157, P-30 provisoria): el servidor no ejecuta el dominio; hay que correr los tests del proyecto. `change` declara un cambio de comportamiento.
  - `reason` — string — obligatorio con `change`, opcional con `refactor`.
  - `responsibility` — string — opcional, solo con `change`: la responsabilidad nueva de la clase (Javadoc), si el cambio la cambia (P-36, provisoria (b)). Con `refactor` es `INVALID_INPUT`.
- **Semántica**: firma, tipo de retorno, visibilidad, modificadores, anotaciones, Javadoc del método y el rol que cumple no cambian. La clase resultante pasa por `BODY_SUBSET`, todas las reglas de cuerpo, clase y modelo, las métricas y javac, sin tolerancia propia: lo que el cuerpo nuevo viola es violación nueva. Los métodos privados se redefinen con las mismas reglas (P-35, provisoria (a)).
- **Deuda previa (D-156)**: si la clase tiene violaciones en `error` previas, la redefinición solo se aplica si las quita: el método redefinido tiene que tener deuda y no quedar con ninguna (el resto de la clase no puede ganar ninguna, como en cualquier escritura; la deuda de otros métodos sigue y viaja como señal). Si el método no tiene deuda y la clase sí, o el cuerpo nuevo la conserva, `PREEXISTING_DEBT` con `evidence.items` (`REGLA/SUBCÓDIGO en miembro`). La deuda nunca se mueve, solo se quita (E-178).
- **Salida**: `applied` con la clase modificada, `metrics` y `redefinition`: `{class, method, intent, reason, notice, previousBody, body}` (los cuerpos en forma canónica, D-004). La misma `redefinition` queda en la línea de bitácora (D-158). `next` sugiere `removeMethod` para cada método del dominio que el cuerpo anterior enviaba y quedó sin ningún emisor (resuelto, en el dominio y fuera de él; no se sugieren métodos de rol ni `@Override`).
- **Sesión**: es una escritura: abre la sesión. `validateSession` agrega `redefinitions[]` (`{class, method, intent, reason}`) y, de las de `change`, `behaviorChanges` (informativo, no bloquea). Redefinir varias veces el mismo método son varias líneas.
- **Rechazos típicos** (`PRECONDITION_FAILED`, subcódigos): `CLASS_NOT_FOUND`, `METHOD_NOT_FOUND`, `OVERLOADED_SELECTOR` (falta la aridad), `ABSTRACT_MESSAGE` (un mensaje sin cuerpo: se redefine en cada implementador), `GENERATED_MEMBER` (`equals`/`hashCode`/`toString` de un value object), `SAME_BODY` (el cuerpo nuevo, en forma canónica y sin comentarios, es el actual), `MISSING_REASON`, `PREEXISTING_DEBT`; `INVALID_INPUT` por un `intent` desconocido o una `responsibility` con `refactor`; y las reglas que rechazarían el mismo cuerpo en `defineMessage` (`BODY_SUBSET`, `TYPE_DISPATCH`, `COMPILE_FAILED`...). Un cuerpo vacío o trivial no sirve para cerrar la sesión (E-086): las mismas reglas aplican.

```json
{ "class": "Tarjeta", "method": "admite", "body": "return limite.cubre(importe.sumar(importe));", "intent": "change",
  "reason": "el banco retiene el doble del importe" }
```

### exposeForBoundary

> **No está en esta versión** (cierre del tramo 8g, D-155): no se registra y no aparece en `tools/list`. Su forma mínima quedó pendiente del usuario (D-151, P-27). Mientras tanto, un dato que tiene que salir por la frontera se pide con `escalate`.

Genera un accesor `getX()` solo en una clase de frontera aprobada (`boundary.classes`). Registra la exposición para revisión humana.

- **Entrada**: `class` — string — obligatorio; `field` — string — obligatorio (campo de instancia); `justification` — string — obligatorio (una línea, hasta 500 caracteres).
- **Salida**: `applied` con la clase y `.oop-protocol/boundary-exposures.jsonl` (entrada con `"review": "pending"`).
- **Rechazos típicos**: `PRECONDITION_FAILED` (la clase no es de frontera).

---

## 6. Polimorfismo

### defineRole

Crea un rol (interfaz). Necesita al menos 2 implementadores, salvo que sea un puerto aprobado (`roles.approvedPorts`). Disponible desde la Fase 9a.

- **Entrada**: `name` — string — obligatorio (sin prefijo `I` ni sufijo `Impl`); `responsibility` — string — obligatorio (el papel que cumplen sus implementadores, en una oración; queda como Javadoc, D-094); `messages` — `[{selector, params, returnType}]` — obligatorio (al menos uno, sin selectores repetidos: un rol no sobrecarga, D-094); `port` — boolean — opcional; `package` — string — opcional.
- **Salida**: `applied` con el archivo del rol (una interfaz con métodos abstractos). El rol queda **pendiente**: durante la sesión no bloquea nada y `validateSession` exige 2 implementadores (`SINGLE_IMPLEMENTOR_ROLE`), salvo que sea un puerto aprobado.
- **Rechazos típicos**:
  - `NAMING` (`INTERFACE_PREFIX` para `ICarrito`, el sufijo `Impl`), `RESERVED_SELECTOR` (`getNombre`).
  - `PORT_NOT_APPROVED`: `port: true` con un nombre simple que no está en `roles.approvedPorts` de la config protegida (D-097). Los puertos los aprueba una persona; se pide con `escalate`.
  - `INVALID_INPUT`: `MARKER_ROLE` (lista de mensajes vacía, E-104), un selector repetido, un tipo que no parsea.
  - `PRECONDITION_FAILED`: `ROLE_ACCESSOR` (un mensaje sin parámetros que no devuelve `void`, `boolean` ni un tipo simple del dominio —un primitivo, un arreglo, un tipo calificado, un genérico como `Optional<String>` o `List<Dinero>`, un tipo del JDK—: un getter en el rol, E-106, E-110, D-099, D-103; los puertos aprobados quedan afuera), `CLASS_EXISTS`.
- **Config protegida**: `{"roles": {"approvedPorts": ["Reloj"]}}` (nombres simples; D-097).

```json
{ "name": "Reloj", "responsibility": "Da la hora actual.", "port": true,
  "messages": [{ "selector": "ahora", "params": [], "returnType": "Instant" }] }
```

### addImplementor

Hace que una clase implemente un rol. Agrega cuerpos nuevos o adopta métodos existentes de igual firma.

- **Entrada**: `role` — string — obligatorio; `class` — string — obligatorio; `implementations` — `[{selector, body}]` — opcional (exactamente los mensajes del rol que la clase todavía no define).
- **Salida**: `applied` con la clase modificada: `implements Rol`, `@Override` en los métodos adoptados (los de igual selector, parámetros y retorno) y un método público con `@Override` por cada implementación nueva. Completa un concepto incompleto (un estado sin datos creado sin mensajes) y suma un implementador al rol pendiente.
- **Rechazos típicos** (`PRECONDITION_FAILED`, subcódigos): `ROLE_NOT_FOUND`, `NOT_A_ROLE`, `CLASS_NOT_FOUND`, `NOT_A_CLASS`, `ALREADY_IMPLEMENTS`; `INCOMPATIBLE_METHOD` (la clase tiene el selector con otra firma); `MISSING_IMPLEMENTATIONS` y `UNEXPECTED_IMPLEMENTATIONS` (`evidence.items`: `selector/aridad` que faltan, selectores que sobran o que la clase ya define); `ACCESSOR` (un cuerpo, nuevo o adoptado, que es un getter o un setter de la clase —implementadores DTO, E-108— o que devuelve tal cual un parámetro del tipo propio o del rol —setter lavado, E-109, D-102—); `REFUSED_MESSAGE` (un cuerpo que es solo `throw new UnsupportedOperationException(...)`: el implementador rechaza el rol, E-021, D-105). La adopción compara los tipos por su forma (`java.util.List<Dinero>` y `List<Dinero>` son el mismo).
- **Señales**: `TYPE_FLAG/CONSTANT_ANSWER` (`human_review`, D-104, provisoria): un mensaje sin parámetros contestado con una constante, también disfrazada (`!false`, `Boolean.valueOf(true)`, `this != null`, una local, un privado); puede ser una bandera de tipo (E-107) o un predicado de estado legítimo. Después, las reglas de cuerpo de `defineMessage` (`BODY_SUBSET`, `LAW_OF_DEMETER`...). `INVALID_INPUT` si una implementación repite el selector.

```json
{ "role": "MedioDePago", "class": "ValeDeRegalo", "implementations": [{ "selector": "admite", "body": "return saldo.cubre(importe);" }] }
```

---

## 7. Refactorings

### generalizeCollaborator

Cambia el tipo de un colaborador de la clase concreta al rol que implementa. Los puntos de llamada no cambian.

Disponible desde la Fase 9a.

- **Entrada**: `class` — string — obligatorio; `field` — string — obligatorio (campo privado de instancia); `role` — string — obligatorio.
- **Salida**: `applied` con la clase modificada: el campo y el parámetro del constructor que lo asigna pasan al tipo del rol.
- **Rechazos típicos** (`PRECONDITION_FAILED`, subcódigos): `CLASS_NOT_FOUND`, `FIELD_NOT_FOUND`, `ROLE_NOT_FOUND`, `NOT_A_ROLE`, `ALREADY_GENERALIZED`; `NOT_AN_IMPLEMENTOR` (el tipo del campo no es una clase del dominio que implementa el rol directamente; las colecciones no se generalizan); `FIELD_USED_BEYOND_ROLE` (el campo se usa para algo más que recibir mensajes del rol o ser reasignado; `evidence.items`: `línea N: uso`). Lo que se le pide fuera del rol se reescribe antes (`removeMethod` + `defineMessage`).

### removeMethod

Borra un método que nadie envía y que no implementa un mensaje de rol o supertipo.

Disponible desde la Fase 9a.

- **Entrada**: `class` — string — obligatorio; `selector` — string — obligatorio; `arity` — entero >= 0 — opcional (obligatorio si el selector está sobrecargado).
- **Salida**: `applied` con la clase modificada y `metrics.before`/`metrics.after` (el WMC baja).
- **Rechazos típicos** (`PRECONDITION_FAILED`, subcódigos): `CLASS_NOT_FOUND`, `NOT_A_CLASS`, `METHOD_NOT_FOUND`; `IMPLEMENTS_ROLE_MESSAGE` (implementa un mensaje de un rol); `OVERRIDES_SUPERTYPE` (`@Override`, un método de `Object` o de una clase del dominio que extiende); `HAS_SENDERS` (`evidence.items`: `Clase:línea` en el dominio y `archivo:línea` fuera del dominio; en el dominio los envíos se resuelven por el tipo del receptor y la aridad, las referencias a método cuentan, y un receptor que no se puede resolver cuenta como emisor; fuera del dominio no se resuelven tipos: cuenta todo envío con ese selector y aridad, aunque el archivo no nombre la clase. Falla cerrado, D-101, D-105). La recursión dentro del método que se borra no cuenta. `INVALID_INPUT` (`OVERLOADED_SELECTOR`) si el selector está sobrecargado y falta `arity`.

### removeClass

Quita del dominio una clase o un rol que nadie usa (ni el dominio, ni la aplicación, ni los tests). La bitácora guarda el fuente borrado.

Disponible desde la Versión 2, tramo 12b (D-166, E-175).

- **Entrada**: `class` — string — obligatorio (nombre simple).
- **Salida**: `applied` con el archivo borrado en `files`, `metrics.before` de la clase y `removed: {class, source}` con el fuente completo borrado (también en la línea de bitácora). La clase quitada sale de la sesión con el siguiente `validateSession`.
- **Rechazos típicos** (`PRECONDITION_FAILED`, el primero que aplica): `CLASS_NOT_FOUND`; `ROLE_WITH_IMPLEMENTORS` (`evidence.items`: los implementadores del dominio y `archivo:línea` de los de fuera); `REFERENCED` (`evidence.items`: `Clase:línea` en el dominio y `archivo:línea` fuera de él, de cada lugar que nombra la clase o un tipo anidado suyo como tipo, como nombre o en un import; por nombre simple y sin resolver: falla cerrado). Los usos dentro de su propio archivo no la retienen.
- **Deuda**: una clase con deuda se puede quitar; quitar deuda está siempre permitido.
- Cada rechazo deja `src/` igual. Quitar una clase por fuera del protocolo (terminal, editor) es `OUT_OF_CHANNEL` (D-167).

### replaceTypeCodeWithState

Reemplaza un código de tipo ordinal (el value object que marca `TYPE_CODE`: un entero de valores cerrados, sus constantes, que se compara consigo mismo o con un literal) por un rol de estado con un implementador por constante, en todo el dominio y en una sola escritura. Conserva el comportamiento: se traslada con la especialización por caso (cada cuerpo se evalúa para cada constante y queda lo que sobrevive) y, si algo no se puede trasladar sin cambiar el significado, no escribe nada.

Disponible desde la Fase 9b (D-106 a D-111).

- **Entrada**: `class` — string — obligatorio (la clase dueña del campo); `field` — string — obligatorio (campo de instancia cuyo tipo declarado es exactamente el código de tipo); `stateRoleName` — string — obligatorio (puede ser el nombre del propio código de tipo); `responsibility` — string — opcional (la del rol; si falta, el Javadoc del código de tipo); `states` — lista de `{constant, name?, responsibility}` — opcional, pero cada constante necesita su `responsibility` (el servidor no inventa texto); `name` cambia el nombre derivado (`EN_CAMINO` da `EnCamino`).
- **Qué genera**: el rol (sus mensajes: los métodos públicos de instancia del código de tipo, menos la igualdad y los que leen el código de un parámetro, más los que se trasladan desde el dueño); un concepto `final` por constante, sin colaboradores, con `implements` del rol y `@Override`; el campo del dueño pasa al tipo del rol; cada `Tipo.CONSTANTE` del dominio (también el `initial` del campo) pasa a `new Caso()`; si el rol se llama distinto, las referencias de tipo pasan al rol; el archivo del código de tipo se borra (o lo reemplaza el rol, si se llama igual).
- **Cómo traslada el comportamiento** (tres fuentes): (1) los métodos del código que dependen solo del código propio se especializan por constante (`if`, `switch` de sentencia y de expresión, ternarios, aritmética entre literales `int` que no desborda; con `long` o desborde la expresión queda sin plegar, D-113); (2) los métodos del dueño con pruebas de caso sobre el campo (`estado == Tipo.X`, `estado.equals(Tipo.X)`, `Objects.equals`) pasan a ser mensajes del rol con el mismo selector, en forma de **valor** (ningún caso asigna campos: recibe los parámetros más los campos del dueño que lee; el dueño queda en `return estado.m(...)`) o de **transición** (`void`, la única asignación es al campo de estado y es la última sentencia: devuelve el rol, `return this;` si el caso no cambia; el dueño queda en `estado = estado.m()`); (3) un envío al código con argumento constante (`estado = estado.avanzarA(EstadoEnvio.RETIRADO)`) se evalúa en cada caso con receptor y argumento conocidos, si es el lado derecho entero de una asignación al campo, la expresión de un `return` o una sentencia; el método que lee el código del argumento no pasa al rol.
- **Salida**: `applied` con las clases creadas, modificadas y borradas en `files` y `next` (D-115): los pasos que quedan, como `{review, answeredOnlyBy, reason}` por cada mensaje del rol que todos los estados menos uno rechazan lanzando una excepción, y `{operation: "validateSession", reason}`.
- **Transición con `return;`** (D-115): `estado = expresión; return;` como última salida de un caso cuenta como transición.
- **Rechazos de forma** (`PRECONDITION_FAILED`, el primero que aplica): `CLASS_NOT_FOUND`, `NOT_A_CLASS`; `FIELD_IS_NOT_THE_CODE` (el campo no existe o su tipo no es una clase del dominio, por ejemplo `List<EstadoEnvio>`); `NOT_A_TYPE_CODE` (el tipo no es un código de tipo: `Urgencia`, `Movilidad`, un concepto; el `reason` y `evidence.why` dicen qué condición falla, D-113); `UNSUPPORTED_CODE_FORM` (un enum con datos, constructores, cuerpos por constante o `implements`, un `int` o `String` del dueño con constantes, un código `String`). Desde el paso 10 (D-116) un **enum sin datos** (al menos dos constantes, sin argumentos, sin cuerpos por constante, sin campos de instancia, sin constructores y sin `implements`) entra en la misma forma: cada constante es un caso, `switch (this)` y `switch (estado)` (de sentencia, con etiquetas agrupadas, y de expresión) se podan por la etiqueta; `values()`, `valueOf`, `ordinal()`, `name()`, `compareTo` y `toString` son `TEXT_OF_THE_CODE`.
- **Rechazos de contenido** (`PRECONDITION_FAILED`, todos juntos en una respuesta, cada uno con `evidence.items`): `DUPLICATE_CODE`, `MISSING_RESPONSIBILITY` (`{for}`), `UNKNOWN_STATE`, `CLASS_EXISTS` (el rol nuevo), `STATE_NAME` (`{constant, derived, problem}`: nombre inválido, usado en el dominio, igual al rol o a otro estado, de `java.lang`, o con una palabra del léxico de `NAMING`); y los usos que no se pueden trasladar (`{method, case, expression, reason}`). Es una lista blanca (D-112): una expresión del código solo puede ser receptor de un mensaje del rol, valor de un `return` de un método que devuelve el código, valor de una asignación o declaración de ese tipo, argumento de un método o constructor del dominio que recibe el código, o una sentencia cuyo valor se descarta; desde el paso 8 (D-115), también el argumento de `add` de un historial: un campo privado `List<Código>` del dueño, vacío al nacer, que solo se recorre con un `for` mejorado, se pregunta `size()`/`isEmpty()` o se vacía con `clear()`. Todo lo demás es residuo: `CASE_COMPARISON` (dos expresiones del código se comparan sin que una sea constante, por ejemplo `estado.equals(consultado)`; también `hashCode`, un método del JDK como `Objects.hash`, `List.of` o una colección, una referencia a método como `estado::equals`, una lambda, un cast y un record con un componente del código), `CODE_OF_ANOTHER_INSTANCE` (se lee el código de otra instancia y el emisor no pasa una constante), `CODE_TESTED_OUTSIDE_OWNER`, `OWNER_STATE_IN_BRANCH`, `TEXT_OF_THE_CODE`, `STATIC_MEMBER`, `NON_PUBLIC_MEMBER`, `SELECTOR_COLLISION`, `CODE_WITHOUT_CASE`, `UNFOLDABLE_TEST` (también un `try`); `OWNER_STATE_IN_BRANCH` incluye leer el estado después de una asignación posible, o asignarlo dentro de un bucle o una lambda (D-113); `STATIC_IMPORT` (un import estático de las constantes del código dentro del dominio, uno por uno o con `*`; D-115: el nombre suelto no se puede reescribir con seguridad); y `EXTERNAL_USE` (`{site}`: todo fuente fuera del dominio que nombra el tipo, también en un import estático uno por uno o con `*`, construye el código o le envía un mensaje que desaparece; fuera del dominio no se resuelven tipos y la igualdad cambia aunque compile, D-114; un archivo que no parsea se lista entero); y los de la forma del resultado (D-111): `ROLE_ACCESSOR` (un mensaje del rol sin parámetros que devuelve un dato suelto, como `String nombre()`) y `REFUSED_MESSAGE` (un estado cuyo cuerpo solo lanza `UnsupportedOperationException`). El `required` dice qué cambiar en las clases que se pueden tocar (por ejemplo, quitar `estaEn` con `removeMethod`) u ofrece `escalate`.
- El resultado completo pasa por todas las reglas y por javac: si viola una, la respuesta es de esa regla y nada se escribe.

### parameterizeClasses

Reemplaza un grupo de clones (los que marca `PARAMETERIZABLE_CLONES`) por una sola clase que recibe al construirse lo que cambiaba entre ellos; reescribe las construcciones del dominio y borra los clones, en una sola escritura. Las construcciones se buscan por el nombre calificado real de cada clon, también con el dominio en un subpaquete (D-171).

Disponible desde la Versión 2, tramo 12f (D-168, E-170, E-171).

- **Entrada**: `classes` — lista de strings — obligatorio (al menos dos, las de `evidence.group`); `newName` — string — obligatorio; `parameters` — lista de `{name, type?}` — obligatorio, uno por lugar de hueco en el orden de `evidence.holes` (`type` por defecto es el del literal o el de la constante); `responsibility` — string — obligatorio.
- **Qué genera**: la clase `newName`, `final`, con el mismo rol (o la misma superclase), un campo `private final` por parámetro recibido en el constructor, y los cuerpos de los clones con cada hueco reemplazado por su campo. Es **value object** (con `equals`/`hashCode` por valor) si los clones no tenían estado y todos los huecos son literales o constantes (`FlagCondition(Flag flag, boolean expected)`); es **concepto** si los clones tenían estado. Cada `new Clon()` del dominio pasa a `new Nueva(valores del clon)` (y se quitan los imports de los clones); los clones se borran.
- **Salida**: `applied` con la clase nueva, las clases reescritas y los clones borrados en `files`, y `parameterized: {class, stereotype, replaced, parameters, rewrittenIn}`.
- **Rechazos** (`PRECONDITION_FAILED`, todos juntos, cada uno deja `src/` igual): `NOT_A_CLONE_GROUP` (con la primera diferencia que no es hueco, o clases iguales sin dato); `PARALLEL_SELECTOR` (un hueco es un selector paralelo: el `required` pide primero el mensaje unificado del receptor, `defineMessage`, y `redefineMessage` en cada clon); `COLLABORATOR_HOLE` (un hueco es qué colaborador se usa: igual, primero `redefineMessage`); `PARAMETER_COUNT`; `NAME_COLLISION`; `TYPED_USE` (un clon como tipo declarado, en un `instanceof`, un cast, `Clon.class` o `Clon::new`); `CONSTRUCTOR_WITH_ARGUMENTS`; `EXTERNAL_USE` (aplicación o tests usan un clon); `PRIMITIVE_PARAMETER` (el resultado sería concepto y un dato es primitivo, P-38 (a): el `required` pide un value object para ese dato).
- El resultado pasa por todas las reglas y por javac (por ejemplo `NAMING` sobre `newName`): si viola una, la respuesta es de esa regla y nada se escribe.

### replaceConditionalWithPolymorphism

Reemplaza un condicional por el tipo de un discriminador por un mensaje nuevo de su rol, con una versión por implementador, en una sola escritura. Conserva el comportamiento con el mismo mecanismo que `replaceTypeCodeWithState`: el método entero se especializa para cada implementador (las pruebas de tipo se pliegan y queda lo que sobrevive) y, si algo no se puede trasladar sin cambiar el significado, no escribe nada.

Disponible desde la Fase 9b, hacia un rol existente (D-117). Crear un rol nuevo desde un `instanceof` (el paso 12, recortable) no está disponible.

- **Entrada**: `class` — string — obligatorio (la clase con el condicional); `method` — string — obligatorio (selector, o `selector/aridad` si está sobrecargado); `discriminator` — string — obligatorio (un parámetro del método o un campo de instancia de la clase); `roleName` — string — opcional (si se da, tiene que ser el tipo declarado del discriminador); `selector` — string — opcional (el nombre del mensaje nuevo; por defecto, el del método); `responsibility` — string — opcional (reservado para el rol nuevo del paso 12).
- **Qué reconoce como prueba de tipo** sobre el discriminador: `d instanceof X`, con o sin variable de patrón; `switch` de sentencia o de expresión por patrón de tipo sin guardas (`case X x ->`; el caso total sobre el rol es el `default`); y un mensaje del rol que **todos** los implementadores contestan con un literal sin usar sus parámetros (bandera de tipo, E-107; etiqueta, E-111: `d.tipo().equals("tarjeta")`). `"a".equals("b")` entre literales se pliega.
- **Qué genera**: el rol recibe el mensaje nuevo (los parámetros del método menos el discriminador, más los campos `final` del dueño que el cuerpo lee); cada implementador recibe su versión con `@Override`, con el discriminador y cada variable de patrón reemplazados por `this` (el mismo objeto); el método queda delegando (`return medio.cobrar(carrito, envio);`). `next` sugiere `removeMethod` para cada bandera que dejó de decidir y `validateSession`.
- **Supuesto**: el discriminador no es `null` (el dominio no escribe `null`, `BODY_SUBSET`; D-117).
- **Rechazos de forma** (`PRECONDITION_FAILED`, el primero que aplica): `CLASS_NOT_FOUND`, `NOT_A_CLASS`, `METHOD_NOT_FOUND`, `DISCRIMINATOR_NOT_FOUND`; `DISCRIMINATOR_IS_A_TYPE_CODE` (el tipo es un código de tipo o un enum sin datos: pide `replaceTypeCodeWithState`); `ROLE_MISMATCH`, `ROLE_NOT_FOUND`; `DISCRIMINATOR_NOT_A_ROLE` (no es una interfaz del dominio sin parámetros de tipo); `OPEN_SET` (sin implementadores, un implementador que no es `final` ni record, una interfaz que extiende el rol, una clase anidada, local o anónima que lo implementa, o el dueño es uno de los casos; D-120); `IMPLEMENTOR_OUTSIDE_DOMAIN` (código fuera del dominio implementa el rol o una interfaz que lo extiende, con la cadena transitiva, o lo puede hacer con una lambda si el rol tiene un solo mensaje); `NO_TYPE_CONDITIONAL` (no hay prueba de tipo sobre el discriminador); `INVALID_INPUT` (`OVERLOADED_SELECTOR`).
- **Rechazos de contenido** (todos juntos): `SELECTOR_COLLISION` (el rol o un implementador ya tiene ese selector); `UNFOLDABLE_TEST` (una guarda, un patrón de record, un tipo ajeno al dominio como `Comparable`, una relación de tipos que no se puede decidir, una variable local que se llama como el campo discriminador, el discriminador dentro de una clase anónima o local, un método genérico); `OWNER_STATE_IN_BRANCH` (solo se traslada la forma de valor: el método no asigna campos ni reasigna el discriminador, no llama a métodos propios, no usa `this` ni `super`, lee solo campos `final` del dueño, no nombra un campo del implementador ni un estático del dueño; un campo discriminador reasignable no se puede leer después de un envío o una construcción); `OVERLOAD_BY_CASE` (con el tipo del implementador, el discriminador elegiría otra sobrecarga: argumento de un método o constructor del dominio que en esa posición recibe un implementador, argumento de cualquier método si el implementador tiene otro supertipo, receptor de un mensaje que el implementador sobrecarga, o una posición que no fija el tipo: `var`, ternario, cast, lambda, referencia a método); y los de la forma del resultado (`ROLE_ACCESSOR`, `REFUSED_MESSAGE`).
- **Supuesto de no-nulo** (D-120, decisión del usuario): el discriminador nunca es null. Un cuerpo que lo pregunta (`== null`, `!= null`, `Objects.isNull`/`nonNull`/`requireNonNull`, `Optional.ofNullable`) se rechaza con `UNFOLDABLE_TEST`; si no lo pregunta, el `applied` lo declara en `next` con `{"assumption": "NON_NULL_DISCRIMINATOR", "discriminator", "reason"}`. Una variable de patrón que se llama como un campo del dueño es `UNFOLDABLE_TEST`; un nombre heredado, de una interfaz o importado es `OWNER_STATE_IN_BRANCH`; con un campo discriminador reasignable, tampoco se lo puede leer después de un envío al propio discriminador.
- El resultado completo pasa por todas las reglas y por javac. La equivalencia la fijan los casos `rcp_*` y `rv_*` de `src/test/resources/diferenciales/`.

### replacePrimitiveWithObject

Reemplaza el campo de texto de una clase (concepto o value object) por un value object, en todo el dominio y en una sola escritura. Es la salida de la deuda de `PRIMITIVE_RECOGNITION` (D-152): `Parada(String ciudad, int)` con `estaEn(String)` pasa a `Parada(Ciudad, int)` con `estaEn(Ciudad)`.

Disponible desde D-153, para campos `String` (un número es `FIELD_NOT_TEXT`; E-168).

- **Entrada**: `class` — string — obligatorio; `field` — string — obligatorio (campo privado de instancia de texto); `valueObjectName` — string — obligatorio: un value object existente cuyo único campo es el texto y que se construye con él, o un nombre nuevo (se crea con el campo `texto`, las guardas del constructor que le pasan, `equals`/`hashCode` y las comparaciones mudadas tal cual); `operatorMapping` — `{operador: selector}` — opcional, con claves `equals`, `equalsIgnoreCase`, `compareTo`, `compareToIgnoreCase`, `contentEquals`, `==`, `!=` (otra clave es `INVALID_INPUT/INVALID_OPERATOR`). Cada comparación del campo necesita su operador en el mapeo.
- **Qué reescribe**: el tipo del campo; el parámetro del constructor que lo asigna (las guardas que solo miran ese parámetro salen si el value object ya valida lo mismo en su constructor, o pasan al value object nuevo); cada construcción del dominio (`new Parada("Rosario", 300)` pasa a `new Parada(new Ciudad("Rosario"), 300)`; dentro del propio value object, su campo pasa a `this`; el campo ya reemplazado pasa tal cual); cada comparación del campo, tal cual o normalizada, contra un parámetro de texto o el mismo campo de otra instancia (`ciudad.equalsIgnoreCase(nombre)` pasa a `ciudad.esLaMisma(nombre)`); el parámetro comparado pasa al value object (`estaEn(Ciudad)`); y la propagación: el parámetro de texto de un emisor del dominio que solo se pasa a parámetros que cambian también cambia (`indiceDe`, `conecta`, `serviciosEntre`, `Empresa.buscar`), y donde el texto se usa para otra cosa (lo muestra, lo concatena) se queda como texto y el envío lo envuelve (`conecta(new Ciudad(origen), new Ciudad(destino))`). `equals` y `hashCode` del dueño quedan igual (el value object necesita igualdad por valor: `MISSING_EQUALITY`).
- **Salida**: `applied` con las clases modificadas (y la creada) y `next`: `validateSession` y los supuestos: `WRAPPED_VALUES` (los textos envueltos cumplen el invariante del value object; si no, el envío lanza al construirlo), `GUARD_MOVED` (la validación del texto pasa al constructor del value object, con su mensaje) y `COMPARISON_DELEGATED` (con un value object existente, cada comparación pasa a su regla, que puede reconocer más: tildes, espacios).
- **Rechazos** (`PRECONDITION_FAILED`, todos juntos): de forma, `CLASS_NOT_FOUND`, `NOT_A_CLASS`, `FIELD_NOT_FOUND`, `FIELD_NOT_TEXT`, `NOT_A_WRAPPER` (el value object existente no envuelve un solo texto); de contenido, `UNMAPPED_COMPARISON` (una comparación sin operador en el mapeo), `MAPPING_MISMATCH` (el value object no tiene `selector(VO)` que devuelva `boolean`, o `int` para `compareTo`; o un selector nuevo para dos comparaciones distintas), `UNTRANSLATABLE_USE` (`{member, expression}`: un uso del campo que no es comparación, construcción ni igualdad; el parámetro comparado usado para otra cosa; una guarda que el value object no garantiza; un constructor que llama a otro; el campo no privado; una referencia a método a un mensaje que cambia; con un value object nuevo, una comparación que usa un método propio del dueño), `ROLE_MESSAGE` (el mensaje comparador cumple un rol o redefine un supertipo), `MESSAGE_EXISTS` (ya hay un mensaje con el value object en lugar del texto), `UNSUPPORTED_CONSTRUCTION` (`Clase::new`, subclases); `EXTERNAL_USE` (`{site}`: `archivo:línea` de cada construcción de la clase y de cada envío no privado que cambia de parámetro fuera del dominio, por nombre y aridad, sin resolver; el `required` pide `escalate` con la lista, D-154); `UNRESOLVED_TYPE` si un envío no se puede resolver.
- El resultado completo pasa por todas las reglas y por javac. La equivalencia la fijan los casos `rpo_*` de `src/test/resources/diferenciales/`.

### Refactorings no disponibles

Las dos operaciones siguientes están declaradas pero responden `rejected` con `NOT_AVAILABLE_IN_PHASE`. No existe una vía alternativa de escritura. Publican su esquema real y validan la entrada antes (la forma y cada nombre: `INVALID_INPUT` si falta un argumento obligatorio, sobra uno o un nombre no parsea); la evidencia trae cómo lograr el efecto con las operaciones disponibles (la tabla de abajo). No escriben código; el intento queda en la bitácora (D-081).

```json
{ "op": "moveMethod", "status": "rejected", "rule": "NOT_AVAILABLE_IN_PHASE",
  "evidence": [ {"operation": "moveMethod", "alternative": "defineMessage en la clase destino ..."} ],
  "reason": "La operación moveMethod todavía no está disponible.",
  "required": "Usar una operación disponible; no existe una vía alternativa de escritura.", ... }
```

#### moveMethod

Mueve un método a la clase dueña de los datos que usa. Entrada: `sourceClass`, `method` (selector o selector/aridad), `targetClass` — todos obligatorios.

#### extractClass

Separa campos y métodos de una clase en una clase nueva. Entrada: `sourceClass`, `newName`, `fields[]`, `methods[]`, `responsibility` — todos obligatorios.

#### Cómo lograr el efecto con las operaciones disponibles

| Operación no disponible | Cómo lograr el efecto hoy |
|---|---|
| `moveMethod` | `defineMessage` en la clase destino con el cuerpo adaptado a sus propios datos; cuando el original ya no tiene emisores, `removeMethod` lo quita. Redirigir a sus emisores requiere `escalate`. |
| `extractClass` | `defineConcept` (o `defineValueObject`) con la parte extraída; `addCollaborator` en la clase original hacia la nueva; el comportamiento nuevo, con `defineMessage`. Los métodos de la clase original que ya nadie envía se quitan con `removeMethod`; quitar campos requiere `escalate`. |

---

## 8. Control

### validateSession

Valida lo tocado en la sesión y la cierra. Falla si quedan conceptos sin comportamiento, roles con menos de 2 implementadores (salvo puertos aprobados) o clases que no cumplen las reglas. Disponible desde la Fase 5 (D-078, D-079).

- **Entrada**: ninguna (`{}`).
- **Sesión desconocida** (una línea ilegible en la bitácora, D-085): evalúa todo el dominio; el cierre lleva `scope: "domain"` y desde ahí la sesión vuelve a conocerse.
- **Qué evalúa**: sobre cada clase tocada desde el último cierre que sigue en el dominio, `PRECONDITION_FAILED/INCOMPLETE_CONCEPT` (un concepto sin ningún mensaje público de instancia; no se exige durante la sesión), todas las reglas del perfil y las reglas del dominio entero en lo que dicen de esas clases. Desde la Fase 9a, `SINGLE_IMPLEMENTOR_ROLE/TOO_FEW_IMPLEMENTORS` sobre los roles tocados: menos de 2 clases del dominio que lo implementan y no es un puerto aprobado (`evidence`: `role`, `implementors`; sugiere `addImplementor`). Durante la sesión un rol pendiente no bloquea (D-098).
- **Salida**: `ok` con `touched` (clases calificadas validadas), `session: "closed"` y, si hay, `signals[]`; o `rejected` con todas las violaciones en `violations` (la sesión sigue abierta). Versión 2 (D-158): si en la sesión hubo `redefineMessage`, el `ok` trae `redefinitions[]` (`{class, method, intent, reason}`) y, de las de `intent: change`, `behaviorChanges` (informativo, no bloquea); el cierre las saca.
- **Fuera del canal** (Versión 2, tramo 12b, D-167): si el paquete de dominio no coincide con la huella que dejó la última escritura o la última reconciliación (`.oop-protocol/tree.json`), rechaza con `OUT_OF_CHANNEL` (subcódigos `FILE_MISSING`, `FILE_ADDED`, `FILE_CHANGED`, `TREE_CHANGED`; evidencia `{missing, extra, changed}`) seguida de las violaciones de las reglas. Cada escritura aplicada trae la misma diferencia como señal `warning`. Reconcilia el humano con `java -jar oopprotocol.jar accept-tree --workspace <ruta>` o deshaciendo el cambio.
- **Alcanzabilidad** (Versión 2, tramo 12c, D-165): el `ok` trae en `signals[]` `UNREACHABLE/CONCEPT` (`{class}`: nadie la construye ni la nombra fuera de su archivo, en todo `src/`) y `UNREACHABLE/MESSAGE` (`{class, member}`: un mensaje público sin emisores en todo `src/` que no cumple un rol ni redefine un supertipo). No bloquean.
- **Bitácora**: el cierre queda con su `touched`; la sesión sobrevive a un reinicio del servidor.

```json
{ "op": "validateSession", "status": "ok",
  "touched": ["com.empresa.proyecto.domain.Cajero", "com.empresa.proyecto.domain.Dinero"], "session": "closed" }
```

### escalate

Pide revisión humana cuando el protocolo no alcanza. Registra la propuesta y no toca código.

- **Entrada**: `reason` — string — obligatorio; `proposedChange` — string — obligatorio.
- **Salida**: `applied` con otra forma: `file` (`.oop-protocol/escalations/<utc>-<opId>.json`, con `opId`, `at`, `status: "pending"`, `reason` y `proposedChange`) y `opId`, el mismo de la bitácora. Disponible desde la Fase 5 (D-080).
- **Rechazos típicos**: `INVALID_INPUT` (texto en blanco, de más de 2000 caracteres, con caracteres de control —se admiten el salto de línea y la tabulación; `\r\n` se normaliza a `\n`— o con caracteres de formato o separadores de línea Unicode, como U+202E o U+2028).

```json
{ "op": "escalate", "status": "applied",
  "file": ".oop-protocol/escalations/20261212T103000Z-3c2f41ce-....json", "opId": "3c2f41ce-..." }
```

### requestApproval

> **No está en esta versión**: no se registra. Los puertos y los nombres aprobados se aprueban editando la config protegida a mano (`roles.approvedPorts`, `rules.naming.approvedNames`); el agente los pide con `escalate`. No hay clases de frontera.

Pide un permiso: una excepción a una regla, un puerto aprobado o una clase de frontera. Nunca concede por sí misma: rige solo si el usuario lo confirma en el diálogo del cliente (elicitation) o con `approve` en la terminal.

- **Entrada**: `kind` — `exception` | `port` | `boundaryClass` — obligatorio; `rule`, `target` — opcionales (con `exception`); `name` — opcional (con `port` y `boundaryClass`); `justification` — string — obligatorio (no vacío, hasta 500 caracteres).
- **Salida**: `{op, status, id, kind}`; `status` es `approved`, `rejected`, `cancelled`, `already_approved` o `pending`. Con `pending` (cliente sin elicitation) crea `.oop-protocol/approvals/pending/<id>.json`.
- **Rechazos típicos**: `INVALID_INPUT`.

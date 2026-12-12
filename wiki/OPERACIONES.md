# Catálogo de operaciones del OOP Protocol

Detalle de cada operación del servidor MCP. Resumen en [mcp2.md](mcp2.md); decisiones en [DECISIONS.md](DECISIONS.md); evasiones en [EVASIONS.md](EVASIONS.md).

Este documento se escribió en la Fase 0 a partir de `mcp2.md` (**reconstruido**: el `OPERACIONES.md` original no está en el repositorio, pregunta abierta P-2). Cada fase que implementa una operación completa su sección y actualiza la columna "Disponible desde".

## Índice

| Operación | Familia | Disponible desde |
|---|---|---|
| [describeModel](#describemodel) | consulta | Fase 0 (mínima: `classes: []`); completa en la Fase 2 |
| [readSource](#readsource) | consulta | Fase 2 (planificada) |
| [smells](#smells) | consulta | Fase 2 (planificada) |
| [defineConcept](#defineconcept) | modelado | Fase 4 (planificada) |
| [defineValueObject](#definevalueobject) | modelado | Fase 4 (planificada) |
| [addCollaborator](#addcollaborator) | modelado | Fase 4 (planificada) |
| [defineMessage](#definemessage) | comportamiento | Fase 4 (planificada) |
| [exposeForBoundary](#exposeforboundary) | frontera | Fase 10 (opcional) |
| [defineRole](#definerole) | polimorfismo | Fase 9 (planificada) |
| [addImplementor](#addimplementor) | polimorfismo | Fase 9 (planificada) |
| [generalizeCollaborator](#generalizecollaborator) | refactoring | Fase 9 (planificada) |
| [removeMethod](#removemethod) | refactoring | Fase 9 (planificada) |
| [moveMethod](#movemethod) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [extractClass](#extractclass) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [replaceConditionalWithPolymorphism](#replaceconditionalwithpolymorphism) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [replacePrimitiveWithObject](#replaceprimitivewithobject) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [replaceTypeCodeWithState](#replacetypecodewithstate) | refactoring | stub `NOT_AVAILABLE_IN_PHASE` (Fase 5) |
| [validateSession](#validatesession) | control | Fase 5 (planificada) |
| [escalate](#escalate) | control | Fase 5 (planificada) |
| [requestApproval](#requestapproval) | control | Fase 10 (opcional) |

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

Respuesta de una consulta o de un `validateSession` que pasa. `isError: false`.

```json
{ "op": "describeModel", "status": "ok", "classes": [] }
```

### `applied`

La escritura se aplicó. `isError: false`.

- `files[]`: archivos escritos, relativos al workspace.
- `metrics.before` / `metrics.after`: por clase calificada, `tcc`, `woc`, `wmc`, `atfd`.
- `timings`: milisegundos por etapa del pipeline: `guard`, `parse`, `precondition`, `transform`, `rules`, `compile`, `commit`.
- Mientras no haya métricas (Fase 2), `metrics.before` y `metrics.after` van vacíos.
- `signals[]` (opcional): violaciones de severidad advertencia o revisión humana que no bloquearon.

### `rejected`

No se escribió nada. `isError: true` (D-009).

- `rule`, `evidence[]`, `reason`, `required`, `not_valid[]`: los de la violación principal (la primera de severidad `error` en el orden del pipeline).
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

`.oop-protocol/audit.jsonl`, una línea JSON por escritura (D-026):

```json
{ "opId": "3c2f41ce-...", "at": "2026-12-12T10:15:30Z", "op": "defineConcept",
  "args": { "name": "Catalogo", "...": "..." }, "status": "applied", "rule": null,
  "files": ["src/main/java/com/empresa/proyecto/domain/Catalogo.java"],
  "timings": { "guard": 0, "parse": 4, "precondition": 24, "transform": 26, "rules": 0, "compile": 119 } }
```

- `opId` identifica la **ejecución** (UUID), no la operación; `op` es el nombre de la operación (D-022).
- `status` es `applied`, `rejected` o `error`; `rule` es la regla principal del rechazo (o `INTERNAL_ERROR`), nula si se aplicó.
- `detail` (solo con `status: "error"`): clase y mensaje de la excepción.
- La línea de una escritura aplicada es el último paso del commit atómico: si no se puede escribir, la escritura se deshace y la respuesta es `INTERNAL_ERROR`. Sus `timings` no incluyen `commit`.

### Reglas de sistema

No son de diseño: `INVALID_INPUT`, `PRECONDITION_FAILED` (con `subcode`), `COMPILE_FAILED`, `NOT_AVAILABLE_IN_PHASE`, `UNRESOLVED_TYPE`, `INTERNAL_ERROR` (este último con `status: "error"`; nunca escribe). Con la Fase 11: `CONFIG_TAMPERED`, `AUDIT_TAMPERED`, `EXTERNAL_WRITE_DETECTED`.

---

## 3. Consultas

### describeModel

Lista los conceptos del dominio, sus responsabilidades, colaboradores, mensajes y roles.

- **Entrada**: `package` — string — opcional — limita la lista a un paquete del dominio.
- **Salida**: `ok` con `classes[]`: `class`, `name`, `package`, `kind` (`CLASS` / `INTERFACE`), `responsibility`, `extends`, `implements`, `collaborators`, `messages[{selector, arity, params, returns, static}]`.
- **Estado (Fase 0)**: todavía no lee el dominio; responde siempre `classes: []` e ignora `package`.
- **Rechazos típicos**: `INVALID_INPUT` (desde la Fase 2; en la Fase 1 solo las escrituras validan sus argumentos).

Solicitud: `{}`

```json
{ "op": "describeModel", "status": "ok", "classes": [
    { "name": "Cajero", "kind": "CLASS", "responsibility": "Cobra el total de un carrito con un medio de pago.",
      "messages": [{ "selector": "cobrar", "arity": 2, "params": ["Carrito", "MedioDePago"], "returns": "Dinero", "static": false}], ... }, ... ] }
```

### readSource

Devuelve el código de una clase del dominio.

- **Entrada**: `class` — string — obligatorio.
- **Salida**: `ok` con `class` (nombre calificado) y `source` (texto del archivo).
- **Rechazos típicos**: `INVALID_INPUT` (clase fuera del dominio o inexistente).

Solicitud: `{ "class": "SesionDeCarrito" }` → `{ "op": "readSource", "status": "ok", "class": "com.empresa.proyecto.domain.SesionDeCarrito", "source": "..." }`

### smells

Lista los problemas de una clase y el refactoring que resuelve cada uno.

- **Entrada**: `class` — string — obligatorio.
- **Salida**: `ok` con `smells[]`: `smell` (la regla), `subcode`, `member`, `evidence`, `reason`, `suggestion{refactoring, target, hint}`.
- **Rechazos típicos**: `INVALID_INPUT`.

Solicitud: `{ "class": "SesionDeCarrito" }` → `{ "op": "smells", "status": "ok", "class": "com.empresa.proyecto.domain.SesionDeCarrito", "smells": [] }`

---

## 4. Modelado

### defineConcept

Crea un concepto: una clase final con una responsabilidad, sus colaboradores y sus mensajes.

- **Entrada**:
  - `name` — string — obligatorio — sustantivo del dominio (no "Service", "Manager", "Helper").
  - `responsibility` — string — obligatorio — una oración corta, sin conectores.
  - `collaborators` — `[{name, type, internal?, initial?}]` — obligatorio (puede ser `[]`) — tipos del dominio, `java.time.*` o colecciones de ellos. `internal` lo hace estado propio, no parámetro del constructor.
  - `messages` — `[{selector, params, returnType, body, visibility?}]` — opcional. Sin mensajes, el concepto queda incompleto.
  - `package` — string — opcional.
- **Salida**: `applied` con el archivo nuevo.
- **Rechazos típicos**: `NAMING`, `PRIMITIVE_COLLABORATOR`, `ANTI_FRAGMENTATION`.

```json
{ "name": "Catalogo", "responsibility": "Conoce el precio de cada libro que vende la librería.",
  "collaborators": [{ "name": "precios", "type": "Map<Libro, Dinero>", "internal": true }],
  "messages": [{ "selector": "precio", "params": [{ "name": "libro", "type": "Libro" }], "returnType": "Dinero", "body": "return precios.get(libro);" }] }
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
- **Rechazos típicos**: `EMPTY_VALUE_OBJECT`, `NAMING`, `PRECONDITION_FAILED` (`MUTABLE_VO_FIELD`).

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
  - `initial` — string — opcional — solo con `internal` sobre un tipo del dominio (`Tipo.CONSTANTE` o `new Tipo(literales)`).
- **Salida**: `applied` con la clase y los archivos de los puntos de llamada.
- **Rechazos típicos**: `PRIMITIVE_COLLABORATOR`, `PRECONDITION_FAILED` (falta `constructorArgs`), `COMPILE_FAILED`.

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
- **Rechazos típicos**: `RESERVED_SELECTOR`, `LAW_OF_DEMETER`, `COMPILE_FAILED`.

```json
{ "class": "Carrito", "selector": "total", "params": [], "returnType": "Dinero", "visibility": "public",
  "body": "Dinero total = Dinero.CERO;\nfor (Libro libro : cantidades.keySet()) {\n    total = total.sumar(cantidades.get(libro).totalPara(catalogo.precioDe(libro)));\n}\nreturn total;" }
```

### exposeForBoundary

Genera un accesor `getX()` solo en una clase de frontera aprobada (`boundary.classes`). Registra la exposición para revisión humana.

- **Entrada**: `class` — string — obligatorio; `field` — string — obligatorio (campo de instancia); `justification` — string — obligatorio (una línea, hasta 500 caracteres).
- **Salida**: `applied` con la clase y `.oop-protocol/boundary-exposures.jsonl` (entrada con `"review": "pending"`).
- **Rechazos típicos**: `PRECONDITION_FAILED` (la clase no es de frontera).

---

## 6. Polimorfismo

### defineRole

Crea un rol (interfaz). Necesita al menos 2 implementadores, salvo que sea un puerto aprobado (`roles.approvedPorts`).

- **Entrada**: `name` — string — obligatorio (sin prefijo `I` ni sufijo `Impl`); `messages` — `[{selector, params, returnType}]` — obligatorio (al menos uno); `port` — boolean — opcional; `package` — string — opcional.
- **Salida**: `applied` con el archivo del rol.
- **Rechazos típicos**: `NAMING`, `RESERVED_SELECTOR`, `PORT_NOT_APPROVED`.

Solicitud: `{ "name": "Reloj", "port": true, "messages": [{ "selector": "ahora", "params": [], "returnType": "Instant" }] }`

### addImplementor

Hace que una clase implemente un rol. Agrega cuerpos nuevos o adopta métodos existentes de igual firma.

- **Entrada**: `role` — string — obligatorio; `class` — string — obligatorio; `implementations` — `[{selector, body}]` — opcional (exactamente los mensajes del rol que la clase todavía no define).
- **Salida**: `applied` con la clase modificada.
- **Rechazos típicos**: `PRECONDITION_FAILED` (faltan o sobran implementaciones) y las reglas de cuerpo de `defineMessage`.

---

## 7. Refactorings

### generalizeCollaborator

Cambia el tipo de un colaborador de la clase concreta al rol que implementa. Los puntos de llamada no cambian.

- **Entrada**: `class` — string — obligatorio; `field` — string — obligatorio (campo privado de instancia); `role` — string — obligatorio.
- **Salida**: `applied` con la clase modificada.
- **Rechazos típicos**: `PRECONDITION_FAILED` (el tipo no implementa el rol, o el campo se usa para algo más que enviarle mensajes del rol).

### removeMethod

Borra un método que nadie envía y que no implementa un mensaje de rol o supertipo.

- **Entrada**: `class` — string — obligatorio; `selector` — string — obligatorio; `arity` — entero >= 0 — opcional (obligatorio si el selector está sobrecargado).
- **Salida**: `applied` con la clase modificada.
- **Rechazos típicos**: `PRECONDITION_FAILED` (el método tiene emisores; `evidence.items` los lista).

### Refactorings no disponibles

Las cinco operaciones siguientes están declaradas pero responden `rejected` con `NOT_AVAILABLE_IN_PHASE`. No existe una vía alternativa de escritura.

```json
{ "op": "moveMethod", "status": "rejected", "rule": "NOT_AVAILABLE_IN_PHASE",
  "reason": "La operación moveMethod todavía no está disponible.",
  "required": "Usar una operación disponible; no existe una vía alternativa de escritura.", ... }
```

#### moveMethod

Mueve un método a la clase dueña de los datos que usa. Entrada: `sourceClass`, `method` (selector o selector/aridad), `targetClass` — todos obligatorios.

#### extractClass

Separa campos y métodos de una clase en una clase nueva. Entrada: `sourceClass`, `newName`, `fields[]`, `methods[]`, `responsibility` — todos obligatorios.

#### replaceConditionalWithPolymorphism

Reemplaza un condicional por tipo con un rol y una implementación por caso. Entrada: `class`, `method`, `discriminator` — obligatorios; `roleName` — opcional.

#### replacePrimitiveWithObject

Reemplaza un campo primitivo por un value object. Entrada: `class`, `field`, `valueObjectName` — obligatorios; `operatorMapping` (`{operador: selector}`) — opcional.

#### replaceTypeCodeWithState

Reemplaza un campo código de tipo por un rol de estado. Entrada: `class`, `field`, `stateRoleName` — obligatorios.

#### Cómo lograr el efecto con las operaciones disponibles

| Operación no disponible | Cómo lograr el efecto hoy |
|---|---|
| `moveMethod` | `defineMessage` en la clase destino con el cuerpo adaptado a sus propios datos; cuando el original quede sin emisores, `removeMethod`. Si hay emisores que redirigir, `escalate`. |
| `extractClass` | `defineConcept` (o `defineValueObject`) con la parte extraída; `addCollaborator` en la clase original hacia la nueva; reubicar comportamiento con `defineMessage` + `removeMethod`. Si queda estado que no se puede quitar, `escalate`. |
| `replaceConditionalWithPolymorphism` | `defineRole` con el mensaje que varía; un concepto por caso (`defineConcept` + `addImplementor`); `generalizeCollaborator` del discriminador al rol; reemplazar el método condicional con `removeMethod` + `defineMessage`. |
| `replacePrimitiveWithObject` | `defineValueObject` con el primitivo como campo y operaciones reales; `addCollaborator` con el nuevo tipo. Quitar el campo primitivo original requiere `escalate`. |
| `replaceTypeCodeWithState` | `defineRole` de estado; un concepto por estado con `addImplementor`; `addCollaborator` del rol en la clase. Quitar el código de tipo original requiere `escalate`. |

---

## 8. Control

### validateSession

Valida lo tocado en la sesión y la cierra. Falla si quedan conceptos sin comportamiento, roles con menos de 2 implementadores (salvo puertos aprobados) o clases que no cumplen las reglas.

- **Entrada**: ninguna (`{}`).
- **Salida**: `ok` con `touched` (clases tocadas) y `session: "closed"`; o `rejected` con `PRECONDITION_FAILED` (`INCOMPLETE_CONCEPT`) o `SINGLE_IMPLEMENTOR_ROLE` en `violations`.

### escalate

Pide revisión humana cuando el protocolo no alcanza. Registra la propuesta y no toca código.

- **Entrada**: `reason` — string — obligatorio; `proposedChange` — string — obligatorio.
- **Salida**: `applied` con otra forma: `file` (`.oop-protocol/escalations/<utc>-<opId>.json`, con `status: "pending"`) y `opId`.
- **Rechazos típicos**: `INVALID_INPUT` (texto vacío, largo o con caracteres de control).

### requestApproval

Pide un permiso: una excepción a una regla, un puerto aprobado o una clase de frontera. Nunca concede por sí misma: rige solo si el usuario lo confirma en el diálogo del cliente (elicitation) o con `approve` en la terminal.

- **Entrada**: `kind` — `exception` | `port` | `boundaryClass` — obligatorio; `rule`, `target` — opcionales (con `exception`); `name` — opcional (con `port` y `boundaryClass`); `justification` — string — obligatorio (no vacío, hasta 500 caracteres).
- **Salida**: `{op, status, id, kind}`; `status` es `approved`, `rejected`, `cancelled`, `already_approved` o `pending`. Con `pending` (cliente sin elicitation) crea `.oop-protocol/approvals/pending/<id>.json`.
- **Rechazos típicos**: `INVALID_INPUT`.

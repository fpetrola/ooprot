# OOP Protocol MCP - Resumen

## Qué es

Es un servidor MCP (Model Context Protocol). Es el único canal por el que un agente de IA puede crear o modificar código en el paquete de dominio de un sistema Java (com.empresa.proyecto.domain).

El servidor no ofrece escritura libre: no hay writeFile, patch ni nada equivalente. Ofrece operaciones OOP de alto nivel: definir conceptos, value objects, mensajes, roles y refactorings. Cada operación valida el resultado antes de escribirlo. El objetivo es que el agente no pueda escribir código procedural en el dominio aunque lo intente.

## De dónde sale

Los agentes de IA tienden a generar código procedural:
- clases Service sin estado;
- DTOs con getters y setters;
- switch sobre tipos;
- getters encadenados;
- ids en lugar de referencias.

Revisar después no alcanza. La idea es cambiar el canal de escritura para que la única forma de construir sea con piezas que ya tienen forma OOP. Sobre el código legacy, solo se permiten refactorings que lo acerquen a OOP.

Bases conceptuales:

| Fuente | Uso en el servidor |
|---|---|
| Fowler, Refactoring; Opdyke (precondiciones) | Las operaciones de refactoring y sus precondiciones |
| Lanza y Marinescu, Object-Oriented Metrics in Practice | Las métricas LAA, ATFD, TCC, WOC y WMC, y la detección de Feature Envy, Data Class y God Class |
| Ley de Deméter y Tell, Don't Ask | Las reglas sobre a quién se le envían mensajes y sobre qué se decide |
| Patrón Role Object (Baumer, Riehle) | La guía para modelar pertenencias sin ids |

## Qué se tuvo en cuenta para diseñarlo

1. El agente va a intentar evadirlo. Busca la forma más barata de que una operación sea aceptada. Por eso cada regla mira dónde vive el comportamiento y quién usa qué datos, no palabras clave. Cada regla documenta su evasión más barata y cómo la bloquea; el catálogo está en EVASIONS.md.
2. El punto débil es el cuerpo de los métodos. Ahí se esconde el código procedural. [PARCIAL EN LA FOTO]
3. El código fuente es la fuente de verdad. El servidor opera sobre el AST de los archivos (JavaParser) y no mantiene un modelo paralelo.
4. Cada operación es atómica. Se aplica completa o no se aplica.
5. Los rechazos guían. Cada rechazo devuelve la regla, la evidencia, el motivo y qué hacer.
6. Las decisiones humanas se protegen. Las reglas, los umbrales y las excepciones viven en un required. También lista las evasiones que no sirven (not_valid). [PARCIAL EN LA FOTO]
7. Nunca se debilita una regla para que pase un test. Si una regla rechaza un caso OOP legítimo, se refina la regla y el caso se agrega a los tests.
8. Simplicidad. El servidor no hace commits, no usa Maven y no corre los tests del usuario (D-046). Valida, compila en memoria y escribe. El control final lo hace el CI con el comando check, que vuelve a validar todo el dominio.

Las decisiones están registradas en DECISIONS.md (D-001 a D-155; el cierre de esta versión es D-155).

## Cómo funciona

Cada operación de escritura sigue este pipeline:

```text
1. Guarda      - la config protegida no cambió; el log de auditoría está íntegro
2. Parseo      - los parámetros se validan con JavaParser (sin inyección de código)
3. Precondición - chequeos propios de la operación (la clase existe, el rol cubre los mensajes...)
4. Transformación AST en memoria
5. Reglas      - reglas de cuerpo y de clase, y métricas, sobre el modelo resultante
6. Compilación - javac en memoria
7. Escritura  - atómica (todos los archivos o ninguno) + log de auditoría
```

Si un paso falla, no se escribe nada y se devuelve un rechazo:

```json
{ "op": "defineMessage", "status": "rejected", "rule": "FEATURE_ENVY",
  "evidence": [ {"class": "Cajero", "method": "total", "LAA": 0.0, "ATFD": 4} ],
  "reason": "El método usa 4 datos de 'Carrito' y ninguno propio.",
  "required": "moveMethod(Cajero, total, Carrito) o defineMessage(Carrito, 'total', ...)",
  "not_valid": ["pasar los datos como parámetros sueltos o como Map/DTO", "crear otra clase sin estado"] }
```

Las escrituras se procesan de a una. Una operación típica tarda unos 0,3 s.

## Operaciones

Formas comunes de respuesta (detalle en [OPERACIONES.md](OPERACIONES.md) §2):

- applied: la escritura se aplicó. Trae files, `metrics.before`/`metrics.after` (TCC, WOC, WMC, ATFD por clase), timings (ms por etapa), session (`{"open": true, "pending": N}`: cuántas clases tocadas faltan validar con validateSession; también la trae describeModel) y, si hay, signals.
- rejected: no se escribió nada. Trae rule, evidence, reason, required (qué hacer), not_valid (atajos que no sirven) y violations (todas las violaciones). Una violación que la clase ya tenía antes de la escritura lleva `preexisting: true`.
- ok: respuesta de una consulta o de un validateSession que pasa, con campos propios (un validateSession puede traer signals).
- signals[] (en applied y en el ok de validateSession; solo si hay): avisos que no bloquean, con la misma forma que los elementos de violations (rule, subcode, severity `warning` o `human_review`, evidence, reason, required, not_valid). La escritura ya se hizo: son para leer y, si corresponde, corregir. También quedan en la bitácora.

Ejemplo de signals en una escritura aplicada:

```json
{ "op": "defineConcept", "status": "applied", "files": ["..."], "metrics": { ... }, "timings": { ... },
  "signals": [ { "rule": "ANTI_FRAGMENTATION", "subcode": "TRIVIAL_PRIVATE_METHODS", "severity": "human_review",
                 "evidence": [ ... ], "reason": "...", "required": "...", "not_valid": [ ... ] } ] }
```

Los ejemplos usan el dominio TusLibros y son respuestas reales abreviadas (...).

### Consultas (solo lectura)

#### describeModel

Lista los conceptos, sus responsabilidades, colaboradores, mensajes y roles.

Entrada: package - string - opcional - limita la lista a un paquete del dominio.

Salida: ok con classes[]: class, name, package, kind (CLASS / INTERFACE), responsibility, extends, implements, collaborators, messages[{selector, arity, params, returns, static}].

Ejemplo:

Solicitud:

```json
{}
```

Respuesta:

```json
{ "op": "describeModel", "status": "ok", "classes": [
    { "name": "Cajero", "kind": "CLASS", "responsibility": "Cobra el total de un carrito con un medio de pago.",
      "messages": [{ "selector": "cobrar", "arity": 2, "params": ["Carrito", "MedioDePago"], "returns": "Dinero", "static": false}], ... }, ... ] }
```

#### readSource

Devuelve el código de una clase del dominio.

Entrada: class - string - obligatorio - nombre de la clase.

Salida: ok con class (nombre calificado) y source (texto del archivo). Una clase fuera del dominio responde INVALID_INPUT.

Ejemplo:

Solicitud:

```json
{ "class": "SesionDeCarrito" }
```

Respuesta:

```json
{ "op": "readSource", "status": "ok", "class": "com.empresa.proyecto.domain.SesionDeCarrito", "source": "..." }
```

#### smells

Lista los problemas de una clase y el refactoring que resuelve cada uno.

Entrada: class - string - obligatorio - nombre de la clase.

Salida: ok con smells[]; cada uno trae smell (la regla), subcode, member, evidence, reason y suggestion{refactoring, target, hint}.

Ejemplo:

Solicitud:

```json
{ "class": "SesionDeCarrito" }
```

Respuesta:

```json
{ "op": "smells", "status": "ok", "class": "com.empresa.proyecto.domain.SesionDeCarrito", "smells": [] }
```

### Modelado

#### defineConcept

Crea un concepto: una clase final con una responsabilidad, sus colaboradores y sus mensajes.

Entrada:
- name - string - obligatorio - sustantivo del dominio (no "Service", "Manager", "Helper").
- responsibility - string - obligatorio - una oración corta, sin conectores.
- collaborators - [{name, type, internal?, initial?}] - obligatorio (puede ser []) - tipos del dominio, `java.time.*` o colecciones de ellos. internal lo hace estado propio, no parámetro del constructor.
- messages - [{selector, params, returnType, body, visibility?}] - opcional - mensajes iniciales. Sin mensajes, el concepto queda incompleto.
- package - string - opcional.

Salida: applied con el archivo nuevo. Rechazos típicos: NAMING, PRIMITIVE_COLLABORATOR, ANTI_FRAGMENTATION.

Ejemplo:

Solicitud:

```json
{ "name": "Catalogo", "responsibility": "Conoce el precio de cada libro que vende la librería.",
  "collaborators": [{ "name": "precios", "type": "Map<Libro, Dinero>", "internal": true }],
  "messages": [{ "selector": "registrar", "params": ["Libro", { "name": "precio", "type": "Dinero" }], "returnType": "void", "body": "precios.put(libro, precio);" },
               { "selector": "precioDe", "params": ["Libro"], "returnType": "Dinero", "body": "return precios.get(libro);" }] }
```

Respuesta:

```json
{ "op": "defineConcept", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Catalogo.java"],
    "metrics": {"before": {}, "after": {"...Catalogo": {"tcc": 1.0, "woc": 1.0, "wmc": 4, "atfd": 0, ...}}}, "timings": {} }
```

#### defineValueObject

Crea un value object inmutable, con igualdad por valor, invariantes y al menos una operación real.

Entrada:
- name - string - obligatorio.
- fields - [{name, type}] - obligatorio - campos (pueden ser primitivos, String, BigDecimal).
- invariants - [string] - obligatorio (puede ser []) - expresiones booleanas que valida el constructor.
- operations - [{selector, params, returnType, body, visibility?}] - obligatorio - al menos una que no sea accesor ni comparación.
- constants - [{name, args}] - opcional - constantes public static final.
- factories - [{selector, params, body}] - opcional - métodos de fábrica estáticos.
- package - string - opcional.

Salida: applied con el archivo nuevo. Rechazos típicos: EMPTY_VALUE_OBJECT, NAMING, PRECONDITION_FAILED (MUTABLE_VO_FIELD).

Ejemplo:

Solicitud:

```json
{ "name": "Dinero", "fields": [{ "name": "monto", "type": "BigDecimal" }], "invariants": ["monto.signum() >= 0"],
  "operations": [{ "selector": "sumar", "params": [{ "name": "otro", "type": "Dinero" }], "returnType": "Dinero",
                 "body": "return new Dinero(monto.add(otro.monto));" }],
  "constants": [{ "name": "CERO", "args": ["BigDecimal.ZERO"] }] }
```

Respuesta:

```json
{ "op": "defineValueObject", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Dinero.java"],
    "metrics": {"before": {}, "after": {"...Dinero": {"tcc": 1.0, "woc": 1.0, "wmc": 5, "atfd": 0, ... }}}, "timings": {} }
```

#### addCollaborator

Agrega un colaborador a una clase y reescribe los `new Clase(...)` que la construyen.

Entrada:
- class - string - obligatorio - clase destino.
- name - string - obligatorio - nombre del campo.
- type - string - obligatorio - mismas reglas que en defineConcept.
- constructorArgs - {dueño: expresión} - opcional - argumento para cada punto de llamada; la clave es la clase (o el archivo) que contiene el new.
- internal - boolean - opcional - estado propio, sin parámetro de constructor.
- initial - string - opcional - solo con internal sobre un tipo del dominio (Tipo.CONSTANTE o new Tipo(literales)); en una colección, List.of(...) o Set.of(...) de esos valores (D-161).

Salida: applied con la clase y los archivos de los puntos de llamada. Rechazos típicos: PRIMITIVE_COLLABORATOR, PRECONDITION_FAILED (falta constructorArgs), COMPILE_FAILED.

Ejemplo:

Solicitud:

```json
{ "class": "SesionDeCarrito", "name": "cajero", "type": "Cajero", "constructorArgs": {"Libreria": "cajero"} }
```

Respuesta:

```json
{ "op": "addCollaborator", "status": "applied",
    "files": ["src/main/java/com/empresa/proyecto/domain/Libreria.java", "src/main/java/com/empresa/proyecto/domain/SesionDeCarrito.java"],
    "metrics": {"after": {"...Libreria": {"tcc": 1.0, "wmc": 2, ... }, "...SesionDeCarrito": {"tcc": 1.0, "wmc": 3, ... }}}, ... }
```

### Comportamiento

#### defineMessage

Agrega un mensaje (método) a una clase. El cuerpo pasa por toda la validación. No existe una operación para agregar getters o setters.

Entrada:
- class - string - obligatorio - clase destino.
- selector - string - obligatorio - verbo de negocio (no `get*`/`set*`/`is*`, equals, hashCode, toString).
- params - [{name, type}] - obligatorio (puede ser []).
- returnType - string - obligatorio - void o un tipo.
- body - string - obligatorio - solo las sentencias del cuerpo.
- visibility - public | private - obligatorio.

Salida: applied con la clase modificada. Rechazos típicos: RESERVED_SELECTOR, LAW_OF_DEMETER, COMPILE_FAILED.

Ejemplo:

Solicitud:

```json
{ "class": "Carrito", "selector": "total", "params": [], "returnType": "Dinero", "visibility": "public",
  "body": "Dinero total = Dinero.CERO;\nfor (Libro libro : cantidades.keySet()) {\n    total = total.sumar(cantidades.get(libro).totalPara(catalogo.precioDe(libro)));\n}\nreturn total;" }
```

Respuesta:

```json
{ "op": "defineMessage", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Carrito.java"],
    "metrics": {"before": {"...Carrito": {}}, "after": {"...Carrito": {"tcc": 1.0, "woc": 1.0, "wmc": 5, "atfd": 0}}}, ... }
```

#### redefineMessage

Reemplaza el cuerpo de un método existente. El cuerpo nuevo pasa por toda la validación, como una escritura nueva; firma, visibilidad, anotaciones y Javadoc no cambian. Versión 2 (D-156 a D-158).

Entrada:
- class - string - obligatorio - clase.
- method - string - obligatorio - selector, o selector/aridad si está sobrecargado (`decode/1`).
- body - string - obligatorio - solo las sentencias del cuerpo nuevo.
- intent - `refactor` | `change` - obligatorio - `refactor` declara que el comportamiento no cambia (declaración no verificada: el servidor no ejecuta el dominio); `change` declara que cambia.
- reason - string - obligatorio con `change`.
- responsibility - string - opcional, solo con `change` - la responsabilidad nueva de la clase (P-36, provisoria).

Salida: applied con la clase modificada y `redefinition` (`class`, `method`, `intent`, `reason`, `notice`, `previousBody`, `body`; queda igual en la bitácora); `next` sugiere `removeMethod` para lo que quedó sin emisores. Rechazos: PRECONDITION_FAILED (`METHOD_NOT_FOUND`, `OVERLOADED_SELECTOR`, `ABSTRACT_MESSAGE`, `GENERATED_MEMBER`, `SAME_BODY`, `MISSING_REASON`, `PREEXISTING_DEBT`: con deuda en la clase, solo se aplica si la redefinición la quita del método) y cualquier regla que rechazaría el mismo cuerpo en `defineMessage`. `validateSession` lista las redefiniciones de la sesión (`redefinitions`) y las de `change` en `behaviorChanges`.

Ejemplo:

Solicitud:

```json
{ "class": "Tarjeta", "method": "admite", "body": "return limite.cubre(importe.sumar(importe));", "intent": "change",
  "reason": "el banco retiene el doble del importe" }
```

Respuesta:

```json
{ "op": "redefineMessage", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Tarjeta.java"],
    "metrics": {"before": {"...Tarjeta": {"wmc": 2, ...}}, "after": {"...Tarjeta": {"wmc": 2, ...}}},
    "redefinition": {"class": "Tarjeta", "method": "admite/1", "intent": "change", "reason": "el banco retiene el doble del importe",
        "notice": "intent: change queda registrado como cambio de comportamiento (validateSession lo lista en behaviorChanges): el servidor no ejecuta el dominio: corré los tests del proyecto.",
        "previousBody": "{\n    return limite.cubre(importe);\n}", "body": "{\n    return limite.cubre(importe.sumar(importe));\n}"}, ... }
```

#### exposeForBoundary

No está en esta versión: no se registra (D-151, pendiente del usuario; D-155). Lo que sigue es el diseño previsto para la Fase 10.

Genera un accesor getX() solo en una clase de frontera aprobada (boundary.classes). Registra la exposición para revisión humana.

Entrada:
- class - string - obligatorio - clase de frontera.
- field - string - obligatorio - campo de instancia.
- justification - string - obligatorio - una línea, hasta 500 caracteres.

Salida: applied con la clase y `.oop-protocol/boundary-exposures.jsonl` (entrada con "review": "pending"). Rechazo típico: PRECONDITION_FAILED (la clase no es de frontera).

Ejemplo:

Solicitud:

```json
{ "class": "Dinero", "field": "monto", "justification": "El adaptador REST serializa importes en JSON." }
```

Respuesta:

```json
{ "op": "exposeForBoundary", "status": "applied",
    "files": [".oop-protocol/boundary-exposures.jsonl", "src/main/java/com/empresa/proyecto/domain/Dinero.java"], ... }
```

### Polimorfismo

#### defineRole

Crea un rol (interfaz). Necesita al menos 2 implementadores, salvo que sea un puerto aprobado (roles.approvedPorts).

Entrada:
- name - string - obligatorio - sin prefijo I ni sufijo Impl.
- responsibility - string - obligatorio - el papel que cumplen sus implementadores, en una oración (queda como Javadoc).
- messages - [{selector, params, returnType}] - obligatorio - al menos un mensaje; sin selectores repetidos.
- port - boolean - opcional - true para un puerto (rol hacia el exterior).
- package - string - opcional.

Salida: applied con el archivo del rol; el rol queda pendiente hasta tener 2 implementadores (lo controla validateSession). Rechazos típicos: NAMING, RESERVED_SELECTOR, PORT_NOT_APPROVED, INVALID_INPUT (rol sin mensajes), PRECONDITION_FAILED (un mensaje sin parámetros que devuelve un dato y no un objeto del dominio: un getter en el rol).

Ejemplo:

Solicitud:

```json
{ "name": "Reloj", "responsibility": "Da la hora actual.", "port": true,
  "messages": [{ "selector": "ahora", "params": [], "returnType": "Instant" }] }
```

Respuesta:

```json
{ "op": "defineRole", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Reloj.java"], ... }
```

#### addImplementor

Hace que una clase implemente un rol. Agrega cuerpos nuevos o adopta métodos existentes de igual firma.

Entrada:
- role - string - obligatorio - rol.
- class - string - obligatorio - clase.
- implementations - [{selector, body}] - opcional - exactamente los mensajes del rol que la clase todavía no define.

Salida: applied con la clase modificada; completa un concepto incompleto y un rol pendiente. Rechazos típicos: PRECONDITION_FAILED (faltan o sobran implementaciones, un cuerpo que es un getter, que devuelve tal cual un parámetro del tipo del rol o que lanza UnsupportedOperationException) y las reglas de cuerpo de defineMessage. Un mensaje sin parámetros contestado con una constante se aplica con la señal TYPE_FLAG (revisión humana).

Ejemplo:

Solicitud:

```json
{ "role": "MedioDePago", "class": "ValeDeRegalo", "implementations": [{ "selector": "admite", "body": "return saldo.cubre(importe);" }] }
```

Respuesta:

```json
{ "op": "addImplementor", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/ValeDeRegalo.java"], ... }
```

### Refactorings

#### generalizeCollaborator

Cambia el tipo de un colaborador de la clase concreta al rol que implementa. Los puntos de llamada no cambian.

Entrada:
- class - string - obligatorio - clase que tiene el campo.
- field - string - obligatorio - campo privado de instancia.
- role - string - obligatorio - rol que implementa el tipo actual del campo.

Salida: applied con la clase modificada. Rechazo típico: PRECONDITION_FAILED (el tipo no implementa el rol, o el campo se usa para algo más que enviarle mensajes del rol).

Ejemplo:

Solicitud:

```json
{ "class": "Cliente", "field": "medioPreferido", "role": "MedioDePago" }
```

Respuesta:

```json
{ "op": "generalizeCollaborator", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Cliente.java"], ... }
```

#### removeMethod

Borra un método que nadie envía y que no implementa un mensaje de rol o supertipo.

Entrada:
- class - string - obligatorio - clase.
- selector - string - obligatorio - selector.
- arity - integer >= 0 - opcional - obligatorio si el selector está sobrecargado.

Salida: applied con la clase modificada. Rechazo típico: PRECONDITION_FAILED (el método tiene emisores; `evidence.items` los lista).

Ejemplo:

Solicitud:

```json
{ "class": "Carrito", "selector": "contiene" }
```

Respuesta:

```json
{ "op": "removeMethod", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Carrito.java"],
    "metrics": {"before": {"...Carrito": {"wmc": 6, ...}}, "after": {"...Carrito": {"wmc": 5, ...}}}, ... }
```

#### removeClass

Quita del dominio una clase o un rol que nadie usa (Versión 2, tramo 12b, D-166). La bitácora guarda el fuente borrado.

Entrada:
- class - string - obligatorio - clase o rol.

Salida: applied con el archivo borrado y `removed` (`class`, `source`: el fuente completo, igual en la bitácora). Rechazos: PRECONDITION_FAILED (`CLASS_NOT_FOUND`; `ROLE_WITH_IMPLEMENTORS`; `REFERENCED`: `evidence.items` lista cada uso en todo `src/`, como `Clase:línea` en el dominio y `archivo:línea` fuera). Una clase con deuda se puede quitar. Borrar el archivo por fuera del protocolo es `OUT_OF_CHANNEL` (ver validateSession).

Ejemplo:

Solicitud:

```json
{ "class": "Carrito" }
```

Respuesta:

```json
{ "op": "removeClass", "status": "applied", "files": ["src/main/java/com/empresa/proyecto/domain/Carrito.java"],
    "metrics": {"before": {"...Carrito": {"wmc": 4, ...}}, "after": {}},
    "removed": {"class": "com.empresa.proyecto.domain.Carrito", "source": "package com.empresa.proyecto.domain; ..."}, ... }
```

#### replaceTypeCodeWithState

Reemplaza un código de tipo ordinal (el value object que marca TYPE_CODE) por un rol de estado con un implementador por constante, en todo el dominio y en una sola escritura (Fase 9b). Conserva el comportamiento: si algo no se puede trasladar sin cambiar su significado, no escribe nada y lo dice.

Entrada:
- class - string - obligatorio - la clase dueña del campo.
- field - string - obligatorio - el campo cuyo tipo declarado es exactamente el código de tipo.
- stateRoleName - string - obligatorio - el rol de estado; puede llamarse como el código de tipo.
- responsibility - string - opcional - la del rol; por defecto, el Javadoc del código de tipo.
- states - [{constant, name?, responsibility}] - opcional - por constante: el nombre del implementador (por defecto se deriva: EN_CAMINO da EnCamino) y su responsabilidad, obligatoria para cada constante.

Salida: applied con las clases creadas (el rol y un implementador por constante), modificadas (el dueño delega en el estado; cada `Tipo.CONSTANTE` pasa a `new Caso()`) y borradas (el código de tipo, salvo que el rol se llame igual y lo reemplace). Rechazo típico: PRECONDITION_FAILED con todos los impedimentos juntos, cada uno con `evidence.items` (por ejemplo CASE_COMPARISON por `estado.equals(consultado)`, que se resuelve quitando el método con removeMethod; EXTERNAL_USE si un test fuera del dominio nombra las constantes). Ver [OPERACIONES.md](OPERACIONES.md).

Ejemplo (el dominio de envíos de la corrida real, después de `removeMethod` de `Envio.estaEn`):

Solicitud:

```json
{ "class": "Envio", "field": "estado", "stateRoleName": "EstadoEnvio",
  "responsibility": "Decide cómo sigue el recorrido de un envío.",
  "states": [
    { "constant": "ASIGNADO", "responsibility": "Espera que el repartidor retire el paquete." },
    { "constant": "RETIRADO", "responsibility": "Tiene el paquete en manos del repartidor." },
    { "constant": "EN_CAMINO", "responsibility": "Lleva el envío hacia su destino." },
    { "constant": "ENTREGADO", "responsibility": "Cierra el recorrido de un envío que llegó a destino." } ] }
```

Respuesta:

```json
{ "op": "replaceTypeCodeWithState", "status": "applied",
    "files": ["src/main/java/com/empresa/proyecto/domain/Asignado.java",
      "src/main/java/com/empresa/proyecto/domain/EnCamino.java",
      "src/main/java/com/empresa/proyecto/domain/Entregado.java",
      "src/main/java/com/empresa/proyecto/domain/Envio.java",
      "src/main/java/com/empresa/proyecto/domain/EstadoEnvio.java",
      "src/main/java/com/empresa/proyecto/domain/Retirado.java"],
    "metrics": {"before": {"...EstadoEnvio": {"wmc": 8, ...}}, "after": {"...Asignado": {"wmc": 3, ...}}}, ... }
```

Queda `Envio` con `private EstadoEnvio estado = new Asignado();` y `estado = estado.retirar();`; `Asignado.retirar()` devuelve `new Retirado()` y los otros tres estados lanzan `IllegalStateException("Transición de estado inválida")`, como hacía `avanzarA`.

#### parameterizeClasses

Reemplaza un grupo de clones (los de PARAMETERIZABLE_CLONES) por una sola clase que recibe al construirse lo que cambiaba entre ellos (Versión 2, tramo 12f, D-168). Reescribe cada `new Clon()` del dominio y borra los clones, en una sola escritura.

Entrada:
- classes - [string] - obligatorio - las clases de `evidence.group`.
- newName - string - obligatorio.
- parameters - [{name, type?}] - obligatorio - uno por lugar de hueco, en el orden de `evidence.holes`.
- responsibility - string - obligatorio.

Salida: applied con la clase nueva (value object si los clones no tenían estado y todos los huecos son literales o constantes; concepto si no), las clases reescritas y los clones borrados, y `parameterized` (`class`, `stereotype`, `replaced`, `parameters`, `rewrittenIn`). Rechazos: PRECONDITION_FAILED, todos juntos (`NOT_A_CLONE_GROUP`, `PARALLEL_SELECTOR`, `COLLABORATOR_HOLE`, `PARAMETER_COUNT`, `NAME_COLLISION`, `TYPED_USE`, `CONSTRUCTOR_WITH_ARGUMENTS`, `EXTERNAL_USE`, `PRIMITIVE_PARAMETER`). Un selector paralelo se resuelve antes con el mensaje unificado del receptor (`defineMessage`) y `redefineMessage` en cada clon.

Ejemplo (las condiciones del Z80 después de redefinirlas con `Flags.matches(Flag, boolean)`):

Solicitud:

```json
{ "classes": ["IfZero", "IfNotZero", "IfCarry", "IfNoCarry"], "newName": "FlagCondition",
  "parameters": [{"name": "flag"}, {"name": "expected"}],
  "responsibility": "Se cumple cuando una bandera tiene el valor esperado." }
```

Respuesta:

```json
{ "op": "parameterizeClasses", "status": "applied",
    "files": [".../z80/FlagCondition.java", ".../z80/IfZero.java", ".../z80/IfNotZero.java", ".../z80/IfCarry.java", ".../z80/IfNoCarry.java"],
    "parameterized": {"class": "FlagCondition", "stereotype": "value_object",
        "replaced": ["IfZero", "IfNotZero", "IfCarry", "IfNoCarry"], "parameters": ["flag", "expected"], "rewrittenIn": []}, ... }
```

#### replaceConditionalWithPolymorphism

Reemplaza un condicional por el tipo de un discriminador (instanceof, switch por patrón, bandera de tipo) por un mensaje nuevo de su rol, con una versión por implementador, en una sola escritura. Hacia un rol existente: el tipo declarado del discriminador es un rol del dominio y sus implementadores son los casos (D-117).

Entrada: class - string - obligatorio; method - string (selector o selector/aridad) - obligatorio; discriminator - string (parámetro del método o campo de la clase) - obligatorio; roleName - string - opcional (si se da, el tipo del discriminador); selector - string - opcional (el nombre del mensaje nuevo; por defecto, el del método); responsibility - string - opcional (reservado para crear un rol nuevo, que todavía no está disponible).

Salida: applied con el rol, cada implementador y la clase en files, y next (los pasos que siguen); o rejected con PRECONDITION_FAILED y todos los impedimentos juntos (UNFOLDABLE_TEST, OWNER_STATE_IN_BRANCH, OVERLOAD_BY_CASE, SELECTOR_COLLISION, entre otros; OPERACIONES.md los detalla). Conserva el comportamiento: cada implementador recibe el método especializado para su caso, con el discriminador reemplazado por this; si algo no se puede trasladar sin cambiar el significado, no escribe nada.

Ejemplo:

Solicitud:

```json
{ "class": "Cajero", "method": "cobrar", "discriminator": "medio", "roleName": "MedioDePago" }
```

Respuesta:

```json
{ "op": "replaceConditionalWithPolymorphism", "status": "applied",
    "files": ["src/main/java/com/empresa/proyecto/domain/Cajero.java",
      "src/main/java/com/empresa/proyecto/domain/Efectivo.java",
      "src/main/java/com/empresa/proyecto/domain/MedioDePago.java",
      "src/main/java/com/empresa/proyecto/domain/Tarjeta.java",
      "src/main/java/com/empresa/proyecto/domain/ValeDeRegalo.java"],
    "next": [{"operation": "validateSession", "reason": "..."}, ...], ... }
```

El último elemento de `next` (`{"assumption": "NON_NULL_DISCRIMINATOR", "discriminator": "medio", "reason": ...}`) declara el supuesto de que el discriminador nunca es null (D-120, decisión del usuario): si llega null de afuera, el método ahora lanza `NullPointerException`. Un cuerpo que pregunta si el discriminador es null se rechaza con `UNFOLDABLE_TEST`.

Queda `Cajero.cobrar` en `return medio.cobrar(carrito, envio);`; `MedioDePago` declara `Dinero cobrar(Carrito carrito, Dinero envio)` (el campo `final` que el cuerpo leía pasa como parámetro) y `Tarjeta.cobrar` devuelve `this.conRecargo(carrito.total())`, lo que hacía la rama de `medio instanceof Tarjeta tarjeta`.

#### replacePrimitiveWithObject

Reemplaza el campo de texto de una clase (concepto o value object) por un value object existente (cuyo único campo es el texto) o nuevo, en todo el dominio y en una sola escritura (D-153). Es la salida de la deuda de PRIMITIVE_RECOGNITION (D-152).

Entrada: class - string - obligatorio; field - string (campo privado de texto) - obligatorio; valueObjectName - string - obligatorio; operatorMapping - {operador: selector} - opcional (claves equals, equalsIgnoreCase, compareTo, compareToIgnoreCase, contentEquals, ==, !=; cada comparación del campo necesita la suya).

Salida: applied con las clases tocadas en files y next (validateSession y los supuestos WRAPPED_VALUES, GUARD_MOVED y COMPARISON_DELEGATED); o rejected con PRECONDITION_FAILED y todos los impedimentos juntos (UNMAPPED_COMPARISON, MAPPING_MISMATCH, UNTRANSLATABLE_USE, MESSAGE_EXISTS, EXTERNAL_USE, entre otros; OPERACIONES.md los detalla). Reescribe el constructor y cada construcción del dominio, traslada cada comparación del campo al mensaje del value object, cambia los parámetros de texto comparados y propaga el tipo a los emisores que solo pasan el texto; donde el texto se usa para otra cosa, lo envuelve.

Ejemplo:

Solicitud:

```json
{ "class": "Parada", "field": "ciudad", "valueObjectName": "Ciudad", "operatorMapping": {"equalsIgnoreCase": "esLaMisma"} }
```

Respuesta:

```json
{ "op": "replacePrimitiveWithObject", "status": "applied",
    "files": ["src/main/java/com/empresa/proyecto/domain/Ciudad.java",
      "src/main/java/com/empresa/proyecto/domain/Empresa.java",
      "src/main/java/com/empresa/proyecto/domain/Parada.java",
      "src/main/java/com/empresa/proyecto/domain/Recorrido.java"],
    "next": [{"operation": "validateSession", "reason": "..."}, ...], ... }
```

Queda `Parada(Ciudad ciudad, int kilometro)` con `estaEn(Ciudad nombre) { return ciudad.esLaMisma(nombre); }` (la guarda del texto sale: `Ciudad` ya la tiene), `Ciudad.ubicarEn` construye `new Parada(this, kilometro)`, `Recorrido.conecta(Ciudad, Ciudad)` y `Empresa.buscar(Ciudad, Ciudad)`; `Recorrido.kilometrosEntre(String, String)` sigue con texto porque lo muestra en su excepción, y envuelve: `conecta(new Ciudad(origen), new Ciudad(destino))`.

Las dos operaciones siguientes están declaradas pero hoy responden NOT_AVAILABLE_IN_PHASE. No existe una vía alternativa de escritura; [OPERACIONES.md](OPERACIONES.md) indica cómo lograr cada efecto con las operaciones disponibles o con escalate, y la evidencia del rechazo lo repite (operation, alternative). Validan la entrada antes de rechazar: un argumento que falta, que sobra o un nombre que no parsea es INVALID_INPUT.

#### moveMethod

Mueve un método a la clase dueña de los datos que usa.

Entrada: sourceClass - string - obligatorio; method - string (selector o selector/aridad) - obligatorio; targetClass - string - obligatorio.

Salida: hoy responde NOT_AVAILABLE_IN_PHASE.

Ejemplo:

Solicitud:

```json
{ "sourceClass": "Cajero", "method": "total", "targetClass": "Carrito" }
```

Respuesta:

```json
{ "op": "moveMethod", "status": "rejected", "rule": "NOT_AVAILABLE_IN_PHASE",
    "reason": "La operación moveMethod todavía no está disponible.",
    "required": "Usar una operación disponible; no existe una vía alternativa de escritura.", ... }
```

#### extractClass

Separa campos y métodos de una clase en una clase nueva.

Entrada: sourceClass - string - obligatorio; newName - string - obligatorio; fields - [string] - obligatorio; methods - [string] - obligatorio; responsibility - string - obligatorio.

Salida: hoy responde NOT_AVAILABLE_IN_PHASE.

Ejemplo:

Solicitud:

```json
{ "sourceClass": "Carrito", "newName": "Renglones", "fields": ["cantidades"], "methods": ["agregar"],
  "responsibility": "Conoce cuántas unidades de cada libro hay en el carrito." }
```

Respuesta:

```json
{ "op": "extractClass", "status": "rejected", "rule": "NOT_AVAILABLE_IN_PHASE", ... }
```

### Control

#### validateSession

Valida lo tocado en la sesión y la cierra. Falla si quedan conceptos sin comportamiento, roles con menos de 2 implementadores (salvo puertos aprobados) o clases que no cumplen las reglas.

Entrada: ninguna ({}).

Salida: ok con touched (clases tocadas desde el último cierre, por nombre calificado), session: "closed" y, si hay, signals; o rejected con PRECONDITION_FAILED (INCOMPLETE_CONCEPT), las violaciones de las reglas sobre las clases tocadas o SINGLE_IMPLEMENTOR_ROLE en violations, y la sesión sigue abierta. La sesión se reconstruye desde la bitácora: sobrevive a un reinicio del servidor. Si la bitácora tiene una línea ilegible, la sesión es desconocida (session.known: false) y validateSession evalúa todo el dominio; su cierre trae scope: "domain". Si en la sesión hubo redefineMessage, el ok trae redefinitions (class, method, intent, reason) y, de las de intent change, behaviorChanges (informativo, no bloquea). Versión 2: si el dominio cambió fuera del protocolo (falta, sobra o cambió un `.java` respecto de la huella `.oop-protocol/tree.json`), rejected con OUT_OF_CHANNEL hasta que un humano reconcilie con `oopprotocol accept-tree` (cada escritura lo trae como señal); y el ok trae como señales UNREACHABLE/CONCEPT y UNREACHABLE/MESSAGE (lo que nadie construye o envía en todo `src/`).

Ejemplo:

Solicitud:

```json
{}
```

Respuesta:

```json
{ "op": "validateSession", "status": "ok", "touched": ["...Cajero", "...Carrito", "...Catalogo", ..., "...ValeDeRegalo"], "session": "closed" }
```

#### escalate

Pide revisión humana cuando el protocolo no alcanza. Registra la propuesta y no toca código.

Entrada:
- reason - string - obligatorio - por qué hace falta.
- proposedChange - string - obligatorio - qué cambio propone.

Salida: applied con otra forma: file (`.oop-protocol/escalations/<utc>-<opId>.json`, con `status: "pending"`) y opId. Rechazo típico: INVALID_INPUT (texto vacío, de más de 2000 caracteres, con caracteres de control salvo salto de línea y tabulación, o con caracteres de formato o separadores de línea Unicode). `\r\n` se normaliza a `\n`.

Ejemplo:

Solicitud:

```json
{ "reason": "Hace falta notificar cada venta a contabilidad y el puerto Notificador no está aprobado.",
  "proposedChange": "Agregar Notificador a roles.approvedPorts y definir el rol con avisarVenta(Dinero importe)." }
```

Respuesta:

```json
{ "op": "escalate", "status": "applied", "file": ".oop-protocol/escalations/20261211T203443Z-3c2f41ce-....json", "opId": "3c2f41ce-..." }
```

#### requestApproval

No está en esta versión: no se registra (Fase 10). Lo que sigue es el diseño previsto.

Pide un permiso: una excepción a una regla, para un objetivo, un puerto aprobado o una clase de frontera. Nunca concede por sí misma: rige solo si el usuario lo confirma en el diálogo del cliente o con approve en la terminal.

Entrada:
- kind - exception | port | boundaryClass - obligatorio - qué se pide.
- rule - string - opcional; se usa con exception - regla a exceptuar.
- target - string - opcional; se usa con exception - Clase o Clase#miembro.
- name - string - opcional; se usa con port y boundaryClass - nombre simple del tipo.
- justification - string - obligatorio - no vacío, hasta 500 caracteres.

Salida: {op, status, id, kind}; status es approved, rejected, cancelled, already_approved o pending. Con pending (cliente sin elicitation), crea `.oop-protocol/approvals/pending/<id>.json` y agrega instrucciones. Una entrada inválida responde rejected con INVALID_INPUT.

Ejemplo (PasarelaDePagos ya está en `roles.approvedPorts`; respuesta según el código, no ejecutada):

Solicitud:

```json
{ "kind": "port", "name": "PasarelaDePagos", "justification": "Adaptador de cobro externo del PSP." }
```

Respuesta:

```json
{ "op": "requestApproval", "status": "already_approved", "id": "...", "kind": "port" }
```

## Reglas de esta versión

Catálogo completo, con subcódigos, en el plan (§5.6) y en `CHANGELOG.md`. `error` bloquea; `human_review` viaja en signals.

| Regla | Qué rechaza | Severidad |
|---|---|---|
| NAMING | Sufijos, prefijos y palabras de servicio (`Service`, `Manager`, `Helper`, `Impl`, `I`...); responsabilidad vacía, genérica, larga o con conectores; nombres simples repetidos | error |
| RESERVED_SELECTOR | `get*`/`set*`/`is*`, `equals`, `hashCode`, `toString` escritos a mano | error |
| PRIMITIVE_COLLABORATOR | Colaboradores primitivos, `String`, `Object`, wrappers, mapas o colecciones de ellos en un concepto | error |
| EMPTY_VALUE_OBJECT | Value object sin una operación real (solo comparar, convertir o derivar trivialmente) | error |
| TYPE_CODE | Value object que es un código de tipo (constantes enteras que se comparan) | error |
| BODY_SUBSET | `instanceof`, patrones, casts, `getClass`, `null`, `System.*`, estáticas fuera de la lista, clases locales o anónimas, concurrencia | error |
| TYPE_DISPATCH | Despacho por tipo: cadena de comparaciones de un discriminador, mapa de funciones, ramificar sobre una bandera o una etiqueta de un rol, igualdad con un implementador | error (entero o carácter contra literales, enum ajeno: señal) |
| INTERNAL_LOOKUP_AS_COLLABORATION | Buscar un objeto del dominio por un valor, una posición o una clave, o devolver una ficha para buscarlo después | error |
| FEATURE_ENVY, DATA_CLASS, GOD_CLASS | Métricas de Lanza y Marinescu (ATFD, LAA, FDP, WOC, WMC, TCC) | error (clase dios sin datos ajenos: señal) |
| ANTI_FRAGMENTATION | Concepto sin estado que calcula con datos sueltos (Service renombrado) | error (coordinador sin estado y privados triviales: señal) |
| TYPE_FLAG | El lado del rol de una bandera o etiqueta de tipo | señal |
| DISGUISED_ACCESSOR | Getters y setters disfrazados que la precondición no ve (lado del lector) | señal |
| LAW_OF_DEMETER | Mensajes a extraños | error |
| DISGUISED_IDENTITY | Id encubierto en un value object, o guardado en lugar del objeto | error por puntaje (debajo del umbral: señal) |
| PRIMITIVE_RECOGNITION | Un texto que reconoce algo del dominio comparado en un value object o pasado por parámetro | error |
| PARAMETERIZABLE_CLONES | Hermanas iguales salvo un dato (literal, constante, colaborador o selector paralelo: el segmento que cambia nombra un campo o constante del receptor, o constantes de un mismo tipo del dominio, D-170): `CONSTANT_HOLES`, `RECEIVER_HOLES`; salida `parameterizeClasses` | error (la deuda anterior no congela las clases, D-163) |
| PER_FIELD_MESSAGES | Mensajes de una clase iguales salvo el campo propio que nombran (`loadAImmediate`/`loadBImmediate`) | señal |
| PRECONDITION_FAILED/ACCESSOR | Un mensaje que solo devuelve o solo asigna estado, con cualquier nombre o forma | error |
| INCOMPLETE_CONCEPT, SINGLE_IMPLEMENTOR_ROLE | Al cerrar la sesión: concepto sin mensajes públicos; rol con menos de dos implementadores | error |

No entran en esta versión (siguiente versión, tramos 8c a 8f): DATA_BAG, STATIC_UTILITY, DEAD_STATE, el colaborador funcional, la identidad residual y los ajustes de clase dios y métricas.

## Qué queda fuera del servidor

- Código fuera del dominio, como adaptadores, infraestructura y la traducción de ids externos a objetos. Lo escribe el agente con sus herramientas normales.
- Tests y commits. Los hacen el usuario, el IDE o el CI.
- Config protegida: reglas, umbrales y excepciones. Solo la edita un humano.
- CI. El comando `java -jar oopprotocol.jar check` (previsto, Fase 11; en esta versión el jar solo tiene `serve`) volvería a validar todo el dominio y fallaría si algo no cumple.

Más detalle y ejemplos de cada operación: [OPERACIONES.md](OPERACIONES.md).

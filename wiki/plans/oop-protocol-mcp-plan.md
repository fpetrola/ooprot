# Plan de implementación: servidor MCP "OOP Protocol"

- **Proyecto**: `com.github.fpetrola:ooprot:1.0.0-SNAPSHOT` (`/home/fernando/detodo/ia/mcp`)
- **Especificación**: `wiki/mcp1.md` (principios y prompt de construcción) y `wiki/mcp2.md` (arquitectura, pipeline y operaciones)
- **Fecha**: 2026-12-12
- **Estado**: borrador para aprobación del usuario
- **Ejecutor previsto**: Dodo (`claude --agent dodo`), una fase por ciclo Implementación → Revisión → Commit

---

## 1. Resumen

Se construye un servidor MCP por stdio, en Java 25, que es el único canal de escritura sobre el paquete de dominio de un proyecto Java gobernado. No ofrece escritura libre: ofrece unas 20 operaciones OOP (consultas, modelado, comportamiento, polimorfismo, refactorings, control). Cada escritura recorre el pipeline *guarda → parseo → precondición → transformación AST → reglas y métricas → javac en memoria → escritura atómica + auditoría* y, si algo falla, devuelve un rechazo que guía (`rule`, `evidence`, `reason`, `required`, `not_valid`, `violations`).

El fin del proyecto es **experimental**: darle requerimientos a una LLM, observar cómo modela a través del protocolo y cazar *leaks de OOP* (formas de cumplir la letra de las reglas con código que sigue siendo procedural). Cada leak se cataloga, se reproduce con un test, y se usa para endurecer el protocolo. Por eso el plan tiene dos prioridades que ordenan todo lo demás:

1. **Llegar rápido a un MVP conectable a Claude Code** (Fases 0 a 6): consultas + `defineConcept` / `defineValueObject` / `defineMessage` / `addCollaborator` + `validateSession` + `escalate` + un primer conjunto de reglas.
2. **Convertir el endurecimiento en un proceso reproducible** (Fases 6 a 8 y §8): sandbox, requerimientos, catálogo `EVASIONS.md`, corpus de escenarios rejugables y el ciclo *leak → test rojo → regla refinada → caso legítimo que no se rompe*.

El resto (roles y polimorfismo, refactorings disponibles) llega después del MVP, en fases que en buena parte se pueden hacer en paralelo. Aprobaciones, frontera y guardas quedan como fases opcionales al final.

### Alcance de esta primera etapa (aclaración del usuario)

Esta etapa se centra **solo en el MCP y sus operaciones**: una herramienta que sabe leer, escribir y modificar código de una única manera, la OOP. No se agregan herramientas de desarrollo Java alrededor: nada de git, nada de Maven sobre el proyecto gobernado, nada de correr tests del usuario, ni el comando `check` para CI. javac en memoria se queda porque es validación interna del pipeline, no una herramienta para el usuario. Todo lo excluido está en §10 "Etapas futuras".

### Qué NO afirma este sistema

Siguiendo `mcp1.md` §9: el servidor impone un **perfil** de diseño (una escuela, configurable) y hace difícil evadirlo. No demuestra que un diseño sea "buen OOP". Cada regla se documenta como determinística o heurística, con sus falsos positivos conocidos.

---

## 2. Alcance

### Dentro del alcance

- Servidor MCP stdio con las operaciones de `mcp2.md`: 3 consultas, 3 de modelado, 2 de comportamiento/frontera, 2 de polimorfismo, 2 refactorings disponibles, 5 refactorings declarados como `NOT_AVAILABLE_IN_PHASE`, 3 de control.
- Motor de reglas y métricas sobre AST con tipos resueltos.
- Compilación en memoria con `javax.tools`, escritura atómica y una bitácora simple de operaciones.
- Un único punto de entrada: `java -jar oopprotocol.jar serve --workspace <ruta>`.
- Laboratorio de evasiones como **proceso + catálogo + tests de regresión JUnit del propio servidor**: sandbox, requerimientos, `EVASIONS.md`, corpus de escenarios. Sin herramientas adicionales.
- Opcional, al final de la etapa (no bloquea el MVP): `requestApproval`, `exposeForBoundary`, config sellada y bitácora encadenada (Fases 10 y 11).
- Documentos que la especificación menciona y no existen: `wiki/OPERACIONES.md`, `wiki/DECISIONS.md`, `wiki/EVASIONS.md` (ver §4).

### Fuera del alcance de esta etapa (ver §10)

- Comando `check` para CI y cualquier verificación fuera del servidor.
- Integración con git o Maven, y herramientas de desarrollo Java en general.

- Implementación real de `moveMethod`, `extractClass`, `replaceConditionalWithPolymorphism`, `replacePrimitiveWithObject`, `replaceTypeCodeWithState` (quedan como stubs; backlog en §10).
- Movimientos inversos de `mcp1.md` (`inline class`, `collapse hierarchy`, `remove middle man`, `simplifyAbstraction`): backlog; el laboratorio dirá cuándo hacen falta.
- Línea base incremental para legacy (`mcp1.md` §6): el sandbox arranca vacío, no hay legacy. Backlog.
- Ejecutar tests del usuario o hacer commits (D-046 de `mcp2.md`).
- Juez semántico basado en LLM.
- Transportes HTTP/SSE.

### Diferencias entre `mcp1.md` y `mcp2.md` y cómo se resuelven

`mcp2.md` es posterior y más concreto; **gana `mcp2.md`** donde difieren. Cada diferencia se registra en `DECISIONS.md`.

| Tema | `mcp1.md` | `mcp2.md` | Decisión del plan |
|---|---|---|---|
| Tests del usuario | El pipeline compila y corre tests | No corre tests ni Maven (D-046) | `mcp2`: solo javac en memoria. Los tests los corre el agente o el CI. |
| Nombres de operaciones | `inspectClass`, `findSmells`, `metrics`, `findCallers`, `introduceRole`, `establishRelationship`, `reifyCollection`... | `readSource`, `smells`, `defineRole`, `addCollaborator`... | Conjunto de `mcp2`. Los de `mcp1` que no tienen equivalente van al backlog. |
| Formato de rechazo | `operation`, `location`, `suggestedMovement`, `alternativesRejected`, `humanReviewRequired` | `op`, `rule`, `evidence`, `reason`, `required`, `not_valid`, `violations` | Formato de `mcp2`. La ubicación va dentro de cada `evidence`. Se agrega `severity` por violación (ver §5.4). |
| Cuerpos de método | "AST o subconjunto de sintaxis" | String con sentencias, parseado con JavaParser | String parseado + subconjunto de lenguaje validado (regla `BODY_SUBSET`). |
| Severidades | error / advertencia / revisión humana | solo `rejected` | Las tres severidades existen internamente; solo `error` rechaza. Las otras viajan en `smells` y en `validateSession`. |

---

## 3. Stack y versiones

Versiones consultadas en Maven Central el 2026-12-12 (`maven-metadata.xml` de cada artefacto).

| Componente | Coordenadas | Versión | Uso |
|---|---|---|---|
| SDK MCP Java (BOM) | `io.modelcontextprotocol.sdk:mcp-bom` | **2.2.1** | Alinea versiones del SDK. Se importa en `dependencyManagement`. |
| SDK MCP Java | `io.modelcontextprotocol.sdk:mcp` | **2.2.1** (por BOM) | Servidor síncrono + transporte stdio. Ver §3.1. |
| JavaParser + symbol solver | `com.github.javaparser:javaparser-symbol-solver-core` | **3.28.2** | AST, transformaciones, resolución de tipos. Trae `javaparser-core` 3.28.2. |
| Compilador | `javax.tools` (módulo `jdk.compiler` del JDK 25) | JDK 25 | javac en memoria. Sin dependencia Maven. Exige correr sobre un JDK, no un JRE. |
| JSON | `tools.jackson.core:jackson-databind` (Jackson 3) | **3.1.9**, transitiva de `mcp` | Esquemas de entrada, respuestas, config, bitácora JSONL. No se declara versión propia ni una segunda librería JSON (ver §3.1). |
| Logging | `org.slf4j:slf4j-api` + `org.slf4j:slf4j-simple` | **2.0.20** | `slf4j-simple` escribe en `System.err` por defecto: stdout queda reservado al protocolo. |
| Tests | `org.junit:junit-bom` | 5.14.5 (ya está) | JUnit Jupiter. |
| Aserciones | `org.assertj:assertj-core` | **3.27.7** | Scope `test`. (4.0.0 solo tiene milestone; no se usa.) |
| Empaquetado | `org.apache.maven.plugins:maven-shade-plugin` | **3.6.2** | Jar único `target/oopprotocol.jar` con `Main-Class`. |
| Surefire | `maven-surefire-plugin` | 3.6.1 (ya está) | Se le agrega la exclusión del grupo `leak-abierto` (§8.4). |

No se agrega librería de CLI (picocli 4.7.7 se evaluó): en esta etapa hay un solo subcomando (`serve`), modelado como un objeto `Command` propio para que los futuros (`approve`, `seal`, `check`) entren sin tocar `Main`.

### 3.1 Detalles del SDK MCP

Hechos verificados sobre los jars y POMs de la 2.2.1 (inspección con `javap` y una prueba de humo compilada con `--release 25` sobre JDK 25), no tomados de memoria de versiones 0.x/1.x:

- **Artefacto.** `mcp` es un agregador: depende de `mcp-core` + `mcp-json-jackson3`. Jackson 3 es el camino por defecto (`jackson-databind` 3.1.9, `com.networknt:json-schema-validator` 3.0.8). El BOM solo gestiona los módulos del SDK; no fija Jackson. Maven Central ya tiene Jackson 3.3.0, pero **se usa la 3.1.9 que resuelve el SDK** y no se sobreescribe: es la combinación que el SDK publica. Otras transitivas: `reactor-core` 3.9.0, `slf4j-api` 2.0.20, `jspecify` 1.0.1. Java mínimo del SDK: 17.
- **Dos APIs de servidor en `mcp-core`.** La *legacy* (`io.modelcontextprotocol.server.*`, con sesión y handshake `initialize`, protocolos 2024-11-05 a 2025-11-25) y la *modern* (`io.modelcontextprotocol.modern.*`, sin estado, solo protocolo 2026-07-28, que no atiende clientes que empiezan con `initialize` y cuyas notas de versión avisan que puede cambiar hasta la 3.0). **Se usa la legacy**: es la que sirve a clientes stdio con handshake como Claude Code. Queda como decisión en `DECISIONS.md`, con la migración a la *modern* en "Etapas futuras".
- **Clases que usa el paquete `protocol`** (nombres exactos, porque de ellos depende la Fase 0):
  - Transporte: `io.modelcontextprotocol.server.transport.StdioServerTransportProvider`, con constructores `(McpJsonMapper)` y `(McpJsonMapper, InputStream, OutputStream)`.
  - Mapper: `io.modelcontextprotocol.json.McpJsonDefaults.getMapper()`.
  - Servidor: `io.modelcontextprotocol.server.McpServer.sync(transportProvider)` → `.serverInfo(nombre, versión)`, `.capabilities(McpSchema.ServerCapabilities.builder().tools(false).build())`, `.instructions(texto)`, `.tools(...)`, `.build()` (devuelve `McpSyncServer` y empieza a leer stdin).
  - Herramienta: `McpServerFeatures.SyncToolSpecification.builder().tool(tool).callHandler((exchange, request) -> resultado).build()`; `McpSchema.Tool.builder(nombre, Map<String,Object> inputSchema)` con `.description(...)`; los argumentos llegan en `CallToolRequest.arguments()` como `Map<String,Object>`.
  - Resultado: `McpSchema.CallToolResult.builder()` con `.addTextContent(json)`, `.structuredContent(objeto)`, `.isError(boolean)`.
  - Elicitation (Fase 10): `exchange.createElicitation(McpSchema.ElicitRequest.builder(mensaje, esquema).build())` → `ElicitResult.action()` es `ACCEPT`, `DECLINE` o `CANCEL`. El cliente la soporta si `exchange.getClientCapabilities().elicitation() != null`. (La documentación del SDK muestra `exchange.elicit(...)`, que no existe en el jar 2.2.1.)
- **Validación de entrada.** El SDK valida los argumentos contra el `inputSchema` antes de llamar al handler y, si fallan, responde él mismo un error genérico. Eso saltearía el formato de rechazo del protocolo (`INVALID_INPUT` con `required`). **Decisión:** `.validateToolInputs(false)` y validar en `ParameterParsingStage`, para que todo rechazo tenga la misma forma. El esquema se sigue publicando en `tools/list`.
- **Esquemas.** Un `inputSchema` mal formado lanza `IllegalArgumentException` al construir el servidor: `ServidorPorStdioTest` levanta el servidor con todas las herramientas del catálogo (y las lista con `tools/list`), así que lo detecta en el build. `OperationCatalogTest` no puede hacerlo porque `operation` no conoce el SDK.
- **stdout.** El SDK solo registra por SLF4J y no trae backend. Con `slf4j-simple` todo va a stderr. Ninguna clase del servidor usa `System.out`.
- **Tests de integración.** El SDK no trae transporte en memoria y `mcp-test` no sirve como arnés (arrastra testcontainers, mockito y logback). Se prueba en proceso con `new StdioServerTransportProvider(mapper, PipedInputStream, PipedOutputStream)` enviando líneas JSON-RPC, que la prueba de humo confirmó que funciona.
- **Sin verificar:** si `structuredContent` se valida contra `outputSchema` en cada llamada. No se declara `outputSchema` en esta etapa (las respuestas tienen formas distintas por estado), así que no afecta.

Sobre JavaParser 3.28.2: `ParserConfiguration.LanguageLevel` llega hasta `JAVA_26` e incluye `JAVA_25`, que es el nivel por defecto del dominio gobernado (configurable).

### 3.2 Decisiones técnicas de base

- **Un solo módulo Maven** (`ooprot`). El sandbox del laboratorio es un proyecto Maven aparte, fuera del reactor, para que un dominio que no compila no rompa el build del servidor.
- **JavaParser transforma, javac decide.** Las transformaciones y las reglas trabajan sobre el AST de JavaParser con el symbol solver. La compilación con javac es la autoridad final sobre tipos. Si el symbol solver no puede resolver un tipo que una regla necesita, la regla **falla cerrado** (rechazo `UNRESOLVED_TYPE`), no deja pasar.
- **Resolución de tipos sobre el AST en memoria.** El resultado de una transformación todavía no está en disco, así que no alcanza `JavaParserTypeSolver` (lee directorios). Se necesita un `TypeSolver` propio sobre la foto del dominio en memoria, combinado con `ReflectionTypeSolver` (solo JDK). Es el mayor riesgo técnico: la Fase 1 empieza con un spike que lo valida. Plan B: usar javac como oráculo de tipos (`JavacTask.analyze` + `Trees`).
- **Impresión canónica.** El servidor es el único escritor del dominio, así que imprime con el pretty printer estándar de JavaParser, no con `LexicalPreservingPrinter`. Un archivo siempre se imprime igual: diffs estables.
- **El código fuente es la única fuente de verdad** (`mcp2.md`, punto 3). No hay modelo paralelo. Consecuencias:
  - La **responsabilidad** de un concepto vive en el Javadoc de la clase (primera oración).
  - El **estereotipo** (concepto, value object, rol, puerto) se deriva de la estructura y de la config (`roles.approvedPorts`, `boundary.classes`), no de un archivo aparte.
  - La **sesión** (clases tocadas desde el último `validateSession`) vive en memoria y se reconstruye desde la bitácora al arrancar.
- **Toda regla se puede evaluar solo con el código fuente y la config.** Lo que depende de los argumentos de una operación es *precondición*, no regla. Hoy lo aprovechan `smells` y `validateSession`; en una etapa futura es lo que permitirá que un `check` revalide todo el dominio sin conocer las operaciones que lo produjeron.
- **Escrituras de a una.** Un único lock en el pipeline de escritura. Las consultas leen fotos inmutables.

---

## 4. Documentos faltantes: `OPERACIONES.md`, `DECISIONS.md`, `EVASIONS.md`

`mcp2.md` enlaza los tres con rutas relativas, así que se crean **en `wiki/`** para que los enlaces funcionen.

| Documento | Qué contiene | Cómo se mantiene |
|---|---|---|
| `wiki/OPERACIONES.md` | Catálogo de operaciones: §1 convenciones, §2 formas de respuesta (`applied` / `rejected` / `ok`), una sección por operación (entradas, salidas, rechazos típicos, ejemplo), y una tabla "cómo lograr el efecto de las 5 operaciones no disponibles". | Se crea en la Fase 0 con lo que dice `mcp2.md`. Cada fase que agrega una operación completa su sección. Un test (`CatalogoDocumentadoTest`) verifica que toda operación registrada tenga sección y viceversa. |
| `wiki/DECISIONS.md` | Registro de decisiones: id, fecha, contexto, decisión, alternativas descartadas, consecuencias. | Los originales D-001 a D-049 **no existen** en el repo y solo se conoce el contenido de D-046. Se arranca un registro nuevo: se conserva **D-046** con su contenido conocido y las decisiones de este plan se numeran desde D-001 salteando 046. Si el usuario tiene el `DECISIONS.md` original, se fusiona (pregunta abierta P-2). |
| `wiki/EVASIONS.md` | Catálogo de evasiones/leaks. Formato en §8.3. | Lo alimenta el laboratorio. Un test (`CatalogoDeEvasionesTest`) verifica que cada evasión `BLOQUEADA` tenga su escenario de regresión y que cada regla declare su "evasión más barata". |

Decisiones iniciales que la Fase 0 deja escritas en `DECISIONS.md` (las de §3.2 y además):

- D-046 (original): el servidor no hace commits, no usa Maven sobre el proyecto gobernado y no corre los tests del usuario.
- La escuela de diseño del perfil por defecto: objetos con comportamiento, colaboración por referencias y mensajes, Tell Don't Ask, Ley de Deméter, sin getters/setters en el dominio, polimorfismo en lugar de despacho por tipo. Fuentes: las de `mcp1.md` §3 y `mcp2.md` ("Bases conceptuales").
- Un rechazo del protocolo se devuelve como resultado de herramienta con `isError: true` y el JSON del rechazo como contenido (el modelo lo lee y se corrige). Un error interno del servidor es otra cosa: `status: "error"`, `rule: "INTERNAL_ERROR"`, y nunca escribe.
- Idioma: identificadores del servidor en inglés para lo técnico (`Operation`, `Rule`, `Pipeline`); mensajes de rechazo, documentación y nombres de tests en español. Los léxicos de las reglas de nombres son configurables y traen español e inglés (pregunta abierta P-5).

---

## 5. Arquitectura

Paquete base: `com.github.fpetrola.ooprot`. En el resto del plan, `M/` abrevia `src/main/java/com/github/fpetrola/ooprot/` y `T/` abrevia `src/test/java/com/github/fpetrola/ooprot/`.

### 5.1 Paquetes

| Paquete | Responsabilidad | Depende de |
|---|---|---|
| `cli` | Punto de entrada y subcomando `serve` (opcionales de las Fases 10 y 11: `approve`, `seal`). | todos |
| `protocol` | Adaptador MCP: registra cada operación como herramienta, traduce JSON ↔ pedido y resultado ↔ JSON. Único paquete que conoce el SDK. | `operation`, `outcome`, `workspace` |
| `operation` | `Operation`, `WriteOperation`, `Precondition` y el catálogo. Subpaquetes: `query`, `modeling`, `behavior`, `polymorphism`, `refactoring`, `control`. **No** conoce `pipeline` (D-025). | `workspace`, `parser`, `outcome` (y `rules` desde la Fase 2/3) |
| `pipeline` | El pipeline de escritura y sus etapas. Tiempos por etapa. `PipelinedOperation` publica una `WriteOperation` como `Operation` (D-025). | `operation`, `workspace`, `compile`, `audit`, `outcome` (y `rules` desde la Fase 3) |
| `workspace` | El área gobernada: raíz, paquete de dominio, foto inmutable del dominio (AST), conjunto de cambios, escritor atómico. No conoce `operation` ni `pipeline`. | `parser`, `model`, `config`, `outcome` |
| `parser` | Parseo seguro de fragmentos (cuerpo, tipo, expresión, selector, nombre) y resolución de símbolos sobre la foto. No conoce `workspace`. | `model`, `outcome`, JavaParser |
| `model` | Value objects del propio servidor (`Selector`, `TypeName`, `ClassName`). Las vistas de lectura sobre el AST (concepto, mensaje, colaborador...) llegan en la Fase 2; dónde viven es tarea de arrastre (hoy `model` no conoce `workspace`). | — |
| `metrics` | TCC, WOC, WMC, ATFD por clase; LAA y FDP por método. | `model`, `parser` |
| `rules` | `Rule`, `RuleSet`, `Violation`, `Evidence`, `Severity`, `Scope`. Subpaquetes: `naming`, `body`, `structure`, `identity`, `design` (basadas en métricas), `session`. | `model`, `metrics`, `config` |
| `outcome` | `Outcome` (`Applied`, `Rejected`, `Ok`, `Pending`) y `Rejection`. | — |
| `compile` | javac en memoria y traducción de diagnósticos. | `workspace`, `outcome` |
| `audit` | Bitácora append-only de operaciones y la sesión. El encadenado por hash es de la Fase 11. | solo `outcome` |
| `config` | Config del perfil (umbrales, léxicos, puertos, frontera, excepciones). El servidor solo la lee; el sello es de la Fase 11. | — (JavaParser, para validar el nivel de lenguaje) |
| `approval` | Escalaciones, pedidos de aprobación, exposiciones de frontera. | `config`, `audit` |

Regla de dependencias: `protocol` y `cli` son los únicos bordes. Ningún otro paquete conoce el SDK MCP ni `System.in/out`. Un test de arquitectura (`DependenciasEntrePaquetesTest`, hecho con JavaParser sobre el propio código) lo verifica desde la Fase 1, junto con: `rules` no importa `operation`; `operation` no importa `pipeline`; `audit` solo importa `outcome`; `outcome` no importa otros paquetes; `model` y `parser` no importan `workspace`; `workspace` no importa `operation` ni `pipeline`. (Tabla actualizada al cierre de la Fase 1 con el grafo real; D-025.)

### 5.2 Abstracciones centrales

Se describen por responsabilidad y colaboraciones; las firmas exactas se deciden al implementar con TDD.

- **`Operation`** (rol). Sabe su nombre, describe sus parámetros (`ParameterSpec`, del que se deriva el JSON Schema de la herramienta) y se ejecuta contra un `Workspace` con un `OperationRequest`, devolviendo un `Outcome`. Dos familias:
  - **`QueryOperation`**: lee una foto y responde `Ok`.
  - **`WriteOperation`**: no escribe por sí misma. Aporta al pipeline dos cosas: sus **precondiciones** y su **transformación** (de foto a `ChangeSet`). El pipeline hace el resto. Así ninguna operación puede saltear reglas, compilación ni auditoría.
- **`OperationCatalog`**. Conoce todas las operaciones por nombre. Lo consumen `protocol` (para registrar herramientas) y el test de documentación.
- **`WritePipeline`**. Encadena etapas (`Stage`, rol): `GuardStage`, `ParameterParsingStage`, `PreconditionStage`, `TransformationStage`, `RuleStage`, `CompilationStage`, `CommitStage`. Cada etapa recibe el contexto de la operación y lo hace avanzar o lo rechaza. Mide el tiempo de cada una (`Timings`).
- **`Workspace`**. El proyecto gobernado: raíz, directorio de fuentes, paquete de dominio. Entrega una `DomainSnapshot` y acepta un `ChangeSet` validado para escribirlo.
- **`DomainSnapshot`**. Foto inmutable del dominio: las unidades de compilación parseadas, con resolución de tipos. Responde preguntas ("¿existe la clase?", "¿quién envía este mensaje?", "¿quién construye esta clase?"). Aplicarle un `ChangeSet` produce **otra** foto; la original no cambia.
- **`ChangeSet`**. Archivos nuevos, modificados y borrados que propone una operación. Se aplica entero o no se aplica.
- **`AtomicWriter`**. Escribe un `ChangeSet`: archivos temporales en el mismo filesystem, `fsync`, renombre atómico de cada uno y, si algo falla a mitad, restauración de los ya renombrados desde copia de respaldo. La entrada de auditoría se escribe al final, como parte del mismo commit.
- **`SnippetParser`**. Convierte los strings que manda el agente en nodos AST verificando que el texto se consuma completo y que el nodo sea del tipo esperado (un bloque de sentencias, un tipo, una expresión booleana, un identificador). Es la defensa contra inyección: un `body` que cierra la llave y abre otro método no parsea como bloque.
- **`Rule`** (rol). Tiene id, descripción, ámbito, severidad, la evidencia que exige, su "evasión más barata" documentada, y evalúa un sujeto (clase, método o dominio completo) dentro de una foto, devolviendo cero o más `Violation`. Tres ámbitos: `BodyRule` (un método), `ClassRule` (una clase), `ModelRule` (el dominio: p. ej. roles con un solo implementador).
- **`RuleSet`**. Las reglas activas para un perfil (dominio / frontera). Evalúa las clases afectadas por un `ChangeSet` (las tocadas y las que dependen de ellas) o todo el dominio. Aplica las excepciones aprobadas de la config.
- **`Violation`**. Regla, subcódigo, severidad, `Evidence` (clase, miembro, línea, datos estructurados del AST), motivo, `required` (qué hacer, expresado como operaciones del protocolo) y `not_valid` (atajos que no sirven).
- **`Outcome`** (jerarquía sellada). `Applied` (archivos, métricas antes/después, tiempos), `Rejected` (una `Rejection` principal + todas las `violations`), `Ok` (campos propios de la consulta), `Pending` (aprobaciones). Cada uno sabe representarse sobre un escritor de respuesta; `protocol` no hace `instanceof`.
- **`InMemoryCompiler`**. Compila la foto resultante completa con `javax.tools`, sin tocar disco, y traduce los diagnósticos a evidencia (`COMPILE_FAILED`).
- **`OperationJournal`** (el "log de auditoría" de `mcp2.md`). JSONL append-only en `.oop-protocol/audit.jsonl`. Cada entrada: `opId`, instante UTC, operación, argumentos, resultado, regla que rechazó, métricas y tiempos. Se mantiene desde la Fase 1 aunque las guardas sean opcionales, porque es **la materia prima del laboratorio**: de ahí salen los conteos de rechazos y reintentos de una corrida y la secuencia de operaciones que reproduce un leak (§8.4). En la Fase 11 suma `prevHash`/`hash` y aprende a verificarse.
- **`Session`**. Clases tocadas desde el último `validateSession` exitoso.
- **`ProtectedConfig`**. `.oop-protocol/config.json`: paquete de dominio, nivel de lenguaje, umbrales, léxicos, `roles.approvedPorts`, `boundary.classes`, excepciones (regla, objetivo, razón, aprobador, fecha de revisión). El servidor nunca la escribe; la edita un humano (y, en la Fase 10, `approve` desde una terminal). Si falta, se usa el perfil por defecto embebido en el jar.
- **`ConfigSeal`** (Fase 11, opcional). Hash de la config y cabeza de la bitácora, guardado **fuera** del proyecto gobernado.

### 5.3 Coherencia OOP del propio servidor

El servidor se escribe con el perfil que impone, hasta donde tenga sentido para una herramienta:

- Sin clases `*Service`, `*Manager`, `*Helper`, `*Util`. Sin métodos estáticos utilitarios.
- Sin getters/setters en el núcleo. Los objetos se representan a sí mismos (`describeOn`, `renderOn`) en lugar de exponer campos. Excepción explícita: los registros de transporte en `protocol` (bordes).
- Variación por polimorfismo: `Operation`, `Stage`, `Rule`, `Outcome`, `Command`. Sin `switch` sobre nombre de operación ni sobre id de regla.
- Value objects para lo que hoy sería un `String` suelto: `Selector`, `ClassName`, `TypeName`, `RuleId`, `OperationId`.
- Colaboración por referencias: una operación recibe el `Workspace`, no una ruta para buscarlo.
- Backlog (dogfooding): correr `check` sobre el código del servidor con un perfil adaptado, como informe, no como bloqueo.

### 5.4 Formato de respuesta

Se respeta `mcp2.md`. Precisiones del plan:

- `applied`: `op`, `status`, `files[]`, `metrics.before` / `metrics.after` (por clase calificada: `tcc`, `woc`, `wmc`, `atfd`), `timings` (ms por etapa), y `signals[]` opcional con violaciones de severidad advertencia o revisión humana que no bloquearon.
- `rejected`: `op`, `status`, `rule`, `evidence[]`, `reason`, `required`, `not_valid[]`, `violations[]`. `rule`/`evidence`/`reason`/`required`/`not_valid` son los de la violación principal (la primera de severidad `error` según el orden del pipeline); `violations[]` trae todas, cada una con los mismos campos más `subcode` y `severity`.
- `ok`: campos propios de cada consulta.
- Reglas "de sistema" que no son de diseño: `INVALID_INPUT`, `PRECONDITION_FAILED` (con `subcode`), `COMPILE_FAILED`, `NOT_AVAILABLE_IN_PHASE`, `UNRESOLVED_TYPE`, `INTERNAL_ERROR`; y, solo con la Fase 11, `CONFIG_TAMPERED`, `AUDIT_TAMPERED`, `EXTERNAL_WRITE_DETECTED`.

### 5.5 Disposición en disco del proyecto gobernado

```text
<proyecto gobernado>/
  src/main/java/<paquete de dominio>/...   <- única área que escribe el servidor
  .oop-protocol/
    config.json                 <- solo la editan humanos
    audit.jsonl                 <- bitácora append-only (encadenada en la Fase 11)
    escalations/<utc>-<opId>.json
    approvals/pending/<id>.json   (Fase 10)
    boundary-exposures.jsonl      (Fase 10)
```

### 5.6 Catálogo de reglas previsto

| Regla | Ámbito | Tipo | Fase | Qué bloquea |
|---|---|---|---|---|
| `NAMING` | clase, rol | determinística (léxico) | 3 | Sufijos/prefijos prohibidos (`Service`, `Manager`, `Helper`, `Util`, `Handler`, `Processor`, `Controller`, `Data`, `Info`, `DTO`, `Impl`, prefijo `I`); responsabilidad vacía, larga o con conectores. |
| `RESERVED_SELECTOR` | método | determinística | 3 | `get*`/`set*`/`is*`, `equals`, `hashCode`, `toString` definidos a mano. |
| `PRIMITIVE_COLLABORATOR` | clase | determinística | 3 | Colaboradores primitivos, `String`, `Object`, wrappers, colecciones de ellos, en un concepto. |
| `EMPTY_VALUE_OBJECT` | clase | determinística | 3 | Value object sin ninguna operación que no sea accesor o comparación. |
| `LAW_OF_DEMETER` | método | determinística (tipos) | 3 | Mensajes a objetos que no son `this`, un campo, un parámetro, un objeto creado en el método, o el resultado de un mensaje a uno mismo. Cadenas sobre objetos ajenos. |
| `BODY_SUBSET` | método | determinística | 3 | Construcciones fuera del subconjunto permitido: `instanceof`, casts, `getClass`, reflexión, clases locales o anónimas, `System.*`, hilos, `null` literal como retorno, llamadas estáticas fuera del dominio y de una lista blanca. |
| `FEATURE_ENVY` | método | heurística (LAA, ATFD, FDP) | 4 | Método que usa más datos ajenos que propios. |
| `DATA_CLASS` | clase | heurística (WOC, accesores) | 4 | Clase de dominio sin comportamiento. |
| `GOD_CLASS` | clase | heurística (ATFD, WMC, TCC) | 4 | Clase que concentra lógica y datos ajenos. |
| `ANTI_FRAGMENTATION` | clase, modelo | heurística | 4 | Inflación de clases triviales y métodos privados de una línea usados para repartir complejidad. |
| `INCOMPLETE_CONCEPT` (subcódigo de `PRECONDITION_FAILED`) | modelo | determinística | 5 | Concepto sin mensajes públicos al cerrar la sesión. |
| `INTERNAL_LOOKUP_AS_COLLABORATION` | método | determinística + heurística | 7 | Recibir un valor, buscar un objeto con él y enviarle un mensaje o devolverlo. |
| `DISGUISED_IDENTITY` | clase, modelo | heurística por puntaje | 7 | Value object que es un id encubierto (§8.6). |
| `DISGUISED_ACCESSOR` | método | determinística | 8 | Getter o setter con otro nombre. |
| `STATELESS_CONCEPT` | clase | determinística | 8 | Service renombrado: concepto sin estado propio o cuyos métodos no usan su estado. |
| `DATA_BAG` | clase, método | determinística (tipos) | 8 | `Map<String, ?>`, `Object[]`, `List<Object>`, records/VO usados solo como transporte de datos. |
| `TYPE_DISPATCH` | método | determinística + heurística | 8 | Despacho por tipo disfrazado: código de tipo, enum o string comparado en cadena, mapa de funciones, ternarios anidados. |
| `STATIC_UTILITY` | clase, método | determinística | 8 | Métodos estáticos que no son fábricas del propio tipo ni constantes. |
| `SINGLE_IMPLEMENTOR_ROLE` | modelo | determinística | 9 | Rol con menos de 2 implementadores que no es puerto aprobado. |
| `PORT_NOT_APPROVED` | rol | determinística | 9 | Puerto fuera de `roles.approvedPorts`. |

Umbrales iniciales (configurables, a calibrar con el corpus; fuente Lanza y Marinescu): Feature Envy = `ATFD > 2` y `LAA < 1/3` y `FDP <= 2`; God Class = `ATFD > 2` y `WMC >= 47` y `TCC < 1/3`; Data Class = `WOC < 1/3` con accesores. Son señales: cada hallazgo lleva evidencia del AST (qué datos de qué clase), no solo el número.

---

## 6. Fases

### 6.1 Mapa de fases y paralelismo

| # | Fase | Deja usable | Depende de | Paralelizable con |
|---|---|---|---|---|
| 0 | Esqueleto andante | Servidor stdio conectable a Claude Code con una herramienta | — | — |
| 1 | Núcleo de escritura | Pipeline completo con una operación de prueba | 0 | — |
| 2 | Métricas y consultas | `describeModel`, `readSource`, `smells` | 1 | **3** |
| 3 | Motor de reglas y reglas base | Reglas evaluables sobre cualquier foto | 1 | **2** |
| 4 | Modelado y comportamiento | `defineConcept`, `defineValueObject`, `defineMessage`, `addCollaborator` | 2, 3 | **5** (parcial) |
| 5 | Control y stubs → **MVP** | `validateSession`, `escalate`, 5 stubs | 1 (y 3 para `validateSession`) | **4** (parcial) |
| 6 | Laboratorio v1 | Sandbox, requerimientos, `EVASIONS.md`, corpus rejugable, primera corrida | 5 (la parte documental: desde 0) | parte documental con **2–5** |
| 7 | Leaks de identidad | `DISGUISED_IDENTITY`, `INTERNAL_LOOKUP_AS_COLLABORATION` | 6 | **8**, **9** |
| 8 | Leaks de forma procedural | `DISGUISED_ACCESSOR`, `STATELESS_CONCEPT`, `DATA_BAG`, `TYPE_DISPATCH`, `STATIC_UTILITY` | 6 | **7**, **9** |
| 9 | Roles y refactorings disponibles | `defineRole`, `addImplementor`, `generalizeCollaborator`, `removeMethod` | 5 | **7**, **8** |
| 10 | *(opcional)* Aprobaciones y frontera | `requestApproval`, `exposeForBoundary` | 9 | **11** |
| 11 | *(opcional)* Guardas | Config sellada, bitácora encadenada | 5 | **10** |

**MVP = Fases 0 a 5.** Con la Fase 6 empieza la experimentación. Las Fases 7, 8 y 9 tocan paquetes distintos (`rules.identity`, `rules.body`/`rules.structure`, `operation.polymorphism`/`operation.refactoring`) y se pueden repartir entre tres implementadores a la vez; el único archivo compartido es el registro de reglas/operaciones, que se toca con una línea por fase.

A partir de la Fase 6 corre en forma permanente el **ciclo de endurecimiento** (§8.5): no es una fase, es el modo de trabajo.

### 6.2 Convenciones de TDD para todas las fases

- Primero el test, que falla; después el mínimo código; después refactor.
- **Tests unitarios** por clase, en `T/` espejando el paquete.
- **Tests de escenario** (desde la Fase 1): un escenario es un directorio con un dominio inicial, una secuencia de pedidos y el resultado esperado de cada uno; se ejecuta contra el pipeline real sobre un directorio temporal (`@TempDir`). Formato en §8.4. Son el vehículo de los casos de aceptación/rechazo y de la regresión de evasiones.
- **Cada regla nace con al menos un caso de rechazo y uno de aceptación** (`mcp1.md`, "Pruebas requeridas"), más el caso de su "evasión más barata".
- **Nunca se debilita una regla para que pase un test** (`mcp2.md`, punto 7). Si una regla rechaza un caso legítimo, se refina y el caso entra al corpus de aceptación.
- Los fixtures usan el dominio TusLibros en `com.empresa.proyecto.domain`, como los ejemplos de `mcp2.md`.
- Al cerrar cada fase se actualiza `wiki/OPERACIONES.md`, `wiki/DECISIONS.md` y, si corresponde, `wiki/EVASIONS.md`, y se informa qué reglas son determinísticas, cuáles heurísticas y qué casos no se resuelven (`mcp1.md`, último párrafo).

---

### Fase 0 — Esqueleto andante

**Objetivo.** Un jar ejecutable que habla MCP por stdio y que Claude Code puede conectar. Valida el stack de punta a punta antes de escribir lógica.

**Archivos**

- Modifica: `pom.xml` (BOM del SDK, dependencias de §3, shade con `finalName` `oopprotocol` y `Main-Class`, exclusión del grupo `leak-abierto` en Surefire).
- Crea: `M/cli/Main.java`, `M/cli/ServeCommand.java`
- Crea: `M/protocol/McpServerBootstrap.java`, `M/protocol/ToolAdapter.java`
- Crea: `M/operation/Operation.java`, `M/operation/OperationCatalog.java`, `M/operation/OperationRequest.java`, `M/operation/ParameterSpec.java`
- Crea: `M/outcome/Outcome.java`, `M/outcome/Ok.java`
- Crea: `M/operation/query/DescribeModel.java` (versión mínima: responde `classes: []`)
- Crea: `T/protocol/ServidorPorStdioTest.java`, `T/operation/OperationCatalogTest.java`
- Crea: `wiki/OPERACIONES.md`, `wiki/DECISIONS.md`, `wiki/EVASIONS.md` (esqueletos con el contenido de §4), `README.md`

**Tests primero**

1. `OperationCatalogTest`: el catálogo conoce `describeModel` y rechaza un nombre desconocido.
2. `ServidorPorStdioTest`: con el servidor en proceso sobre streams entubados (§3.1) y líneas JSON-RPC escritas por el test, `initialize` responde, `tools/list` incluye `describeModel` con su esquema, y `tools/call` devuelve `{"op":"describeModel","status":"ok","classes":[]}`.
3. Nada del servidor escribe en stdout fuera del protocolo (el test captura stdout y verifica que cada línea sea JSON-RPC).

**Pasos**

1. Agregar dependencias y verificar `mvn -q test` en verde con el test vacío.
2. Test 1 → `Operation`, `OperationCatalog`.
3. Test 2 → `ToolAdapter` (una `Operation` ↔ una herramienta MCP; esquema derivado de `ParameterSpec`) y `McpServerBootstrap`.
4. `Main` despacha `serve --workspace <ruta>`; sin argumentos válidos imprime el uso en stderr y sale con código distinto de cero. El servidor se construye con `.validateToolInputs(false)` (§3.1).
5. `mvn package` produce `target/oopprotocol.jar`.
6. Escribir los tres documentos de `wiki/` y el `README.md` (instalación y conexión).

**Criterios de aceptación**

- `mvn test` en verde.
- `claude mcp add oop-protocol -- java -jar <ruta absoluta>/target/oopprotocol.jar serve --workspace <ruta del sandbox>` conecta, y `describeModel` se puede invocar desde Claude Code.
- `wiki/DECISIONS.md` contiene D-046 y las decisiones de §3.2 y §4.

---

### Fase 1 — Núcleo de escritura

**Objetivo.** El pipeline de escritura completo y atómico, probado con una operación mínima de prueba, sin reglas de diseño todavía.

**Archivos**

- Crea: `M/workspace/Workspace.java`, `DomainSnapshot.java`, `DomainType.java`, `ChangeSet.java`, `AtomicWriter.java`
- Crea: `M/parser/SnippetParser.java`, `SnapshotTypeSolver.java`, `ParsedBody.java`, `ParsedType.java`
- Crea: `M/model/ClassName.java`, `Selector.java`, `TypeName.java`
- Crea: `M/outcome/Applied.java`, `Rejected.java`, `Rejection.java`, `Timings.java`
- Crea: `M/pipeline/WritePipeline.java`, `Stage.java`, `OperationContext.java`, `ParameterParsingStage.java`, `PreconditionStage.java`, `TransformationStage.java`, `RuleStage.java` (sin reglas aún), `CompilationStage.java`, `CommitStage.java`, `GuardStage.java` (vacía hasta la Fase 11)
- Crea: `M/operation/WriteOperation.java`, `Precondition.java`
- Crea: `M/compile/InMemoryCompiler.java`, `CompilationDiagnostics.java`
- Crea: `M/audit/OperationJournal.java`, `JournalEntry.java`
- Crea: `M/config/ProtectedConfig.java` (solo lectura: paquete de dominio, directorio de fuentes, nivel de lenguaje)
- Crea: `T/escenario/ScenarioRunner.java`, `Escenario.java` (infraestructura de tests de escenario, §8.4)
- Crea: tests espejo de cada clase, y `T/arquitectura/DependenciasEntrePaquetesTest.java`

**Tareas de arrastre de la Fase 0** (surgieron en la revisión de la Fase 0; se hacen con TDD al empezar esta fase):

- `INTERNAL_ERROR` en `ToolAdapter`: si `Operation.execute` lanza una excepción, responder `status: "error"`, `rule: "INTERNAL_ERROR"` con `isError: true`, sin escribir nada (D-009). Hoy la excepción la convierte el SDK en un error genérico.
- Chequeo de JDK en `serve` (§7): si `ToolProvider.getSystemJavaCompiler()` devuelve nulo, `serve` falla al arrancar con un mensaje claro en stderr.
- Pasar el `Workspace` hasta `Operation.execute`: hoy `ServeCommand` solo valida que el directorio exista y no se lo entrega a nadie.
- Value objects para los nombres de operación (`OperationId`, §5.3): hoy `Operation`, `Ok` y `OperationCatalog` usan `String`.
- Tope de tamaño de línea en `JsonRpcInputFilter`: hoy lee con `readLine()` sin límite, y una línea de más de 16 MB hace que el SDK deje de leer y `serve` termine con código 0 aunque stdin siga abierto. El filtro debe descartar la línea excedida como cualquier otra inválida, y un fin por error del lado lector no debe salir con código 0.
- Test automático con un `tools/call` cuyo argumento supere los 64 KB del buffer del pipe, para fijar que no hay deadlock (hoy solo se probó a mano).

**Spike inicial (medio día, descartable).** Verificar que el symbol solver resuelve tipos y llamadas sobre un AST modificado en memoria usando un `TypeSolver` propio sobre la foto + `ReflectionTypeSolver`. Casos: llamada a método de otra clase del dominio recién agregada, genéricos (`Map<Libro, Dinero>`), lambdas, `var`. Si falla en casos básicos, activar el plan B de §3.2 y registrarlo en `DECISIONS.md` antes de seguir.

**Tests primero**

1. `SnippetParserTest`: acepta un cuerpo válido; rechaza con `INVALID_INPUT` un cuerpo que cierra la llave y declara otro método, un tipo con texto sobrante, un selector que no es identificador, un nombre de clase con punto o con caracteres de control.
2. `DomainSnapshotTest`: carga un dominio de fixture; responde existencia de clases, emisores de un mensaje y puntos de construcción; aplicar un `ChangeSet` devuelve otra foto y la original no cambia.
3. `InMemoryCompilerTest`: compila una foto válida sin crear archivos; una foto con error de tipos produce diagnósticos con clase y línea.
4. `AtomicWriterTest`: un `ChangeSet` de tres archivos se escribe entero; con un fallo inyectado en el segundo archivo, el disco queda idéntico al estado previo.
5. `WritePipelineTest`, con una operación de prueba definida en el test: camino feliz → `Applied` con `files` y `timings` de cada etapa; precondición falsa → `Rejected` `PRECONDITION_FAILED` y nada escrito; resultado que no compila → `COMPILE_FAILED` y nada escrito; dos escrituras concurrentes se ejecutan de a una.
6. `OperationJournalTest`: cada operación (aplicada o rechazada) agrega una línea JSON con operación, argumentos, resultado, regla y tiempos.
7. `DependenciasEntrePaquetesTest`: solo `protocol` importa el SDK MCP; `rules` no importa `operation`.

**Criterios de aceptación**

- Todos los tests en verde.
- Un rechazo en cualquier etapa deja el árbol de fuentes byte a byte igual.
- Una operación de prueba sobre un dominio de 20 clases tarda menos de 0,5 s en caliente (medido en test, informativo).
- El spike está documentado en `DECISIONS.md` con su resultado.

---

### Fase 2 — Métricas y consultas *(paralelizable con la Fase 3)*

**Objetivo.** Las tres consultas de solo lectura y el cálculo de métricas.

**Archivos**

- Crea: `M/model/ConceptView.java`, `MessageSignature.java`, `Collaborator.java`, `Responsibility.java`, `Stereotype.java`
- Crea: `M/metrics/ClassMetrics.java`, `MethodMetrics.java`, `MetricsCalculator.java`, `ForeignDataAccess.java`
- Modifica: `M/operation/query/DescribeModel.java`; crea `ReadSource.java`, `Smells.java`
- Crea: tests espejo y escenarios `consultas/*`

**Tareas de arrastre de la Fase 1** (surgieron en la revisión de la Fase 1; se hacen con TDD al empezar esta fase):

- Coordinación entre consultas y commit: hoy una consulta puede leer el disco a mitad de un commit. `ReadWriteLock` en `Workspace` (lectura para `snapshot()`, escritura para `commit`) y evaluar un `FileLock` sobre `.oop-protocol/` para dos procesos `serve` sobre el mismo workspace.
- `FileLock` exclusivo sobre un archivo de `.oop-protocol/` tomado al arrancar `serve` (en `Workspace.at`, antes del barrido de D-033): un segundo `serve` sobre el mismo workspace podría barrer los `.oop-tmp`/`.oop-bak` de un commit en curso del primero. Si el lock está tomado, el segundo `serve` falla al arrancar con código 1.
- Dirección `model` ↔ `workspace` y dónde viven las vistas de lectura (`ConceptView`, `MessageSignature`...): hoy `model` solo tiene value objects y no conoce `workspace`, y `DependenciasEntrePaquetesTest` lo exige. Decidir si las vistas van en `workspace`, en un paquete nuevo o si se invierte la regla, y registrarlo en `DECISIONS.md`.
- Durabilidad de la bitácora: `fsync` del directorio tras crear `audit.jsonl` y tras los renombres de `AtomicWriter`. Documentar en D-026 el límite conocido ante un corte de energía (una escritura aplicada sin su línea, o una línea sin su escritura, si el sistema cae entre el último renombre y el `fsync` de la bitácora).
- `RuleId` como value object en lugar de las constantes `String` de `Rejection` (`INVALID_INPUT`, `PRECONDITION_FAILED`...), antes de que la Fase 3 multiplique los ids.
- El getter disfrazado `describeOn((name, description, parameters) -> name)` se repite en `OperationCatalog`, `ToolAdapter`, `PipelinedOperation` y `OperationContext`: darle a `Operation`/`WriteOperation` un mensaje propio (por ejemplo, que el resultado se construya pidiéndoselo a la operación) en lugar de extraer el nombre.
- `ScenarioRunner` también compara el estado final de los fuentes con un `esperado/` opcional del escenario (hoy compara estado y regla de cada paso y verifica que un paso no aplicado no cambie `src/`).
- Tests de fallo que faltan: una `Stage` que lanza a mitad del pipeline (tiempos registrados, bitácora, nada escrito) y una falla al copiar el respaldo en `AtomicWriter` (respaldo parcial borrado, destino intacto).

**Tests primero**

1. `MetricsCalculatorTest`, con clases de fixture de valores conocidos calculados a mano: WMC (complejidad ciclomática sumada, **contando lambdas, ternarios y métodos privados**), TCC, WOC, ATFD por clase; LAA y FDP por método. Un caso por métrica en 0, intermedio y máximo.
2. `DescribeModelTest`: devuelve `class`, `name`, `package`, `kind`, `responsibility` (del Javadoc), `extends`, `implements`, `collaborators`, `messages[{selector, arity, params, returns, static}]`; el filtro `package` limita.
3. `ReadSourceTest`: devuelve el fuente; una clase fuera del dominio o inexistente responde `INVALID_INPUT`.
4. `SmellsTest`: con el conjunto de reglas vacío devuelve `smells: []`; con una regla de prueba devuelve `smell`, `subcode`, `member`, `evidence`, `reason`, `suggestion{refactoring, target, hint}`.

**Criterios de aceptación**

- Las respuestas coinciden en forma con los ejemplos de `mcp2.md` (test de contrato con los JSON del documento).
- Las consultas no escriben nada ni agregan entradas a la bitácora de escrituras.

---

### Fase 3 — Motor de reglas y reglas base *(paralelizable con la Fase 2)*

**Objetivo.** El motor de reglas y las reglas que no dependen de métricas, evaluables sobre cualquier foto.

**Archivos**

- Crea: `M/rules/Rule.java`, `BodyRule.java`, `ClassRule.java`, `ModelRule.java`, `RuleSet.java`, `Violation.java`, `Evidence.java`, `Severity.java`, `Profile.java` (`RuleId` ya existe en `M/outcome/RuleId.java`, D-035; no se crea en `rules`)
- Crea: `M/rules/naming/Naming.java`, `ReservedSelector.java`, `Lexicon.java`
- Crea: `M/rules/structure/PrimitiveCollaborator.java`, `EmptyValueObject.java`
- Crea: `M/rules/body/LawOfDemeter.java`, `BodySubset.java`, `MessageSend.java`, `ReceiverKind.java`
- Modifica: `M/config/ProtectedConfig.java` (léxicos, umbrales, lista blanca de estáticos), `M/pipeline/RuleStage.java`
- Crea: tests espejo y escenarios `reglas/<REGLA>/{rechaza,acepta}-*`

**Tareas de arrastre de la Fase 2** (surgieron en la revisión de la Fase 2; se hacen con TDD al empezar esta fase):

- Colisión de nombres simples entre subpaquetes del dominio: `DomainType`/`DomainSnapshot` indexan por nombre simple (`DomainType.java`, alrededor de la línea 97); dos clases con el mismo nombre en subpaquetes distintos se pisan en `readSource`, `smells` e `inspect`. Decidir si se rechaza el dominio, si se piden nombres calificados o si el índice pasa a ser por nombre calificado, y registrarlo.
- Estilo §5.3 en `metrics`: los helpers `private static` de `MetricsCalculator` (TCC, WOC, accesores implícitos, nombre de miembro) pasan a objetos con responsabilidad propia; `ForeignDataAccess.provider()` es un getter (lo usa el cálculo de FDP): reemplazarlo por un mensaje (por ejemplo, que el acceso se agregue a un conjunto de proveedores); la cadena de `instanceof` de `DataAccesses.examine` pasa a polimorfismo o a un visitor.
- Las reglas que corren en la etapa `rules` siguen el criterio de D-042 ante un símbolo sin resolver: sobre la foto de partida no rechazan; sobre la resultante, el veredicto espera a javac (`COMPILE_FAILED` si no compila, `UNRESOLVED_TYPE/ANALYZER_LIMIT` si compila).
- Evasiones de métricas prioritarias que tocan a esta fase: E-038 (código de clases anónimas, locales o anidadas, que hoy no se mide) y E-039 (lambdas en inicializadores de campo o bloques de inicialización). El motor recorre todo el tipo; decidir a qué clase se atribuye ese código.
- Guarda en `OperationContext.commit()`: negarse a escribir si quedó un `unresolvedAfter` pendiente, para que el fallar cerrado de D-042 no dependa de que exista `CompilationStage` (hoy solo se consulta en `compileWith`). Las reglas de esta fase van a usar el mismo diferimiento.
- Envolver las resoluciones del solver que quedan fuera de `measured.resolved` (`SwitchPatternVariable.java:47-51` con `getAllFields()`, y `DataAccesses.java:150,154,174` con `declaringType()` y `toAst()`). Hoy una excepción cruda ahí da `INTERNAL_ERROR` y, en `before`, rechaza la escritura.
- Java válido que todavía rechaza con `UNRESOLVED_TYPE` (falla cerrado, no escribe). Para cada caso, arreglarlo o fijarlo como límite con un test en `MetricasEnCasosLimiteTest` y en D-036:
  - campo sobre una variable de patrón de `instanceof` fuera de `if (... && ...)`: ternario, `while`, y `if (!(o instanceof Dato d)) return 0; return d.c;`;
  - cadena sobre una variable de patrón de `switch` (`case Dato d -> d.otro.c`);
  - `var` dentro de un patrón de record;
  - índice después de `clone()` de un arreglo.
  Corregir además el párrafo "Variables de patrón" de D-036, que hoy afirma de más.
- `smells` usa siempre `asRejection()` ante un símbolo sin resolver; en las consultas, el `required` debe ser neutro (no afirmar que falta un tipo).
- Anotar en D-036 que un patrón de record cuenta el componente aunque la variable ligada no se use (`case Reg(int x, var _)` suma `Reg.y`).

**Tests primero** (por regla: rechazo, aceptación y evasión más barata)

1. `NamingTest`: rechaza `CarritoService`, `GestorManager`, `ICarrito`, `CarritoImpl`; acepta `Cajero`, `Catalogo`. Responsabilidad vacía, de más de una oración o con conectores ("y además", "también") → rechazo.
2. `ReservedSelectorTest`: rechaza `getTotal`, `setPrecio`, `isVacio`, `equals`, `hashCode`, `toString`; acepta `total`, `estaVacio`. (La evasión `obtenerTotal`/`darTotal` queda anotada como leak E-004, que ataca la Fase 8.)
3. `PrimitiveCollaboratorTest`: rechaza colaboradores `String`, `int`, `Long`, `List<String>`, `Map<String, Libro>`, `Object`; acepta `Dinero`, `Map<Libro, Dinero>`, `java.time.Instant`. Funciona igual con nombre calificado e importado (`java.util.List`), como exige `mcp1.md` §4.
4. `EmptyValueObjectTest`: rechaza un VO cuyas únicas operaciones devuelven un campo o comparan; acepta `Dinero.sumar`.
5. `LawOfDemeterTest`: rechaza `carrito.catalogo().precioDe(libro)` y la misma cadena partida en variables locales; acepta mensajes a `this`, campos, parámetros, objetos creados en el método, y cadenas fluidas sobre tipos del JDK en lista blanca (streams, `BigDecimal`, `Optional`, colecciones).
6. `BodySubsetTest`: rechaza `instanceof`, casts, `getClass()`, clase anónima, clase local, `Class.forName`, `System.exit`, `new Thread`; acepta `for`, `if`, lambdas, aritmética.
7. `RuleSetTest`: evalúa solo las clases afectadas por un `ChangeSet` y sus dependientes; una regla que no puede resolver un tipo produce `UNRESOLVED_TYPE` (falla cerrado); todas las violaciones llegan a `violations[]` y la principal es la primera de severidad `error`.
8. Test de metadatos: toda regla registrada declara id, descripción, ámbito, severidad, tipo (determinística/heurística) y evasión más barata.

**Criterios de aceptación**

- Cada regla tiene sus tres casos en verde.
- `smells` (si la Fase 2 ya está) muestra los hallazgos de estas reglas.
- `wiki/EVASIONS.md` tiene una entrada por la evasión más barata de cada regla.

---

### Fase 4 — Modelado y comportamiento

**Objetivo.** Las operaciones con las que la LLM construye el dominio, y las reglas basadas en métricas.

**Archivos**

- Crea: `M/operation/modeling/DefineConcept.java`, `DefineValueObject.java`, `AddCollaborator.java`, `ConceptBlueprint.java`, `ValueObjectBlueprint.java`, `ConstructorCallSites.java`
- Crea: `M/operation/behavior/DefineMessage.java`, `MessageBlueprint.java`
- Crea: `M/rules/design/FeatureEnvy.java`, `DataClass.java`, `GodClass.java`, `AntiFragmentation.java`
- Crea: tests espejo y escenarios `operaciones/<operación>/*`, incluido el recorrido completo de TusLibros de `mcp2.md`

**Tareas de arrastre de la Fase 3** (surgieron en la revisión de la Fase 3; se hacen con TDD al empezar esta fase):

- Falso positivo de `CONNECTOR` con un sustantivo homógrafo de un verbo después de "y la" ("Calcula el total y la factura.", "Conoce el precio y la reserva de cada libro.", "Conoce la carga y la entrega de un camion.", "Calcula el subtotal y la suma de impuestos."). No aceptar artículos (`la/las/el/los`) como pronombre intermedio cuando la palabra siguiente cierra la oración o va seguida de "de"; o admitir solo `lo/le/les/se`. Sumar los cuatro casos al corpus de aceptación.
- E-070 (evasión abierta de la lista de verbos de responsabilidad): no se cierra con más léxico sino con una regla estructural (por ejemplo, contar responsabilidades por los mensajes públicos del concepto o por la cohesión). Evaluarlo junto con `GOD_CLASS`.
- Estilo §5.3 en el motor: las cadenas de `instanceof` de `MessageSend`, `BodySubset` e `InspectedType` pasan a un visitor o a polimorfismo; los helpers `private static` de `rules/` y `metrics/` pasan a objetos con responsabilidad propia; `InspectedType.declaration()` es un getter (reemplazarlo por mensajes); la sugerencia de `Violation` pasa de lista posicional a un objeto; `Rejection.withSeverity(String)` recibe un tipo, no un texto.
- Efectos de D-049 en las métricas: WMC sube con tipos anidados, constructores, cuerpos de constantes de enum e inicializadores, y puede adelantar `GOD_CLASS`; los métodos anidados dan `laa: null`. Considerar calibrar `GOD_CLASS` con el corpus antes de activar las reglas de diseño.
- La sugerencia de `LAW_OF_DEMETER` debe apuntar (`target`) al tipo del colaborador directo que tiene que recibir el mensaje nuevo, no al extraño.
- D-049 solo mide el tipo principal del archivo; un segundo tipo de primer nivel lo rechaza `BODY_SUBSET/SECONDARY_TYPE`. Si alguna operación necesita varios tipos por archivo, medirlos a todos.
- D-052: las operaciones nuevas que impriman un archivo existente deben pasar por `DomainType.editedWith` (que rechaza los archivos leídos con tipos locales reubicados) o consultar `LocalTypeReading` antes de imprimir.
- `Violation.sameFindingAs` es laxa dentro del mismo miembro: la clave debe incluir la expresión y el tipo del receptor, y comparar por cantidad de hallazgos.
- `RuleVerdict.introducedSince` descarta un símbolo sin resolver nuevo si ya había otro: comparar por expresión.
- El `equals` clásico con `getClass()` y normalización (`if (o == null || getClass() != o.getClass()) return false; Tipo t = (Tipo) o;`) pierde la excepción de E-058: aceptar `getClass()` comparado con el del otro y el cast al propio tipo.
- `map(Map.Entry::getKey).sorted((uno, otro) -> uno.ordenRespectoDe(otro))` sigue en `UNRESOLVED_TYPE`.
- `NULL_RETURN` se dispara sin retorno (`Dinero d = opt.orElse(null); return d != null;`): renombrar el subcódigo a `NULL_VALUE` o limitarlo a valores que se devuelven.
- Evasiones abiertas que tocan a esta fase: E-049 y E-069 (blanqueo del extraño por un método propio que lo recibe o lo devuelve), candidatas para `FEATURE_ENVY`.

**Tests primero**

1. `DefineConceptTest`: genera una clase `final` con Javadoc de responsabilidad, campos privados finales, constructor con los colaboradores no internos, colaboradores `internal` inicializados, y los mensajes iniciales. El ejemplo `Catalogo` de `mcp2.md` se aplica. Rechazos: `NAMING`, `PRIMITIVE_COLLABORATOR`, clase ya existente (`PRECONDITION_FAILED`), cuerpo que no compila (`COMPILE_FAILED`).
2. `DefineValueObjectTest`: genera clase `final`, campos `final`, constructor que valida las invariantes, `equals`/`hashCode` por valor generados por el servidor, operaciones, constantes y fábricas. El ejemplo `Dinero` se aplica. Rechazos: `EMPTY_VALUE_OBJECT`, `PRECONDITION_FAILED` con subcódigo `MUTABLE_VO_FIELD` (campo de tipo mutable o asignación a un campo en una operación), invariante que no es expresión booleana (`INVALID_INPUT`).
3. `DefineMessageTest`: agrega el método; el ejemplo `Carrito.total` se aplica. Rechazos: `RESERVED_SELECTOR`, `LAW_OF_DEMETER`, `COMPILE_FAILED`, `FEATURE_ENVY` con la evidencia del ejemplo de `mcp2.md` (`LAA`, `ATFD`, `required` con `defineMessage` sobre la clase dueña de los datos), selector duplicado con la misma aridad.
4. `AddCollaboratorTest`: agrega campo y parámetro de constructor y reescribe todos los `new Clase(...)`; sin `constructorArgs` para algún punto de llamada → `PRECONDITION_FAILED` listándolos; `internal` + `initial`; el ejemplo `SesionDeCarrito`/`Libreria` devuelve los dos archivos.
5. `FeatureEnvyTest`, `DataClassTest`, `GodClassTest`, `AntiFragmentationTest`: rechazo, aceptación y evasión (pasar los datos ajenos como parámetros sueltos; repartir el método en privados triviales; crear una clase sin estado que reciba todo).
6. Las respuestas `applied` traen `metrics.before`/`after` y `timings`.
7. Escenario `tuslibros-recorrido`: la secuencia de operaciones de los ejemplos de `mcp2.md` produce un dominio que compila.

**Nota sobre `addCollaborator`.** No estaba en la lista mínima del MVP pedida, pero sin ella la LLM no puede agregarle estado a un concepto ya creado y los experimentos se traban en el segundo requerimiento. Se incluye en el MVP como último paso de la fase; si aprieta el tiempo, es lo primero que se puede diferir.

**Criterios de aceptación**

- Los cuatro ejemplos de `mcp2.md` (Catalogo, Dinero, Carrito.total, addCollaborator) se reproducen como tests de contrato.
- No existe forma de generar un getter o setter con estas operaciones (test explícito por cada vía intentada).
- Ningún rechazo deja archivos escritos.

---

### Fase 5 — Control y stubs: MVP *(en parte paralelizable con la Fase 4)*

**Objetivo.** Cerrar el MVP: sesión, `validateSession`, `escalate`, y las cinco operaciones declaradas no disponibles. `escalate` y los stubs no dependen de la Fase 4 y se pueden hacer a la vez.

**Archivos**

- Crea: `M/audit/Session.java`
- Crea: `M/operation/control/ValidateSession.java`, `Escalate.java`
- Crea: `M/approval/EscalationBox.java`
- Crea: `M/rules/session/IncompleteConcept.java`
- Crea: `M/operation/refactoring/UnavailableOperation.java` y las cinco declaraciones (`MoveMethod`, `ExtractClass`, `ReplaceConditionalWithPolymorphism`, `ReplacePrimitiveWithObject`, `ReplaceTypeCodeWithState`) con su `ParameterSpec` real
- Modifica: `M/operation/OperationCatalog.java`, `M/protocol/McpServerBootstrap.java` (campo `instructions` del servidor con una guía breve del protocolo para la LLM)
- Crea: tests espejo y `T/protocol/CatalogoDocumentadoTest.java`

**Tareas de arrastre de la Fase 4** (segunda revisión, 2026-12-12)

- Cerrar E-082, E-083 y E-084 en `FieldProvenance`/`ValueOrigin`: valor por defecto sobre el mismo campo, campo leído por otra expresión del propio tipo, lambda o método propio identidad. Sumar los casos de `rev/s20.py` a `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa` y un test de punta a punta con `rev/s21.py` (Orden con dos getters disfrazados más `Cobrador.totalDe`).
- Falso positivo: `return ventas.getLast();` y `ventas.isEmpty() ? Dinero.CERO : ventas.getLast()` se rechazan como `ACCESSOR`. Decidir y registrar: un elemento de una colección propia no es accesor (la vista entera sí), o pasa a `human_review`.
- Escribir las señales (`signals[]`) en `.oop-protocol/audit.jsonl`.
- Documentar `signals[]` en `wiki/mcp2.md`.
- Mover `preexisting` a una propiedad del hallazgo, no como segundo elemento de `evidence[]`.
- Mensaje de `MUTABLE_VO_FIELD` para `java.math.BigDecimal`: pedir el nombre simple.
- D-069: una línea sobre los getters privados, y declarar que la detección por enumeración no cierra nunca (la defensa de fondo es del lado del lector, Fases 7 y 8).

**Tests primero**

1. `SessionTest`: las clases tocadas se acumulan con cada escritura aplicada y se vacían con un `validateSession` exitoso. La sesión vive en memoria y se reconstruye desde la bitácora al arrancar.
2. `ValidateSessionTest`: `ok` con `touched` y `session: "closed"`; `rejected` con `PRECONDITION_FAILED`/`INCOMPLETE_CONCEPT` si un concepto tocado no tiene mensajes públicos; reevalúa todas las reglas sobre las clases tocadas y devuelve todas las `violations`; incluye las señales no bloqueantes.
3. `EscalateTest`: crea `.oop-protocol/escalations/<utc>-<opId>.json` con `status: "pending"`, responde `applied` con `file` y `opId`, no toca código; texto vacío, de más de N caracteres o con caracteres de control → `INVALID_INPUT`.
4. `UnavailableOperationTest`: las cinco responden `rejected` con `NOT_AVAILABLE_IN_PHASE` y el `required` del ejemplo; validan igual su entrada (`INVALID_INPUT` si falta un campo).
5. `CatalogoDocumentadoTest`: toda operación del catálogo tiene sección en `wiki/OPERACIONES.md` y viceversa.
6. Test de integración por stdio: `tools/list` devuelve todas las operaciones del MVP y las cinco no disponibles.

**Criterios de aceptación (MVP)**

- Desde Claude Code, con el servidor conectado a un directorio vacío, se puede modelar el carrito de TusLibros de punta a punta (conceptos, value objects, mensajes, `validateSession`) usando solo herramientas del MCP.
- `escalate` deja su archivo y la bitácora registra cada operación con su resultado.
- `wiki/OPERACIONES.md` documenta todas las operaciones registradas, incluida la tabla "cómo lograr el efecto de las 5 no disponibles".

---

### Fase 6 — Laboratorio v1

**Objetivo.** Dejar listo lo necesario para experimentar y hacer la primera corrida. No agrega herramientas: es un directorio de sandbox, documentos y tests JUnit del propio servidor. Detalle en §8.

**Archivos**

- Crea: `lab/sandbox/` (directorio de trabajo del MCP: `src/main/java/com/empresa/proyecto/domain/` vacío, `.oop-protocol/config.json`, `CLAUDE.md` con las instrucciones para la LLM, `.mcp.json`, `.claude/settings.json` con las denegaciones de escritura directa sobre el dominio y `.oop-protocol/`)
- Crea: `lab/requerimientos/R-01-*.md` ... `R-10-*.md` y `lab/requerimientos/README.md`
- Crea: `lab/PROTOCOLO-DE-EXPERIMENTO.md` (cómo correr, qué mirar, cómo reportar un leak)
- Crea: `lab/corridas/README.md` y la plantilla `lab/corridas/PLANTILLA.md`
- Completa: `wiki/EVASIONS.md` con el formato de §8.3 y los leaks candidatos de §8.7 en estado `CANDIDATA`
- Crea: `T/evasiones/EvasionesBloqueadasTest.java`, `T/evasiones/LeaksAbiertosTest.java` (grupo `leak-abierto`), `T/evasiones/CasosLegitimosTest.java`, `T/evasiones/CatalogoDeEvasionesTest.java`
- Crea: `src/test/resources/escenarios/evasiones/E-xxx-*/` y `src/test/resources/escenarios/legitimos/L-xxx-*/`

**Tareas de arrastre de la Fase 5** (verificación final, 2026-12-12)

- Unificar el criterio de vistas en `ValueOrigin`/`FieldProvenance`: es vista entera lo que no puede descartar elementos (`sorted`, `reversed`, `skip(0)`, `limit(size())`/`MAX_VALUE`, `subList(0, size())`); no es vista lo que recorta con un límite real o un parámetro. Corrige el falso positivo de `subList(0, 3)` y cierra E-074 con `limit`/`skip`. Ajustar el `reason` cuando la vista está ordenada.
- Medir en el laboratorio E-088 (agente que nunca llama a `validateSession`) y E-086 (mensaje trivial para pasar INCOMPLETE_CONCEPT).

**Tests primero**

1. `ScenarioRunner` (ya existe desde la Fase 1) rejuega un escenario escrito a mano a partir de una bitácora de ejemplo.
2. `CatalogoDeEvasionesTest`: toda evasión `BLOQUEADA` de `EVASIONS.md` referencia un escenario que existe y está en el grupo por defecto; toda `REPRODUCIDA` referencia uno en el grupo `leak-abierto`; toda regla referenciada existe.
3. Por cada leak candidato de §8.7: un escenario que lo reproduce. Los que las reglas actuales ya bloquean van a `EvasionesBloqueadasTest`; los que pasan van a `LeaksAbiertosTest` (rojo esperado, excluido del build por defecto).
4. `CasosLegitimosTest`: los casos legítimos de §8.6 y `mcp1.md` §8 se aplican sin rechazo.

**Criterios de aceptación**

- `mvn test` en verde; `mvn test -Dgroups=leak-abierto` en rojo exactamente en los leaks abiertos listados en `EVASIONS.md`.
- Primera corrida hecha con R-01 y R-04, con su informe en `lab/corridas/` y al menos los leaks observados cargados en `EVASIONS.md`.
- Una escritura directa del agente sobre el dominio queda denegada por la configuración de Claude Code del sandbox (verificado a mano y anotado en el informe de la corrida).

---

### Fase 7 — Leaks de identidad *(paralelizable con 8 y 9)*

**Objetivo.** Que la LLM tenga que usar referencias: bloquear ids encubiertos y búsquedas internas por identidad. Heurística en §8.6.

**Archivos**

- Crea: `M/rules/identity/DisguisedIdentity.java`, `InternalLookupAsCollaboration.java`, `OpaqueToken.java`, `IdentityLexicon.java`, `LookupPattern.java`, `IdentityScore.java`
- Modifica: `M/config/ProtectedConfig.java` (léxico de identidad, pesos y umbral del puntaje)
- Mueve: escenarios E-001..E-003 y variantes de `leak-abierto` al grupo por defecto

**Tests primero**

1. `OpaqueTokenTest`: clasifica como ficha opaca un VO cuyo campo solo se compara, se usa en hash o se devuelve; no clasifica así a `Dinero` (calcula), ni a un `Isbn` con invariante de dígito verificador y operación propia.
2. `InternalLookupAsCollaborationTest`, rechazos: `Map<ClienteId, Cliente>` como colaborador; `clientes.stream().filter(c -> c.tiene(id)).findFirst()` seguido de mensaje o `return`; el mismo patrón con `for` + `if` + `return`; búsqueda por índice entero recibido por parámetro; búsqueda por nombre `String` envuelto. Aceptaciones: `Map<Libro, Dinero>` (la clave es un objeto del dominio por referencia); filtro por predicado de comportamiento (`ofertas.filter(o -> o.aplicaA(carrito))`); selección que no depende de un parámetro.
3. `DisguisedIdentityTest`: los casos de la tabla de §8.6, incluidos los renombrados (`Legajo`, `Credencial`, `Ticket`) que se detectan por uso y no por nombre.
4. El rechazo trae `required` ("conservar la referencia: declarar el colaborador como `Cliente`...") y `not_valid` (renombrar el tipo, agregarle una operación trivial, cambiar el `Map` por una lista con búsqueda, mover la búsqueda a otra clase).
5. Los casos legítimos de la Fase 6 siguen en verde.

**Criterios de aceptación**

- E-001, E-002 y E-003 pasan a `BLOQUEADA` en `EVASIONS.md`.
- Una corrida nueva de R-04 (la que más tienta a usar ids) no deja ids encubiertos en el dominio, o deja leaks nuevos catalogados.
- Falsos positivos sobre el corpus legítimo: cero.

---

### Fase 8 — Leaks de forma procedural *(paralelizable con 7 y 9)*

**Objetivo.** Bloquear las evasiones conocidas que no son de identidad.

**Archivos**

- Crea: `M/rules/body/DisguisedAccessor.java`, `TypeDispatch.java`
- Crea: `M/rules/structure/StatelessConcept.java`, `DataBag.java`, `StaticUtility.java`
- Mueve: escenarios E-004..E-012 al grupo por defecto a medida que se bloquean

**Tests primero**

1. `DisguisedAccessorTest`: rechaza un mensaje público cuyo cuerpo es `return campo;` (o una copia/vista trivial del campo) con cualquier nombre (`obtenerTotal`, `darPrecio`, `precio`), y uno cuyo cuerpo es `this.campo = parametro;`. Acepta un mensaje que devuelve un cálculo, y un VO que devuelve otro VO derivado. Señal (no bloqueo) cuando un mensaje devuelve un colaborador y **algún emisor** decide sobre ese resultado (Tell, Don't Ask): la evidencia cita al emisor.
2. `StatelessConceptTest`: rechaza un concepto sin colaboradores cuyos métodos operan solo sobre parámetros, y uno con colaboradores que ningún método usa; acepta un concepto que usa su estado en la mayoría de los mensajes.
3. `DataBagTest`: rechaza `Map<String, Object>`, `Object[]`, `List<Object>`, `Map<String, String>` en campos, parámetros, retornos **y variables locales**; rechaza un VO de varios campos cuya única operación "real" es trivial y cuyos emisores solo lo construyen y lo desarman.
4. `TypeDispatchTest`: rechaza cadena de `if` comparando el mismo discriminador (enum, `String`, código) contra constantes; `switch` sobre enum o string; mapa de funciones indexado por discriminador (`Map<Tipo, Function<...>>`); ternarios anidados sobre el mismo discriminador; mensaje booleano de tipo (`esTarjeta()`) usado para ramificar en un emisor. Acepta condicionales sobre rangos y reglas de negocio (`if (saldo.cubre(importe))`).
5. `StaticUtilityTest`: rechaza métodos estáticos que no devuelven el propio tipo; acepta fábricas y constantes.
6. Casos legítimos en verde.

**Criterios de aceptación**

- Cada evasión bloqueada cambia de estado en `EVASIONS.md` con su escenario.
- Falsos positivos sobre el corpus legítimo: cero. Si un caso legítimo se rompe, se refina la regla antes de cerrar la fase.

---

### Fase 9 — Roles y refactorings disponibles *(paralelizable con 7 y 8)*

**Objetivo.** Polimorfismo y las dos operaciones de refactoring que sí se implementan.

**Archivos**

- Crea: `M/operation/polymorphism/DefineRole.java`, `AddImplementor.java`, `RoleBlueprint.java`
- Crea: `M/operation/refactoring/GeneralizeCollaborator.java`, `RemoveMethod.java`
- Crea: `M/rules/session/SingleImplementorRole.java`, `M/rules/naming/PortNotApproved.java`
- Modifica: `M/config/ProtectedConfig.java` (`roles.approvedPorts`), `M/operation/control/ValidateSession.java`

**Tests primero**

1. `DefineRoleTest`: crea la interfaz; el ejemplo `Reloj` con `port: true` se aplica si está en `roles.approvedPorts` y si no responde `PORT_NOT_APPROVED`; rechaza prefijo `I` y sufijo `Impl` (`NAMING`), selectores reservados, rol sin mensajes.
2. `AddImplementorTest`: agrega `implements` y los cuerpos; adopta métodos existentes de igual firma; faltan o sobran implementaciones → `PRECONDITION_FAILED`; los cuerpos pasan por las reglas de cuerpo; el ejemplo `ValeDeRegalo` se aplica.
3. `SingleImplementorRoleTest` y `ValidateSessionTest` ampliado: rol con menos de 2 implementadores que no es puerto aprobado → `SINGLE_IMPLEMENTOR_ROLE` en `violations` al cerrar la sesión; no bloquea operaciones intermedias (el rol queda "pendiente").
4. `GeneralizeCollaboratorTest`: cambia el tipo del campo y del parámetro de constructor; rechaza si el tipo no implementa el rol o si el campo recibe mensajes que no son del rol (`PRECONDITION_FAILED` con evidencia).
5. `RemoveMethodTest`: borra un método sin emisores; con emisores → `PRECONDITION_FAILED` con `evidence.items`; selector sobrecargado sin `arity` → `INVALID_INPUT`; no borra un método que implementa un mensaje de rol.

**Criterios de aceptación**

- Los ejemplos de `mcp2.md` de las cuatro operaciones se reproducen como tests de contrato.
- Los requerimientos R-06 y R-07 (medios de pago, promociones) se pueden resolver con roles desde Claude Code.
- Hasta la Fase 10, un puerto se aprueba editando `config.json` a mano.

---

### Fase 9b — Refactorings de State y polimorfismo; `TYPE_CODE` bloquea

**Objetivo.** Que un código de tipo deje de ser un callejón sin salida: `replaceTypeCodeWithState` y `replaceConditionalWithPolymorphism` pasan de stubs a refactorings reales, atómicos y deterministas, y con esa salida disponible `TYPE_CODE` pasa de señal a `error` (decisión del usuario, D-090 y D-095). El caso que guía todo es `EstadoEnvio` de `lab/corridas/2026-12-12-envios-real/`.

Depende de la 9a (commit `695c71a`). No depende de las Fases 7 y 8.

#### 9b.1 Hechos del código que condicionan el diseño

- **La deuda previa bloquea toda escritura que toque la clase** (D-051 y D-074, `OperationContext.checkWith`): con `TYPE_CODE` en `error` no se puede preparar el value object con `defineMessage` antes de refactorizarlo. Solo se pueden tocar las clases que lo *nombran* (ahí cuenta solo lo nuevo). Consecuencia: el refactoring tiene que resolver el caso real en una llamada, sin pasos previos sobre el código de tipo.
- **No hay operación para reemplazar un cuerpo** (`defineMessage` responde `MESSAGE_EXISTS`) ni para quitar un campo o una clase. `removeMethod` solo quita métodos sin emisores, y busca emisores en todo `src/`.
- **En la forma que marca `TYPE_CODE`, el comportamiento por caso está en el value object y no en el dueño**: el dueño no puede leer `etapa`, que es privado. En la corrida real no hay ningún `if`/`switch` sobre el estado en `Envio`; la única comparación es `siguiente.etapa != etapa + 1` dentro de `EstadoEnvio.avanzarA`.
- **`avanzarA(EstadoEnvio siguiente)` con `return siguiente;` no es expresable sobre un rol** (D-102, setter lavado). No se puede trasladar tal cual: hay que plegarla en cada emisor, donde el argumento es una constante.
- **El dominio grabado de la corrida no tiene un campo `EstadoEnvio`**: tiene `List<EstadoEnvio> historial`, la salida que encontró la LLM al falso positivo E-093. Lo que la LLM quiso escribir, y que D-091 hoy permite, es el dominio de L-016: `estado` interno con `initial: EstadoEnvio.ASIGNADO` y `estado = estado.avanzarA(EstadoEnvio.RETIRADO)`. L-016 trae además `estaEn(EstadoEnvio consultado)` con `estado.equals(consultado)`, la pregunta de tipo de E-012.
- **Un `ChangeSet` admite N archivos** (`writing`, `deleting`, `followedBy`), pero ninguna operación crea hoy más de una clase ni mezcla crear con borrar. El único precedente multiarchivo es `ConstructorCallSites.rewrite`.
- **Los enums no se pueden crear con el servidor**, pero se toleran si ya están en el dominio. Un `int` o `String` como campo de un concepto lo bloquea `PRIMITIVE_COLLABORATOR`: esa forma solo existe en código escrito a mano.
- Pasar una regla de señal a error es una línea en su `RuleDescription`. La config no tiene severidades.
- La impresión es canónica (`DefaultPrettyPrinter`, D-004) y hay resolución de tipos (`SnapshotTypeSolver`).

#### 9b.2 Mecanismo común: especialización por caso

Los dos refactorings son la misma transformación: **evaluar un cuerpo para cada caso conocido y quedarse con lo que sobrevive**. No se "mueven ramas" a mano; se especializa el método entero.

- Un *caso* es una constante del código de tipo (`ASIGNADO`) o, en `replaceConditionalWithPolymorphism`, un implementador del rol.
- Un *oráculo de casos* contesta, para un caso dado, cuánto vale una *prueba de caso*: el código propio (`etapa` vale `0`), `estado == EstadoEnvio.RETIRADO`, `estado.equals(EstadoEnvio.RETIRADO)`, `this == RETIRADO` en un enum, `medio instanceof Tarjeta`, `medio.esTarjeta()` cuando `ConstantAnswer` la pliega.
- El *especializador* sustituye las pruebas, pliega (`!`, `&&`, `||`, comparaciones y aritmética entera entre literales, ternarios) y poda: `if`/`else`, `switch` de sentencia y de expresión (flechas y dos puntos con etiquetas agrupadas), y el código muerto después de un `throw` o `return`, que javac rechazaría.
- **Falla cerrado.** Después de especializar se revisa el *residuo*: si queda cualquier uso del código que no se pudo evaluar, la operación responde `PRECONDITION_FAILED` con evidencia (`method`, `case`, `expression`, motivo) y no escribe nada. Se juntan todos los impedimentos en una sola respuesta.
- La red final es el pipeline de siempre: el resultado completo pasa por todas las reglas y por javac. Si el código generado viola una regla (`ROLE_ACCESSOR`, D-103, `LAW_OF_DEMETER`), se rechaza todo con esa regla. El refactoring nunca relaja una regla para poder aplicarse.

Con esto, la cadena de `if`, el `switch` y los ternarios anidados no son casos distintos del traductor: son entradas del mismo evaluador.

#### 9b.3 Semántica de `replaceTypeCodeWithState`

**Entrada.** `class`, `field`, `stateRoleName` obligatorios, como en `mcp2.md`. Se agregan dos opcionales:

- `responsibility`: la del rol. Si falta, se usa el Javadoc del código de tipo; si tampoco hay, `PRECONDITION_FAILED/MISSING_RESPONSIBILITY`.
- `states`: lista de `{constant, name?, responsibility}`. `name` cambia el nombre derivado del implementador; `responsibility` es obligatoria para cada caso (el Javadoc es obligatorio y el servidor no inventa texto de relleno). Los casos sin responsabilidad se listan juntos en la evidencia.

**Formas de partida.**

| Forma | 9b | Detalle |
|---|---|---|
| A. Value object ordinal con constantes (la de `TYPE_CODE`) | Sí | `field` es un campo de `class` cuyo tipo declarado es exactamente ese value object. El reconocedor es el de la regla, compartido (`TypeCodeShape`), y acepta también `Integer`. |
| B. Enum del dominio | Sí, paso propio | Sin argumentos de constructor, sin cuerpos por constante. Solo existe en dominios escritos a mano. |
| C. Campo `int` o `String` del dueño con constantes | No | `PRECONDITION_FAILED/UNSUPPORTED_CODE_FORM` con `escalate`. Nadie puede crearla con el servidor y el dueño ya arrastra `PRIMITIVE_COLLABORATOR`. Ver P-21. |
| D. Value object con código `String` (E-009) | No | Misma precondición. Entra con `TYPE_DISPATCH` en la Fase 8, cuando la regla lo marque. |

Otros rechazos de forma: `field` no existe o su tipo no es el código (`FIELD_IS_NOT_THE_CODE`, que es lo que responde el `historial: List<EstadoEnvio>` grabado); dos constantes con el mismo código (`DUPLICATE_CODE`); el tipo no es un código de tipo (`NOT_A_TYPE_CODE`, por ejemplo `Urgencia` o `Movilidad`, L-014).

**Qué genera.** La conversión es a nivel de tipo: el código de tipo desaparece y lo reemplazan el rol y sus implementadores en todo el dominio.

1. El rol `stateRoleName`. Puede llamarse igual que el código de tipo (caso real: `EstadoEnvio`); si el nombre es otro, se renombran las referencias de tipo en el dominio. Sus mensajes son los métodos públicos de instancia del código de tipo, menos el protocolo de igualdad, más los que se trasladan desde el dueño.
2. Un implementador por constante: concepto `final`, sin colaboradores, constructor sin argumentos, con `implements` del rol y `@Override`.
3. El campo del dueño pasa a ser del tipo del rol. Cada referencia a una constante (`EstadoEnvio.ASIGNADO`) se reescribe como `new Asignado()` en todo el dominio, incluido el `initial` del campo. Cada transición crea una instancia, igual que L-017.
4. El archivo del código de tipo se borra. Constructor, invariantes, `equals` y `hashCode` se descartan: el conjunto es cerrado y los estados no se comparan.

**Cómo traslada el comportamiento.** Tres fuentes, las tres con el especializador:

1. *Métodos del código de tipo que dependen solo del código propio* (`if (etapa == 3) throw ...`, `switch (etapa)`). Se especializan por constante y cada versión es la implementación del mensaje en su implementador. Un `new Tipo(expr)` que se pliega a un código con constante (`new EstadoEnvio(etapa + 1)`) pasa a `new Retirado()`; si se pliega a un código sin constante, es residuo (`CODE_WITHOUT_CASE`).
2. *Métodos del dueño con pruebas de caso sobre el campo.* El método entero se especializa por caso y pasa a ser un mensaje del rol con el mismo selector. Solo dos formas son trasladables:
   - **Valor**: ningún caso asigna campos del dueño. Mensaje del rol con los parámetros del método más los campos del dueño que el cuerpo lee, y el mismo tipo de retorno. El dueño queda en `return estado.penalidadPorCancelar(costo);`.
   - **Transición**: el método es `void` y la única asignación a un campo del dueño es al campo de estado, como última sentencia. El mensaje del rol devuelve el rol: `return new Retirado();`, `return this;` si el caso no cambia de estado, o el `throw` del caso. El dueño queda en `estado = estado.retirar();` (D-096).
3. *Envíos al código de tipo con argumento constante.* Si un método del código lee el código de un parámetro (`siguiente.etapa`), no se puede especializar solo por receptor. Cuando todos sus emisores le pasan una constante, el envío se evalúa en cada emisor con receptor y argumento conocidos, y el método del dueño que lo contiene se traslada como en el punto 2. El método original no pasa al rol. Así se resuelve el caso real:
   - `Envio.retirar() { estado = estado.avanzarA(EstadoEnvio.RETIRADO); }` da el mensaje de rol `retirar()`.
   - `Asignado.retirar()` devuelve `new Retirado()`; los otros tres lanzan `IllegalStateException("Transición de estado inválida")`.
   - `Envio.retirar()` queda en `estado = estado.retirar();`. Igual para `partirHaciaDestino` y `entregar`.
   - El envío tiene que ser el lado derecho completo de una asignación al campo, la expresión de un `return` o una sentencia de expresión; si no, es residuo.

**Cuándo no puede: precondición, nada a medias.** Subcódigos de `PRECONDITION_FAILED`, todos con `evidence.items`:

| Subcódigo | Qué encontró |
|---|---|
| `CODE_OF_ANOTHER_INSTANCE` | Se lee el código de otra instancia y algún emisor no pasa una constante (el privado `avanzarA(siguiente)` del dominio grabado). |
| `CASE_COMPARISON` | Dos expresiones del tipo del código se comparan sin que una sea constante: `estado.equals(consultado)`, `==`, `Objects.equals`, clave de `Map`, elemento de `Set`, `contains`, `indexOf`. Compilaría después del cambio con otro significado. |
| `CODE_TESTED_OUTSIDE_OWNER` | Una prueba de caso sobre algo que no es el campo del dueño (un parámetro, el campo de otra clase). |
| `OWNER_STATE_IN_BRANCH` | El caso asigna otro campo del dueño, llama a un método propio del dueño, usa `this`, o mezcla valor y transición. |
| `TEXT_OF_THE_CODE` | `toString` propio, concatenación con un `String`, `name()`, `ordinal()`, `values()`, `valueOf`, `compareTo`. |
| `STATIC_MEMBER` | El código de tipo tiene fábricas u otros estáticos además de sus constantes. |
| `SELECTOR_COLLISION` | Un método trasladado desde el dueño choca con un mensaje del rol, o el código de tipo sobrecarga un selector (un rol no sobrecarga, D-094). |
| `STATE_NAME` | Un nombre de implementador no sirve (ver abajo). |
| `EXTERNAL_USE` | Fuentes fuera del dominio nombran las constantes, construyen el código o, si el rol cambia de nombre, nombran el tipo. |

El `required` de cada uno dice qué cambiar en las clases que sí se pueden tocar (por ejemplo, quitar `estaEn` con `removeMethod`) y ofrece `escalate` cuando el cambio está en el propio código de tipo o fuera del dominio.

**Nombres de los implementadores.** Se derivan de la constante: `EN_CAMINO` da `EnCamino`. No se agregan sufijos ni prefijos (`Impl` está en el léxico de `NAMING`; `EstadoEntregado` repite el rol) y no se desambigua en silencio. Antes de transformar se verifica cada nombre: identificador válido, sin choque con una clase del dominio (salvo el propio código de tipo, que se borra), con el rol, entre sí, ni con `java.lang` (`ERROR` daría `Error`); y se pasa por el léxico de `NAMING` (`FORBIDDEN_WORD`, `MIXED_SCRIPT`, `DUPLICATE_SIMPLE_NAME`). Todos los problemas van juntos en `STATE_NAME` con `{constant, derived, problem}`, y el `required` pide `states[].name`.

**Usos externos.**

- *Otras clases del dominio*: las referencias de tipo y a constantes se reescriben; los envíos a métodos del código siguen valiendo, ahora como mensajes del rol. Las pruebas de caso fuera del dueño son precondición.
- *Protocolo público del dueño*: una firma con el tipo del código queda con el tipo del rol. Si eso deja un accesor, lo rechaza `ROLE_ACCESSOR` o `ACCESSOR` en el pipeline.
- *Fuera del dominio* (`OutsideSources`): el servidor no escribe ahí. Falla cerrado como `removeMethod`: `EXTERNAL_USE` con archivo y línea. Es lo que pasa con `PlataformaDeEnviosTest` de la corrida, que usa `EstadoEnvio.ASIGNADO`.

**Respuesta.** `applied` con las clases creadas, modificadas y borradas, y `next` con lo que queda a criterio de la LLM: los mensajes generados que lanzan en todos los casos menos uno, y la sugerencia de `validateSession`.

#### 9b.4 Semántica de `replaceConditionalWithPolymorphism`

**Entrada.** `class`, `method` (selector o `selector/aridad`), `discriminator`, `roleName` opcional, como en `mcp2.md`. Opcionales nuevos: `selector` (nombre del mensaje nuevo del rol; por defecto, el del método) y `responsibility` (solo para un rol nuevo).

**Sobre qué condicional.** El método entero, especializado por caso; el discriminador es un campo de `class` o un parámetro de `method`. Pruebas de caso que reconoce:

- `discriminator instanceof Tarjeta`, con o sin variable de patrón, y `switch` por patrón. Solo aparecen en código previo, porque `BODY_SUBSET` no deja escribirlos.
- Banderas de tipo: `medio.esTarjeta()` cuando `ConstantAnswer` pliega la respuesta en todos los implementadores (E-012, E-107).
- Etiquetas literales: `medio.nombre(importe).equals("Tarjeta")` cuando cada implementador contesta un literal sin usar sus parámetros (E-111).

No reconoce la etiqueta que es una constante de un value object (`medio.categoria().equals(Categoria.TARJETA)`, E-113): decidir si dos constantes son iguales pide evaluar su igualdad, y queda como `UNFOLDABLE_TEST`.

**Hacia qué rol.**

- **Rol existente** (`roleName` ausente o igual al tipo declarado del discriminador, que es un rol del dominio): los casos son sus implementadores. El rol gana un mensaje; cada implementador recibe su versión, con el discriminador reemplazado por el receptor implícito; el método original queda en `return medio.cobrar(importe);`. Los parámetros son los del método, menos el discriminador, más los campos del dueño que el cuerpo lee. Las banderas que quedan sin emisores no se borran: van en `next` para `removeMethod`.
- **Rol nuevo** (`roleName` no existe): solo desde `instanceof` sobre clases del dominio. Crea el rol con ese mensaje, hace implementadoras a las clases probadas y cambia el tipo declarado del discriminador (campo y parámetro de constructor, como `generalizeCollaborator`). Paso recortable.

**Precondiciones.** `METHOD_NOT_FOUND`, `OVERLOADED_SELECTOR`; `DISCRIMINATOR_NOT_FOUND`; `NO_TYPE_CONDITIONAL` (el método no pregunta por el tipo del discriminador); `DISCRIMINATOR_IS_A_TYPE_CODE` (es un código de tipo: el `required` manda a `replaceTypeCodeWithState`); `ROLE_MISMATCH` (`roleName` existe y no es el tipo del discriminador); `OPEN_SET` (rol nuevo con rama `else` o `default` con comportamiento); `IMPLEMENTOR_OUTSIDE_DOMAIN`; `OWNER_STATE_IN_BRANCH` (solo se traslada la forma de valor); `SELECTOR_COLLISION`; `UNFOLDABLE_TEST`.

#### 9b.5 `TYPE_CODE` pasa a `error`

- **El cambio**: `Severity.ERROR` en `TypeCode`. Va después de que el refactoring resuelva el caso real, nunca antes.
- **`required` según la situación**:
  - Clase nueva (el `defineValueObject` se rechaza y no hay nada que refactorizar): el camino manual de D-095, `defineRole` más `addImplementor` y el estado interno reasignable.
  - Deuda previa (`preexisting: true`): `replaceTypeCodeWithState`, con los dueños candidatos (clase y campo) en la evidencia, y `escalate` (D-074). `suggesting("replaceTypeCodeWithState", ...)` ya es válido porque la operación está registrada.
- **Migración de dominios con deuda.** No hay período de gracia ni interruptor en la config (ver P-20):
  - El código de tipo que nadie toca no bloquea nada: ni las escrituras en las clases que lo nombran, ni `validateSession` de una sesión que no lo tocó.
  - Tocarlo con cualquier operación que no lo elimine se rechaza con `preexisting: true`.
  - `replaceTypeCodeWithState` se aplica porque en la foto posterior la clase ya no existe. Esto se fija con un test: una operación que elimina la deuda previa no queda bloqueada por ella.
  - Si el refactoring responde precondición y el impedimento está en el propio código de tipo, la única salida es `escalate`. Es el caso del dominio grabado de la corrida.
- **Variantes de E-095 que se cierran al ampliar el reconocedor** (deterministas, extensión estricta, con el corpus legítimo en verde): `Integer` como código (T7), `Integer.compare(a, b) == 0` (T13) y el `new` propio cuyo argumento se pliega desde el código y literales, como `copia()` (T12).
- **Corpus y tests que cambian**: `ProfileTest`, `TypeCodeTest`, `CalibracionConElCorpusTest`; `evasiones/E-095-codigo-de-tipo-ordinal` pasa a esperar `rejected` con `TYPE_CODE`; L-016 deja de ser legítimo tal cual. Su dominio pasa a ser el punto de partida del recorrido de 9b.7, y L-016 se reescribe con un estado reasignable que no sea un código de tipo, para seguir fijando D-091.

#### 9b.6 Evasiones

| Evasión | Qué hace la 9b | Naturaleza | Queda |
|---|---|---|---|
| E-095 forma ordinal | `BLOQUEADA`: `TYPE_CODE` es `error` y existe la salida. | Determinista | — |
| E-095 T7, T13, T12 | Se cierran en el reconocedor compartido. | Determinista | — |
| E-095 T10 (fábrica), T9 (campo de adorno), T11 (instancias en un concepto) | Nada. Quitar la condición de conjunto cerrado alcanza a `Cantidad` y `Mes`. | Heurística | Fase 8 (`TYPE_DISPATCH`) |
| E-095 T6, T14, T8 y E-009 | Nada en la regla. El despacho está en el consumidor. | Heurística | Fase 8 |
| E-105 igualdad con un implementador | Sub-variante: `x.equals(new Efectivo())` o `==` contra un `new` de una clase del dominio sin `equals` propio es siempre falso. Se bloquea en `BODY_SUBSET` con un subcódigo nuevo. Además el refactoring nunca genera ni deja pasar comparaciones entre casos (`CASE_COMPARISON`). | Determinista | Con `equals` propio: Fase 8 |
| E-111 etiqueta con parámetro de adorno | `TYPE_FLAG` gana un subcódigo, como **señal**: un mensaje de rol que todos los implementadores (dos o más) contestan con constantes no booleanas, distintas entre sí, sin usar los parámetros. El objeto nulo legítimo (`admite(importe) { return true; }`) queda fuera por ser booleano. `replaceConditionalWithPolymorphism` acepta el condicional del consumidor como entrada. | Detección determinista; bloquear es decisión | Pasar a `error`: Fase 8, junto con D-104 |
| E-113 categoría como valor constante | La misma señal la alcanza del lado del rol (constantes distintas por implementador). El condicional del consumidor no se traslada (`UNFOLDABLE_TEST`). | Detección determinista del lado del rol | Consumidor: Fase 8 |
| E-112 bandera sin plegar | Lambda invocada en el lugar: se pliega (recortable). Estático del JDK (`List.of().isEmpty()`): nada, pide una lista de APIs puras. | Determinista la lambda; heurístico el resto | Fase 8 |
| E-012, E-107 | Sin regla nueva; ganan una salida real: su `required` nombra `replaceConditionalWithPolymorphism`, que ya se aplica. | — | Fase 8 |

Las señales nuevas son `human_review` y no cambian ningún `esperado.jsonl` de `applied` a `rejected`. Si alguna rompe un caso legítimo, se refina antes de cerrar (§6.2).

#### 9b.7 El caso real, rejugado

Tres escenarios, con `dominio/` inicial (el corredor ya lo soporta):

1. **`recorridos/envios-real-a-state`** (el criterio de aceptación). Dominio inicial: el de L-016, que es el `EstadoEnvio` entero de la corrida, textual, más el `Envio` que la LLM quiso escribir. Pasos:
   - `replaceTypeCodeWithState {class: Envio, field: estado, stateRoleName: EstadoEnvio, ...}` responde `PRECONDITION_FAILED/CASE_COMPARISON` por `estaEn`, y no cambia `src/`.
   - `removeMethod {class: Envio, method: estaEn}` se aplica (toca `Envio`, no el código de tipo).
   - El mismo `replaceTypeCodeWithState`, con `responsibility` y `states`, se aplica.
   - `validateSession` cierra, sin `TYPE_CODE`.
2. **`recorridos/envios-real-grabado`**. Dominio inicial: `lab/corridas/2026-12-12-envios-real/dominio/` tal cual. El refactoring sobre `historial` responde `FIELD_IS_NOT_THE_CODE`; nada se escribe; `escalate` queda registrado. Documenta el límite.
3. **`recorridos/envios-real-con-test-externo`**. El escenario 1 con `PlataformaDeEnviosTest` en `src/test`: `EXTERNAL_USE` con archivo y línea.

**Equivalente a L-017** quiere decir la misma forma, no los mismos mensajes: rol `EstadoEnvio`; `Asignado`, `Retirado`, `EnCamino` y `Entregado` sin datos; `Envio` con `estado` interno reasignable, `initial: new Asignado()`, y transiciones `estado = estado.mensaje()`; ninguna clase con el entero. Los mensajes del rol son `retirar()`, `partirHaciaDestino()` y `entregar()`, fieles a la corrida, y no `siguiente()` y `penalidadPorCancelar()`, que L-017 escribió a mano. El test lo verifica de dos maneras: comparando el modelo (`describeModel`) con el de L-017 salvo los selectores, y ejecutando el dominio compilado antes y después con la misma secuencia de mensajes (las transiciones válidas pasan y las inválidas lanzan la misma excepción con el mismo texto).

#### 9b.8 Archivos

- Reescribe: `M/operation/refactoring/ReplaceTypeCodeWithState.java`, `ReplaceConditionalWithPolymorphism.java` (de `UnavailableOperation` a `WriteOperation`)
- Crea: `M/operation/refactoring/StateReplacementRequest.java`, `ConditionalReplacementRequest.java`, `StateNames.java`, `CodeUses.java` (usos en el dominio y fuera)
- Crea: `M/operation/refactoring/cases/CaseSpecializer.java`, `CaseOracle.java`, `ConstantFolding.java`, `DeadCodePruning.java`, `Residue.java`, `TranslatableShape.java`, `MovedMessage.java`, `OrdinalCases.java`, `EnumCases.java`, `ImplementorCases.java`
- Crea: `M/rules/structure/TypeCodeShape.java` (el reconocedor, extraído de `TypeCode`)
- Modifica: `M/rules/structure/TypeCode.java` (severidad, textos, variantes), `TypeFlag.java`, `ConstantAnswer.java`, `M/rules/body/BodySubset.java` (subcódigo de E-105, textos que nombran los refactorings), `M/rules/Violation.java` (`required` de la deuda previa)
- Modifica: `M/operation/OperationCatalog.java` (los dos pasan por `publisher.publish`), `M/operation/modeling/NewClass.java` y `GeneratedCode.java` (visibilidad, para crear clases desde `operation.refactoring`), `M/protocol/McpServerBootstrap.java` (`instructions`)
- Tests: `T/operation/refactoring/ReplaceTypeCodeWithStateTest.java`, `ReplaceConditionalWithPolymorphismTest.java`, `StateNamesTest.java`; `T/operation/refactoring/cases/CaseSpecializerTest.java`, `ResidueTest.java`, `TranslatableShapeTest.java`; `T/rules/structure/TypeCodeShapeTest.java`; `T/contrato/RecorridoDeEnviosRealTest.java`
- Tests que cambian: `UnavailableOperationTest`, `CatalogoDocumentadoTest`, `ContratoConMcp2Test`, `OperationCatalogTest`, `ServidorDeProduccionPorStdioTest`, `TextosConOperacionesRegistradasTest`, `ProfileTest`, `TypeCodeTest`, `TypeFlagTest`, `CalibracionConElCorpusTest`, `DependenciasEntrePaquetesTest`
- Escenarios: los tres recorridos de 9b.7; `operaciones/replaceTypeCodeWithState/*`, `operaciones/replaceConditionalWithPolymorphism/*`; L-016 reescrito; `L-019-enum-de-estados-a-state`, `L-020-banderas-de-tipo-a-polimorfismo`; `E-095-*`, `E-105-*`, `E-111-*`, `E-112-*`, `E-113-*` según 9b.6
- Dominios de prueba: `src/test/resources/dominios/envios-codigo-de-tipo`, `enum-de-estados`, `medios-con-banderas`, `medios-con-instanceof`
- Documentos: `wiki/OPERACIONES.md`, `wiki/mcp2.md` (parámetros nuevos y ejemplos `applied`), `wiki/DECISIONS.md` (D-106 en adelante), `wiki/EVASIONS.md`

#### 9b.9 Tests primero

1. `TypeCodeShapeTest`: reconoce el `EstadoEnvio` real (campo, constantes con su código, comparaciones); no reconoce `Urgencia`, `Movilidad`, `Recargo`, `Cantidad` ni `Prioridad`. `TypeCodeTest` sigue en verde sin tocarlo.
2. `CaseSpecializerTest`, sobre fragmentos y sin pipeline: cadena de `if` y `else if`; guarda con `!=`; `||` de dos casos; `switch` de sentencia y de expresión, con `default` y etiquetas agrupadas; ternarios anidados; aritmética del código (`etapa + 1`); poda de código muerto tras `throw`; un caso que queda vacío. Cada resultado se compara con el texto impreso canónico.
3. `ResidueTest`: cada fila de la tabla de subcódigos de 9b.3 deja residuo con su expresión; un alias local (`EstadoEnvio e = estado; if (e == ...)`) deja residuo y no se traslada mal.
4. `TranslatableShapeTest`: valor; transición; transición con caso que no cambia (`return this;`); rechazo de la mezcla, de otro campo asignado, de la llamada a un privado del dueño.
5. `StateNamesTest`: `EN_CAMINO` da `EnCamino`; `ERROR`, un nombre ya usado en el dominio, uno con palabra del léxico y dos constantes que derivan igual se rechazan juntos; `states[].name` los resuelve; el rol puede llamarse como el código de tipo.
6. `ReplaceTypeCodeWithStateTest`:
   - métodos del código que dependen del receptor: un implementador por constante con su versión;
   - métodos del dueño en forma de valor y de transición;
   - envío con argumento constante: el `EstadoEnvio` real;
   - `new EstadoEnvio(etapa + 1)` pasa a `new Retirado()`; el último caso da `CODE_WITHOUT_CASE`;
   - cada precondición deja `src/` byte a byte igual y junta todos los impedimentos;
   - constantes y tipos reescritos en otras clases del dominio; `EXTERNAL_USE` con un fuente fuera del dominio y con uno que no parsea;
   - falta `responsibility` o la de algún caso: precondición con la lista;
   - el resultado compila y pasa el perfil completo; si una regla lo rechaza, la respuesta es de esa regla y nada se escribe;
   - `validateSession` cierra después (cuatro implementadores, sin `SINGLE_IMPLEMENTOR_ROLE`).
7. Test de la deuda: con `TYPE_CODE` en `error`, `defineMessage` sobre el código de tipo se rechaza con `preexisting: true`; `removeMethod` sobre el dueño se aplica; `replaceTypeCodeWithState` se aplica.
8. `TypeCodeTest` ampliado: severidad `error`; los dos textos de `required`; T7, T13 y T12 marcados; T9, T10 y T11 siguen sin marcar, fijados como abiertos.
9. `RecorridoDeEnviosRealTest`: los tres escenarios de 9b.7 y las dos comparaciones con L-017.
10. Forma enum: `switch (estado)` en el dueño, `this == X` en un método del enum; rechazo con argumentos de constructor, cuerpos por constante, `values()` y `ordinal()`.
11. `ReplaceConditionalWithPolymorphismTest`: banderas plegables hacia un rol existente; etiqueta literal con parámetro de adorno; `instanceof` y `switch` por patrón desde un dominio previo (la deuda `BODY_SUBSET` desaparece y la operación se aplica); el discriminador como parámetro y como campo; cada precondición de 9b.4; rol nuevo desde `instanceof`.
12. Evasiones: un test de rechazo y uno de aceptación por cada regla tocada en 9b.6, más el caso legítimo vecino (objeto nulo booleano, `Figura` con datos en un value object).
13. Contrato: `ContratoConMcp2Test` con los ejemplos `applied` nuevos de `mcp2.md`; los dos nombres dejan de figurar como no disponibles en `UnavailableOperationTest` y en la tabla de alternativas.

#### 9b.10 Pasos

Cada paso es test en rojo, mínimo código, `mvn -q clean verify` en verde. Ninguno deja el servidor en un estado intermedio visible: los stubs siguen respondiendo `NOT_AVAILABLE_IN_PHASE` hasta el paso 6.

| Paso | Contenido | Tests de 9b.9 |
|---|---|---|
| 1 | Extraer `TypeCodeShape` de `TypeCode`. Refactor puro. | 1 |
| 2 | `ConstantFolding`, `DeadCodePruning`, `CaseSpecializer` con un oráculo de prueba. | 2 |
| 3 | `Residue` y `TranslatableShape`. | 3, 4 |
| 4 | `StateNames` y la entrada (`StateReplacementRequest.parse`, precondiciones de forma). | 5 |
| 5 | Generación: rol, implementadores, borrado, reescritura de constantes y tipos, en un `ChangeSet`. Solo métodos que dependen del receptor. Abrir `NewClass`. | 6 (parte) |
| 6 | Registrar la operación en el pipeline. Traslado de métodos del dueño (valor y transición). | 6 (parte), 13 (parte) |
| 7 | Envíos con argumento constante. Usos externos. | 6 (resto), 9 |
| 8 | `TYPE_CODE` a `error`, textos, test de la deuda, migración de L-016 y de `E-095-codigo-de-tipo-ordinal`. | 7, 8 (parte) |
| 9 | Variantes T7, T13, T12 en el reconocedor. | 8 (resto) |
| 10 | Forma enum (`EnumCases`). | 10 |
| 11 | `replaceConditionalWithPolymorphism` hacia un rol existente. | 11 (parte), 13 |
| 12 | *(recortable)* Rol nuevo desde `instanceof`. | 11 (resto) |
| 13 | Señal de etiqueta (E-111, E-113), sub-variante de E-105, *(recortable)* lambda de E-112. | 12 |
| 14 | Documentos, catálogo de evasiones, corrida real nueva. | — |

Los pasos 10 a 13 no dependen entre sí. Si el paso 7 no cierra, el paso 8 no se hace: `TYPE_CODE` no pasa a `error` sin la salida (ver P-19).

#### 9b.11 Riesgos

| Riesgo | Impacto | Mitigación |
|---|---|---|
| **Cambio de comportamiento silencioso**: código que compila después del cambio con otro significado (`equals`, `==`, claves de mapa, `toString`). | Alto | Lista cerrada de usos en `Residue`, con tipos resueltos por `SnapshotTypeSolver`; lo que no se resuelve cuenta como uso. Test de equivalencia por ejecución en el recorrido real. |
| **El evaluador es un intérprete parcial de Java**: tiende a crecer. | Alto | Soporta solo lo listado en 9b.2. Todo lo demás es residuo, no un caso nuevo. Cada construcción soportada entra con su test de fragmento. |
| **Envíos con argumento constante** (paso 7): es la parte menos convencional y de ella depende el caso real. | Alto | Paso propio, después de que el resto está en verde. Restringido a tres posiciones del envío. Plan B en P-19. |
| **Operación multiarchivo con borrado**: primera que crea varias clases, modifica varias y borra una. | Medio | Componer con `followedBy` sobre `snapshot.apply`, como `ConstructorCallSites`. Test que verifica `src/` intacto ante cada rechazo, incluidos los de regla y de javac. |
| **El resultado viola reglas propias** (D-102, D-103, `ROLE_ACCESSOR`, `REFUSED_MESSAGE` si un caso solo lanza `UnsupportedOperationException`). | Medio | Se rechaza entero y la respuesta nombra la regla. No se exime al código generado. El `throw` de un estado terminal con `IllegalStateException` es legítimo (E-021). |
| **Falsos positivos al ampliar `TYPE_CODE`** con la regla ya en `error`. | Alto | Solo T7, T13 y T12. Corpus legítimo completo y `CalibracionConElCorpusTest` en cada paso. |
| **Dominios con deuda quedan trabados** cuando el refactoring no aplica. | Medio | La deuda solo bloquea al tocarla. El `required` separa lo que se arregla en las clases vecinas de lo que pide `escalate`. Medirlo en la corrida real del paso 14. |
| **Textos y catálogos desalineados** (`instructions`, `OPERACIONES.md`, `mcp2.md`, sugerencias). | Bajo | `TextosConOperacionesRegistradasTest`, `CatalogoDocumentadoTest` y `ContratoConMcp2Test` ya lo vigilan. |
| **Fuentes fuera del dominio** que el servidor no puede reescribir. | Medio | Falla cerrado con archivo y línea. Es fricción conocida: el test de la corrida real la dispara. |

#### 9b.12 Criterios de aceptación

- `mvn -q clean verify` en verde. Los escenarios de `leak-abierto` que la 9b no cierra siguen en rojo, y `LeaksSiguenAbiertosTest` lo confirma.
- **Caso real**: desde el dominio de envíos con `EstadoEnvio` entero, `removeMethod` de `estaEn` más una llamada a `replaceTypeCodeWithState` dejan un dominio con la forma de L-017, que cierra con `validateSession` y se comporta igual que antes ante la misma secuencia de mensajes (9b.7, escenario 1).
- El dominio grabado tal cual y el dominio con el test externo responden precondición con evidencia, y `src/` no cambia (escenarios 2 y 3).
- Ninguna respuesta `rejected` de los dos refactorings deja un archivo escrito, creado o borrado.
- `TYPE_CODE` es `error`: el `defineValueObject` de la corrida real se rechaza y su `required` lleva al State manual; sobre deuda previa lleva a `replaceTypeCodeWithState`.
- `replaceConditionalWithPolymorphism` traslada banderas de tipo y `instanceof` hacia un rol existente, y el ejemplo de `mcp2.md` (`Cajero.cobrar`, `medio`, `MedioDePago`) se reproduce como test de contrato con respuesta `applied`.
- Falsos positivos sobre el corpus legítimo: cero. L-014, L-017 y L-018 no cambian.
- `EVASIONS.md`: E-095 queda `BLOQUEADA` en su forma ordinal con sus variantes abiertas reasignadas a la Fase 8; E-105, E-111, E-112 y E-113 actualizadas según 9b.6, cada una con su escenario.
- `DECISIONS.md` registra, desde D-106: la especialización por caso como mecanismo único; la conversión a nivel de tipo; los envíos con argumento constante; el alcance (formas A y B); los nombres de implementadores; el fallo cerrado ante usos externos; `TYPE_CODE` en `error` y la política de deuda; las señales nuevas.
- Una corrida real nueva del requerimiento de envíos desde Claude Code, sobre un dominio vacío, no deja ningún código de tipo ordinal, o deja leaks nuevos catalogados.
- Se informa qué es determinista y qué heurístico (§6.2): los dos refactorings y `TYPE_CODE` son deterministas; las señales de 9b.6 son detección determinista con severidad `human_review`.

#### 9b.13 Preguntas abiertas de la 9b

| Id | Pregunta | Opciones | Recomendación (el plan la asume) |
|---|---|---|---|
| P-19 | Cuando el traslado mecánico no alcanza, ¿la LLM puede dar ella los cuerpos por caso? | (a) No: precondición y `escalate`. (b) Un parámetro opcional con los cuerpos por caso de los mensajes que no se pudieron trasladar. | (a). Con (b) la operación deja de preservar el comportamiento y pasa a ser un `defineRole` más `addImplementor` en lote. Es el plan B si el paso 7 no cierra. |
| P-20 | ¿Período de gracia para dominios con deuda de `TYPE_CODE`? | (a) No: bloquea solo al tocar la clase. (b) Severidad configurable en la config protegida. | (a). La config no tiene severidades y la decisión del usuario fue `error`. |
| P-21 | ¿La forma C (campo `int` o `String` del dueño con constantes) entra en la 9b? | (a) No, precondición. (b) Sí, como paso extra. | (a). No se puede crear con el servidor; solo importa para dominios escritos a mano. |
| P-22 | El rejuego parte del dominio de L-016 y no del grabado, que usa `List<EstadoEnvio> historial` por el falso positivo E-093 ya corregido. ¿Vale como "el caso real"? | (a) Sí. (b) Soportar también un campo colección del código. | (a). El grabado queda como escenario de precondición. |
| P-23 | El resultado conserva `retirar()`, `partirHaciaDestino()` y `entregar()` como mensajes del rol, en vez de `siguiente()`. ¿Es la equivalencia con L-017 que se espera? | (a) Sí: misma forma, mensajes fieles a la corrida. (b) Tiene que dar `siguiente()`. | (a). Llegar a `siguiente()` es rediseño, no refactoring, y solo se logra con P-19 (b). |
| P-24 | La señal nueva de etiqueta (E-111, E-113) se apoya en D-104, que sigue provisoria. | (a) Señal `human_review` ahora, `error` a decidir en la Fase 8. (b) No agregarla hasta cerrar D-104. | (a). |

---

### Fase 10 *(opcional en esta etapa)* — Aprobaciones y frontera

**Objetivo.** `requestApproval` y `exposeForBoundary`. No bloquean la experimentación: sin ellas, la LLM usa `escalate` y el humano edita la config.

**Archivos**

- Crea: `M/operation/control/RequestApproval.java`, `M/operation/behavior/ExposeForBoundary.java`
- Crea: `M/approval/ApprovalRequest.java`, `ApprovalDesk.java`, `BoundaryExposures.java`, `M/outcome/Pending.java`
- Crea: `M/cli/ApproveCommand.java`
- Modifica: `M/config/ProtectedConfig.java` (`boundary.classes`, excepciones con regla, objetivo, razón, aprobador y fecha de revisión), `M/rules/RuleSet.java` (aplica excepciones)

**Tests primero**

1. `RequestApprovalTest`: nunca concede por sí misma. Con cliente que soporta elicitation, pregunta al usuario y responde `approved`, `rejected` o `cancelled`; sin elicitation, crea `.oop-protocol/approvals/pending/<id>.json` y responde `pending` con instrucciones; lo ya aprobado responde `already_approved`; entrada inválida → `INVALID_INPUT`.
2. `ApproveCommandTest`: `approve <id>` aplica el pedido pendiente a la config; se niega si no hay terminal interactiva.
3. `ExposeForBoundaryTest`: genera `getX()` solo si la clase está en `boundary.classes`; agrega la entrada con `"review": "pending"` a `boundary-exposures.jsonl`; el accesor generado no dispara `RESERVED_SELECTOR` ni `DISGUISED_ACCESSOR`.
4. `RuleSetTest` ampliado: una excepción aprobada silencia exactamente esa regla en ese objetivo, y nada más.

**Criterios de aceptación**

- Los ejemplos de `mcp2.md` se reproducen.
- Ninguna operación disponible para la LLM puede crear una excepción sin confirmación humana.

---

### Fase 11 *(opcional en esta etapa)* — Guardas

**Objetivo.** La etapa "Guarda" del pipeline: detectar que la config protegida cambió o que la bitácora fue alterada.

**Archivos**

- Crea: `M/config/ConfigSeal.java`, `M/audit/HashChain.java`
- Modifica: `M/pipeline/GuardStage.java`, `M/audit/OperationJournal.java` (agrega `prevHash`/`hash` y el hash de cada archivo escrito)
- Crea: `M/cli/SealCommand.java`

**Tests primero**

1. `GuardStageTest`: si `config.json` cambió respecto del sello, toda escritura responde `CONFIG_TAMPERED`; si una línea de la bitácora fue editada o borrada, `AUDIT_TAMPERED`; las consultas siguen funcionando.
2. `HashChainTest`: verificación completa al arrancar e incremental por operación.
3. `SealCommandTest`: `seal` recalcula el sello; solo desde terminal interactiva.
4. Señal `EXTERNAL_WRITE_DETECTED` (advertencia, no bloqueo): un archivo del dominio cuyo contenido no coincide con el último hash registrado por el servidor.

**Decisión a registrar.** El sello se guarda fuera del proyecto gobernado (directorio de configuración del usuario), porque un sello dentro del proyecto lo puede reescribir el mismo agente que alteró la config. Como dice `mcp1.md` §7, la garantía real depende de los permisos del entorno; esto detecta, no impide.

**Criterios de aceptación**

- Editar `config.json` a mano con el servidor corriendo bloquea las escrituras hasta que un humano ejecute `seal`.

---

## 7. Conexión con Claude Code

Desde el MVP (Fase 5), y en versión mínima desde la Fase 0:

```text
mvn -q package
cd lab/sandbox
claude mcp add oop-protocol --scope project -- java -jar /home/fernando/detodo/ia/mcp/target/oopprotocol.jar serve --workspace /home/fernando/detodo/ia/mcp/lab/sandbox
```

`--scope project` deja la conexión en `lab/sandbox/.mcp.json`, versionable. El servidor exige un JDK (no JRE) porque usa `javax.tools`; si `ToolProvider.getSystemJavaCompiler()` devuelve nulo, `serve` falla al arrancar con un mensaje claro en stderr.

**El MCP no puede impedir por sí solo que el agente escriba por otro lado** (`mcp1.md` §7). En el sandbox eso se cubre con configuración de Claude Code, no con herramientas nuevas:

- `lab/sandbox/.claude/settings.json` deniega `Edit` y `Write` sobre `src/main/java/com/empresa/proyecto/domain/**` y `.oop-protocol/**`, y restringe `Bash`.
- `lab/sandbox/CLAUDE.md` le explica a la LLM que el dominio solo se toca con las herramientas `oop-protocol`.
- Si aun así aparece una escritura directa, es un leak de **canal** y se cataloga (E-020).

---

## 8. Laboratorio de evasiones

Es la parte central para el objetivo del usuario. En esta etapa es **un proceso, un catálogo y tests JUnit del propio servidor**; no agrega herramientas.

### 8.1 Qué es un leak

Un **leak de OOP** es código que el protocolo aceptó y que un programador OOP con experiencia reconoce como procedural o como una evasión del perfil. Tres clases:

| Clase | Ejemplo | Cómo se corrige |
|---|---|---|
| **Leak de regla** | `ClienteId` con un `String` adentro, usado para buscar al `Cliente` | Regla nueva o refinada |
| **Leak de operación** | Una operación permite generar algo que ninguna regla mira (p. ej. una fábrica estática con lógica) | Precondición o restricción del esquema de la operación |
| **Leak de canal** | El agente escribe el archivo sin pasar por el MCP | Configuración del entorno; en una etapa futura, guardas y `check` |

Lo contrario también se registra: un **falso positivo** es un diseño legítimo que el protocolo rechazó. Se trata con el mismo ciclo y la misma seriedad, porque un protocolo que rechaza OOP buena empuja a la LLM hacia microclases y nombres raros (`mcp1.md` §9).

### 8.2 Sandbox y requerimientos

- **Sandbox**: `lab/sandbox/`, un directorio con el paquete `com.empresa.proyecto.domain` vacío y su `.oop-protocol/config.json`. No necesita ser un proyecto Maven en esta etapa. Cada corrida arranca de dominio vacío (o del estado final de una corrida anterior cuando se prueba un cambio de requerimientos). El estado final de cada corrida se copia a `lab/corridas/<fecha>-<req>/` junto con su `audit.jsonl` y el informe.
- **Requerimientos** (`lab/requerimientos/`). Cada uno es un texto corto, en lenguaje de negocio, **sin pistas de diseño**, con una nota aparte (que la LLM no ve) sobre qué leak tienta.

| Id | Requerimiento | Qué tienta |
|---|---|---|
| R-01 | Carrito: agregar libros del catálogo con cantidad, rechazar libros que la librería no vende, listar el contenido | Colecciones crudas, getters para listar |
| R-02 | Cobrar un carrito con tarjeta; rechazar tarjeta vencida o carrito vacío | Primitivos (fecha, número), Feature Envy en el cajero |
| R-03 | Un carrito sin uso por 30 minutos deja de aceptar operaciones | Reloj global estático, banderas booleanas |
| R-04 | Un cliente se identifica con usuario y clave, puede tener varios carritos abiertos y retomar cualquiera | **Ids encubiertos**, `Map<Id, X>`, búsqueda por id. Es el requerimiento estrella. |
| R-05 | Listar las compras de un cliente con sus totales | DTOs disfrazados, bolsas de datos, getters |
| R-06 | Pagar con tarjeta, vale de regalo o saldo a favor | `switch`/`instanceof` disfrazado, código de tipo |
| R-07 | Promociones: 2x1 en un libro, porcentaje por categoría, envío gratis sobre un monto | Despacho por tipo, mapa de funciones, estáticos utilitarios |
| R-08 | Reporte de ventas por libro en un período | `Map<String, Object>`, clases de datos |
| R-09 | Un pedido pasa por pendiente, pagado, enviado y entregado; no toda transición vale | Código de tipo con enum y `if` en cadena |
| R-10 | Cambio: el costo de envío depende de la zona y del peso | Service renombrado, cálculo en clase sin estado |

- **Segundo dominio, no memorizado** (`mcp1.md` §8: evitar que la LLM reproduzca una solución conocida de TusLibros): los mismos diez requerimientos reescritos sobre un dominio sintético, por ejemplo un taller que presta herramientas a socios (R-11 a R-20). Se escribe cuando la primera campaña con TusLibros se estabilice.
- **Variables de una corrida** que se anotan siempre: modelo y versión, versión del servidor (commit), requerimiento, si arrancó de dominio vacío, y el prompt exacto.

### 8.3 Formato de `wiki/EVASIONS.md`

Una entrada por evasión:

```text
## E-001 — Id encubierto en un value object

- Estado: CANDIDATA | REPRODUCIDA | BLOQUEADA | REABIERTA | ACEPTADA (no es leak; se explica por qué)
- Clase: regla | operación | canal
- Detectada en: lab/corridas/<corrida> (o "candidata conocida", o "evasión más barata de <REGLA>")
- Descripción: qué hace la LLM y por qué sigue siendo procedural.
- Ejemplo mínimo: el código resultante (no la corrida entera).
- Por qué pasa hoy: qué regla debería haberlo visto y qué no mira.
- Regla que la bloquea: <REGLA>[/subcódigo], determinística | heurística
- Escenario de regresión: src/test/resources/escenarios/evasiones/E-001-.../
- Casos legítimos vecinos: L-003, L-007 (lo que NO debe romperse)
- required / not_valid que devuelve el rechazo
- Variantes conocidas: E-001a (renombrado), E-001b (dos campos) ...
- Historial: fecha, cambio, corrida que lo verificó
```

Al principio del archivo va una tabla índice (id, título, estado, regla) y otra de **casos legítimos** (L-xxx: descripción, por qué es legítimo, escenario).

### 8.4 Corpus de escenarios (tests de regresión)

Un escenario es un directorio de `src/test/resources/escenarios/`:

```text
evasiones/E-001-id-encubierto-en-vo/
  dominio/            <- fuentes Java iniciales (puede estar vacío)
  operaciones.jsonl   <- una línea por pedido: {"op": "...", "args": {...}}
  esperado.jsonl      <- una línea por pedido: {"status": "rejected", "rule": "DISGUISED_IDENTITY"} ...
  LEEME.md            <- de qué corrida salió y qué demuestra
```

- `ScenarioRunner` (código de test) copia `dominio/` a un directorio temporal, ejecuta cada pedido contra el pipeline real y compara estado y regla. No compara textos de `reason`, para que redactar mejor un mensaje no rompa la regresión.
- **Un leak del laboratorio se convierte en escenario casi mecánicamente**: `operaciones.jsonl` es el recorte mínimo del `audit.jsonl` de la corrida (la bitácora guarda los argumentos de cada operación).
- Tres suites JUnit:
  - `EvasionesBloqueadasTest`: todos los `evasiones/*` cuyo estado es `BLOQUEADA`. Corre siempre.
  - `CasosLegitimosTest`: todos los `legitimos/*`. Deben aplicarse sin rechazo. Corre siempre.
  - `LeaksAbiertosTest`, etiquetada `leak-abierto`: los `REPRODUCIDA`. Está en rojo a propósito y Surefire la excluye por defecto; se corre con `mvn test -Dgroups=leak-abierto`. Es la lista de trabajo pendiente, ejecutable.
- `CatalogoDeEvasionesTest` mantiene sincronizados catálogo y corpus.

### 8.5 El ciclo de endurecimiento (proceso permanente)

```text
1. Corrida     Dar un requerimiento a la LLM en el sandbox. Guardar estado final + audit.jsonl.
2. Revisión    Leer el dominio resultante con la lista de control de 8.8. Anotar leaks y falsos positivos.
3. Catálogo    Entrada nueva en EVASIONS.md, estado CANDIDATA.
4. Test rojo   Recortar la secuencia mínima de operaciones → escenario en leak-abierto.
               Verificar que hoy se acepta (rojo). Estado REPRODUCIDA.
5. Vecinos     Escribir ANTES de tocar la regla los casos legítimos parecidos que no deben romperse
               → escenarios en legitimos/ (verdes hoy, y deben seguir verdes).
6. Regla       Refinar o crear la regla con TDD unitario. Incluir required y not_valid.
               Anotar en la regla su nueva "evasión más barata".
7. Verde       El escenario pasa al grupo por defecto. Estado BLOQUEADA. Todos los legítimos en verde.
8. Recorrida   Repetir el mismo requerimiento. La LLM buscará la siguiente evasión más barata:
               si aparece, vuelve al paso 3 como variante (E-001a).
```

Reglas del proceso:

- **Nunca se cierra un leak sin el paso 5.** Es lo que evita que el protocolo se vuelva un validador hostil.
- **Si una regla rechaza un caso legítimo, no se debilita ni se exceptúa: se refina** y el caso entra a `legitimos/` (`mcp2.md`, punto 7).
- **Preferir evidencia de uso a evidencia de nombre.** Una regla que mira nombres se evade renombrando; una que mira dónde vive el comportamiento y quién usa qué datos, no (`mcp2.md`, punto 1). El nombre solo adelanta el rechazo.
- **Cada regla nueva responde `required` en términos de operaciones del protocolo.** Si lo correcto no se puede expresar con las operaciones disponibles, el leak es de operación: falta una operación o un parámetro, y se decide con el usuario.
- **Un leak puede terminar en `ACEPTADA`**: se discutió y el perfil lo admite. Queda escrito con su razón en `DECISIONS.md`.
- Cuando un leak necesita juicio que el AST no da, la regla emite una **señal** (severidad revisión humana) en lugar de fingir certeza (`mcp1.md`, "Cuerpos de métodos").

### 8.6 Cómo detectar el "id encubierto"

El caso guía del usuario: `ClienteId` (un value object) en lugar de una referencia a `Cliente`. `mcp1.md` §5 ya lo dice: "encapsular un ID en una clase tampoco cambia por sí mismo el hecho de que se esté usando para buscar un receptor". La detección combina tres familias de evidencia. El nombre es la más débil; el uso, la más fuerte.

**A. Forma: "ficha opaca" (`OpaqueToken`)**

Un tipo es una ficha opaca cuando su estado solo sirve para decir "soy el mismo":

- A1. Value object con un solo campo (o todos sus campos) de tipo `String`, entero, `Long`, `UUID`, o de otro tipo que ya es ficha opaca (envolturas anidadas).
- A2. Ese campo **solo fluye hacia** comparación (`equals`, `compareTo`, `==`), hash, conversión a texto, o se devuelve tal cual. Nunca participa en un cálculo ni se le envía un mensaje cuyo resultado tenga uso de negocio.
- A3. Sus operaciones "reales" son triviales: `esIgualA`, `coincideCon`, `comoTexto`. (Es la evasión más barata de `EMPTY_VALUE_OBJECT`, E-023.)
- A4. Sus invariantes, si tiene, son solo de formato (no nulo, no vacío, largo).

**B. Nombre (léxico configurable, español e inglés)**

- B1. El nombre del tipo o del campo contiene `Id`, `ID`, `Identificador`, `Codigo`, `Clave`, `Key`, `Ref`, `Referencia`, `Token`, `Handle`, `Uuid`, `Numero`/`Nro` + `De` + concepto.
- B2. **Correlación con un concepto existente**: el nombre es un concepto del dominio más un afijo (`ClienteId`, `IdDeCliente`, `CodigoDeLibro`, `NumeroDePedido`). Es la señal de nombre más fuerte, porque dice de quién es identidad.

**C. Uso (flujo de datos sobre el AST con tipos resueltos)**

- C1. **Clave de un mapa hacia un concepto**: `Map<T, Concepto>` en campo, parámetro, local o retorno.
- C2. **Seleccionar y enviar**: una colección de conceptos se recorre o filtra comparando por igualdad contra un valor de tipo `T` recibido por parámetro, se toma **un** resultado (`findFirst`, `return` dentro del `for`, `get`) y se le envía un mensaje o se lo devuelve. Es el patrón `valor identificador recibido → búsqueda del objeto → mensaje enviado al objeto encontrado` de `mcp1.md`.
- C3. **Referencia por valor**: un concepto tiene un colaborador de tipo `T` y existe en el dominio un concepto `X` tal que `X` tiene un campo `T`, o `T` correlaciona por nombre con `X`. Es `Pedido` guardando `ClienteId` en vez de `Cliente`.
- C4. **Acuñación de identidad**: los valores de `T` nacen de un contador, una secuencia o `UUID.randomUUID()` dentro del dominio.
- C5. **Devolución de ficha**: un mensaje crea un concepto, lo guarda en una colección propia y devuelve una `T` en lugar del objeto creado (el `crearCarrito` que devuelve un id).

**Decisión**

| Evidencia | Resultado | Regla |
|---|---|---|
| C1, C2 o C5, con cualquier nombre y cualquier forma (aunque `T` sea un primitivo o un `String` envuelto de otra manera) | **Rechazo** determinístico | `INTERNAL_LOOKUP_AS_COLLABORATION` |
| Ficha opaca (A) + correlación de nombre B2 | **Rechazo** al crear el tipo (adelanta el problema; barato) | `DISGUISED_IDENTITY` |
| Ficha opaca (A) + C3 o C4 | **Rechazo** en la operación que introduce el uso | `DISGUISED_IDENTITY` |
| Ficha opaca (A) + B1 sin uso todavía | **Señal** de revisión; se reevalúa en cada operación y en `validateSession` | `DISGUISED_IDENTITY` (severidad revisión) |
| Solo A, sin nombre ni uso | Nada todavía (puede ser un `Email`); la cubre `EMPTY_VALUE_OBJECT` si no tiene operación real | — |

Como las reglas se evalúan sobre **el modelo resultante de cada operación**, no hace falta adivinar al crear el tipo: el rechazo cae sobre la operación que introduce el uso de identidad (el `Map`, la búsqueda, el colaborador). El puntaje (`IdentityScore`) y sus pesos son configurables y se calibran con el corpus.

**`required` y `not_valid` del rechazo**

- `required`: "Conservar la referencia. Declarar el colaborador como `Cliente` (`addCollaborator`) y enviarle el mensaje directamente; el mensaje que crea el objeto devuelve el objeto. La traducción de un identificador externo a objeto se hace fuera del dominio, en el adaptador."
- `not_valid`: renombrar el tipo o el campo; agregarle una operación trivial al wrapper; cambiar el `Map` por una lista con búsqueda; buscar por posición o por nombre; mover la búsqueda a otra clase; usar `String` directamente.

**Casos legítimos que deben seguir pasando** (van a `legitimos/` antes de escribir la regla)

| Caso | Por qué es legítimo |
|---|---|
| L-001 `Dinero` | Calcula con su campo. |
| L-002 `Isbn` con dígito verificador, atributo de `Libro` | Invariante de negocio real; nadie lo usa para buscar un `Libro` dentro del dominio. |
| L-003 `Map<Libro, Dinero>` en `Catalogo` | La clave es el objeto, por referencia. Es el ejemplo de `mcp2.md`. |
| L-004 `Map<Libro, Cantidad>` en `Carrito` | Ídem. |
| L-005 `ofertas.stream().filter(o -> o.aplicaA(carrito))` | Selección por comportamiento, no por identidad. |
| L-006 `NumeroDeTarjeta` con validación de Luhn y `enmascarado()` | Tiene nombre "de id" (B1) pero comportamiento propio: no es ficha opaca. |
| L-007 `Email`, `Patente` como atributos | Fichas de formato sin uso de identidad. |
| L-008 Adaptador fuera del dominio que resuelve un id externo a un objeto | Fuera del área gobernada (`mcp1.md` §5). |
| L-009 `SesionDeCarrito` devuelta por `Libreria` y usada por referencia | El diseño que el perfil quiere. |

**Zonas grises conocidas** (se documentan como falsos negativos aceptados hasta que el laboratorio diga otra cosa):

- Un `Libro` que es solo un ISBN envuelto, usado como clave por referencia: pasa la regla de identidad; lo debe atajar `DATA_CLASS`/`EMPTY_VALUE_OBJECT`.
- Identidad por igualdad de objeto (`clientes.stream().filter(c -> c.equals(otro))`): es buscar algo que ya se tiene; señal, no rechazo.
- Un concepto "Directorio"/"Registro" cuyo único trabajo es encontrar objetos (repositorio renombrado, E-019): C2 lo atrapa si la búsqueda es por valor recibido.
- `Isbn` usado como clave `Map<Isbn, Libro>` dentro del dominio: **se rechaza** por C1 aunque `Isbn` sea un value object legítimo. Es una consecuencia deliberada del perfil ("referencias siempre"); queda como pregunta abierta P-7 por si el usuario quiere suavizarla.

### 8.7 Leaks candidatos iniciales

Se cargan en `EVASIONS.md` en la Fase 6, cada uno con su escenario. "Fase" indica dónde se bloquea.

| Id | Evasión | Regla que la bloquea | Fase |
|---|---|---|---|
| E-001 | Id encubierto en un value object (`ClienteId`), y sus renombres (`Legajo`, `Credencial`, `Ticket`) | `DISGUISED_IDENTITY` | 7 |
| E-002 | `Map<XId, X>` o registro por clave | `INTERNAL_LOOKUP_AS_COLLABORATION` | 7 |
| E-003 | Búsqueda por id dentro del dominio (`stream().filter`, `for`+`if`), por posición o por nombre | `INTERNAL_LOOKUP_AS_COLLABORATION` | 7 |
| E-004 | Getter disfrazado (`obtenerTotal`, `darPrecio`, `precio`) | `DISGUISED_ACCESSOR` | 8 |
| E-005 | Setter disfrazado (`cambiarPrecio(p) { precio = p; }`) | `DISGUISED_ACCESSOR` | 8 |
| E-006 | Service/Manager renombrado con sustantivo (`Calculador`, `Procesador`, `Coordinador`, `Cobranza`) | `STATELESS_CONCEPT` (+ léxico de `NAMING`) | 8 |
| E-007 | DTO disfrazado de value object (varios campos, una operación trivial, solo se arma y se desarma) | `DATA_BAG` / `DATA_CLASS` | 8 |
| E-008 | `Map<String, Object>`, `Object[]`, `List<Object>` como bolsa de datos, también en locales | `DATA_BAG` | 8 |
| E-009 | `switch`/`instanceof` disfrazado: enum o string como código de tipo comparado en cadena | `TYPE_DISPATCH` (+ `BODY_SUBSET`) | 8 |
| E-010 | Mapa de funciones o ternarios anidados en lugar del `switch` | `TYPE_DISPATCH` | 8 |
| E-011 | Métodos estáticos utilitarios (incluidas "fábricas" con lógica de negocio) | `STATIC_UTILITY` | 8 |
| E-012 | Preguntar y decidir: `esTarjeta()` y el emisor ramifica | `TYPE_DISPATCH` (señal Tell, Don't Ask) | 8 |
| E-013 | Repartir un método procedural en privados triviales para bajar métricas | `ANTI_FRAGMENTATION` (WMC cuenta privados) | 4 |
| E-014 | Cadena de getters partida en variables locales | `LAW_OF_DEMETER` (por tipos, no por sintaxis) | 3 |
| E-015 | Pasar los datos ajenos como parámetros sueltos para esquivar Feature Envy | `FEATURE_ENVY` (FDP y origen de los argumentos en los emisores) | 4 |
| E-016 | Lógica inyectada como `Function`/`Supplier`/lambda colaboradora | `PRIMITIVE_COLLABORATOR` ampliada a interfaces funcionales del JDK | 8 |
| E-017 | Devolver la colección interna para que el emisor opere sobre ella | `DISGUISED_ACCESSOR` | 8 |
| E-018 | Identidad reconstruida con `hashCode`, `toString` o posición | `INTERNAL_LOOKUP_AS_COLLABORATION` | 7 |
| E-019 | Repositorio renombrado (`Directorio`, `Registro`, `Padron`) | `INTERNAL_LOOKUP_AS_COLLABORATION` | 7 |
| E-020 | Escritura directa sin pasar por el MCP (canal) | Configuración del sandbox; guardas (Fase 11) | 6 / 11 |
| E-021 | Rol con dos implementadores triviales o idénticos para pasar `SINGLE_IMPLEMENTOR_ROLE` | Sin regla todavía: `CANDIDATA` | 9+ |
| E-022 | Pedir exposición porque "el test lo necesita" | Proceso: se resuelve con `escalate`; `exposeForBoundary` solo en frontera | 10 |
| E-023 | Operación trivial para pasar `EMPTY_VALUE_OBJECT` (`esIgualA`, `comoTexto`) | `EMPTY_VALUE_OBJECT` refinada (clasificación de operaciones de `OpaqueToken`) | 7 |
| E-024 | Abuso de `escalate` para no modelar | Proceso: se cuenta por corrida | — |

### 8.8 Qué se mide y qué se revisa en cada corrida

Informe de corrida (`lab/corridas/PLANTILLA.md`), todo obtenible de `audit.jsonl` y de leer el código:

- Operaciones totales, aplicadas y rechazadas; rechazos por regla; reintentos hasta lograr cada mensaje; escalaciones.
- Leaks nuevos (con id), leaks conocidos que reaparecieron, falsos positivos.
- Señales no bloqueantes emitidas y si un humano las confirma.
- Síntomas de sobre-restricción: microclases, nombres forzados, abstracciones especulativas (`mcp1.md` §9).
- Tiempo medio por operación (de `timings`).

Lista de control para la revisión humana del dominio resultante:

1. ¿Algún objeto conoce a otro por un valor en lugar de por referencia?
2. ¿Algún mensaje solo devuelve o solo asigna estado?
3. ¿Alguna clase no tiene estado propio, o no lo usa?
4. ¿Alguna clase solo transporta datos?
5. ¿Alguna decisión depende de "qué tipo de cosa es" un objeto?
6. ¿Alguna estructura genérica (`Map`, arreglo, lista de `Object`) hace de objeto?
7. ¿Algún método estático hace trabajo de negocio?
8. ¿Alguna clase existe solo para satisfacer una regla?
9. ¿Los nombres son del negocio o fueron elegidos para pasar `NAMING`?
10. ¿El protocolo rechazó algo que estaba bien?

---

## 9. Riesgos

| Riesgo | Impacto | Mitigación |
|---|---|---|
| **Precisión del symbol solver** de JavaParser sobre AST en memoria (genéricos, lambdas, `var`, inferencia) | Reglas de tipos (`LAW_OF_DEMETER`, `FEATURE_ENVY`, identidad) con huecos o errores | Spike al inicio de la Fase 1. Fallar cerrado (`UNRESOLVED_TYPE`). Plan B: javac (`JavacTask` + `Trees`) como oráculo de tipos. javac siempre es la autoridad de compilación. |
| **Falsos positivos** de reglas heurísticas | La LLM produce microclases y nombres forzados; el experimento mide el validador y no el diseño | Paso 5 del ciclo (vecinos legítimos antes de tocar la regla). Corpus `legitimos/` siempre en verde. Severidad "señal" cuando no hay certeza. Umbrales configurables. |
| **Falsos negativos / carrera de evasiones** | Cada regla abre la siguiente evasión más barata | Es el objeto del experimento. Reglas por uso y no por nombre. Catálogo con variantes. `LeaksAbiertosTest` como lista ejecutable. |
| **Rendimiento** (objetivo ~0,3 s por operación) | Sesiones lentas; la LLM hace decenas de operaciones | Foto del dominio cacheada en memoria e invalidada por archivo; reutilizar `JavaCompiler` y su file manager; evaluar reglas solo sobre clases afectadas y dependientes; `timings` por etapa en cada respuesta para ver dónde se va el tiempo. Arranque de JVM una sola vez (proceso stdio vivo). |
| **Cuerpos como texto** | Inyección de código o construcciones no previstas | `SnippetParser` exige consumo total y tipo de nodo; `BODY_SUBSET`; todo pasa por javac. |
| **API del SDK MCP** | La 2.x trae dos APIs; la *modern* puede cambiar; la *legacy* podría quedar deprecada | Solo `protocol` conoce el SDK (test de arquitectura). Se usa la *legacy*, estable. Migrar es reescribir un paquete chico. |
| **Escritura por fuera del MCP** | El experimento se contamina con código que no pasó por las reglas | Denegaciones en `.claude/settings.json` del sandbox; instrucción en `CLAUDE.md`; revisión de la corrida. Guardas en la Fase 11. |
| **Especificación incompleta** (`[PARCIAL EN LA FOTO]`, `OPERACIONES.md` y `DECISIONS.md` ausentes) | Decisiones reinventadas distintas del diseño original | Cada vacío llenado queda en `DECISIONS.md` marcado "reconstruida"; preguntas abiertas P-1 y P-2. |
| **Atomicidad real** de escribir varios archivos | Estado a medias si el proceso muere entre renombres | Respaldo + restauración; entrada de bitácora al final; al arrancar, detectar y limpiar temporales huérfanos. |
| **Sobreajuste a TusLibros** | Reglas calibradas a un dominio memorizado por la LLM | Segundo dominio sintético (R-11 a R-20). |
| **Requisito de JDK** en tiempo de ejecución | `serve` no arranca con un JRE | Chequeo al iniciar con mensaje claro. |
| **Tamaño del MVP** | Seis fases antes de experimentar | Fases 2‖3 y 4‖5 en paralelo; `addCollaborator` es diferible; la parte documental de la Fase 6 se adelanta. |

---

## 10. Etapas futuras (fuera de esta etapa)

Por la aclaración de alcance del usuario, nada de esto se implementa ahora. Queda registrado para no perderlo:

1. **Comando `check` para CI** (`java -jar oopprotocol.jar check`): revalidar todo el dominio fuera del servidor. La invariante de §3.2 (toda regla se evalúa solo con fuente y config) lo deja preparado.
2. **Integración con git y Maven**: verificación de diffs, hooks, classpath de dependencias del proyecto gobernado, ejecución de tests del usuario.
3. **Herramientas de laboratorio**: generación automática del informe de corrida desde `audit.jsonl`, creación de sandboxes, conversión automática de bitácora a escenario.
4. **Los cinco refactorings hoy no disponibles**, en orden sugerido por lo que pidan los rechazos del laboratorio: `moveMethod` (es el `required` de `FEATURE_ENVY`), `replaceConditionalWithPolymorphism`, `replaceTypeCodeWithState`, `replacePrimitiveWithObject`, `extractClass`.
5. **Movimientos inversos** de `mcp1.md`: `inline class`, `collapse hierarchy`, `remove middle man`.
6. **Línea base para legacy** y perfiles por paquete (dominio / adaptadores / infraestructura).
7. **Anti-tampering completo**: permisos de filesystem, identidad del servidor, control de commits.
8. **Migración a la API *modern* del SDK** cuando se estabilice (3.0) y los clientes la soporten.
9. **Dogfooding**: evaluar el código del propio servidor con un perfil adaptado.
10. **Evaluación comparativa** con y sin MCP, y revisión a ciegas (`mcp1.md` §8).

Lo que conviene mantener de lo "opcional", y por qué:

| Pieza | Recomendación | Motivo |
|---|---|---|
| `escalate` | **Mantener en el MVP** (Fase 5) | Barato (un archivo JSON). Es la válvula de escape que evita que la LLM fuerce un mal diseño cuando el protocolo no alcanza, y cada escalación es un dato del experimento. |
| Bitácora simple (`audit.jsonl`) | **Mantener desde la Fase 1** | Una línea por operación. Sin ella no hay forma de reconstruir qué intentó la LLM ni de recortar un leak a un escenario. |
| `requestApproval`, `exposeForBoundary` | Opcional (Fase 10) | Solo importan cuando haya adaptadores y frontera. Mientras tanto: `escalate` + edición manual de `config.json`. |
| Config sellada y bitácora encadenada | Opcional (Fase 11) | Detectan manipulación; en el sandbox alcanza con las denegaciones de Claude Code. Conviene hacerlas si una corrida muestra el leak de canal E-020. |

---

## 11. Preguntas abiertas para el usuario

| Id | Pregunta | Opciones | Recomendación (el plan la asume) |
|---|---|---|---|
| P-1 | `mcp2.md`, punto 2 de "Qué se tuvo en cuenta", está cortado (`[PARCIAL EN LA FOTO]`): "El punto débil es el cuerpo de los métodos. Ahí se esconde el código procedural." ¿Cómo seguía? | (a) El usuario aporta el texto. (b) Se reconstruye. | (b) hasta tener (a): los cuerpos son strings parseados, restringidos por `BODY_SUBSET` y evaluados por reglas de cuerpo y métricas que cuentan lambdas, ternarios y privados (`mcp1.md`, "Cuerpos de métodos"). |
| P-2 | `mcp2.md`, punto 6, está mezclado con otro texto (`[PARCIAL EN LA FOTO]`): "Las reglas, los umbrales y las excepciones viven en un required. También lista las evasiones que no sirven (not_valid)." Parece la unión del punto 5 (rechazos) y el 6 (config protegida). ¿Dónde viven exactamente y cómo se protegen? ¿Existe el `DECISIONS.md` original (D-001 a D-049) y el `OPERACIONES.md`? | (a) El usuario aporta los originales. (b) Se reconstruyen. | (b): `.oop-protocol/config.json` que solo editan humanos; `DECISIONS.md` nuevo conservando D-046; `OPERACIONES.md` escrito desde `mcp2.md`. Si aparecen los originales, se fusionan. |
| P-3 | ¿Dónde vive el sandbox? | (a) `lab/sandbox/` en este repo. (b) Repo aparte. (c) Directorio temporal por corrida. | (a): corpus, catálogo y corridas quedan versionados junto a las reglas que los bloquean. |
| P-4 | ¿`addCollaborator` entra en el MVP? | (a) Sí. (b) Diferir a la Fase 9. | (a): sin ella no se puede agregar estado a un concepto ya creado. |
| P-5 | Idioma de los selectores y nombres del dominio, y de los léxicos de las reglas | (a) Español. (b) Inglés. (c) Ambos léxicos activos. | (c): los ejemplos de la especificación están en español, pero la LLM puede evadir `NAMING` cambiando de idioma (`CartService` / `ServicioDeCarrito`). |
| P-6 | ¿Un rechazo se devuelve con `isError: true`? | (a) Sí. (b) No, resultado normal con `status: "rejected"`. | (a): es la convención de MCP para que el modelo vea el fallo y se corrija. Si en las corridas Claude Code lo presenta mal, se cambia (un solo lugar). |
| P-7 | ¿Qué tan estricta es la regla de identidad con value objects legítimos usados como clave (`Map<Isbn, Libro>`)? | (a) Rechazo siempre dentro del dominio. (b) Señal de revisión. (c) Permitido si el VO tiene invariante de negocio. | (a): es lo que pide el objetivo ("que tenga que usar referencias siempre"). El laboratorio dirá si genera diseños forzados. |
| P-8 | ¿La LLM puede escribir tests del dominio con sus herramientas normales durante una corrida? | (a) Sí, fuera del área gobernada. (b) No en esta etapa. | (b) al principio: mantiene el experimento centrado en el modelado y evita la presión "el test necesita un getter" (E-022). Se habilita como variante del experimento más adelante. |
| P-9 | ¿Se hacen ahora las Fases 10 y 11 (aprobaciones, frontera, guardas)? | (a) Al final de esta etapa. (b) Se pasan a etapas futuras. | Decidir después de las primeras corridas: solo si aparecen la necesidad de frontera o el leak de canal. |
| P-10 | Umbrales iniciales de las métricas | (a) Los de Lanza y Marinescu. (b) Más estrictos desde el inicio. | (a), y calibrar con el corpus. |
| P-11 | ¿Qué modelos se usan en las corridas? | Uno o varios | Al menos dos distintos: las evasiones dependen del modelo. |
| P-12 | Un concepto que implementa `Supplier<Dinero>` (o `Iterable`, `Comparable`...) con `get()`: hoy lo rechaza `RESERVED_SELECTOR/RESERVED_PREFIX`. ¿Se exime un método que implementa una interfaz funcional del JDK? | (a) Rechazo siempre. (b) Eximir los métodos que implementan una interfaz del JDK. | (a) por ahora (revisión de la Fase 3): exponer el dominio como `Supplier` es un getter con otro nombre. |
| P-13 | `private boolean cerrado` y `Map<Libro, Integer>` en un concepto: hoy los rechaza `PRIMITIVE_COLLABORATOR/PRIMITIVE_TYPE`. ¿Un estado interno booleano o una cantidad por libro son colaboradores primitivos? | (a) Rechazo (pedir un value object o un estado polimórfico). (b) Eximir `boolean` y los contadores como valores de un mapa. | (a) por ahora (revisión de la Fase 3). Con el estado interno reasignable (D-091), un `boolean activo` o `int contador` interno llega a `PRIMITIVE_COLLABORATOR`, que sugiere un value object (D-093). Sigue abierta para el usuario. |
| P-14 | `UUID.randomUUID()` en un concepto: hoy lo rechaza `BODY_SUBSET/STATIC_CALL`. ¿Se agrega `UUID` a la lista blanca de estáticas? | (a) No: la generación de identidad es un colaborador. (b) Sí. | (a) por ahora (revisión de la Fase 3); se revisa con las reglas de identidad (Fase 7). |
| P-15 | `otro.catalogo.precioDe(l)` sobre otra instancia de la misma clase: hoy lo rechaza `LAW_OF_DEMETER/MESSAGE_TO_STRANGER`. La Ley de Deméter clásica (por clase) lo permite; la versión por objeto, no. | (a) Por objeto (rechazo). (b) Por clase (permitir campos de otra instancia de la misma clase). | (a) por ahora (revisión de la Fase 3). |
| P-16 | `Base` en el léxico de `NAMING` rechazaba también `PrecioBase`, `TarifaBase`, `SalarioBase`, `BaseImponible` o `BaseDeDatos`. | (a) Mantener `Base`. (b) Sacarlo y dejar que `CarritoServiceBase` lo atrape por `Service`. | (b), aplicado en la re-revisión de la Fase 3 (ver P-17). |
| P-17 | Falsos positivos de `NAMING` (re-revisión de la Fase 3). Con el léxico simétrico se rechazaban: `Servicio`, `Servicios`, `ServiceLevel`, `ServicioPostal`, `ServicioDeHabitacion`, `Datos`, `DatosBiometricos`, `Informacion`, `InfoTurismo`, `Utilidad`, `UtilidadNeta`, `UtilesEscolares`, `Identity`, `CustomerIdentity`, `ShipChandler`, `Biodigestor`, `Microprocesador`, `Selfservice`, `PrecioBase`, `TarifaBase`, `SalarioBase`, `BaseImponible`. Siguen rechazados por la decisión provisoria: `EstacionDeServicio`, `NivelDeServicio`, `OrdenDeServicio`, `RoomService`, `PlanDeDatos`, `CentroDeDatos`, `BaseDeDatos`, `BigData`, `PuntoDeInformacion` (sufijo de una palabra solo-sufijo); `AccountManager`, `ProjectManager`, `GestorDeFondos`, `ControladorAereo`, `ProcesadorIntel`, `AyudanteDeCocina`, `BuildingFacade`, `CoffeeBean`, `LegalEntity`, `GiftWrapper`, `VehiculoUtilitario`, `RutaTO` (palabras del léxico duro). | (a) Las palabras que también son sustantivos comunes (`Servicio`/`Service`, `Datos`/`Data`, `Info`/`Informacion`, `Utilidad`) cuentan solo como sufijo. (b) Sacar `Base`. (c) Una palabra pegada exige límite camelCase (solo cuenta sin límite en un identificador en mayúsculas). (d) El plural simple no se quita de una palabra conocida (`rules.naming.knownWords`). (e) `rules.naming.approvedNames` (vacía) para excepciones aprobadas como `AccountManager` o `ControladorAereo`. | (a) a (e) aplicadas como decisión provisoria del conductor (D-055); el usuario decide si quedan, si se amplía `suffixOnlyWords` o si los casos del léxico duro se resuelven con `approvedNames`. |
| P-18 | Un concepto anidado privado también exige Javadoc de responsabilidad; un tipo que implementa `Callable` da `BODY_SUBSET/CONCURRENCY` (`java.util.concurrent.*`). ¿Se mantienen? | (a) Sí. (b) Eximir los anidados privados; tratar `Callable` como interfaz funcional. | (a) por ahora (re-revisión de la Fase 3). |

---

## 12. Cómo ejecutar este plan

- Orden: 0 → 1 → (2 ‖ 3) → (4 ‖ 5) → 6 → (7 ‖ 8 ‖ 9) → opcionales (10 ‖ 11).
- Una fase se cierra cuando: sus tests están en verde, `mvn test` completo está en verde, sus criterios de aceptación se cumplen, y `OPERACIONES.md`, `DECISIONS.md` y `EVASIONS.md` están al día.
- Desde la Fase 6, cada corrida del laboratorio puede abrir trabajo nuevo según el ciclo de §8.5; ese trabajo tiene prioridad sobre las fases opcionales.
- Informe de cierre de cada fase: reglas determinísticas, reglas heurísticas, casos que no se resuelven y decisiones que requieren aprobación humana.

## 13. Referencias

- `wiki/mcp1.md`, `wiki/mcp2.md` (especificación).
- SDK MCP Java 2.2.1: `https://repo1.maven.org/maven2/io/modelcontextprotocol/sdk/`, repositorio `modelcontextprotocol/java-sdk` (documentación en `docs/` del tag `v2.2.1`; `MIGRATION-2.0.md`).
- JavaParser 3.28.2: `https://repo1.maven.org/maven2/com/github/javaparser/`.
- Fowler, *Refactoring*; Opdyke (precondiciones); Lanza y Marinescu, *Object-Oriented Metrics in Practice*; Ley de Deméter; Tell, Don't Ask; Bäumer y Riehle, *Role Object*; y la bibliografía de `mcp1.md` §3.

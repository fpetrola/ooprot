# Registro de decisiones

Registro de decisiones del servidor MCP "OOP Protocol". Cada entrada tiene: id, fecha, contexto, decisión, alternativas descartadas y consecuencias.

**Origen del registro.** `mcp2.md` menciona un `DECISIONS.md` original con D-001 a D-049, pero no está en el repositorio y solo se conoce el contenido de D-046. Este registro arranca de nuevo: conserva **D-046** con su contenido conocido y numera las decisiones nuevas desde D-001, salteando 046. Si aparece el original, se fusiona (pregunta abierta P-2 del plan). Las decisiones que llenan un vacío de la especificación se marcan **reconstruida**.

Plan de referencia: [`plans/oop-protocol-mcp-plan.md`](plans/oop-protocol-mcp-plan.md).

## Índice

| Id | Decisión | Fecha | Estado |
|---|---|---|---|
| D-001 | Un solo módulo Maven; el sandbox queda fuera del reactor | 2026-12-12 | vigente |
| D-002 | JavaParser transforma, javac decide; las reglas fallan cerrado | 2026-12-12 | vigente |
| D-003 | Resolución de tipos sobre la foto del dominio en memoria | 2026-12-12 | vigente (spike exitoso, D-020) |
| D-004 | Impresión canónica con el pretty printer de JavaParser | 2026-12-12 | vigente |
| D-005 | El código fuente es la única fuente de verdad | 2026-12-12 | vigente |
| D-006 | Toda regla se evalúa solo con fuente y config | 2026-12-12 | vigente |
| D-007 | Escrituras de a una; consultas sobre fotos inmutables | 2026-12-12 | vigente |
| D-008 | Escuela de diseño del perfil por defecto | 2026-12-12 | vigente |
| D-009 | Rechazos con `isError: true`; error interno `INTERNAL_ERROR` | 2026-12-12 | vigente |
| D-010 | Idioma de identificadores, mensajes y léxicos | 2026-12-12 | vigente |
| D-011 | SDK MCP Java 2.2.1, API *legacy* sobre stdio | 2026-12-12 | vigente |
| D-012 | El SDK no valida entradas; las valida el pipeline | 2026-12-12 | vigente |
| D-013 | Jackson 3 del SDK como única librería JSON; logs a stderr | 2026-12-12 | vigente |
| D-014 | Donde `mcp1.md` y `mcp2.md` difieren, gana `mcp2.md` | 2026-12-12 | vigente |
| D-015 | Sin librería de CLI: subcomandos como objetos `Command` | 2026-12-12 | vigente |
| D-016 | Ubicación de documentos y del sandbox | 2026-12-12 | vigente |
| D-017 | La sesión stdio termina con el fin real de la entrada; líneas inválidas se descartan | 2026-12-12 | vigente (revisada) |
| D-018 | Respuesta como texto JSON y `structuredContent`, sin `outputSchema` | 2026-12-12 | vigente |
| D-019 | Herramienta desconocida: error JSON-RPC del SDK | 2026-12-12 | vigente |
| D-020 | Resultado del spike del symbol solver: sin plan B | 2026-12-12 | vigente |
| D-021 | Se vacía la caché estática de fachadas de JavaParser en cada foto | 2026-12-12 | vigente |
| D-022 | `OperationId` es el nombre de la operación y vive en `outcome`; `opId` es la ejecución | 2026-12-12 | vigente |
| D-023 | Tope de 4 MiB por línea de entrada; un fin por error no sale con código 0 | 2026-12-12 | vigente |
| D-024 | Nombres de clase simples en los argumentos | 2026-12-12 | vigente |
| D-025 | `pipeline` depende de `operation`, no al revés | 2026-12-12 | vigente (revisada) |
| D-026 | Escritura atómica con la bitácora como paso final del commit | 2026-12-12 | vigente (revisada) |
| D-027 | El dominio compila y resuelve tipos aislado del classpath del servidor | 2026-12-12 | vigente |
| D-028 | Validación de forma de los argumentos en `ParameterSpec` | 2026-12-12 | vigente |
| D-029 | Config protegida de la Fase 1 y fallas de arranque de `serve` | 2026-12-12 | vigente (revisada) |
| D-030 | Escapes Unicode: se rechazan en fragmentos y se traducen en el dominio | 2026-12-12 | vigente |
| D-031 | Fallas internas: sin mensajes crudos al cliente y también ante `StackOverflowError` | 2026-12-12 | vigente |
| D-032 | El servidor no lee ni escribe a través de enlaces simbólicos | 2026-12-12 | vigente |
| D-033 | Restos de escrituras interrumpidas: respaldos que nunca se pierden | 2026-12-12 | vigente |
| D-046 | El servidor no hace commits, no usa Maven y no corre tests del usuario | (original) | vigente |

---

## D-001 — Un solo módulo Maven

- **Fecha**: 2026-12-12
- **Contexto**: el servidor es chico y el laboratorio necesita un dominio gobernado que a veces no compila.
- **Decisión**: un único módulo Maven (`com.github.fpetrola:ooprot`). El sandbox del laboratorio (`lab/sandbox/`) es un directorio aparte, fuera del reactor.
- **Alternativas descartadas**: multi-módulo (servidor + sandbox): un dominio roto rompería el build del servidor.
- **Consecuencias**: `mvn verify` solo construye y prueba el servidor. El jar único es `target/oopprotocol.jar`.

## D-002 — JavaParser transforma, javac decide

- **Fecha**: 2026-12-12
- **Contexto**: las reglas necesitan tipos resueltos; el symbol solver de JavaParser no es infalible.
- **Decisión**: transformaciones y reglas trabajan sobre el AST de JavaParser con el symbol solver. La compilación con javac en memoria es la autoridad final sobre tipos. Si una regla necesita un tipo que el symbol solver no resuelve, **falla cerrado** con `UNRESOLVED_TYPE`.
- **Alternativas descartadas**: dejar pasar lo no resuelto (abre una evasión barata); usar solo javac para todo (las transformaciones son mucho más cómodas sobre el AST de JavaParser).
- **Consecuencias**: el servidor exige un JDK, no un JRE (`javax.tools`).

## D-003 — Resolución de tipos sobre la foto en memoria

- **Fecha**: 2026-12-12
- **Contexto**: el resultado de una transformación todavía no está en disco; `JavaParserTypeSolver` lee directorios.
- **Decisión**: un `TypeSolver` propio sobre la foto del dominio en memoria, combinado con `ReflectionTypeSolver` (solo JDK). Plan B: javac como oráculo de tipos (`JavacTask.analyze` + `Trees`).
- **Alternativas descartadas**: escribir a un directorio temporal en cada operación (lento y frágil).
- **Consecuencias**: es el mayor riesgo técnico. La Fase 1 empieza con un spike; su resultado se registra aquí.
- **Resultado (2026-12-12)**: el spike pasó; no se activa el plan B. Detalle en D-020.

## D-004 — Impresión canónica

- **Fecha**: 2026-12-12
- **Contexto**: el servidor es el único escritor del dominio.
- **Decisión**: se imprime con el pretty printer estándar de JavaParser, no con `LexicalPreservingPrinter`.
- **Alternativas descartadas**: preservar el formato original (más complejo y sin beneficio cuando nadie más escribe).
- **Consecuencias**: un archivo siempre se imprime igual; diffs estables.

## D-005 — El código fuente es la única fuente de verdad

- **Fecha**: 2026-12-12
- **Contexto**: `mcp2.md`, punto 3.
- **Decisión**: no hay modelo paralelo. La responsabilidad de un concepto vive en el Javadoc de la clase (primera oración). El estereotipo (concepto, value object, rol, puerto) se deriva de la estructura y de la config (`roles.approvedPorts`, `boundary.classes`). La sesión (clases tocadas desde el último `validateSession`) vive en memoria y se reconstruye desde la bitácora al arrancar.
- **Alternativas descartadas**: un archivo de metadatos del modelo (se desincroniza y es otro canal a proteger).
- **Consecuencias**: todo lo que el servidor sabe del dominio se puede recalcular leyendo los fuentes.

## D-006 — Toda regla se evalúa solo con fuente y config

- **Fecha**: 2026-12-12
- **Contexto**: `smells`, `validateSession` y un futuro `check` necesitan revalidar sin conocer las operaciones que produjeron el código.
- **Decisión**: una regla solo puede mirar el código fuente y la config. Lo que depende de los argumentos de una operación es *precondición*, no regla.
- **Alternativas descartadas**: reglas que miran los argumentos de la operación (no se podrían reevaluar sobre el dominio).
- **Consecuencias**: separación clara entre `Precondition` (por operación) y `Rule` (por foto).

## D-007 — Escrituras de a una

- **Fecha**: 2026-12-12
- **Decisión**: un único lock en el pipeline de escritura. Las consultas leen fotos inmutables y no toman el lock.
- **Consecuencias**: no hay escrituras concurrentes que mezclar; el costo es serializar operaciones (aceptable: ~0,3 s cada una).

## D-008 — Escuela de diseño del perfil por defecto

- **Fecha**: 2026-12-12
- **Contexto**: el servidor impone un perfil, no demuestra que un diseño sea "buen OOP" (`mcp1.md` §9).
- **Decisión**: objetos con comportamiento, colaboración por referencias y mensajes, Tell Don't Ask, Ley de Deméter, sin getters/setters en el dominio, polimorfismo en lugar de despacho por tipo. Fuentes: `mcp1.md` §3 y `mcp2.md` ("Bases conceptuales": Fowler, Opdyke, Lanza y Marinescu, Deméter, Role Object).
- **Consecuencias**: cada regla se documenta como determinística o heurística, con sus falsos positivos conocidos.

## D-009 — Rechazos con `isError: true`

- **Fecha**: 2026-12-12
- **Contexto**: pregunta abierta P-6. El usuario aprobó el plan aceptando las suposiciones por defecto de las preguntas abiertas (2026-12-12).
- **Decisión**: un rechazo del protocolo se devuelve como resultado de herramienta con `isError: true` y el JSON del rechazo como contenido, para que el modelo lo lea y se corrija. Un error interno del servidor es otra cosa: `status: "error"`, `rule: "INTERNAL_ERROR"`, y nunca escribe.
- **Alternativas descartadas**: resultado normal con `status: "rejected"` (el cliente podría no presentarlo como fallo).
- **Consecuencias**: el punto único de decisión es el escritor de respuestas de `protocol` (`ToolAdapter`); si en las corridas Claude Code lo presenta mal, se cambia ahí.

## D-010 — Idioma

- **Fecha**: 2026-12-12
- **Contexto**: pregunta abierta P-5. El usuario aprobó el plan aceptando las suposiciones por defecto de las preguntas abiertas (2026-12-12).
- **Decisión**: identificadores del servidor en inglés para lo técnico (`Operation`, `Rule`, `Pipeline`); mensajes de rechazo, documentación y nombres de tests en español. Los léxicos de las reglas de nombres son configurables y traen español e inglés activos a la vez.
- **Alternativas descartadas**: un solo idioma en los léxicos (la LLM evadiría `NAMING` cambiando de idioma: `CartService` / `ServicioDeCarrito`).

## D-011 — SDK MCP Java 2.2.1, API *legacy*

- **Fecha**: 2026-12-12
- **Contexto**: el SDK 2.x trae dos APIs de servidor: la *legacy* (`io.modelcontextprotocol.server.*`, con sesión y handshake `initialize`) y la *modern* (`io.modelcontextprotocol.modern.*`, sin estado, solo protocolo 2026-07-28, que puede cambiar hasta la 3.0).
- **Decisión**: se usa la *legacy* con `McpServer.sync(...)` y `StdioServerTransportProvider`: es la que atiende clientes stdio con handshake, como Claude Code.
- **Alternativas descartadas**: la *modern* (no atiende clientes que empiezan con `initialize`).
- **Consecuencias**: solo el paquete `protocol` conoce el SDK. La migración a la *modern* queda en "Etapas futuras".

## D-012 — El SDK no valida entradas

- **Fecha**: 2026-12-12
- **Contexto**: el SDK valida los argumentos contra el `inputSchema` y, si fallan, responde él mismo un error genérico, salteando el formato de rechazo del protocolo.
- **Decisión**: `.validateToolInputs(false)`. La validación la hace `ParameterParsingStage` (Fase 1), para que todo rechazo tenga la misma forma (`INVALID_INPUT` con `required`). El esquema se sigue publicando en `tools/list`.
- **Consecuencias**: hasta la Fase 1 los argumentos no se validan (la única operación, `describeModel`, los ignora). Desde la Fase 1 los valida `ParameterParsingStage` para las escrituras (D-028); las consultas, desde la Fase 2.

## D-013 — Jackson 3 del SDK y logs a stderr

- **Fecha**: 2026-12-12
- **Decisión**: se usa `tools.jackson.core:jackson-databind` 3.1.9, la que resuelve el SDK; no se declara versión propia ni una segunda librería JSON. El logging va por SLF4J con `slf4j-simple`, que escribe en `System.err`. Ninguna clase del servidor usa `System.out`: stdout es del protocolo.
- **Consecuencias**: `ServidorPorStdioTest` verifica que stdout solo lleve JSON-RPC.

## D-014 — Gana `mcp2.md`

- **Fecha**: 2026-12-12
- **Contexto**: `mcp1.md` y `mcp2.md` difieren en varios temas.
- **Decisión**: `mcp2.md` es posterior y más concreto; gana donde difieren:

| Tema | `mcp1.md` | `mcp2.md` | Decisión |
|---|---|---|---|
| Tests del usuario | El pipeline compila y corre tests | No corre tests ni Maven (D-046) | Solo javac en memoria. |
| Nombres de operaciones | `inspectClass`, `findSmells`, `introduceRole`... | `readSource`, `smells`, `defineRole`... | Conjunto de `mcp2`; los de `mcp1` sin equivalente van al backlog. |
| Formato de rechazo | `operation`, `location`, `suggestedMovement`... | `op`, `rule`, `evidence`, `reason`, `required`, `not_valid`, `violations` | Formato de `mcp2`; la ubicación va en cada `evidence`; se agrega `severity` por violación. |
| Cuerpos de método | "AST o subconjunto de sintaxis" | String parseado con JavaParser | String parseado + subconjunto validado (`BODY_SUBSET`). |
| Severidades | error / advertencia / revisión humana | solo `rejected` | Tres severidades internas; solo `error` rechaza. |

## D-015 — Subcomandos como objetos `Command`

- **Fecha**: 2026-12-12
- **Decisión**: no se agrega librería de CLI (se evaluó picocli 4.7.7). En esta etapa hay un solo subcomando (`serve`), modelado como un objeto `Command`; `Main` despacha al que responde al nombre.
- **Consecuencias**: los futuros (`approve`, `seal`, `check`) se agregan como otra implementación de `Command` sin tocar el despacho.

## D-016 — Ubicación de documentos y del sandbox

- **Fecha**: 2026-12-12
- **Contexto**: preguntas abiertas P-2 y P-3. El usuario aprobó el plan aceptando las suposiciones por defecto de las preguntas abiertas (2026-12-12).
- **Decisión**: `OPERACIONES.md`, `DECISIONS.md` y `EVASIONS.md` viven en `wiki/`, porque `mcp2.md` los enlaza con rutas relativas. El sandbox del laboratorio vive en `lab/sandbox/` de este repositorio.
- **Consecuencias**: corpus, catálogo y corridas quedan versionados junto a las reglas que los bloquean.

## D-017 — Fin de la sesión stdio y líneas inválidas

- **Fecha**: 2026-12-12 (revisada el mismo día tras la revisión de la Fase 0)
- **Contexto**: el transporte stdio del SDK 2.2.1 lee la entrada en su propio hilo. Ante una línea que no puede deserializar como JSON-RPC (una línea vacía, texto que no es JSON, un JSON que no es mensaje) hace `break` y **deja de leer para siempre**: los pedidos siguientes no se responden. La primera versión detectaba el fin de sesión observando las lecturas del SDK, así que tras una línea mala `serve` quedaba colgado y el proceso no terminaba.
- **Decisión**: un filtro propio (`JsonRpcInputFilter`, en `protocol`) se interpone entre la entrada real y el SDK. Lee línea por línea, deja pasar solo las que deserializan como mensaje JSON-RPC (con la misma función que usa el SDK), descarta el resto registrándolo en stderr, y reenvía por un pipe. Cuando la entrada **real** llega a su fin, cierra el pipe y `McpServerBootstrap.serve` cierra el servidor y vuelve; `serve` sale con código 0. El fin de la sesión ya no depende de que el SDK siga leyendo.
- **Alternativas descartadas**: observar las lecturas del SDK (se cuelga tras una línea mala); responder un error JSON-RPC `-32700` (Parse error) por cada línea descartada (habría que escribir en stdout en paralelo con el hilo de salida del SDK; queda como mejora si un cliente lo necesita); dejar que la JVM termine sola cuando mueran los hilos del SDK (no verificable en tests).
- **Limitación conocida (del SDK, no se corrige en esta etapa)**: cuando llega el fin de la entrada, el SDK cierra la sesión y **descarta las respuestas que todavía no escribió**, a veces incluso la de `initialize`. Consecuencias:
  - Las pruebas a mano por pipe tienen que mantener stdin abierto hasta recibir todas las respuestas (por ejemplo, `{ printf ...; sleep 2; } | java -jar ...`).
  - Claude Code no se ve afectado: mantiene stdin abierto durante toda la sesión.
  - Desde la Fase 1, una escritura puede aplicarse aunque su respuesta se pierda si el cliente cierra stdin en ese momento. El registro de lo que pasó es la bitácora (`.oop-protocol/audit.jsonl`), no la respuesta.
- **Consecuencias**: lo prueban `ServidorPorStdioTest` (`unaLineaMalformadaNoDejaAlServidorColgado`, `unJsonQueNoEsJsonRpcTambienSeDescarta`, `alCerrarseLaEntradaElServidorTermina`) y `MainTest`.

## D-018 — Forma de la respuesta de herramienta

- **Fecha**: 2026-12-12
- **Decisión**: cada respuesta viaja dos veces en el `CallToolResult`: como texto JSON (`content[0].text`, que todo cliente muestra) y como `structuredContent`. No se declara `outputSchema` en esta etapa, porque las respuestas tienen formas distintas según el estado (`ok`, `applied`, `rejected`).
- **Consecuencias**: queda sin verificar si el SDK valida `structuredContent` contra un `outputSchema`; no afecta mientras no se declare.

## D-019 — Herramienta desconocida

- **Fecha**: 2026-12-12
- **Contexto**: un `tools/call` con un nombre que no está en el catálogo no llega a ninguna operación; lo resuelve el SDK.
- **Decisión**: se conserva el comportamiento del SDK 2.2.1: error JSON-RPC (no resultado de herramienta) con `code: -32602`, `message: "Unknown tool: invalid_tool_name"` y el nombre pedido en `data` (`"Tool not found: <nombre>"`). No hay una operación genérica que lo convierta en rechazo del protocolo: el cliente solo puede invocar lo que ve en `tools/list`.
- **Consecuencias**: fijado por `ServidorPorStdioTest.toolsCallDeUnaHerramientaDesconocidaRespondeUnErrorJsonRpcDelSdk`; si una versión nueva del SDK lo cambia, el test lo avisa.

## D-020 — Resultado del spike del symbol solver

- **Fecha**: 2026-12-12
- **Contexto**: D-003 dejó pendiente verificar que el symbol solver de JavaParser 3.28.2 resuelve tipos y llamadas sobre un AST **modificado en memoria**, con un `TypeSolver` propio sobre la foto más `ReflectionTypeSolver`. Si fallaba en casos básicos, se activaba el plan B (javac como oráculo de tipos).
- **Spike** (descartable, fuera del repositorio): dominio TusLibros en memoria (`Libro`, `Dinero`, `Carrito` con `Map<Libro, Dinero>`, `List<Libro>`, `var`, streams y lambdas). Después se modificó el AST en memoria: se agregó una clase nueva `Catalogo` y, en `Carrito`, un campo `Catalogo` y un método con `var precio = catalogo.precioDe(libro)` y una lambda `Function<Libro, Dinero> f = x -> catalogo.precioDe(x)`. Resultado: **22 de 22** resoluciones correctas: llamadas a la clase recién agregada (también dentro de lambdas), `Map.get` devolviendo `Dinero`, `Stream.map`/`reduce` con el tipo genérico inferido, tipos de `var` y de lambdas (`Function<Libro, Dinero>`, `BinaryOperator<Dinero>`); un tipo inexistente lanza `UnsolvedSymbolException` (permite fallar cerrado).
- **Decisión**: se adopta el plan A. `SnapshotTypeSolver` (paquete `parser`) indexa por nombre calificado los tipos de las unidades de la foto (incluidos los anidados) y se combina con `ReflectionTypeSolver(jreOnly = true)`. Cada foto parsea sus fuentes **sin** resolvedor y después le inyecta uno propio (`JavaSymbolSolver.inject`), así no hay huevo y gallina entre parseo y resolución. Aplicar un `ChangeSet` re-parsea todos los fuentes de la foto nueva: las unidades nunca se comparten entre fotos (cada una tiene su resolvedor) y la foto original queda intacta.
- **Alternativas descartadas**: plan B (javac como oráculo: más lento por consulta y obliga a traducir posiciones entre dos árboles); compartir las unidades sin cambios entre fotos (quedarían atadas al resolvedor de la foto anterior).
- **Consecuencias**: re-parsear todo cuesta poco en dominios chicos (operación de prueba sobre 20 clases: ~180 ms en caliente, de los cuales ~120 ms son javac). Lo fijan `SnapshotTypeSolverTest` y `DomainSnapshotTest`. Si un dominio grande lo vuelve lento, se puede re-parsear solo lo cambiado y clonar lo demás.

## D-021 — Caché estática de fachadas de JavaParser

- **Fecha**: 2026-12-12
- **Contexto**: `JavaParserFacade` guarda una fachada por resolvedor raíz en un `WeakHashMap` estático cuyo valor referencia a la clave, así que nunca se libera. Como cada foto tiene su propio resolvedor (D-020), cada foto quedaba retenida para siempre con todas sus unidades: medido, ~0,2 MB por foto de 5 clases, creciendo sin límite (cada escritura crea dos fotos).
- **Decisión**: `SnapshotTypeSolver.connect` vacía esa caché (`JavaParserFacade.clearInstances()`) antes de conectar una foto nueva, sincronizado sobre `JavaParserFacade.class`, el mismo monitor de `JavaParserFacade.get`, para no competir con otra resolución. Vaciarla es seguro: una fachada se recrea a pedido y es equivalente.
- **Alternativas descartadas**: un único resolvedor raíz compartido entre fotos (no sabría a qué foto responder); acceder a la caché por reflexión para borrar una sola entrada (frágil ante versiones nuevas).
- **Consecuencias**: tras el cambio, el heap queda plano (5 MB a lo largo de 400 fotos). Lo fija `SnapshotTypeSolverTest.lasUnidadesDeUnaFotoDescartadaNoQuedanRetenidasPorElResolvedor`. Una fachada en uso por otra consulta sigue funcionando; solo se pierde su caché.

## D-022 — `OperationId`

- **Fecha**: 2026-12-12
- **Contexto**: el plan (§5.3) pide value objects en lugar de `String` sueltos para los nombres de operación. `outcome` no depende de ningún otro paquete y todo resultado necesita saber a qué operación responde (`op`).
- **Decisión**: `OperationId` es el **nombre** de una operación (`describeModel`), validado como identificador en lowerCamelCase, y vive en `outcome`. Lo usan `Operation.answersTo`, `OperationDescriber`, `OperationCatalog.named` y todos los `Outcome`. El campo `opId` de la bitácora (y de `escalate` en `mcp2.md`) es otra cosa: el identificador de una **ejecución** (UUID).
- **Alternativas descartadas**: `OperationId` en `operation` (crearía un ciclo `outcome` ↔ `operation`); llamarlo `OperationName` (el plan lo nombra `OperationId`).
- **Consecuencias**: `DependenciasEntrePaquetesTest` verifica que `outcome` no importe otros paquetes del servidor.

## D-023 — Tope de línea en la entrada stdio y fin por error

- **Fecha**: 2026-12-12
- **Contexto**: `JsonRpcInputFilter` leía con `readLine()` sin límite; una línea de más de 16 MB hacía que el SDK dejara de leer y `serve` terminara con código 0 aunque stdin siguiera abierto. Un error de lectura se registraba y terminaba la sesión como un fin normal.
- **Decisión**: el filtro lee con `BoundedLineReader`, que no acumula más de **4 MiB** por línea: una línea mayor se consume entera (para no desincronizar la entrada) y se descarta registrándola en stderr, como cualquier otra inválida. Un error de lectura cierra la entrada filtrada, cierra el servidor y se propaga como `UncheckedIOException`; `serve` lo informa en stderr y sale con código **1**.
- **Alternativas descartadas**: cortar la sesión ante una línea excedida (un cliente con un argumento grande perdería todo); un tope mayor (el SDK falla a partir de unos 16 MB).
- **Consecuencias**: lo fijan `JsonRpcInputFilterTest`, `ServidorPorStdioTest.unaLineaQueSuperaElTopeSeDescartaYLaSesionSigue`, `ServidorPorStdioTest.unArgumentoMayorQueElBufferDelPipeNoTrabaAlServidor` (200 KB, más que los 64 KB del pipe) y `MainTest.unErrorAlLeerLaEntradaNoTerminaConCodigoCero`.

## D-024 — Nombres de clase simples en los argumentos

- **Fecha**: 2026-12-12
- **Contexto**: `OPERACIONES.md` (Fase 0) decía que los nombres de clase podían ser simples o calificados; el plan (Fase 1, `SnippetParserTest`) exige rechazar un nombre de clase con punto.
- **Decisión**: `ClassName` es un identificador Java **simple** que empieza con mayúscula, sin palabras reservadas ni caracteres de control o ignorables (Java los admite dentro de un identificador y servirían para disfrazar un nombre). El paquete lo pone el servidor (el paquete de dominio de la config). Las respuestas siguen usando el nombre calificado.
- **Alternativas descartadas**: aceptar calificados dentro del paquete de dominio (más superficie de entrada sin beneficio mientras el dominio es un solo paquete).
- **Consecuencias**: `OPERACIONES.md` §1 se corrigió. Si el dominio llega a tener subpaquetes con nombres simples repetidos, habrá que revisar esta decisión.

## D-025 — Dependencia entre `pipeline` y `operation`

- **Fecha**: 2026-12-12
- **Contexto**: la tabla de §5.1 del plan dice que `operation` depende de `pipeline`; pero el pipeline necesita las precondiciones y la transformación de cada escritura, y una `WriteOperation` "no escribe por sí misma". Las dos direcciones a la vez forman un ciclo.
- **Decisión**: `operation` define `WriteOperation<I>` (cómo parsear sus argumentos, sus `Precondition<I>` y su transformación a `ChangeSet`) y **no** conoce el pipeline. `pipeline` depende de `operation`: `WritePipeline.run(WriteOperation, Workspace, OperationRequest)`, y `PipelinedOperation` (en `pipeline`) publica una `WriteOperation` como `Operation` del catálogo. Además `audit` solo depende de `outcome` (la entrada recibe los argumentos como mapa) y `workspace` depende de `config` y `parser`.
- **Alternativas descartadas**: el ciclo `operation` ↔ `pipeline`; definir en `pipeline` una interfaz espejo de `WriteOperation` (duplicación).
- **Consecuencias**: el catálogo estándar no puede construir escrituras por sí solo (no conoce el pipeline). Desde la Fase 4, el catálogo con escrituras se arma en el punto de composición (`cli`), envolviendo cada `WriteOperation` en un `PipelinedOperation` con el único `WritePipeline` del servidor.
- **Grafo real al cierre de la Fase 1** (revisión del 2026-12-12; la tabla §5.1 del plan se actualizó con este grafo):

| Paquete | Importa del servidor |
|---|---|
| `cli` | `operation`, `protocol`, `workspace` |
| `protocol` | `operation`, `outcome`, `workspace` |
| `pipeline` | `operation`, `workspace`, `compile`, `audit`, `outcome` |
| `operation` | `workspace`, `parser`, `outcome` |
| `compile` | `workspace`, `outcome` |
| `workspace` | `parser`, `model`, `config`, `outcome` |
| `parser` | `model`, `outcome` |
| `audit` | `outcome` |
| `model`, `config`, `outcome` | ninguno |

  `DependenciasEntrePaquetesTest` fija: solo `protocol` importa el SDK; `rules` no importa `operation`; `operation` no importa `pipeline`; `audit` solo importa `outcome`; `outcome` no importa otros paquetes; `model` y `parser` no importan `workspace`; `workspace` no importa `operation` ni `pipeline`; solo `cli` usa `System.in`/`System.out`.

## D-026 — Escritura atómica y bitácora

- **Fecha**: 2026-12-12
- **Contexto**: el plan pide que la entrada de auditoría se escriba "como parte del mismo commit" y que un rechazo en cualquier etapa deje el árbol de fuentes intacto.
- **Decisión**:
  - `AtomicWriter` escribe cada contenido nuevo en un temporal del mismo directorio (con `fsync`), respalda cada destino existente y lo reemplaza con un renombre atómico; un borrado es un renombre al respaldo. Después ejecuta el **paso final** (la línea de bitácora). Si algo falla a mitad o falla el paso final, restaura los destinos desde sus respaldos, borra los nuevos, los temporales y los directorios que creó.
  - `Workspace.commit` rechaza cualquier `ChangeSet` con archivos fuera del directorio del paquete de dominio (defensa en profundidad: una transformación con un bug no puede escribir afuera).
  - `OperationJournal` agrega una línea JSON por escritura **aplicada** (paso final del commit), **rechazada** o con **error interno** (después de decidir, sin bloquear la respuesta si la bitácora falla). Campos: `opId` (UUID de la ejecución), `at`, `op`, `args`, `status`, `rule`, `files`, `timings`. Las consultas no escriben en la bitácora.
  - Una excepción inesperada dentro del pipeline se responde `INTERNAL_ERROR` y queda en la bitácora; una excepción de una consulta la convierte `ToolAdapter` en `INTERNAL_ERROR`.
- **Alternativas descartadas**: escribir la bitácora después del commit, fuera de la transacción (podría quedar una escritura sin registro).
- **Consecuencias**: los `timings` de la línea de una escritura aplicada no incluyen `commit` (la línea se escribe dentro de esa etapa); la respuesta sí. Si no se puede escribir la bitácora, la escritura se deshace (`WritePipelineTest.siNoSePuedeEscribirLaBitacoraSeDeshaceLaEscritura`).
- **Revisión (2026-12-12)**: el rollback corre ante cualquier `Throwable` (también un `Error`) y lo relanza. Las restauraciones pasan por el mismo `Mover` inyectable que la escritura. Si una restauración falla, **su respaldo no se borra** y se lanza una `UncheckedIOException` que nombra los respaldos conservados (con la falla original como causa). Cada respaldo se registra antes de copiarlo, así una copia a medias también se limpia. Límite conocido: no se hace `fsync` del directorio; un corte de energía entre el último renombre y la línea de bitácora puede dejar una escritura sin registro (tarea de arrastre de la Fase 2).

## D-027 — Aislamiento del dominio respecto del servidor

- **Fecha**: 2026-12-12
- **Contexto**: el servidor corre con JavaParser, Jackson, el SDK MCP y sus dependencias en el classpath. Si el dominio gobernado pudiera verlos, compilaría código que en el proyecto real no compila, y el resolvedor de tipos aceptaría tipos ajenos.
- **Decisión**: `InMemoryCompiler` compila la foto completa con `--release` de la config, `CLASS_PATH` y `SOURCE_PATH` vacíos, `-proc:none`, y descarta en memoria las clases generadas. El resolvedor de tipos usa `ReflectionTypeSolver(jreOnly = true)`: solo `java.*` y `javax.*`.
- **Consecuencias**: el dominio solo ve el JDK y a sí mismo (`InMemoryCompilerTest.elDominioNoVeElClasspathDelServidor`). Dependencias del proyecto gobernado fuera del JDK no están soportadas en esta etapa.

## D-028 — Validación de forma de los argumentos

- **Fecha**: 2026-12-12
- **Decisión**: `ParameterSpec.validate` (llamado por `ParameterParsingStage`) rechaza con `INVALID_INPUT` los obligatorios ausentes, los valores de otro tipo y los argumentos no declarados, con una violación por problema (`violations[]`). Un opcional con valor `null` cuenta como ausente. Después, cada `WriteOperation` parsea sus fragmentos con `SnippetParser`, que exige consumo total del texto y el tipo de nodo esperado (un cuerpo que cierra la llave y declara otro método no parsea como bloque).
- **Consecuencias**: la evidencia de cada `INVALID_INPUT` nombra el argumento (`argument`) y, para fragmentos, muestra el valor con los caracteres de control escapados.

## D-029 — Config protegida de la Fase 1 y arranque de `serve`

- **Fecha**: 2026-12-12
- **Decisión**: `.oop-protocol/config.json` admite en la Fase 1 `domainPackage` (por defecto `com.empresa.proyecto.domain`), `sourceDirectory` (por defecto `src/main/java`; relativo y dentro del proyecto) y `languageLevel` (por defecto 25). Los campos que faltan toman el valor por defecto; sin archivo rige el perfil por defecto. `serve` falla al arrancar, con un mensaje en stderr y código **1**, si no hay JDK (`ToolProvider.getSystemJavaCompiler()` nulo) o si la config es inválida; los errores de uso siguen saliendo con código 2.
- **Consecuencias**: lo fijan `ProtectedConfigTest` y `MainTest`.
- **Revisión (2026-12-12)**: `languageLevel` se valida al arrancar: tiene que ser un entero entre 8 (el más viejo que admite javac) y la versión del JDK que corre el servidor, y JavaParser tiene que conocerlo. Antes, `99` daba `INTERNAL_ERROR` en cada escritura y un valor no numérico caía al valor por defecto en silencio. `domainPackage` y `sourceDirectory` tienen que ser texto. `config` pasa a usar JavaParser (solo para conocer sus niveles de lenguaje).

## D-030 — Escapes Unicode

- **Fecha**: 2026-12-12
- **Contexto**: evasión E-025 (`EVASIONS.md`), detectada en la revisión de la Fase 1. javac traduce los escapes Unicode (`\uXXXX`, también con varias `u`) antes de tokenizar; JavaParser no lo hacía. Un fragmento que para el AST era un comentario o un literal era código para javac: `// \u000a } public void inyectado() { ... }` declaraba un método fuera del cuerpo, y `"\u0022 + System.getProperty(...) + \u0022"` escondía una llamada a las reglas. Por el pipeline real, los tres casos se aplicaban.
- **Decisión** (dos defensas):
  - (a) `SnippetParser` rechaza con `INVALID_INPUT` (subcódigo `UNICODE_ESCAPE`) todo fragmento (cuerpo, tipo, selector, nombre de clase) con un escape Unicode elegible según JLS §3.3: una barra invertida precedida por una cantidad par de barras contiguas y seguida de una o más `u`. Se rechaza aunque no sigan cuatro dígitos hexadecimales (javac también lo rechazaría). `"C:\\users"` no es un escape y se acepta (caso legítimo L-001).
  - (b) `DomainSnapshot` parsea el código del dominio con `setPreprocessUnicodeEscapes(true)`: el AST es el código que compila javac aunque el código existente tenga escapes.
- **Alternativas descartadas**: solo (b) (los fragmentos se parsean aparte y el agente no tiene ninguna necesidad legítima de escapes); traducir los escapes del fragmento y seguir (el texto que verían el agente y la bitácora no sería el que se escribe).
- **Consecuencias**: lo fijan `SnippetParserTest`, `DomainSnapshotTest.laFotoVeElCodigoOcultoEnEscapesUnicodeComoLoVeJavac` y el escenario `escenarios/nucleo/inyeccion-por-escapes-unicode`. Toda superficie nueva que parsee texto del agente tiene que pasar por `SnippetParser`.

## D-031 — Fallas internas

- **Fecha**: 2026-12-12
- **Contexto**: la revisión de la Fase 1 encontró que (1) `ServerFault` devolvía al agente el mensaje crudo de la excepción, que puede traer rutas absolutas del host, y (2) un `StackOverflowError` (un cuerpo con 20.000 paréntesis anidados) escapaba del pipeline sin respuesta `INTERNAL_ERROR` ni línea de bitácora, porque solo se capturaba `RuntimeException`.
- **Decisión**:
  - `ServerFault` responde un texto genérico con el `opId` de la ejecución y dice dónde quedó el detalle: `ServerFault.journaled` (fallas dentro del pipeline: log y bitácora) o `ServerFault.loggedOnly` (fallas que captura `ToolAdapter`, por ejemplo en una consulta: solo log, sin prometer la bitácora) (`"opId"` también como campo). El detalle técnico (clase y mensaje de la excepción) solo va al log del servidor (stderr) y a la bitácora (campo `detail`), a través de `ResponseWriter.internalFailure(response, detail)`: por defecto descarta el detalle y solo `JournalEntry` lo registra.
  - `SnippetParser` convierte un `StackOverflowError` al parsear en `INVALID_INPUT` ("anidamiento demasiado profundo").
  - `OperationContext` y `ToolAdapter` capturan `RuntimeException | StackOverflowError` y responden `INTERNAL_ERROR` (el pipeline, además, lo registra). Otros `Error` (por ejemplo, `OutOfMemoryError`) no se capturan: la JVM no está en condiciones de seguir.
  - `AtomicWriter` deshace ante cualquier `Throwable` (D-026).
- **Consecuencias**: lo fijan `ServerFaultTest`, `SnippetParserTest.unCuerpoAnidadoHastaDesbordarLaPilaEsUnaEntradaInvalida`, `WritePipelineTest` (desbordamiento en la transformación, cuerpo anidado, `detail` en la bitácora), `ServidorPorStdioTest.unDesbordeDePilaDeLaOperacionTambienSeRespondeComoErrorInterno` y `AtomicWriterTest.unErrorDeLaJvmTambienRestauraTodoYSePropaga`.

## D-032 — Enlaces simbólicos

- **Fecha**: 2026-12-12
- **Contexto**: `ChangeSet.staysWithin` compara rutas como texto; un enlace simbólico dentro del paquete de dominio permitía escribir (o leer) fuera de él.
- **Decisión**: `NoLinksPath` exige que la parte existente de una ruta resuelva con `toRealPath()` exactamente a la misma ruta bajo la raíz real del workspace, y que el último elemento existente no sea un enlace. `Workspace.commit` lo verifica para cada archivo antes de escribir (además de rechazar `..` y rutas absolutas). `Workspace.snapshot()` no lee archivos que son enlaces (`NOFOLLOW_LINKS`) y falla si el paquete de dominio se alcanza por un enlace.
- **Alternativas descartadas**: seguir los enlaces que apunten dentro del proyecto (más casos y ninguna necesidad en el sandbox).
- **Consecuencias**: un proyecto gobernado con el dominio montado por enlace simbólico no está soportado. Lo fijan los tests de `WorkspaceTest`.
- **Ajuste (2026-12-12, re-revisión)**: `Workspace.at` verifica `NoLinksPath` sobre el paquete de dominio **antes** del barrido de D-033 y, si se alcanza por un enlace (el propio paquete o cualquier ancestro), falla con `IllegalArgumentException`: `serve` sale con código 1 como con el resto de la config inválida (D-029). Antes el barrido atravesaba el enlace (llegó a borrar un `.oop-tmp` ajeno fuera del proyecto) y el problema se informaba tarde, como `INTERNAL_ERROR` en cada operación. Lo fijan `WorkspaceTest.abrirConUnAncestroDelDominioEnlazadoFallaSinBarrerNadaAfuera`, `WorkspaceTest.abrirFallaSiElPaqueteDeDominioEsUnEnlaceSimbolico` y `MainTest.serveFallaAlArrancarSiElDominioSeAlcanzaPorUnEnlaceSimbolico`.

## D-033 — Restos de escrituras interrumpidas

- **Fecha**: 2026-12-12
- **Contexto**: si el proceso muere a mitad de un commit, quedan en el dominio temporales (`.<archivo>.<uuid>.oop-tmp`) y respaldos (`.<archivo>.<uuid>.oop-bak`). Un respaldo huérfano puede ser la **única** copia de un archivo (un borrado o una restauración que no terminó).
- **Decisión**: `Workspace.at` barre el paquete de dominio al abrirse: borra los temporales y **mueve** los respaldos a `.oop-protocol/recovered/`, avisando en stderr para revisarlos a mano. No intenta adivinar si restaurarlos.
- **Alternativas descartadas**: borrar también los respaldos (podría perder la única copia); restaurarlos automáticamente (sin la bitácora encadenada no se sabe si el commit terminó).
- **Consecuencias**: el dominio queda limpio para la foto; `recovered/` puede crecer si hay muchas interrupciones. Lo fija `WorkspaceTest.alAbrirseBorraLosTemporalesHuerfanosYPoneASalvoLosRespaldosHuerfanos`.
- **Límites conocidos**: el barrido solo corre si el dominio no se alcanza por un enlace (D-032). Un segundo `serve` sobre el mismo workspace podría barrer los restos de un commit **en curso** del primero; hasta que haya un `FileLock` entre procesos (tarea de arrastre de la Fase 2), no se deben correr dos `serve` sobre el mismo proyecto.

## D-046 — Sin commits, sin Maven, sin tests del usuario (original)

- **Fecha**: anterior a este registro (contenido conocido por `mcp2.md`, punto 8).
- **Decisión**: el servidor no hace commits, no usa Maven sobre el proyecto gobernado y no corre los tests del usuario. Valida, compila en memoria y escribe.
- **Consecuencias**: los tests y commits los hacen el usuario, el IDE o el CI. La verificación fuera del servidor (comando `check`) queda para una etapa futura.

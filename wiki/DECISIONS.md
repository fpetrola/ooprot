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
| D-012 | El SDK no valida entradas; las valida el pipeline | 2026-12-12 | vigente (revisada) |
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
| D-025 | `pipeline` depende de `operation`, no al revés | 2026-12-12 | vigente (revisada dos veces) |
| D-026 | Escritura atómica con la bitácora como paso final del commit | 2026-12-12 | vigente (revisada) |
| D-027 | El dominio compila y resuelve tipos aislado del classpath del servidor | 2026-12-12 | vigente |
| D-028 | Validación de forma de los argumentos en `ParameterSpec` | 2026-12-12 | vigente |
| D-029 | Config protegida de la Fase 1 y fallas de arranque de `serve` | 2026-12-12 | vigente (revisada) |
| D-030 | Escapes Unicode: se rechazan en fragmentos y se traducen en el dominio | 2026-12-12 | vigente |
| D-031 | Fallas internas: sin mensajes crudos al cliente y también ante `StackOverflowError` | 2026-12-12 | vigente |
| D-032 | El servidor no lee ni escribe a través de enlaces simbólicos | 2026-12-12 | vigente |
| D-033 | Restos de escrituras interrumpidas: respaldos que nunca se pierden | 2026-12-12 | vigente (revisada) |
| D-034 | Vistas de lectura en `model`; el AST llega a `metrics` por un `TypeInspector` | 2026-12-12 | vigente |
| D-035 | `RuleId` es un value object de `outcome` | 2026-12-12 | vigente |
| D-036 | Definición reproducible de las métricas (WMC, TCC, WOC, ATFD, LAA, FDP) | 2026-12-12 | vigente |
| D-037 | Fotos y commits coordinados; un solo `serve` por workspace | 2026-12-12 | vigente |
| D-038 | Forma de `describeModel`: tipos, estereotipo, colaboradores y mensajes | 2026-12-12 | vigente |
| D-039 | Las consultas validan sus argumentos y no escriben nada | 2026-12-12 | vigente |
| D-040 | `fsync` de los directorios tocados y de la bitácora nueva | 2026-12-12 | vigente |
| D-041 | `smells`: detectores enchufables y métricas como evidencia | 2026-12-12 | vigente |
| D-042 | Métricas antes/después en `applied` y en la bitácora | 2026-12-12 | vigente |
| D-043 | Sin getters disfrazados en los descriptores de operaciones | 2026-12-12 | vigente |
| D-044 | Escenarios con estado final esperado y consultas que no tocan la bitácora | 2026-12-12 | vigente |
| D-045 | Nombres simples únicos en el dominio: ambiguo se rechaza, la escritura que duplica también | 2026-12-12 | vigente |
| D-046 | El servidor no hace commits, no usa Maven y no corre tests del usuario | (original) | vigente |
| D-047 | Motor de reglas: forma, etapa `rules`, clases afectadas y D-042 aplicado a las reglas | 2026-12-12 | vigente |
| D-048 | Léxicos, umbrales y listas de las reglas en la sección `rules` de la config protegida | 2026-12-12 | vigente |
| D-049 | Todo el código de un archivo se atribuye a su tipo principal (cierra E-038 y E-039) | 2026-12-12 | vigente |
| D-050 | Definición de las reglas base de la Fase 3 | 2026-12-12 | vigente |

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
- **Revisión (Fase 2)**: las consultas validan con el mismo `ParameterSpec.validate` desde `QueryOperation` (D-039).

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
| `workspace` | `parser`, `model`, `config`, `outcome`, **`durability`** |
| `parser` | `model`, `outcome` |
| `audit` | `outcome`, **`durability`** |
| `model`, `config`, `outcome`, **`durability`** | ninguno |

  `DependenciasEntrePaquetesTest` fija: solo `protocol` importa el SDK; `rules` no importa `operation`; `operation` no importa `pipeline`; `audit` solo importa `outcome`; `outcome` no importa otros paquetes; `model` y `parser` no importan `workspace`; `workspace` no importa `operation` ni `pipeline`; solo `cli` usa `System.in`/`System.out`.
- **Grafo real al cierre de la Fase 2** (cambios respecto de la Fase 1 en negrita):

| Paquete | Importa del servidor |
|---|---|
| `cli` | `operation`, `protocol`, `workspace` |
| `protocol` | `operation`, `outcome`, `workspace` |
| `pipeline` | `operation`, `workspace`, `compile`, `audit`, `outcome`, **`metrics`** |
| `operation` | `workspace`, `parser`, `outcome`, **`model`**, **`metrics`** |
| **`metrics`** | **`outcome`** (y JavaParser) |
| `compile` | `workspace`, `outcome` |
| `workspace` | `parser`, `model`, `config`, `outcome` |
| `parser` | `model`, `outcome` |
| `audit` | `outcome` |
| `model`, `config`, `outcome` | ninguno |

  Se agregan al test: `durability` no importa ningún otro paquete y `audit` solo importa `outcome` y `durability`; `model` no importa ningún otro paquete del servidor; `metrics` solo importa `model` y `outcome`; `workspace` no conoce `metrics` ni `rules`; ningún descriptor de operación es un getter disfrazado (D-043).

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
- **Revisión (Fase 2)**: se hace `fsync` de los directorios tocados antes del paso final y del directorio de la bitácora cuando se crea (D-040). La copia del respaldo pasa por un `Copier` inyectable; `AtomicWriterTest.unaFallaAlCopiarElRespaldoBorraElRespaldoParcialYDejaElDestinoIntacto` fija que una copia a medias se borra y el destino queda intacto. `WritePipelineTest.unaEtapaQueLanzaAMitadDelPipelineEsUnErrorInternoConTiemposYBitacoraYNoEscribeNada` fija que una etapa que lanza deja tiempos hasta ella, una línea `INTERNAL_ERROR` y el disco intacto. La línea de una escritura aplicada lleva también `metrics` (D-042). **Límites que quedan ante un corte de energía**: (1) si el sistema cae después del `fsync` de los directorios y antes de que la línea de la bitácora llegue a disco, queda una escritura aplicada sin su línea; (2) si `force` de la bitácora falla después de haber escrito la línea, la escritura se deshace pero la línea puede persistir: una línea `applied` sin su escritura. Los dos casos se detectan comparando la bitácora con los fuentes; repararlos automáticamente necesita la bitácora encadenada (Fase 11).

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
- **Revisión (Fase 2)**: resuelto con el candado de D-037, que `Workspace.at` toma **antes** del barrido. Un segundo `serve` falla al arrancar sin barrer nada (`WorkspaceTest.unSegundoWorkspaceSobreLaMismaRaizFallaSinBarrerNada`).

## D-034 — Vistas de lectura en `model`; el AST llega a `metrics` por un `TypeInspector`

- **Fecha**: 2026-12-12 (Fase 2; tarea de arrastre de la Fase 1)
- **Contexto**: la Fase 2 necesita vistas de lectura del dominio (`ConceptView`, `MessageSignature`, `Collaborator`, `Responsibility`, `Stereotype`) y métricas calculadas sobre el AST. `DependenciasEntrePaquetesTest` exige que `model` no conozca `workspace`, y el plan (§5.1) quiere que `metrics` (y en la Fase 3 `rules`) no dependan de `workspace`. Había que decidir dónde viven las vistas y cómo llega el AST a quien lo mide sin un ciclo.
- **Decisión**:
  - Las vistas viven en **`model`** como **value objects sin referencias al AST** (inmutables, con `asJsonObject()`). Las arma el workspace (`ConceptReader`, paquete `workspace`) leyendo la declaración. Se mantiene la regla: `model` no importa ningún otro paquete del servidor (ahora se verifica para todos, no solo `workspace`).
  - El AST llega a `metrics` por **`workspace.TypeInspector<T>`**: `T inspect(TypeDeclaration<?>)`. `DomainSnapshot.inspect(ClassName, inspector)` entrega la declaración (con símbolos resueltos contra la foto y el JDK) de una clase y `DomainSnapshot.inspectEach(ChangeSet, inspector)` la de cada clase tocada. Quien conecta es `operation` (`Smells`) o `pipeline` (`RuleStage`), que conocen a los dos: `snapshot.inspect(nombre, calculator::measure)`. Es el mismo patrón que `SnapshotCompiler` (D-025), pero al revés: el inspector no depende del workspace.
- **Alternativas descartadas**: vistas en `workspace` (las reglas de la Fase 3, que no conocen `workspace`, no podrían recibirlas); invertir la regla y dejar que `model` conozca `workspace` (rompería el núcleo sin dependencias); que `DomainSnapshot` entregue sus unidades de compilación (getter del estado interno de la foto); que la foto entregue copias del AST (las copias pierden el resolvedor de símbolos inyectado en la unidad original).
- **Consecuencias**: `metrics` importa solo `model` y `outcome` (para fallar cerrado) más JavaParser; `workspace` no conoce `metrics` ni `rules` (ambas cosas fijadas por test). **Límite conocido**: el inspector recibe la declaración viva de la foto; el contrato (documentado en `TypeInspector`) es no modificarla. No hay una vista de solo lectura del AST de JavaParser que lo impida.

## D-035 — `RuleId` es un value object de `outcome`

- **Fecha**: 2026-12-12 (Fase 2; tarea de arrastre de la Fase 1)
- **Contexto**: `Rejection` usaba constantes `String` (`INVALID_INPUT`, `PRECONDITION_FAILED`...) y la Fase 3 va a multiplicar los ids. El plan (§5.3) pide un value object `RuleId`; la lista de archivos de la Fase 3 lo ubica en `rules`.
- **Decisión**: `RuleId` vive en **`outcome`** (como `OperationId`, D-022), porque todo rechazo lo lleva y `outcome` no depende de otros paquetes. Valida `MAYUSCULAS_CON_GUIONES_BAJOS` (`[A-Z][A-Z0-9]*(_[A-Z0-9]+)*`). Las reglas de sistema son constantes: `INVALID_INPUT`, `PRECONDITION_FAILED`, `COMPILE_FAILED`, `UNRESOLVED_TYPE`, `NOT_AVAILABLE_IN_PHASE`, `INTERNAL_ERROR`. `Rejection.of(RuleId, reason)`; `ServerFault` usa `RuleId.INTERNAL_ERROR`; `Smell` (D-041) también.
- **Alternativas descartadas**: `RuleId` en `rules` (crearía el ciclo `outcome` → `rules`).
- **Consecuencias**: la Fase 3 no crea `rules/RuleId.java` (desvío respecto de su lista de archivos); usa `outcome.RuleId`.

## D-036 — Definición reproducible de las métricas

- **Fecha**: 2026-12-12 (Fase 2)
- **Contexto**: las reglas de diseño de la Fase 4 (`FEATURE_ENVY`, `GOD_CLASS`, `DATA_CLASS`) usan las métricas de Lanza y Marinescu (*Object-Oriented Metrics in Practice*, 2006). Las definiciones del libro dejan casos abiertos (qué es un accesor, si cuentan constructores, lambdas, herencia, constantes, casos sin denominador). Para que el laboratorio sea reproducible, cada métrica se fija acá exactamente como la calcula `metrics.MetricsCalculator`.
- **Ámbito común**:
  - Se mide el **tipo principal** de un archivo del dominio (clase, interfaz, enum o record), y se le atribuye **todo** el código del archivo (D-049, revisión de la Fase 3): los cuerpos de las lambdas y de las clases anónimas y locales son código de la operación que los contiene; los métodos de los tipos anidados y de los cuerpos de constantes de enum se listan con prefijo (`Interna.metodo/0`).
  - **Operaciones** = métodos y constructores declarados en el tipo (incluye constructores compactos de record). Los bloques de inicialización suman a WMC y ATFD como un constructor; los inicializadores de campo suman solo sus decisiones (D-049).
  - **Atributo** = campo **de instancia** (no estático) o componente de record. Los campos estáticos (constantes) **no son datos** para ninguna métrica.
  - **Clases relacionadas** con la clase medida C = C y todos sus ancestros (`getAllAncestors()` resuelto). Sus atributos son **locales**; los de cualquier otra clase son **ajenos**.
  - **Accesor** (por la forma, no por el nombre; `Accessor`): método de instancia con cuerpo de **una sola sentencia** que es (a) *getter*: sin parámetros, no `void`, `return f;` o `return this.f;`; o (b) *setter*: un parámetro `p`, `void`, `f = p;` (con `f` distinto de `p`) o `this.f = p;`; donde `f` es un atributo de la clase que declara el método. `darTotal()` que devuelve un campo es un getter.
  - **Acceso a un atributo** dentro del cuerpo de una operación: (1) un `NameExpr` o `FieldAccessExpr` que el symbol solver resuelve a un atributo, **con cualquier receptor** (`f`, `this.f`, `otro.f` con `otro` de la misma clase cuentan igual); un nombre simple tapado por una variable local o un parámetro no es acceso; (2) una invocación (llamada o referencia a método, `x.total()` o `Carrito::total`) que resuelve a un **accesor declarado en el dominio** (con fuente en la foto): accede al atributo de ese accesor; (3) una invocación que resuelve a un **accesor implícito de un record de la foto** (método sin AST, sin parámetros, con el nombre de un componente: `r.x()`, `Reg::x`): accede a ese componente; (4) un **patrón de record** (`o instanceof Reg(int x, var y)`, `case Reg(int a, int b) ->`): accede a cada componente que deconstruye, por posición. Del JDK solo cuentan los accesos directos a campos de instancia; sus métodos no son accesores (no hay fuente) y sus records no se deconstruyen como datos.
  - **No son accesos ni se resuelven**: las referencias a constructores (`Dato::new`, `ArrayList::new`, `int[]::new`); una llamada cuyo receptor es una clase anónima (`new Object() { int f() {...} }.f()`); el `clone()` de un arreglo y el `length` de un arreglo, también calculado (`xs.clone().length`).
  - **Variables de patrón** (corregido en la Fase 3: la versión anterior afirmaba que el solver resolvía todas las de `instanceof`): las llamadas sobre una variable de patrón las resuelve el solver, pero los accesos a campos no siempre (fuera de un `if (... && ...)`: ternario, `while`, `if (!(o instanceof Dato d)) return 0; return d.c;`, y en un `switch`). Todo acceso a campo sobre una variable de patrón, de `instanceof` o de `switch`, también en cadena (`case Dato d -> d.otro.a`), se resuelve buscando el campo en el tipo declarado en el patrón más cercano con ese nombre dentro del miembro (`PatternVariable`). `var` dentro de un patrón de record y el índice después de `clone()` de un arreglo (`xs.clone()[0]`) se resuelven. Un **patrón de record cuenta cada componente que deconstruye aunque la variable ligada no se use** (`case Reg(int x, var _)` suma `Reg.y`).
  - **Falla cerrado**: si una expresión que hay que clasificar no resuelve, la medición lanza `metrics.UnresolvedSymbolException` (clase, línea, expresión) y quien mide la convierte: una consulta (`smells`) rechaza con `UNRESOLVED_TYPE` (D-002); en una escritura, ver D-042. Excepción explícita: una cadena de nombres que no resuelve como valor y es receptor de otra expresión (`java.math` en `java.math.BigInteger.ONE`) se toma como nombre de paquete o tipo.
  - **Límites reales del symbol solver (JavaParser 3.28)**, Java válido que falla cerrado: la inferencia de tipos de los parámetros de una lambda que depende de otra inferencia genérica no se completa. Casos fijados en `MetricasEnCasosLimiteTest.laInferenciaQueElSolverNoCompletaFallaCerrado`: `Stream.of(r).reduce(identidad, (a, b) -> ... a.x() ...)`, `Comparator.comparing(Reg::x).thenComparing(Reg::y)` dentro de `sorted(...)`, y `map(r -> Map.entry(...)).filter(e -> e.getValue().y() > 0)`. Una escritura que introduce uno de estos casos y compila responde `UNRESOLVED_TYPE/ANALYZER_LIMIT` (D-042); una consulta, `UNRESOLVED_TYPE`.
  - **Sin denominador** (proporción 0/0) la métrica **no aplica** y se informa como `null`.
- **Métricas de clase**:
  - **WMC** (Weighted Method Count) = suma de la complejidad ciclomática de las operaciones con cuerpo (métodos de cualquier visibilidad, incluidos los privados y los estáticos, y constructores). Complejidad ciclomática de un cuerpo = 1 + 1 por cada `if`, `for`, for-each, `while`, `do`, `catch`, ternario `?:`, operador `&&`, operador `||`, etiqueta de `case` (cada etiqueta; `default` no cuenta), guarda `when` de un `case`, y **1 por cada lambda**. Los métodos sin cuerpo (abstractos, de interfaz) aportan 0. Entero ≥ 0.
  - **TCC** (Tight Class Cohesion, Bieman y Kang) = pares de métodos **visibles** conectados / pares posibles. Visibles = métodos no privados, no estáticos, con cuerpo (sin constructores). Dos métodos están conectados si comparten al menos un atributo **declarado en C**. Los atributos de un método son los que accede directamente más los de los métodos de C que invoca, **transitivamente** (también a través de métodos privados). Con n visibles, pares = n(n−1)/2; con n < 2, `null`. En [0, 1].
  - **WOC** (Weight Of a Class) = métodos públicos funcionales / miembros públicos. Miembros públicos = métodos públicos (estáticos o no, sin constructores) + variables de campos públicos que no son constantes (`static final`) + **accesores implícitos de un record** (un componente sin método explícito sin parámetros con su nombre; son públicos y no funcionales). Funcional = método público que no es accesor (un método abstracto es funcional). En una interfaz, los métodos no privados son públicos y los campos son constantes. Sin miembros públicos, `null`. En [0, 1]. Ejemplo: `record Reg(int x, int y) {}` tiene WOC 0/2 = 0; `record Par(int x, int y) { public int x() { return x; } public int suma() {...} }`, 1/3.
  - **ATFD** (Access To Foreign Data) de la clase = cantidad de atributos ajenos **distintos** (clase dueña, atributo) accedidos por todas sus operaciones (métodos y constructores). Entero ≥ 0.
- **Métricas de método** (cada método declarado; los constructores entran en WMC y ATFD de la clase pero no se listan):
  - **cyclo** = complejidad ciclomática del método (0 sin cuerpo).
  - **ATFD** = atributos ajenos distintos que accede el método (directos o por accesores).
  - **LAA** (Locality of Attribute Accesses) = locales / (locales + ajenos), donde locales = atributos distintos de clases relacionadas que accede (directos o por accesores de clases relacionadas). Sin accesos, `null`. En [0, 1].
  - **FDP** (Foreign Data Providers) = clases distintas dueñas de los atributos de su ATFD.
  - `foreignData` = la lista ordenada de los atributos ajenos (`{class, attribute}`): la evidencia "qué datos de qué clase".
  - `member` = `selector/aridad`; si otra sobrecarga del mismo tipo tiene la misma aridad, se agregan los tipos de los parámetros como se escriben: `medir/1(int)`, `medir/1(String)` (varargs con `...`).
- **Alternativas descartadas**: accesores por nombre (`get*`/`set*`: la evasión `obtenerTotal`/`darTotal` pasaría); contar constantes estáticas como datos (inflaría ATFD con `BigDecimal.ZERO`); devolver 0 o 1 cuando no hay denominador (inventa cohesión o falta de ella; con `null` la regla decide); contar los inicializadores de campos en WMC (no son una operación que se pueda mover).
- **Consecuencias**: lo fija `MetricsCalculatorTest` sobre el dominio `src/test/resources/dominios/metricas`, donde cada clase documenta en su Javadoc los valores calculados a mano (cada métrica en 0, intermedio y máximo o "no aplica"). Los umbrales de §5.6 (`ATFD > 2`, `LAA < 1/3`, `FDP <= 2`, `WMC >= 47`, `TCC < 1/3`, `WOC < 1/3`) se aplican sobre estos valores en la Fase 4 y tienen que tratar `null` como "no aplica". **Determinísticas** dado el symbol solver; **heurísticas** como señal de diseño. Casos no resueltos (evasiones de métricas abiertas, catalogadas en `EVASIONS.md` E-026 a E-047 con la fase que debería cerrarlas):
  - **accesores que no tienen la forma** (E-026 a E-033): `return (f);`, getter con un parámetro ignorado, `int r = f; return r;`, envoltorios (`f + 0`, `"" + f`, `Objects.requireNonNull(f)`, `Optional.of(f)`, `f.get(0)`, `List.copyOf(f)`, `f.clone()`), setter fluido (`this.a = v; return this;`), `this.a = (v)`, `f = requireNonNull(p)`, `+=`, setter de dos parámetros, getter de un campo heredado y getter delegado (`return detalle.total();`). No cuentan como datos ajenos para quien los llama y cuentan como funcionales en WOC;
  - **caminos que ATFD no ve** (E-034 a E-039): la llamada a través de un rol (con el parámetro tipado como interfaz, ATFD 0; con la implementación, 3), los datos empaquetados en un portador para leerlos afuera, el reenvío estático (`Dato.deEstatico(d)`), los campos estáticos mutables, el código de clases anónimas, locales o anidadas (no se mide en ninguna clase) y las lambdas en inicializadores de campo o bloques de inicialización;
  - **umbrales** (E-040 a E-047): partir la envidia en varios métodos (ATFD por método no es transitivo), rellenar LAA con `int x = propio;`, inflar FDP con un tercer proveedor, herencia como blanqueo, TCC cosmético con un campo tocado por todos, accesores sin `public` fuera de WOC, WOC inflado con métodos triviales, y WMC rebajado con `&`/`|` en lugar de `&&`/`||` o con `filter(this::ok)` / `Optional.map().orElse()` en lugar de `if`.
  Prioritarias: E-034 (roles), E-040 (partir la envidia), E-038 y E-039 (código fuera de las operaciones medidas).
- **Revisión (revisión de la Fase 2)**: se agregaron los accesores implícitos de records (como datos y en WOC), los patrones de record, las referencias a constructores, las variables de patrón de `switch`, el `length` de un arreglo calculado, los receptores anónimos, `member` con sobrecargas y la excepción `UnresolvedSymbolException`. Lo fija `MetricasEnCasosLimiteTest` (16 casos).
- **Revisión (Fase 3)**: el código de clases anónimas, locales y anidadas, de bloques de inicialización y de inicializadores de campo pasa a medirse (D-049; E-038 y E-039 bloqueadas); variables de patrón generalizadas (párrafo de arriba); los helpers estáticos de `MetricsCalculator` pasan a objetos (`ClassCode`, `CodeTotals`, `MemberName`, `TightClassCohesion`, `WeightOfClass`), `DataAccesses` es un visitor, `ForeignDataAccess` agrega su proveedor a un conjunto (`addProviderTo`) en lugar de exponerlo, y toda resolución del solver pasa por `MeasuredClass.resolved` (una excepción del solver ya no es `INTERNAL_ERROR`). La complejidad ciclomática suma 1 por cada método o constructor de una clase anónima o local, como una lambda. Lo fija `MetricasEnCasosLimiteTest`; el WMC del fixture `Complejidad` pasa de 23 a 25.

## D-037 — Fotos y commits coordinados; un solo `serve` por workspace

- **Fecha**: 2026-12-12 (Fase 2; tareas de arrastre de la Fase 1)
- **Contexto**: D-007 decía que las consultas leen fotos inmutables sin lock, pero una foto se arma leyendo el disco y podía leerlo a mitad de un commit (un archivo nuevo y otro viejo). Además, un segundo `serve` sobre el mismo workspace podía barrer los temporales y respaldos de un commit en curso del primero (D-033).
- **Decisión**:
  - `Workspace` tiene un `ReentrantReadWriteLock` (justo): `snapshot()` toma la **lectura** mientras lee los fuentes (el parseo y la resolución ocurren después, sin lock) y `commit` toma la **escritura** durante toda la escritura atómica, incluida la línea de bitácora. Varias fotos se toman a la vez; ninguna ve un commit a medias.
  - `Workspace.at` toma un **`FileLock` exclusivo** del sistema operativo sobre `.oop-protocol/serve.lock` (lo crea si falta) **antes** del barrido de D-033. Si está tomado por otro proceso (`tryLock` nulo) o por este mismo proceso (`OverlappingFileLockException`), falla con `WorkspaceInUseException` sin barrer nada; `serve` lo informa en stderr y sale con código **1**. `Workspace` es `AutoCloseable`: `close()` libera el candado y `serve` lo cierra al terminar.
- **Alternativas descartadas**: copiar el dominio a memoria en cada commit para que las fotos no toquen disco (más memoria y la misma carrera al leer); un archivo de PID en lugar del candado del sistema (queda huérfano si el proceso muere; el `FileLock` se libera solo).
- **Consecuencias**: D-007 sigue valiendo para la parte en memoria (una foto es inmutable); solo la lectura del disco espera a un commit. Lo fijan `WorkspaceTest.unaFotoEsperaAQueTermineElCommitEnCurso`, `dosFotosSeTomanALaVez`, `unSegundoWorkspaceSobreLaMismaRaizFallaSinBarrerNada`, `alCerrarseLiberaElWorkspaceParaOtroServe`, y `MainTest.serveFallaAlArrancarSiOtroServeAtiendeElMismoWorkspace`, `alTerminarServeLiberaElWorkspace` y `unServeEnOtroProcesoBloqueaElWorkspace` (un `serve` real en otro proceso JVM). Abrir el workspace crea `.oop-protocol/` y `serve.lock` aunque no haya escrituras.
- **Revisión (revisión de la Fase 2)**: `close()` es idempotente (`WorkspaceTest.cerrarDosVecesNoFalla`). Si `.oop-protocol` es un enlace simbólico, `Workspace.at` falla con `IllegalArgumentException` antes de tomar el candado, sin crear nada fuera del proyecto (`abrirFallaSiElDirectorioDelProtocoloEsUnEnlaceSimbolico`; mismo criterio que D-032 para el dominio).

## D-038 — Forma de `describeModel`

- **Fecha**: 2026-12-12 (Fase 2)
- **Contexto**: `mcp2.md` da los campos de cada clase (`class`, `name`, `package`, `kind`, `responsibility`, `extends`, `implements`, `collaborators`, `messages[{selector, arity, params, returns, static}]`) y un ejemplo abreviado, sin decir qué es un colaborador ni un mensaje, ni la forma de `extends`.
- **Decisión** (`ConceptReader` arma una `ConceptView` por archivo del dominio, en orden de ruta):
  - `class` = nombre calificado; `package` = paquete declarado en el archivo; `name` = nombre simple.
  - `kind` = `CLASS`, `INTERFACE`, y además `ENUM` y `RECORD` (los ejemplos solo muestran los dos primeros).
  - `stereotype` (**campo agregado**; el plan pide `Stereotype.java` y D-005 dice que el estereotipo se deriva de la estructura): `ROLE` si es interfaz; `VALUE_OBJECT` si es record, enum, o clase con al menos un campo de instancia, todos `final`, que declara `equals(Object)`; `CONCEPT` en otro caso. `PORT` llega con `roles.approvedPorts` (Fase 9).
  - `responsibility` = primera oración de la descripción del Javadoc de la clase (D-005): espacios colapsados; la oración termina en un punto seguido de espacio o del final (`1.5` no corta). Sin Javadoc, `""`.
  - `extends` e `implements` = **listas** de tipos tal como se escriben (una clase tiene 0 o 1 en `extends`; una interfaz, varios).
  - `collaborators` = campos de instancia (y componentes de record), `{name, type}` con el tipo como se escribe (`List<Libro>`). Las constantes estáticas no son colaboradores.
  - `messages` = métodos **públicos** (en una interfaz, los no privados) en orden de declaración; `params` y `returns` con los tipos como se escriben (`void` si no devuelve; `T...` para varargs). Los constructores y los métodos privados no son mensajes. En un **record**, primero van sus accesores implícitos (un componente sin método explícito sin parámetros con su nombre), en orden de componentes, con `arity` 0 y `returns` el tipo del componente: son mensajes reales que otros objetos le pueden mandar. Un accesor explícito aparece una sola vez, en su lugar de declaración (`DescribeModelTest.unRecordPublicaSusAccesoresImplicitosComoMensajesSinRepetirLosExplicitos`).
  - `package` (argumento) = nombre calificado del paquete de dominio o de un subpaquete; filtra por igualdad exacta. Fuera del dominio o mal formado: `INVALID_INPUT`. Un subpaquete sin clases devuelve `classes: []`.
- **Consecuencias**: lo fijan `DomainSnapshotTest.describeCadaTipoDelDominioComoUnaVistaDeLectura`, `DescribeModelTest` y `ContratoConMcp2Test`.

## D-039 — Las consultas validan sus argumentos y no escriben nada

- **Fecha**: 2026-12-12 (Fase 2; pendiente de la Fase 1)
- **Decisión**: las consultas extienden `operation.QueryOperation<I>` (Template Method): valida el pedido con su `ParameterSpec` (D-028), lo parsea con el `SnippetParser` (nombres de clase simples D-024, paquetes con `SnippetParser.packageName`, sin escapes Unicode D-030) y responde `ok` con los campos que calcula sobre una foto. Un argumento inválido, o una clase que no está en el paquete de dominio (inexistente o de otro paquete del proyecto), responde `rejected` con `INVALID_INPUT` y la evidencia nombra el argumento. Las consultas no escriben ni agregan líneas a la bitácora, **tampoco cuando rechazan** (una consulta rechazada no es una escritura).
- **Consecuencias**: `readSource` devuelve el texto del archivo tal como está en la foto (el que se leyó del disco, sin reimprimir). Lo fijan `DescribeModelTest`, `ReadSourceTest`, `SmellsTest` (cada uno con un test de que el árbol completo, `.oop-protocol/` incluido, queda igual) y los escenarios `escenarios/consultas/*`.

## D-040 — `fsync` de los directorios tocados y de la bitácora nueva

- **Fecha**: 2026-12-12 (Fase 2; tarea de arrastre de la Fase 1)
- **Contexto**: un renombre o un archivo nuevo es una entrada de directorio; sin `fsync` del directorio, un corte de energía puede perderlo aunque el contenido del archivo esté en disco.
- **Decisión**: `AtomicWriter`, después de los renombres y **antes** del paso final (la línea de bitácora), hace `fsync` de cada directorio que tocó y del padre de cada directorio que creó; al deshacer, lo intenta otra vez sobre los que siguen existiendo (si falla, la falla original manda). `OperationJournal` hace `fsync` del directorio de la bitácora cuando la línea creó el archivo, y del padre si además creó el directorio. Un directorio se fuerza abriéndolo como `FileChannel` de lectura; donde el sistema no lo permite (`AccessDeniedException`, Windows) se sigue. El `fsync` es inyectable (`DirectorySync`) para probarlo. **Revisión**: `DirectorySync` y su implementación (`DirectorySync.FORCE`) viven en el paquete `durability`, sin dependencias, y los comparten `AtomicWriter` y `OperationJournal` (antes estaban duplicados). `audit` puede importar `durability` además de `outcome`.
- **Consecuencias**: lo fijan `AtomicWriterTest.losDirectoriosTocadosSeSincronizanAntesDelPasoFinal`, `siLaEscrituraSeDeshaceTambienSeSincronizanLosDirectorios` y `OperationJournalTest.alCrearLaBitacoraSincronizaSuDirectorioYElQueLoContiene`. Los límites que quedan están en D-026.

## D-041 — `smells`: detectores enchufables y métricas como evidencia

- **Fecha**: 2026-12-12 (Fase 2)
- **Contexto**: `smells` lista hallazgos de reglas que todavía no existen (Fase 3) y las reglas basadas en métricas son de la Fase 4. El plan pide que con el conjunto de reglas vacío devuelva `smells: []` y que con una regla de prueba devuelva `smell`, `subcode`, `member`, `evidence`, `reason`, `suggestion{refactoring, target, hint}`.
- **Decisión**:
  - `operation.query.SmellDetector` (`List<Smell> detectIn(ClassName, DomainSnapshot)`) es el punto de conexión; `Smells` recibe una lista de detectores y junta sus hallazgos en orden. El catálogo estándar de la Fase 2 no tiene detectores. Desde la Fase 3, el `RuleSet` se presenta como un detector (un adaptador en `operation`, porque `rules` no conoce `operation`).
  - `operation.query.Smell` es inmutable, con la misma construcción que `Rejection` (`Smell.of(RuleId, reason).withSubcode(...).inMember(...).withEvidence(...).suggesting(refactoring, target, hint)`). `evidence` es una **lista** de objetos (como en `rejected`); `member` es `selector/aridad` o `""` si es la clase entera.
  - La respuesta agrega **`metrics`** (campo nuevo respecto de `mcp2.md`): las métricas de la clase (`tcc`, `woc`, `wmc`, `atfd`) y `methods[]` con `member`, `cyclo`, `atfd`, `laa`, `fdp` y `foreignData` (D-036). Es lo que las métricas pueden decir sin reglas, y es la evidencia que usarán las reglas de diseño. No se inventan hallazgos con umbrales antes de la Fase 4.
  - Una clase que no está en el dominio rechaza con `INVALID_INPUT` antes de llamar a los detectores. Si la medición no resuelve un símbolo, `UNRESOLVED_TYPE` (`SmellsTest.unaClaseQueNoSePuedeMedirSeRechazaConUnresolvedType`).
- **Consecuencias**: lo fijan `SmellsTest` y `ContratoConMcp2Test`.

## D-042 — Métricas antes/después en `applied` y en la bitácora

- **Fecha**: 2026-12-12 (Fase 2)
- **Contexto**: §5.4 del plan: `applied` trae `metrics.before` / `metrics.after` por clase calificada con `tcc`, `woc`, `wmc`, `atfd`; hasta la Fase 2 iban vacíos. §5.2: la entrada de bitácora lleva métricas.
- **Decisión**: `RuleStage` (etapa `rules`, antes de compilar) calcula con `MetricsCalculator` las métricas de cada clase que toca el `ChangeSet` en la foto de partida (`before`) y en la resultante (`after`) mediante `DomainSnapshot.inspectEach`. Una clase nueva solo aparece en `after`; una borrada, solo en `before`. La línea de bitácora de una escritura aplicada incluye `metrics` con la misma forma; las rechazadas no. Cuando un símbolo no resuelve (revisión de la Fase 2, decisión del conductor):
  - (a) **`before` nunca rechaza**: medir la foto de partida no puede impedir la escritura que arregla esa clase. Una clase que no se puede medir va con `tcc`, `woc`, `wmc` y `atfd` en `null` y un campo `unmeasurable` con la expresión y la línea.
  - (b) **si `after` no resuelve**, el veredicto espera a javac (etapa `compile`, sobre la misma foto resultante): si javac da errores, la respuesta es `COMPILE_FAILED` con sus diagnósticos (el error es del agente); si javac compila, la respuesta sigue siendo `UNRESOLVED_TYPE` (falla cerrado), con subcódigo `ANALYZER_LIMIT`, un `reason` que dice que el código compila y que es un límite del analizador, y un `required` que sugiere escribirlo de otra forma o pedir revisión con `escalate`.
- **Alternativas descartadas**: rechazar con `UNRESOLVED_TYPE` apenas falla la medición (versión inicial de esta decisión: un dominio con una construcción que el solver no entiende bloqueaba toda escritura sobre esa clase, también la que la arreglaba, y un error de tipeo del agente se informaba como `UNRESOLVED_TYPE` en lugar de con los diagnósticos de javac); aplicar la escritura sin métricas cuando javac compila (abriría un camino para esquivar las reglas de la Fase 3 con construcciones que el solver no resuelve).
- **Consecuencias**: lo fijan `WritePipelineTest.unaClaseNuevaSoloTieneMetricasDespues`, `editarUnaClaseInformaSusMetricasAntesYDespues`, `unaClaseQueNoSePuedeMedirAntesNoImpideLaEscrituraQueLaArregla`, `siLaFotoResultanteNoResuelveYNoCompilaEsCompileFailed`, `siLaFotoResultanteCompilaPeroElAnalizadorNoResuelveEsUnLimiteDelAnalizador`, `AppliedTest` y `OperationJournalTest.unaEscrituraAplicadaRegistraLasMetricasAntesYDespues`. Medir agrega a la etapa `rules` el costo del symbol solver sobre las clases tocadas. Las reglas de la Fase 3, que corren en la misma etapa, tienen que seguir el mismo criterio (anotado como tarea de arrastre en el plan).

## D-043 — Sin getters disfrazados en los descriptores de operaciones

- **Fecha**: 2026-12-12 (Fase 2; tarea de arrastre de la Fase 1)
- **Contexto**: `describeOn((name, description, parameters) -> name)` se repetía en `OperationCatalog`, `ToolAdapter`, `PipelinedOperation` y `OperationContext`: un getter con otro nombre (§5.3).
- **Decisión**: cada uso pasa a pedirle a la operación lo que necesita, o a usar la descripción completa para construir algo:
  - `Operation.sharesNameWith(Operation)` (método por defecto) responde si dos operaciones chocan; `OperationCatalog` lo usa para rechazar duplicados.
  - `WriteOperation.answersTo(OperationId)`; `PipelinedOperation.answersTo` delega en ella.
  - `ToolAdapter` arma la especificación MCP completa (herramienta y manejador, que conoce el nombre para un `INTERNAL_ERROR`) dentro del descriptor.
  - `WritePipeline` construye el `OperationContext` dentro del descriptor de la escritura, con su nombre (para el `op` de cada resultado) y sus parámetros (para validar).
- **Consecuencias**: `DependenciasEntrePaquetesTest.ningunDescriptorEsUnGetterDisfrazado` falla si en el código del servidor un `describeOn` recibe una lambda que solo devuelve uno de sus parámetros.

## D-044 — Escenarios con estado final esperado y consultas que no tocan la bitácora

- **Fecha**: 2026-12-12 (Fase 2; tarea de arrastre de la Fase 1)
- **Decisión**: un escenario (§8.4) puede tener `esperado/` con los fuentes del paquete de dominio tal como deben quedar al final; `ScenarioRunner` compara byte a byte y nombra los archivos distintos, faltantes o sobrantes. Además, todo paso que responde `ok` no puede cambiar `.oop-protocol/audit.jsonl`. `ScenarioRunner.testsDelGrupo(recurso)` arma un test dinámico por escenario de un grupo.
- **Consecuencias**: `escenarios/nucleo/crear-clase-y-rechazos` y `escenarios/consultas/leer-filtrar-y-rechazar` tienen `esperado/`. Lo fija `ScenarioRunnerTest`.

## D-045 — Nombres simples únicos en el dominio

- **Fecha**: 2026-12-12 (Fase 3; tarea de arrastre de la Fase 2)
- **Contexto**: el protocolo nombra las clases por nombre simple (D-024) y `DomainSnapshot` las indexaba por nombre simple: dos clases con el mismo nombre en subpaquetes distintos se pisaban en `readSource`, `smells`, `inspect` y `edit`.
- **Decisión**:
  - El índice de la foto pasa a ser nombre simple → **lista** de tipos; nada se pisa. Pedir por nombre simple uno que está en más de un subpaquete rechaza con `INVALID_INPUT/AMBIGUOUS_CLASS_NAME` y la evidencia nombra la clase y los candidatos calificados.
  - La regla de modelo `NAMING/DUPLICATE_SIMPLE_NAME` (`UniqueSimpleNames`) señala cada tipo cuyo nombre simple está repetido. Como toda regla de modelo, en una escritura solo cuenta para las clases afectadas (D-047): bloquea la escritura que crea o toca un duplicado, y no bloquea escrituras ajenas en un dominio que ya los tiene.
- **Alternativas descartadas**: rechazar el dominio entero al abrirlo (un proyecto existente con duplicados no podría ni consultarse); pedir nombres calificados en todos los argumentos (contradice D-024 y `mcp2.md`); indexar por nombre calificado y elegir uno al azar.
- **Consecuencias**: lo fijan `DomainSnapshotTest.unNombreSimpleRepetidoEnDosSubpaquetesEsAmbiguoYNoSePisa`, `UniqueSimpleNamesTest` y `WritePipelineTest`.

## D-046 — Sin commits, sin Maven, sin tests del usuario (original)

- **Fecha**: anterior a este registro (contenido conocido por `mcp2.md`, punto 8).
- **Decisión**: el servidor no hace commits, no usa Maven sobre el proyecto gobernado y no corre los tests del usuario. Valida, compila en memoria y escribe.
- **Consecuencias**: los tests y commits los hacen el usuario, el IDE o el CI. La verificación fuera del servidor (comando `check`) queda para una etapa futura.

## D-047 — Motor de reglas

- **Fecha**: 2026-12-12 (Fase 3)
- **Contexto**: §5.1 y §6.2 del plan: el motor corre en la etapa `rules`, después de transformar y antes de compilar; D-002 pide fallar cerrado y D-042 fijó cómo hacerlo con las métricas.
- **Decisión**:
  - **Forma** (`rules`): `Rule` con su ficha (`RuleDescription`: id, descripción, ámbito `method`/`class`/`model`, severidad `error`/`warning`/`human_review`, tipo `deterministic`/`heuristic` y evasión más barata). Tres familias: `ClassRule` (`check(InspectedType)`), `BodyRule` (`check(CodeBody)`, sobre cada pieza de código del tipo: métodos, constructores, bloques e inicializadores de campo, también de tipos anidados y constantes de enum) y `ModelRule` (`check(List<InspectedType>)`). `RuleSet` las evalúa y junta un `RuleVerdict`; `Profile.DOMAIN.rulesWith(RuleSettings)` arma el conjunto del dominio. `Violation` es inmutable y se convierte en `Rejection` (con severidad) o, por un `ViolationDescriber`, en un hallazgo de `smells`. La evidencia es un mapa por violación (no hay clase `Evidence`).
  - **Qué se evalúa en una escritura**: solo la **foto resultante**, y en ella las clases **afectadas** (`DomainSnapshot.inspectAffected`: las que toca el `ChangeSet` y las que mencionan por nombre simple a una tocada), más las reglas de modelo filtradas a hallazgos sobre esas clases. La foto de partida no se evalúa: nunca rechaza (D-042 a). Desde la revisión de la Fase 3, si la escritura cambia el contrato de una clase tocada, se evalúan además las demás clases y cuenta lo que la escritura introduce (D-051).
  - **Símbolo sin resolver** (D-042 b aplicado a las reglas): `RuleSet` captura la `UnresolvedSymbolException` de cada regla, sigue con las demás y el veredicto la registra. Si hay violaciones bloqueantes resueltas, rechaza antes de compilar; si además quedó algo sin resolver, espera a javac: no compila → `COMPILE_FAILED`; compila → rechazo con todas las violaciones más `UNRESOLVED_TYPE/ANALYZER_LIMIT`. En `smells`, `UNRESOLVED_TYPE` con `required` neutro (`asQueryRejection`).
  - **Guarda en `commit()`**: `OperationContext` se niega a escribir si el veredicto tiene algo sin resolver, aunque no haya `CompilationStage`; el fallar cerrado no depende del orden de las etapas.
  - **Severidad y principal**: `Rejection` lleva `severity` (por defecto `error`); `violations[]` trae todas las violaciones, también las no bloqueantes, y la principal es la primera de severidad `error`. Solo las de severidad `error` bloquean.
  - **Dependencias**: `rules` importa solo `model`, `metrics` (`Accessor`, `UnresolvedSymbolException`), `config` (`RuleSettings`), `outcome` y `parser` (`DeclaredStereotype`, que se movió de `workspace.ConceptReader` a `parser` para que reglas y vistas usen la misma definición de estereotipo, D-038). No importa `operation`: el adaptador a `smells` es `operation.query.RuleSetDetector`. `workspace` no conoce `rules`: la foto entrega el AST por `TypeInspector` y `ModelInspector`. `WritePipeline` exige un `RuleSet` (no hay constructor sin reglas); `serve` usa `Profile.DOMAIN` con la config protegida.
- **Alternativas descartadas**: evaluar también la foto de partida y rechazar solo lo nuevo (más costo y una clase que ya viola quedaría congelada en lugar de exigir que la escritura que la toca la deje bien); evaluar el dominio entero en cada escritura (costo, y una violación ajena bloquearía todo); que una excepción de una regla aborte el veredicto (perdería las demás violaciones).
- **Consecuencias**: tocar una clase que ya viola obliga a arreglarla en la misma escritura (o a escalar). Lo fijan `RuleSetTest`, `WritePipelineTest` (sección Fase 3), `RuleSetDetectorTest`, `ProfileTest`, `DependenciasEntrePaquetesTest.rulesSoloImportaModelMetricsConfigOutcomeYParserDelServidor` y los escenarios `escenarios/reglas/<REGLA>/{rechaza,acepta}-*` (con la operación de prueba `agregarMiembroDePrueba`).

## D-048 — Sección `rules` de la config protegida

- **Fecha**: 2026-12-12 (Fase 3)
- **Decisión**: los léxicos, umbrales y listas de las reglas viven en la sección `rules` de `.oop-protocol/config.json` (`config.RuleSettings`); cada campo es opcional y, si falta, vale el valor por defecto. Un campo de tipo incorrecto hace fallar el arranque con un mensaje que nombra `rules.<sección>.<campo>`. Claves y valores por defecto (español e inglés, D-010):
  - `rules.naming.forbiddenSuffixes`: Service, Manager, Helper, Util, Utils, Handler, Processor, Controller, Data, Info, DTO, Dto, Impl, Svc, Mgr, Repository, Facade, Bean, Entity, BO, TO, Wrapper, Logic, Gestor, Manejador, Procesador, Controlador, Ayudante, Utilitario, Gerenciador;
  - `rules.naming.forbiddenPrefixes`: Servicio, Gestor, Manejador, Procesador, Controlador, Ayudante, Utilidad, Utilidades, Datos, Info, Informacion (desde la revisión de la Fase 3 las dos listas forman un solo léxico simétrico, D-055);
  - `rules.naming.responsibilityConnectors`: "y además", "y también", "e incluso", "además", "también", "asimismo", "así como", "y", "e", "and also", "as well as", "also", "in addition", "and"; `rules.naming.responsibilityVerbs`: los verbos de responsabilidad conjugados que, después de un conector de una palabra, delatan una segunda responsabilidad (conoce, registra, calcula, valida, cobra, envía, notifica, guarda, imprime... knows, registers, computes, validates, sends, saves...); `rules.naming.maxResponsibilityWords`: 25;
  - `rules.naming.suffixOnlyWords`: Servicio, Service, Datos, Data, Info, Informacion, Utilidad, Utilidades (palabras del léxico que solo cuentan como sufijo de un nombre compuesto, D-055); `rules.naming.knownWords`: Útiles (palabras a las que no se les quita el plural); `rules.naming.approvedNames`: vacía (nombres aprobados por un humano como excepción, como `AccountManager`);
  - `rules.naming.genericWords`: las palabras que no dicen nada de una responsabilidad ("hace", "su", "trabajo", "lógica", "negocio", "maneja", "gestiona", artículos y preposiciones, y sus equivalentes en inglés);
  - `rules.reservedSelectors.prefixes`: get, set, is, obtener, establecer; `rules.reservedSelectors.names`: equals, hashCode, toString;
  - `rules.primitiveCollaborators.types`: `String`, `Object`, `CharSequence`, `Number`, `Comparable`, los wrappers, `StringBuilder`, `StringBuffer`, `Serializable`, `BigDecimal`, `BigInteger`, `UUID`, `java.util.concurrent.atomic.*`, `Properties`, `Date`, `Calendar`, `BitSet`, `Dictionary`, `URI`, `URL`, `File`, `Path`, `java.sql.*`, `java.util.regex.*`, `StringJoiner`, `OptionalInt`/`Long`/`Double`, `IntSupplier`/`LongSupplier`/`DoubleSupplier`/`BooleanSupplier`, `Locale`, `Currency`, `Enum`, `Class`, `IntStream`/`LongStream`/`DoubleStream`, `TimeZone`, `DecimalFormat`, `NumberFormat`, `ThreadLocal`, `ExecutorService`, `CharBuffer`, `ByteBuffer`, `Void` (nombres calificados; ampliada en la revisión de la Fase 3 por E-061). Un comodín sin cota (`List<?>`) cuenta como `Object`. Los tipos de `java.time` (`Instant`, `Year`, `Duration`...) quedan permitidos: son value objects del JDK;
  - `rules.lawOfDemeter.fluentTypes`: `String`, wrappers, `BigDecimal`, `BigInteger`, `Optional*`, `java.util.stream.*`, `Collection`, `Map`, `Map.Entry`, `Iterator`, `Comparator`, `java.time.*`, `StringBuilder`, `StringBuffer`, `java.util.regex.*`;
  - `rules.bodySubset.staticCallWhitelist`: `Math`, `StrictMath`, wrappers, `String`, `BigDecimal`, `BigInteger`, `List`, `Set`, `Map`, `Map.Entry`, `Optional`, `Objects`, `Comparator`, `Collections`, `Arrays`, `java.util.stream.*`, `java.time.*`, `java.util.regex.*`, `EnumSet`.
  Un nombre que termina en `.*` abarca el paquete y sus subpaquetes. Las categorías prohibidas de `BODY_SUBSET` (entorno, concurrencia, reflexión) son parte de la definición de la regla, no de la config.
- **Consecuencias**: lo fijan `ProtectedConfigTest` y los tests de cada regla con `RuleSettings.defaults()`. La config protegida solo la edita un humano (§5.5); el agente no puede ablandar un léxico.

## D-049 — Atribución del código fuera de las operaciones (E-038, E-039)

- **Fecha**: 2026-12-12 (Fase 3; tarea de arrastre de la Fase 2)
- **Contexto**: las métricas medían solo métodos y constructores del tipo principal; el código de clases anónimas, locales y anidadas, de bloques de inicialización y de lambdas en inicializadores de campo no se medía en ninguna clase (E-038, E-039): un camino para esconder envidia o complejidad.
- **Decisión**: todo el código de un archivo se atribuye a su **tipo principal**:
  - el cuerpo de una clase anónima o local es código de la operación que lo contiene (suma a su cyclo, +1 por cada método o constructor declarado adentro, y a su ATFD); sus campos son datos locales de esa clase, no ajenos;
  - los métodos de un tipo anidado (y de los cuerpos de constantes de enum) se listan en `methods[]` con prefijo (`Interna.envidia/2`) y suman a WMC y ATFD; no entran en TCC ni WOC del tipo principal; sus constructores, bloques e inicializadores suman como los del principal;
  - un bloque de inicialización (de instancia o estático) suma como un constructor (1 + decisiones);
  - un inicializador de campo suma solo sus decisiones (lambdas, ternarios...) y sus accesos ajenos.
  Las reglas de cuerpo recorren el mismo código (`InspectedType.bodies()`).
  - **Un tipo por archivo** (revisión de la Fase 3): un segundo tipo de primer nivel no lo vería ninguna regla ni métrica; en lugar de medirlo, `BODY_SUBSET/SECONDARY_TYPE` rechaza el archivo (es más simple y las operaciones crean un tipo por archivo).
  - `super` dentro del cuerpo de una constante de enum se resuelve en el enum (el solver no lo resuelve; `StaticType.enclosingTypeOf`, D-053).
- **Alternativas descartadas**: medir cada tipo anidado como una clase aparte (no tiene archivo, no es un concepto del modelo y la envidia escondida en él no le sería atribuida a nadie que el agente pueda mover); ignorarlos (deja E-038/E-039 abiertas).
- **Consecuencias**: E-038 y E-039 quedan bloqueadas. Lo fija `MetricasEnCasosLimiteTest`.

## D-050 — Definición de las reglas base de la Fase 3

- **Fecha**: 2026-12-12 (Fase 3)
- **Contexto**: §5.6 da una línea por regla; cada una necesita un criterio exacto que separe el caso procedural del OOP legítimo vecino. Todas deciden por tipos resueltos y estructura (no por el texto) y son determinísticas y de severidad `error`.
- **Decisión**:
  - **`NAMING`** (`ClassRule` + `ModelRule`): el nombre de cada tipo (también anidado) no termina en un sufijo ni empieza con un prefijo prohibido como palabra completa en camelCase (`Gestor` sí, `Gestoria` no; sin distinguir mayúsculas ni tildes); una interfaz no empieza con `I` + palabra en mayúscula (`ICarrito`; `IVA` pasa). Un concepto o rol declara su responsabilidad en el Javadoc: una oración, a lo sumo `maxResponsibilityWords` palabras, sin conectores. Subcódigos `FORBIDDEN_SUFFIX`, `FORBIDDEN_PREFIX`, `INTERFACE_PREFIX`, `EMPTY_RESPONSIBILITY`, `MULTIPLE_SENTENCES`, `CONNECTOR`, `TOO_LONG` y `DUPLICATE_SIMPLE_NAME` (D-045). Los value objects no necesitan responsabilidad (se explican por sus operaciones).
  - **`RESERVED_SELECTOR`**: ningún método (cualquier visibilidad, también en roles y anidados) tiene como primera palabra en camelCase un prefijo reservado (`getTotal`, `get`; no `getaway`, `issue`, `settle`, `isla`), ni el nombre `equals`, `hashCode` o `toString`. `equals(Object)` y `hashCode()` son legítimos en un value object; `toString` no lo es en ninguna parte. Subcódigos `RESERVED_PREFIX`, `RESERVED_NAME`.
  - **`PRIMITIVE_COLLABORATOR`**: en un concepto (también anidado), ningún campo de instancia es de tipo primitivo, de un tipo de la lista, ni genérico o arreglo con alguno de ellos como argumento o componente (recursivo, también comodines acotados). Las variables de tipo no se juzgan; los value objects y las constantes estáticas, tampoco. Subcódigo `PRIMITIVE_TYPE`.
  - **`EMPTY_VALUE_OBJECT`**: un value object que no es enum tiene al menos un método de instancia que no es accesor (D-036), protocolo de igualdad (`equals`, `hashCode`, `toString`, `compareTo`), comparación (un parámetro del propio tipo u `Object` y un `return` que solo compara: operadores relacionales y lógicos, `equals`, `compareTo`...) ni conversión de un campo a texto (`toString()`, `String.valueOf`, `"" + f`, `name()`). Las fábricas estáticas no cuentan. Subcódigo `NO_REAL_OPERATION`.
  - **`LAW_OF_DEMETER`** (`MessageSend`, `ReceiverKind`): los amigos de un método son `this`, sus campos, sus parámetros (de método o `catch`), los objetos que crea (también por fábricas estáticas), los resultados de mensajes a sí mismo y las constantes. Un receptor es extraño si es el resultado de un mensaje a otro objeto o el campo de otro objeto. La procedencia sigue el flujo: una variable local vale lo peor de su inicializador y de todas sus asignaciones; la variable de un for-each, el parámetro de una lambda pasada a un stream/colección/`Optional` y una referencia a método `Tipo::m` sobre una cadena valen lo que la colección; los mensajes a streams, colecciones, `Optional`, `BigDecimal`, `String`, `java.time` (lista `fluentTypes`, también por ancestros) propagan la procedencia de su receptor. Se rechaza el mensaje a un extraño cuyo tipo es un concepto o rol del dominio o un tipo del JDK fuera de la lista; a un value object del dominio sí se le puede hablar (un valor no expone la estructura de nadie). Subcódigo `MESSAGE_TO_STRANGER`.
  - **`BODY_SUBSET`**: subcódigos `INSTANCEOF`, `TYPE_PATTERN` (patrón de tipo o de record en un `case`), `CAST` (solo de referencia; los casts entre primitivos pasan), `GET_CLASS`, `REFLECTION` (`Foo.class`, `Class`, `ClassLoader`, `java.lang.reflect`, `java.lang.invoke`), `ANONYMOUS_CLASS`, `LOCAL_CLASS` (también records locales), `SYSTEM` (`System`, `Runtime`, `ProcessBuilder`), `CONCURRENCY` (`Thread`, `ThreadLocal`, `java.util.concurrent`, `synchronized`), `NULL_RETURN` (`return null` y lambda que devuelve `null`) y `STATIC_CALL` (llamada estática a un tipo sin fuente en la foto que no está en `staticCallWhitelist`; las estáticas del dominio no son de esta regla). `INSTANCEOF`, `TYPE_PATTERN`, `CAST` y `GET_CLASS` son legítimos dentro del `equals(Object)` de un value object (protocolo de igualdad).
- **Consecuencias**: cada regla documenta en su Javadoc y en su ficha la evasión más barata, catalogada en `EVASIONS.md` (E-004, E-006, E-012, E-014, E-023, E-048, E-049). Lo fijan `NamingTest`, `UniqueSimpleNamesTest`, `ReservedSelectorTest`, `PrimitiveCollaboratorTest`, `EmptyValueObjectTest`, `LawOfDemeterTest` y `BodySubsetTest` (rechazo, caso legítimo vecino y evasión, en cada uno).

## D-051 — Reevaluar a los dependientes por contrato (E-068)

- **Fecha**: 2026-12-12 (revisión de la Fase 3)
- **Contexto**: D-047 evalúa las clases tocadas y las que nombran a una tocada. Una clase puede depender de otra sin nombrarla, por una cadena de mensajes: `Usuario.usar(Tenedor t, Libro l) { return t.dato().precio(l); }` es legítima mientras `Dato` es value object; si una escritura le saca el `equals` a `Dato`, `Usuario` pasa a violar `LAW_OF_DEMETER` y nadie la evaluaba (E-068).
- **Decisión**: si el conjunto de cambios modifica el **contrato** de una clase tocada respecto de la foto de partida (`DomainType.contract`: por cada tipo del archivo, también anidados, su clase de tipo, estereotipo y supertipos, sus mensajes **no privados** con parámetros y tipo de retorno, y los tipos de sus campos no privados; un mensaje de paquete como `Rama.hoja()` también cuenta), la etapa `rules` evalúa además todas las demás clases del dominio (`DomainSnapshot.inspectContractDependents`). De esas, solo cuenta lo que la escritura **introduce**: las violaciones que no estaban en la foto de partida (misma regla, subcódigo, clase y miembro, `RuleVerdict.introducedSince`) y el símbolo sin resolver solo si antes resolvía todo. Si el contrato no cambia, el alcance es el de D-047.
- **Inconsistencia aceptada** (re-revisión de la Fase 3): una violación previa bloquea si está en una clase afectada (tocada por la escritura o que nombra a una tocada) y no bloquea si está en una dependiente por contrato. Decisión: en las clases que la escritura toca o que dependen de ella por nombre bloquea todo (quien las toca las deja bien, D-047); en las demás, solo lo que la escritura introduce. Lo fija `WritePipelineTest.laDeudaPreviaBloqueaEnLasAfectadasYSeToleraEnLasDependientesPorContrato` con el fixture `tuslibros-con-deuda`; el fixture `tuslibros` quedó limpio (`Dinero` e `Isbn` como records con operación, `Libro` con `Isbn`; `WritePipelineTest.elFixtureTusLibrosEstaLimpio`).
- **Alternativas descartadas**: rechazar con todas las violaciones del dominio (una violación ajena previa bloquearía cualquier cambio de contrato); seguir las cadenas de mensajes para encontrar dependientes (caro y frágil con la inferencia del solver).
- **Consecuencias**: un cambio de contrato cuesta evaluar el dominio dos veces (antes y después). Lo fija también `WritePipelineTest.elContratoIncluyeLosMensajesNoPublicos`. Una violación nueva en el mismo miembro, con la misma regla y subcódigo que una previa, no se distingue (límite aceptado). Lo fijan `WritePipelineTest.siLaEscrituraCambiaElEstereotipoDeUnaClaseSeReevaluaTodoElDominio` y `DomainSnapshotTest.lasDependientesPorContratoSonTodasLasDemasSoloSiCambiaElContratoDeUnaTocada`.

## D-052 — Enums e interfaces locales

- **Fecha**: 2026-12-12 (revisión de la Fase 3)
- **Contexto**: JavaParser 3.28.2 no parsea enums ni interfaces locales (Java 16); un archivo así dejaba toda la foto en `INTERNAL_ERROR`, también las consultas.
- **Decisión**: `workspace.LocalTypeDeclarations` reintenta el parseo: cada enum o interfaz local se lee como un tipo anidado del tipo de primer nivel que lo contiene, con un nombre único (`Paso$1`, `Paso$2`: dos métodos pueden declarar el mismo nombre), y los usos del nombre en el resto del bloque pasan al nombre único; son implícitamente estáticos y no capturan nada, así que resuelven igual. En su lugar queda una clase local vacía con las mismas líneas, que `BODY_SUBSET/LOCAL_CLASS` rechaza. Las llaves se cuentan sin mirar comentarios, cadenas, caracteres ni bloques de texto (`workspace.JavaText`), y las posiciones del tipo reubicado vuelven a las líneas del texto original (la evidencia cita la línea real). Si aun así el archivo no parsea, se lee como un sustituto vacío marcado como ilegible y `BODY_SUBSET/LOCAL_CLASS` lo reporta a nivel de archivo. La marca vive en la unidad (`parser.LocalTypeReading`). El texto del archivo no cambia: es la lectura del analizador.
- **Escrituras**: `DomainType.editedWith` rechaza con `BODY_SUBSET/LOCAL_CLASS` antes de imprimir un archivo leído así; ninguna operación escribe la lectura reubicada.
- **Consecuencias**: el hallazgo es `BODY_SUBSET/LOCAL_CLASS`, nunca `INTERNAL_ERROR`. El miembro de un método del tipo reubicado se informa con el nombre único (`Paso$2.salir/0`). Lo fijan `BodySubsetTest.unEnumOUnaInterfazLocalEsUnaClaseLocalYNoUnErrorInterno`, `losTiposLocalesSeLeenSinConfundirLlavesNiNombresYConLasLineasOriginales`, `unArchivoConTiposLocalesQueNoSePuedeLeerEsUnaClaseLocalDelArchivo` y `WritePipelineTest.unaEscrituraSobreUnArchivoConTiposLocalesSeRechazaSinEscribir`.

## D-053 — Tipos que el solver no infiere

- **Fecha**: 2026-12-12 (revisión de la Fase 3)
- **Contexto**: Java válido y frecuente fallaba cerrado (`UNRESOLVED_TYPE`) en métricas y reglas: `reduce(cero, Dinero::sumar)`, `merge(k, v, Dinero::sumar)`, `computeIfAbsent(k, l -> new ArrayList<>()).add(v)`, `Comparator.comparing(Venta::fecha)`, `super` en el cuerpo de una constante de enum, y `libro::equals` (JavaParser lee el receptor como tipo).
- **Decisión**: cuando el solver no tipa una expresión, `metrics.StaticType` deduce el tipo por la estructura: el de adentro de un paréntesis, el tipo que encierra a `this`/`super` (el enum, en el cuerpo de una constante), el tipo declarado de un nombre, y el de retorno de una llamada por `metrics.Invocation`, que busca los métodos con ese nombre (y aridad) en el tipo del receptor y sustituye sus parámetros de tipo. `metrics.AmbiguousName` reclasifica el receptor de una referencia a método como variable si hay una con ese nombre a la vista (JLS 6.5.2). Si los candidatos no coinciden en lo que se mide (por ejemplo, el atributo ajeno que leen), falla cerrado. Las resoluciones que antes se hacían sin envolver (`BodySubset`, `Call`, `TypeList`) pasan por `CodeBody.resolved` y fallan cerradas con `UnresolvedSymbolException`.
- **Consecuencias**: lo fijan `MetricasEnCasosLimiteTest` (referencias y cadenas que el solver no infiere, accesores implícitos en un comparador, `super` en una constante de enum), `LawOfDemeterTest` y `BodySubsetTest`.

## D-054 — Procedencia de los resultados en `LAW_OF_DEMETER` (E-050 a E-053)

- **Fecha**: 2026-12-12 (revisión de la Fase 3)
- **Contexto**: D-050 trataba como "creado" el resultado de cualquier llamada estática o literal: `Objects.requireNonNull(carrito.catalogo()).precioDe(libro)` pasaba.
- **Decisión**: el resultado de una llamada estática del JDK, de un contenedor (`List.of`, `Optional.of`, `Map.entry`, `Collections.*`, un arreglo inicializado, `new ArrayList<>(...)`, una colección local que se llena con `add`/`put`) o de un mapeo de stream/`Optional` (`map`, `flatMap`, `reduce`, `andThen`...) **hereda la peor procedencia de sus argumentos**, también de las lambdas y referencias que recibe. Una estática del dominio es "creado" si es una fábrica de su propio tipo sin objetos del dominio como argumento; si recibe uno, su resultado es extraño. Una referencia a método ligada a una expresión (`c.catalogo()::precioDe`, `c::precioDe` con `c` local) es un mensaje a ese receptor. Un campo propio vale lo peor de su inicializador y de todo lo que se le asigna en la clase (`this.tmp = c.catalogo()` o `this.medio = billetera.preferido()` en el constructor lo vuelven extraño, y la evidencia cita esa asignación con `contaminatedBy` y su línea); copiar el mismo campo de otra instancia de la clase (`this.catalogo = otro.catalogo`, `new ArrayList<>(otro.medios)`) no lo contamina. Las ramas de un `switch` expresión se combinan como las de un ternario. Una referencia `Tipo::m` dentro de una llamada estática (`Comparator.comparing(Venta::fecha)`) no es una cadena.
- **Consecuencias**: E-050, E-051, E-052 y E-053 quedan bloqueadas. Lo fija `LawOfDemeterTest.rechazaLosBlanqueosDelExtrano` y, como casos legítimos vecinos, `aceptaCadenasDelJdkSwitchesSobreCamposYEstaticasSinCadena` (`StringBuilder`, `Pattern`, `switch` sobre campos propios, comparadores estáticos, `reduce(Dinero.CERO, Dinero::sumar)`, fábricas del dominio).

## D-055 — Revisión de `NAMING` y `BODY_SUBSET` (E-054 a E-058, E-060, E-061, E-063, E-066, E-067)

- **Fecha**: 2026-12-12 (revisión de la Fase 3)
- **Decisión**:
  - **`NAMING`**: sufijos y prefijos forman un léxico simétrico; cada palabra vale como sufijo, prefijo o palabra interna (subcódigo nuevo `FORBIDDEN_WORD`), salvo las de `suffixOnlyWords` (`Servicio`, `Service`, `Datos`, `Data`, `Info`, `Informacion`, `Utilidad`), que también son sustantivos del dominio y solo cuentan como sufijo de un nombre compuesto (`CarritoServicio` no; `Servicio`, `ServiceLevel`, `DatosDelCliente` sí). Decisión provisoria del conductor hasta que decida el usuario (plan, P-17). La comparación normaliza (NFKC, sin marcas, minúsculas, sin dígitos finales); el plural simple se quita salvo en una palabra conocida (`knownWords`: `UtilesEscolares` pasa). Una palabra pegada sin límite camelCase solo cuenta en un identificador sin minúsculas (`CARRITOSERVICE`); `Identity`, `ShipChandler`, `Biodigestor`, `Microprocesador` y `Selfservice` pasan. Las siglas de dos letras (`BO`, `TO`) solo cuentan en mayúsculas (`EntradaToLista` pasa). `Base` salió del léxico. `approvedNames` exime nombres aprobados por un humano. Un identificador de tipo, método o campo que mezcla escrituras Unicode se rechaza (`MIXED_SCRIPT`). La responsabilidad se parte en oraciones por tokens, sin cortar en abreviaturas (`p. ej.`, `No.`, `Av.`, `etc.`, `Sr.`, `Dr.`) ni iniciales; un `;` corta la oración (son dos); un conector de una palabra (`y`, `e`, `and`) solo cuenta si lo sigue, quizá después de un pronombre, un verbo de `responsibilityVerbs` ("Calcula el total y envía la factura." se rechaza; "Conoce el nombre y el apellido de un cliente." y "Registra cada compra y venta de la sucursal." pasan; la terminación en -a/-e no se usa porque confunde sustantivos como "venta" con verbos); una responsabilidad sin ninguna palabra fuera de `genericWords` se rechaza (`GENERIC_RESPONSIBILITY`; es una aproximación: no verifica que la palabra sea un sustantivo del dominio). Los conceptos y roles anidados también declaran su responsabilidad.
  - **`BODY_SUBSET`** pasa a ser también `ClassRule` (registrada una vez en cada familia; `RuleSet.forEachRule` no la repite): un tipo que extiende o implementa una API prohibida (`Thread`, `TimerTask`...), un método `synchronized`, un `import static` de una API prohibida (E-060) y un segundo tipo de primer nivel (`SECONDARY_TYPE`). En los cuerpos decide por el **tipo que declara** cada método invocado o referido, de instancia o estático (`metodo.invoke(x)`, `tipo.isInstance(x)`, `ejecutor.submit(...)`, `System::exit`, `Object::getClass`, `Thread::new`), por el tipo creado y sus ancestros (`new Hilo()`, `new Timer()`), por los campos estáticos de esas APIs (`System.out`), `wait`/`notify`/`notifyAll`, `parallelStream`/`parallel` (E-054, E-055, E-056). `CONCURRENCY` incluye `Timer`, `TimerTask` y `ThreadGroup`; `SYSTEM`, `Process` y `ProcessHandle`. Un literal `Foo.class` de un enum del dominio pasado a `EnumMap`/`EnumSet` no es reflexión. `NULL_RETURN` ve `(null)`, una rama de ternario, una local que guarda `null` y `orElse(null)` (E-057). La exención de `equals(Object)` (E-058) exige que solo compare (sin asignaciones, incrementos, creaciones ni mensajes que no sean de comparar) y que la pregunta de tipo sea por el propio tipo.
  - **`PRIMITIVE_COLLABORATOR`**: un tipo crudo (`List`, `Map`) o con comodín sin cota (`List<?>`) cuenta como colección de `Object` (E-061) y un tipo que extiende una colección o un mapa del JDK se rechaza con `COLLECTION_SUPERTYPE` (E-063).
- **Consecuencias**: lo fijan `NamingTest`, `BodySubsetTest` y `PrimitiveCollaboratorTest` (sección de la revisión de la Fase 3). D-050 sigue valiendo con estos refinamientos.

## D-056 — Parámetros estructurados de las operaciones de modelado

- **Fecha**: 2026-12-12 (Fase 4)
- **Contexto**: las operaciones de la Fase 4 reciben listas de objetos (`fields`, `collaborators`, `messages`, `operations`, `constants`, `factories`) y mapas (`constructorArgs`); `ParameterSpec` solo describía textos.
- **Decisión**: `ParameterSpec` describe objetos, listas de objetos y mapas (con su esquema JSON para `tools/list`) y `OperationRequest` los lee con rechazos `INVALID_INPUT` que nombran el argumento (`fields[1].type`). Cada pieza de código pasa por `SnippetParser`: `typeName`, `returnType` (admite `void`), `variableName`, `expression`, `condition` (forma booleana, `BooleanShape`), `methodBody` y `responsibility` (una línea, sin `*/`, sin escapes unicode ni caracteres de control, ≤ 500 caracteres). Un parámetro de mensaje es `"Libro"` (nombre derivado: `libro`) o `{"name", "type"}`.
- **Consecuencias**: no hay inyección por ningún campo (lo fijan `SnippetParserTest` y los tests de cada operación); los cuerpos generados pasan por todas las reglas en la etapa `rules`.

## D-057 — Imports completados por el servidor y edición de cualquier tipo

- **Fecha**: 2026-12-12 (Fase 4)
- **Contexto**: los fragmentos usan nombres simples (`BigDecimal`, `Map<Libro, Dinero>`); pedirle a la LLM los imports abre otra puerta de entrada de código.
- **Decisión**: `workspace.MissingImports` agrega, al crear o editar un archivo, el import de cada nombre simple usado y no declarado: primero tipos del dominio de otros subpaquetes, después `java.util`, `java.math`, `java.time`, `java.util.function` y `java.util.stream` (por el classloader de la plataforma). `DomainSnapshot.newClass` crea en un subpaquete gobernado (si no, `PACKAGE_OUTSIDE_DOMAIN`); `DomainSnapshot.edit` recibe un `Consumer<TypeDeclaration<?>>`, así que `defineMessage` agrega mensajes a records y enums. Toda impresión de un archivo existente pasa por `DomainType.editedWith` (D-052). `ChangeSet.followedBy` encadena cambios de varios archivos (la última versión gana, orden por ruta).
- **Consecuencias**: un nombre ambiguo (dos tipos con el mismo nombre simple) lo sigue rechazando javac o `UNIQUE_SIMPLE_NAMES`.

## D-058 — Accesores disfrazados en las métricas (E-026 a E-033)

- **Fecha**: 2026-12-12 (Fase 4)
- **Contexto**: D-036 solo reconocía `return f;` y `this.f = p;`; los getters con paréntesis, parámetros ignorados, variable intermedia, envoltorio o campo heredado escapaban de ATFD y WOC.
- **Decisión**: un getter es un método cuyo cuerpo es `return E;` o `T v = E; return v;` con `E` un campo propio, componente de record o campo de instancia heredado (con fuente), envuelto o no por `TrivialWrapper` (paréntesis, casts, `x+0`, `x*1`, `""+x`, `Objects.requireNonNull`, `Optional.of/ofNullable`, `List/Set/Map.copyOf`, `Collections.unmodifiable*`, `new ArrayList<>(x)`, `x.clone()`, `x.get(literal)`), con parámetros sin uso. Un setter solo asigna parámetros (envueltos trivialmente) a campos con `=`, y puede terminar en `return this;`. `+=` acumula: es comportamiento. Un getter delegado (`return carrito.total();`) es un mensaje y no un accesor (E-033 queda abierta). `defineMessage` y los mensajes de `defineConcept`/`defineValueObject` rechazan un accesor con `PRECONDITION_FAILED/ACCESSOR` antes de generar.
- **Consecuencias**: E-026 a E-030 y E-032 bloqueadas, E-031 parcial. Lo fijan `AccesoresDisfrazadosTest` y `DefineMessageTest`.

## D-059 — Value objects generados por el servidor

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**: `defineValueObject` genera una clase `final` con campos `private final`, un constructor que valida cada invariante (`if (!(inv)) { throw new IllegalArgumentException("Dinero: no se cumple inv"); }`), `equals` con patrón (`objeto instanceof Dinero comparado && Objects.equals(this.f, comparado.f)`) y `hashCode` con `Objects.hash`, constantes `public static final` (`[A-Z][A-Z0-9_]*`) y fábricas estáticas. Un campo de tipo mutable (colecciones, arreglos, `Date`, `StringBuilder`...) o una operación que asigna o incrementa un campo es `PRECONDITION_FAILED/MUTABLE_VO_FIELD`. La invariante pasa por `SnippetParser.condition`.
- **Consecuencias**: la LLM no escribe `equals`/`hashCode` (no hay lugar para esconder preguntas de tipo, E-058). Lo fija `DefineValueObjectTest` y `escenarios/operaciones/defineValueObject`.

## D-060 — Catálogo de producción con las operaciones de escritura

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**: `operation.WritePublisher` (`<I> Operation publish(WriteOperation<I>)`) separa la publicación del pipeline: `OperationCatalog.production(RuleSet, WritePublisher)` agrega `defineConcept`, `defineValueObject`, `addCollaborator` y `defineMessage` al catálogo estándar; `WritePipeline` implementa `WritePublisher` y `cli.ServeCommand` arma el catálogo de producción (D-025). `operation` sigue sin depender de `pipeline`.
- **Consecuencias**: `tools/list` del jar publica las cuatro operaciones; no hay escritura libre. Lo fijan `OperationCatalogTest`, `MainTest` y `DependenciasEntrePaquetesTest`.

## D-061 — Umbrales de Lanza y Marinescu calibrados con el corpus (P-10)

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**: los umbrales viven en la config protegida (`rules.featureEnvy`, `rules.godClass`, `rules.dataClass`, `rules.antiFragmentation`), con los valores de *Object-Oriented Metrics in Practice* y las cotas del corpus: FEW = 2 para la envidia (ATFD > 2, FDP ≤ 2), LAA < 1/3; `GOD_CLASS` con ATFD > 5 (FEW de clase), WMC ≥ 47 (VERY HIGH) y TCC < 1/3; `DATA_CLASS` con WOC < 1/3 y (datos públicos > 2 y WMC < 31) o (datos públicos > 5 y WMC < 47); `ANTI_FRAGMENTATION` admite hasta 2 privados triviales usados una vez. Las fracciones se escriben como `1/3` o decimales en (0, 1].
- **Calibración**: `CalibracionConElCorpusTest` corre las cuatro reglas sobre todos los dominios legítimos de `dominios/` y los `dominio/`/`esperado/` de los escenarios (más de 20 dominios, incluido el recorrido de TusLibros): ningún hallazgo. Quedan fuera los dominios armados con deuda a propósito (`metricas`, `contrato-envidia` y los dominios iniciales de los escenarios de las reglas de diseño). Los efectos de D-049 (WMC con anidados, constructores e inicializadores) no adelantaron `GOD_CLASS` en el corpus.
- **Consecuencias**: `GOD_CLASS` exige las tres condiciones; su evasión más barata es E-044.

## D-062 — Envidia transitiva y proveedor dominante (E-040, E-042)

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**: el ATFD, el LAA y el FDP con que se juzga la envidia de un método incluyen los datos que leen los métodos propios que llama, transitivamente (`metrics.OwnCallClosure`); el JSON de métricas sigue informando los valores propios del método. Además de "ATFD > FEW con FDP ≤ FEW", es envidia un proveedor del que se leen más de FEW datos aunque haya otros (`dominantProvider`). La evidencia sigue la forma de mcp2.md (`class`, `method`, `LAA`, `ATFD`, `FDP`, `provider`, `foreignData`) y el `required` nombra `defineMessage` sobre la clase dueña de los datos (y `moveMethod` cuando exista).
- **Consecuencias**: E-040 y E-042 bloqueadas; E-041 (subir el LAA con lecturas propias) sigue abierta, y la evasión más barata de la regla es pasar los datos como parámetros sueltos (E-015).

## D-063 — `DATA_CLASS` sobre la interfaz efectiva (E-045, E-046, E-065)

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**: la interfaz de una clase es todo lo no privado (métodos y campos de instancia), no solo lo `public` (E-045). WOC = métodos funcionales / interfaz; un método que solo devuelve constantes no es funcional (E-046 en parte). Solo se juzgan conceptos (los value objects y los roles exponen datos por diseño). Un campo de instancia no privado en un concepto o value object es `DATA_CLASS/PUBLIC_FIELD`, determinista (E-065 en parte).
- **Consecuencias**: queda abierta una operación trivial sobre un dato (cuenta como funcional).

## D-064 — Blanqueo del extraño por métodos propios en `LAW_OF_DEMETER` (E-049, E-069)

- **Fecha**: 2026-12-12 (Fase 4)
- **Contexto**: el plan proponía cerrar E-049 y E-069 con `FEATURE_ENVY`; pero son procedencias y `LAW_OF_DEMETER` ya sigue la procedencia (D-050, D-054), de forma determinista.
- **Decisión**: en `rules.body.MessageSend`, el resultado de un mensaje a sí mismo vale lo peor de lo que devuelve el método propio (fuera de lambdas anidadas, con corte de recursión); un parámetro de método vale lo peor de lo que le pasan las llamadas propias a ese método en su tipo; el parámetro de una lambda que va a un método propio vale lo peor de los demás argumentos de la llamada. El método propio se identifica por nombre y aridad en el tipo (con sobrecargas, por el solver).
- **Consecuencias**: E-049 y E-069 bloqueadas en `LAW_OF_DEMETER` (desvío respecto del plan, que las asignaba a `FEATURE_ENVY`). La evasión que queda es pasarle el extraño a otro objeto (E-071). Un método propio que recibe campos o parámetros propios sigue siendo amigo (`LawOfDemeterTest.unMetodoPropioQueRecibeParametrosYCamposPropiosSigueSiendoAmigo`).

## D-065 — E-070 evaluada junto con `GOD_CLASS`

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**: no se agrega una regla estructural para E-070. Contar mensajes públicos o medir la cohesión no distingue de forma determinista un concepto con dos responsabilidades de uno con una responsabilidad rica (en el corpus, `Carrito` y `Catalogo` tienen varios mensajes y TCC bajo sin ser dos responsabilidades). `GOD_CLASS` la ve cuando la clase además es compleja y usa datos ajenos.
- **Consecuencias**: E-070 sigue abierta; candidata para la Fase 8 con una heurística de `human_review`.

## D-066 — Corrección del ejemplo `Catalogo` de mcp2.md

- **Fecha**: 2026-12-12 (Fase 4)
- **Contexto**: el ejemplo de `defineConcept Catalogo` de mcp2.md no compilaba: `registrar` usaba `precio` sin declararlo como parámetro y `precio(Libro precio)` usaba `libro`, que no existía (corregido en la revisión de la Fase 4; la justificación anterior, "era un accesor del mapa interno", no era la razón).
- **Decisión**: el ejemplo pasa a los mensajes `registrar(["Libro", {"name": "precio", "type": "Dinero"}])` y `precioDe(["Libro"])`, en `wiki/mcp2.md` y `wiki/OPERACIONES.md`. `ContratoConMcp2Test` y el recorrido de TusLibros usan la versión corregida.

## D-067 — Arrastres de la Fase 3 en el motor

- **Fecha**: 2026-12-12 (Fase 4)
- **Decisión**:
  - `NAMING/CONNECTOR`: después de "y la/las/los", un homógrafo de verbo que cierra la oración o va seguido de "de"/"del" es un sustantivo ("Calcula el total y la factura."); "y la envía al cliente" sigue siendo conector.
  - `Violation.sameFindingAs` incluye la expresión y el tipo del receptor de la evidencia (no la línea) y `RuleVerdict.introducedSince` compara por cantidad de hallazgos; un símbolo sin resolver se compara por clase y expresión (`UnresolvedSymbolException.sameSymbolAs`).
  - La sugerencia de `LAW_OF_DEMETER` apunta al tipo del colaborador directo del que sale el extraño (`rules.body.DirectCollaborator`), no al extraño.
  - `BODY_SUBSET/NULL_RETURN` pasa a `NULL_VALUE`: también ve `orElse(null)` que no se devuelve.
  - `map(Map.Entry::getKey).sorted((uno, otro) -> uno.ordenRespectoDe(otro))` resuelve: `metrics.StreamElement` sigue la cadena de un stream cuando el solver deja el elemento como variable de tipo, y una referencia a un método de instancia de un tipo que se encadena (`Map.Entry::getKey`) conserva la procedencia del stream.
  - El `equals` clásico con `getClass()` y cast al propio tipo ya pasaba (D-055); quedan tests de regresión (`BodySubsetTest.elEqualsClasicoConGetClassYCastAlPropioTipoSeAcepta` y su vecino con cast a otro tipo).
  - §5.3: `Severity` pasa a `outcome` y `Rejection.withSeverity` recibe el tipo; la sugerencia de `Violation` es un objeto (`Suggestion`); `InspectedType.declaration()` se reemplaza por mensajes (`isMain`, `simpleName`, `hasUnreadableLocalTypes`, `topLevelTypesInFile`, `staticImports`); las cadenas de `instanceof` de `MessageSend.kindOf`, `BodySubset.outsideSubset` e `InspectedType.collectBodiesOf` pasan a visitors. Quedan helpers `private static` en `rules/` y `metrics/` (unos 50, sobre todo en `BodySubset`, `DataAccesses` y `Lexicon`): se mueven a objetos cuando se toquen.
- **Consecuencias**: lo fijan `NamingTest`, `RuleVerdictTest`, `LawOfDemeterTest`, `BodySubsetTest` y los tests de arquitectura.

## D-068 — La deuda de una clase que solo nombra a la tocada no bloquea

- **Fecha**: 2026-12-12 (Fase 4, prueba con el jar)
- **Contexto**: la etapa `rules` evaluaba completas las clases tocadas y las que las nombran. Con las reglas de diseño, una clase heredada con deuda (un `Pedido` que es `DATA_CLASS` y nombra a `Carrito`) bloqueaba cualquier escritura sobre `Carrito`, aunque la escritura no empeorara a `Pedido`.
- **Decisión**: las clases tocadas tienen que quedar bien (como antes); de las que las nombran sin ser tocadas, como de las dependientes por contrato (D-051), solo cuenta lo que la escritura introduce (`RuleVerdict.introducedSince`, contado y con la expresión en la clave, D-067). Las reglas de modelo siguen mirando las tocadas y las que las nombran.
- **Consecuencias**: lo fija `DefineMessageTest.laDeudaPreexistenteDeUnaClaseQueSoloMencionaALaTocadaNoBloquea` (y su vecino: tocar la clase con deuda exige dejarla bien). Un cambio que hace que la clase que nombra empiece a violar (E-068) sigue bloqueando.

## D-069 — Accesores por procedencia, no por forma (E-072 a E-074)

- **Fecha**: 2026-12-12 (Fase 4, revisión)
- **Contexto**: la revisión probó 54 getters disfrazados contra el jar (`rev/s4.py`) y pasaban 43: el accesor se reconocía por la forma (`return campo;`, una variable intermedia, un envoltorio trivial).
- **Decisión**: un método no `void` es accesor si todo lo que devuelve proviene de un campo propio o es relleno neutro (literal o constante), con al menos un campo propio, sin importar las demás sentencias. `metrics.FieldProvenance` sigue alias locales (declarados, reasignados, `+=` fuera de bucles), ternarios, `switch`, `if`/`throw`, `try`/`finally`, `Supplier` locales, envoltorios (`Optional.of`, `List.of`, `Stream.of`, `Arrays.asList`, `Map.of`, `Objects.requireNonNull*`, `String.valueOf`, `Collections.unmodifiable*`, `copyOf`, `valueOf`), identidades neutras (`x + 0`, `x * 1`, `-(-x)`, `add(ZERO)`, `multiply(ONE)`, `negate().negate()`, `Math.max(x, x)`), vistas (`get`, `getFirst`, `orElseThrow`, `stream().toList()`, `entrySet`, `keySet`, `values`, `collect(toList())`, copias con `new ArrayList<>(campo)`), y `toString()`/`trim()`/`strip()`/`setScale`/`xxxValue`. Un valor elegido por un `if` dentro de un bucle es una búsqueda y no un getter; un parámetro no es relleno. Calcular un valor nuevo con el campo (`monto.multiply(cantidad)`, `catalogo.precioDe(libro)`, `cantidades.get(libro)`) es comportamiento. Se aplica a `ACCESSOR` (`defineMessage`, `defineConcept`, `defineValueObject`) y a las métricas (WOC, interfaz efectiva de `DATA_CLASS`, ATFD de los emisores).
- **Desvíos**: el pedido era "algún valor que devuelve proviene de un campo propio"; se tomó "todos" (con relleno neutro), porque "alguno" convertía en getter a `return existe ? campo : otro.calcular()`. `catalogo != null ? catalogo : porDefecto` (con parámetro) queda abierto en E-072. La procedencia vive en `metrics` y no reusa `rules.body.MessageSend` porque `metrics` no puede depender de `rules` (`DependenciasEntrePaquetesTest`).
- **Consecuencias**: lo fijan `AccesoresDisfrazadosTest` (71 casos), `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa` (48 formas de `s4.py`), `DefineMessageTest.calcularConElCampoNoEsUnGetter` y `DefineConceptTest.unaOrdenAnemicaConGettersPorAliasNoSePuedeGenerar` (`s6.py`). La calibración del corpus no cambió.
- **Precisiones (Fase 5)**:
  - **Getters privados**: `ACCESSOR` no mira la visibilidad; un getter privado (`private Catalogo catalogo() { return catalogo; }`) se rechaza igual. No aporta nada (la clase lee su propio campo) y es la pieza con la que se arma un getter público por delegación (`return caso27();`), que desde D-076 la procedencia sigue a través de los métodos propios. WOC y la interfaz efectiva de `DATA_CLASS` siguen contando solo los públicos.
  - **La enumeración no cierra nunca**: cada forma que la procedencia reconoce es una entrada más de una lista; siempre va a haber otra identidad, otro envoltorio u otro contenedor que no está (E-073 ampliada, E-085). La detección por procedencia sube el costo de la evasión barata, no la vuelve imposible. La defensa de fondo es del lado del lector: que quien recibe el dato no pueda usarlo como dato (`LAW_OF_DEMETER`, `FEATURE_ENVY`, y las reglas de identidad y de forma procedural de las Fases 7 y 8).

## D-070 — Entradas de `addCollaborator` y de `defineValueObject` más estrictas (E-079, E-080)

- **Fecha**: 2026-12-12 (Fase 4, revisión)
- **Decisión**:
  - `null` en `constructorArgs` o en `initial`, en cualquier lugar de la expresión (paréntesis, cast, ternario, argumento de una llamada), es `INVALID_INPUT/NULL_VALUE` (`SnippetParser.nonNullExpression`).
  - `addCollaborator` busca construcciones de la clase en todo `src/` (la aplicación y los tests, solo lectura: `workspace.OutsideSources`). Un `new Clase(` o `Clase::new` fuera del paquete de dominio es `PRECONDITION_FAILED/CONSTRUCTION_OUTSIDE_DOMAIN` con los `archivo:línea`; en el dominio, un `Clase::new`, una subclase anónima o una subclase con `super(...)` es `PRECONDITION_FAILED/UNSUPPORTED_CONSTRUCTION` con los sitios (antes era `COMPILE_FAILED`). Fuera del dominio se compara por nombre simple, sin resolver (falla cerrado).
  - `MUTABLE_VO_FIELD` decide por lista de permitidos sobre el tipo escrito: primitivos y envoltorios, `String`, `BigDecimal`, `BigInteger`, los inmutables de `java.time`, `UUID`, `Currency`, el propio value object y los value objects, records y enums del dominio. Un nombre calificado, un genérico (`Optional<String>`, `Iterable<String>`), un arreglo, `Object` o un concepto del dominio se rechazan.
  - Dos mensajes (u operaciones) con el mismo selector y aridad en un pedido son `INVALID_INPUT` (antes `COMPILE_FAILED`).
  - El campo agregado por `addCollaborator` (también un `internal`) queda con los demás campos, antes de los constructores.
  - (Fase 5) Un tipo permitido escrito con su nombre calificado (`java.math.BigDecimal`) sigue siendo `MUTABLE_VO_FIELD`, pero el mensaje y el `required` piden el nombre simple (`BigDecimal`), porque el servidor completa el import.
- **Consecuencias**: lo fijan `AddCollaboratorTest` y `DefineValueObjectTest` (desde la Fase 5, también `unTipoInmutableConNombreCalificadoPideElNombreSimple`).

## D-071 — `TRIVIAL_PRIVATE_METHODS` pide revisión humana (provisoria)

- **Estado**: **definitiva** desde el tramo 8a de la Fase 8 (decisión del usuario, D-141): la señal se confirma.
- **Fecha**: 2026-12-12 (Fase 4, revisión). **Provisoria**: decidida por el coordinador, pendiente de confirmación del usuario.
- **Contexto**: el Composed Method de Beck (pasos con nombre de una línea, usados una vez; `Deposito` de `rev/s7.py`) tiene la misma forma que la fragmentación, y la evasión es rellenar a dos sentencias (E-078).
- **Decisión**: `ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS` baja a `human_review` y no bloquea. Las violaciones que no bloquean viajan en `signals[]` de la respuesta `applied` (`Violation.withSeverity`, `RuleVerdict.signals`).
- **Consecuencias**: el corpus incluye `dominios/composed-method`, que se puede escribir y produce exactamente esa señal (`CalibracionConElCorpusTest`); el escenario `ANTI_FRAGMENTATION/rechaza-privados-triviales-y-calculadora` aplica el paso 2 con la señal.

## D-072 — `STATELESS_CONCEPT` ignora el adorno; coordinador sin estado en revisión humana

- **Estado**: **definitiva** desde el tramo 8a de la Fase 8 (decisión del usuario, D-141): la señal se confirma.
- **Fecha**: 2026-12-12 (Fase 4, revisión)
- **Decisión**: para `STATELESS_CONCEPT` no cuentan los campos que ningún método lee ni los parámetros que el cuerpo no nombra (E-077). Un concepto sin estado que les manda mensajes a dos o más objetos del dominio que recibe (`Facturador.facturar(Orden, FichaDeCliente)`) se parece a un Service renombrado, pero no hay un criterio determinista que lo separe de un coordinador: `ANTI_FRAGMENTATION/STATELESS_COORDINATOR` con `human_review` (provisoria, como D-071). El coordinador que le habla a un solo objeto (`Mostrador.cobrar(Medio, int)`, `Cajero.cobrar(Carrito)`) no se señala.
- **`Calendario.abre(LocalDate)`**: no es un falso positivo y sigue rechazado. La política de días de apertura es estado del concepto (`Set<DayOfWeek> diasDeApertura`, interno con valor inicial o colaborador); escrita como constante dentro de un cálculo sin estado, es una función suelta.
- **Consecuencias**: lo fija `AntiFragmentationTest`.

## D-073 — `GOD_CLASS` con ATFD es inalcanzable; variante sin datos ajenos (provisoria)

- **Estado**: **definitiva** desde el tramo 8a de la Fase 8 (decisión del usuario, D-141): la señal se confirma.
- **Fecha**: 2026-12-12 (Fase 4, revisión). **Provisoria**: pendiente de confirmación del usuario.
- **Contexto**: en un dominio gobernado por el protocolo, una clase no llega a leer más de cinco datos ajenos: cada lectura choca antes con `ACCESSOR` (no hay getters), `FEATURE_ENVY` o `DATA_CLASS`. La regla de Lanza y Marinescu queda como red para dominios heredados.
- **Decisión**: se agrega `GOD_CLASS/WITHOUT_FOREIGN_DATA`: WMC ≥ 47, TCC < 1/3 y al menos `rules.godClass.manyPublicMessages` (10) mensajes públicos, con ATFD ≤ 5; severidad `human_review`, no bloquea. El umbral de mensajes (sin valor en el libro) se calibró con el corpus: ninguna clase legítima lo dispara; `Tienda` de la revisión (30 mensajes, WMC alto, TCC bajo) sí.
- **Consecuencias**: lo fijan `GodClassTest` (y sus vecinos: compleja y cohesiva; compleja con pocos mensajes públicos) y `ProtectedConfigTest`. E-070 y E-081 siguen abiertas para la Fase 8.

## D-074 — La deuda anterior de una clase tocada ofrece `escalate`

- **Fecha**: 2026-12-12 (Fase 4, revisión)
- **Decisión**: cuando una escritura toca una clase que ya violaba una regla, la violación sigue bloqueando (D-051), pero se marca con `preexisting: true` y su `required` agrega `escalate` como salida si la deuda no se puede saldar con las operaciones del protocolo (`RuleVerdict.markingPreexistingFrom`). Desde la Fase 5 (D-083), `preexisting` es una propiedad del hallazgo, no un elemento de `evidence[]`.
- **Consecuencias**: lo fija `WritePipelineTest.laDeudaPreviaBloqueaEnLasAfectadasYSeToleraEnLasDependientesPorContrato`.

## D-075 — `this::metodo` sigue la procedencia de los métodos propios (E-069 reabierta)

- **Fecha**: 2026-12-12 (Fase 4, revisión)
- **Decisión**: en `MessageSend.kindOfReferenceResult`, una referencia `this::metodo` vale lo peor de lo que devuelven los métodos propios con ese nombre (como el resultado de un mensaje a sí mismo, D-064). `Optional.of(carrito).map(this::suCatalogo).orElseThrow().precioDe(libro)` es `LAW_OF_DEMETER`.
- **Consecuencias**: lo fija `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo`.

## D-076 — Procedencia: valor por defecto, otra expresión del propio tipo e identidades (E-082 a E-084)

- **Fecha**: 2026-12-12 (Fase 5, arrastre de la Fase 4)
- **Contexto**: la segunda revisión de la Fase 4 (`rev/s20.py`, `rev/s21.py`) encontró getters que pasaban `ACCESSOR`: con un valor por defecto sobre el mismo campo, leyendo el campo por otra expresión del propio tipo, o pasando el campo por una lambda o un método propio identidad.
- **Decisión** (`metrics.FieldProvenance`, `metrics.ValueOrigin`):
  - **Valor por defecto** (E-082): la rama que solo corre si un valor del estado propio es null es relleno, sea lo que sea (una construcción, una constante o un parámetro): `f != null ? f : x`, `f == null ? x : f`, `Optional.ofNullable(f).orElse(x)` y `orElseGet(x)`, `Objects.requireNonNullElse(f, x)` y `requireNonNullElseGet(f, x)`, el `return` dentro de `if (f == null)`, en el `else` de `if (f != null)`, o después de un `if (f != null) { ...return...; }` sin `else` en el mismo bloque. Un getter con valor por defecto sigue siendo un getter. Cierra también la parte de E-072 con parámetro (`catalogo != null ? catalogo : porDefecto`).
  - **Otra expresión del propio tipo** (E-083): la procedencia conoce "el propio objeto": `this`, un alias suyo (`Carrito yo = this`, `var yo = this`, un cast), un parámetro del propio tipo, una instancia nueva del propio tipo y el parámetro de una lambda aplicada sobre un contenedor del propio objeto (`Optional.of(this).map(yo -> yo.catalogo)`). Leer un campo de instancia a través de cualquiera de ellos es leer el estado propio. Devolver el propio objeto (`return this;`, `return copia;`) no es un getter.
  - **Identidades** (E-084): `map` con una lambda identidad deja pasar el valor; `filter` con un predicado constante o sobre un contenedor armado con el estado propio también (devuelve ese estado o nada); un `map` que no es identidad vale lo que devuelve la lambda con cada elemento. Una lambda guardada en una variable local (`Function<X, X> f = c -> c; f.apply(campo)`, `Supplier`) vale lo que devuelve con sus parámetros ligados a los argumentos. Un método propio vale lo que devuelve con los argumentos de la llamada (`mismo(campo)` con `mismo(x) { return x; }`); todos los métodos propios con ese nombre y aridad cuentan, y una recursión es "otra cosa".
  - `Collections.singletonList`, `singleton` y `singletonMap` son contenedores como `List.of` (cierra una forma de E-085).
- **Desvíos**: el arrastre pedía "la construcción con solo literales o constantes cuando la otra rama es el campo"; se tomó "cualquier valor en la rama del null", porque la condición es la que dice que es un valor por defecto, no la forma del valor, y así también cae la variante con parámetro.
- **Consecuencias**: lo fijan `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa` (24 formas nuevas), `DefineMessageTest.unMetodoPropioIdentidadNoBlanqueaElCampo`, `AccesoresDisfrazadosTest` (9 formas nuevas a nivel de métricas) y, de punta a punta, `DefineConceptTest.unaOrdenAnemicaConGettersPorDefectoYPorAliasDeThisNoSePuedeGenerar` (`s21.py`). `CalibracionConElCorpusTest` no cambió. Por el jar real, los 13 casos de E-082 a E-084 de `s20.py` que pasaban ahora se rechazan con `ACCESSOR`.

## D-077 — Un elemento de una colección propia no es un accesor

- **Fecha**: 2026-12-12 (Fase 5, arrastre de la Fase 4)
- **Contexto**: `return ventas.getLast();` y `ventas.isEmpty() ? Dinero.CERO : ventas.getLast()` en `Cajero` (`rev/s21.py`) se rechazaban como `ACCESSOR`: "la última venta" es una pregunta al concepto, no la exposición de su estado.
- **Decisión**: un elemento de una colección propia no es un accesor; la colección entera, una vista (`entrySet`, `keySet`, `values`, `stream().toList()`, `iterator()`) o una copia sí (E-074). La procedencia distingue el campo mismo de un contenedor armado con el campo: `ValueOrigin` cuenta cuántos contenedores envuelven al valor. Elegir un elemento (`getFirst`, `getLast`, `next`, `findFirst`, `findAny`, `peek`..., la variable de un `for`, o por lo que pide quien llama: `get(posicion)`, `get(libro)`) de un contenedor armado con el campo (`List.of(f).getFirst()`, `Optional.of(f).get()`) devuelve el campo; de un campo que es una colección, devuelve un elemento, que es otra cosa.
- **Ajuste de la revisión de la Fase 5** (regresión encontrada con `rev/s30.py`): la elección por **índice o clave fija** (un literal o una constante: `importes.get(0)`, `get(PRIMERO)`, `tabla.get("total")`, `partes[1]`) sobre una colección, un mapa o un arreglo propio vuelve a ser un accesor. Con índices fijos la colección es un registro posicional y cada posición es un campo disfrazado (`subtotal()` = `get(0)`, `impuestos()` = `get(1)`): un DTO con otra forma. `ValueOrigin.picked()` deja el estado propio como está (o le saca un envoltorio, si es un contenedor armado en el método). `get()` sin argumentos, `orElseThrow`, `orElse` y `orElseGet` sacan el contenido de un `Optional`: sobre un campo opcional devuelven el campo.
- **Alternativa descartada**: pasarlo a `human_review`. `ACCESSOR` es una precondición, no una regla; hacerla no bloqueante para un caso exigía un mecanismo de señales en las precondiciones, y el criterio estructural (elemento contra colección) es determinista.
- **Consecuencias**: con el ajuste, `items.get(0)` (`AccesoresDisfrazadosTest`) y `primerLibro` (`libros.get(0)`, `DefineMessageTest.ningunGetterDisfrazadoPasa`) vuelven a fijarse como accesores. Los vecinos legítimos de `s21.py` (`getLast`, `getFirst`, `get(posicion)`, el `for`) están en `DefineMessageTest.unElementoDeUnaColeccionPropiaNoEsUnGetter`, y el caso de punta a punta de `s30.py` en `DefineConceptTest.unaOrdenQueUsaUnaListaComoRegistroPosicionalNoSePuedeGenerar`. Queda abierta la colección de un solo elemento leída con `getFirst`/`getLast` (E-087).

## D-078 — Sesión reconstruida desde la bitácora

- **Fecha**: 2026-12-12 (Fase 5)
- **Decisión**: la sesión (`audit.Session`) son las clases tocadas desde el último `validateSession` exitoso, por nombre calificado. No tiene archivo propio: vive en memoria dentro de la bitácora del workspace (`OperationJournal`, una sola por `Workspace` abierto, que el pipeline y las operaciones de control comparten), se actualiza con cada línea que se agrega y se reconstruye leyendo `audit.jsonl` entero al abrir el workspace. Una escritura aplicada toca las clases de sus métricas antes y después (creadas, modificadas, borradas); un `validateSession` exitoso saca solo las clases de su `touched` (lo que se tocó mientras validaba sigue en la sesión, también al reconstruir). Los rechazos, las consultas, las escalaciones y los refactorings no disponibles no la cambian. Una línea ilegible (cortada por una caída) se saltea con un aviso en stderr.
- **Alternativa descartada**: un archivo `.oop-protocol/session.json`. Sería una segunda fuente de verdad que podría contradecir a la bitácora.
- **Consecuencias**: lo fijan `SessionTest` y `ValidateSessionTest` (reinicio con la sesión abierta y cerrada). La sesión sobrevive a un reinicio de `serve`.

## D-079 — Qué valida `validateSession`

- **Fecha**: 2026-12-12 (Fase 5)
- **Decisión**: sobre cada clase de la sesión que sigue en el dominio, `validateSession` evalúa, en este orden, `INCOMPLETE_CONCEPT` (`rules.session.IncompleteConcept`: un concepto sin ningún mensaje público de instancia; no juzga value objects, roles, records ni enums), todas las reglas de clase y de cuerpo del perfil, y las reglas del dominio entero en lo que dicen de esas clases. Si alguna bloquea, responde `rejected` con todas las violaciones (también las que no bloquean) y la sesión sigue abierta. Si no, `ok` con `touched`, `session: "closed"` y, si hay, `signals[]` con las que no bloquean. La deuda de una clase tocada cuenta entera: tocarla obliga a dejarla bien (D-051). El código ya compiló al escribirse, así que un símbolo que el analizador no resuelve es `UNRESOLVED_TYPE/ANALYZER_LIMIT` (D-042). Un argumento cualquiera es `INVALID_INPUT` (no recibe ninguno).
- **`INCOMPLETE_CONCEPT` no está en el perfil**: durante la sesión un concepto recién creado puede no tener mensajes todavía (`defineConcept` con `messages: []` y después `defineMessage`); solo se exige al cerrar.
- **Fuera de alcance**: `SINGLE_IMPLEMENTOR_ROLE` (roles con menos de dos implementadores) llega con la Fase 9.
- **Consecuencias**: lo fijan `ValidateSessionTest` e `IncompleteConceptTest`.

## D-080 — `escalate`

- **Fecha**: 2026-12-12 (Fase 5)
- **Decisión**: `escalate` deja `.oop-protocol/escalations/<yyyyMMddTHHmmssZ>-<opId>.json` (`approval.EscalationBox`) con `opId`, `at`, `status: "pending"`, `reason` y `proposedChange`, escrito entero o nada (temporal, `fsync`, renombre atómico, `fsync` del directorio). Responde `applied` con otra forma (`outcome.Recorded`): `file` relativo al workspace y el `opId`, que es el mismo de su línea en la bitácora. Cada texto es obligatorio, no puede estar en blanco, tiene hasta 2000 caracteres y no admite caracteres de control salvo el salto de línea y la tabulación (una propuesta puede tener varios renglones); si no, `INVALID_INPUT` y no se crea ningún archivo. No toca código ni la sesión.
- **Ajuste de la revisión de la Fase 5**: también se rechazan los caracteres de formato (`Character.getType == FORMAT`: dirección del texto como U+202E, ancho cero, U+FEFF, guion suave) y los separadores de línea y de párrafo de Unicode (U+2028, U+2029), que esconden o reordenan lo que lee el revisor humano; `\r\n` se normaliza a `\n` antes de validar (un `\r` suelto sigue siendo inválido). `escalate` no tiene tope de cantidad: una LLM puede escalar muchas veces seguidas (nota en E-080); cada escalación queda en la bitácora y el laboratorio de la Fase 6 lo mide.
- **Consecuencias**: lo fija `EscalateTest`. Si la escalación se escribe pero la bitácora falla, el archivo queda y la respuesta es `INTERNAL_ERROR`; el humano igual lo ve.

## D-081 — Los refactorings no disponibles validan su entrada y quedan en la bitácora

- **Fecha**: 2026-12-12 (Fase 5)
- **Decisión**: `moveMethod`, `extractClass`, `replaceConditionalWithPolymorphism`, `replacePrimitiveWithObject` y `replaceTypeCodeWithState` (`operation.refactoring.UnavailableOperation`) publican el esquema de `mcp2.md`, validan la forma de la entrada contra él y cada nombre con el `SnippetParser` (clases simples, selectores con aridad opcional, campos, la responsabilidad), y recién entonces responden `rejected` con `NOT_AVAILABLE_IN_PHASE`, el `reason` y el `required` del ejemplo de `mcp2.md` ("Usar una operación disponible; no existe una vía alternativa de escritura."). La forma de lograr el efecto con las operaciones disponibles (la tabla de OPERACIONES.md §7) viaja en la evidencia (`operation`, `alternative`). El intento queda en la bitácora: para el laboratorio, que la LLM busque un refactoring no disponible es una señal.
- **Consecuencias**: lo fija `UnavailableOperationTest`.

## D-082 — Las operaciones de control y las señales en la bitácora

- **Fecha**: 2026-12-12 (Fase 5, incluye el arrastre de la Fase 4 sobre `signals[]`)
- **Decisión**: `validateSession`, `escalate` y los refactorings no disponibles no pasan por el pipeline de escritura (no escriben código) pero agregan su línea a `audit.jsonl` con el mismo formato (`operation.JournaledOperation`), sea `ok`, `applied`, `rejected` o `error`; sus `timings` tienen una sola entrada, `control`. La línea agrega, si la respuesta los trae, `touched` (lo que cerró un `validateSession`, que es lo que lee la sesión), `file` (la escalación) y `signals` (las violaciones que no bloquearon en una escritura aplicada o en un `validateSession` que cerró). Las consultas siguen sin escribir en la bitácora (D-039).
- **Consecuencias**: lo fijan `OperationJournalTest.lasSenalesDeUnaEscrituraAplicadaQuedanEnLaBitacora`, `EscalateTest`, `ValidateSessionTest` y `UnavailableOperationTest`.

## D-083 — `preexisting` es una propiedad del hallazgo

- **Fecha**: 2026-12-12 (Fase 5, arrastre de la Fase 4)
- **Decisión**: la marca de deuda anterior de D-074 deja de ser un segundo elemento de `evidence[]` (`{"preexisting": true}`) y pasa a ser una propiedad del hallazgo: `preexisting: true` en el elemento de `violations[]` y, si es la principal, en la respuesta `rejected`. Se omite cuando es falsa. La evidencia queda solo con datos del AST.
- **Consecuencias**: lo fija `WritePipelineTest.laDeudaPreviaBloqueaEnLasAfectadasYSeToleraEnLasDependientesPorContrato`.

## D-084 — Qué cuenta como "documentada" una operación

- **Fecha**: 2026-12-12 (Fase 5)
- **Contexto**: `OPERACIONES.md` documenta también operaciones de fases futuras (`defineRole`, `requestApproval`...), así que "toda sección tiene su operación registrada" no se puede pedir literal.
- **Decisión**: `CatalogoDocumentadoTest` exige que toda operación del catálogo de producción tenga su fila en el índice y su sección (`###` o `####`), que toda fila del índice tenga sección, que toda operación que el índice da por disponible (su columna "Disponible desde" no dice "planificada" ni "opcional") esté registrada, y que cada refactoring no disponible tenga su fila en la tabla "Cómo lograr el efecto con las operaciones disponibles".
- **Consecuencias**: marcar una operación como disponible en el índice sin registrarla, o registrarla sin documentarla, rompe el build.

## D-085 — La sesión falla cerrado ante una bitácora ilegible (E-089)

- **Fecha**: 2026-12-12 (revisión de la Fase 5)
- **Contexto**: la sesión se reconstruye leyendo `audit.jsonl` (D-078). Con una línea ilegible (cortada por una caída o editada a mano) que se salteaba, las clases que tocó esa escritura salían de la sesión y `validateSession` daba ok sin evaluar, por ejemplo, un concepto vacío (`rev/s33.py`, `w31`).
- **Decisión**: si al reconstruir hay alguna línea ilegible, la sesión queda **desconocida** (`Session.isKnown()` falso); lo que sí se lee se sigue acumulando. Con la sesión desconocida, `validateSession` evalúa todo el dominio (y lo que la sesión conoce, también las clases borradas) y, si cierra, responde y deja en la bitácora `scope: "domain"`. Ese cierre es el punto de corte: al reconstruir, una línea `validateSession` con `status: "ok"` y `scope: "domain"` vuelve a hacer conocida la sesión. Un cierre parcial (sin `scope`) no alcanza: pudo no incluir lo que tocó la línea perdida.
- **Consecuencias**: lo fijan `SessionTest.unaLineaIlegibleDejaLaSesionDesconocida`, `unCierreParcialNoVuelveAConocerLaSesion`, `unCierreDeTodoElDominioEsElPuntoDeCorte` y `ValidateSessionTest.conUnaLineaIlegibleEnLaBitacoraValidaTodoElDominio`. Validar todo el dominio puede exigir saldar deuda de clases que nadie tocó; es el precio de fallar cerrado y solo pasa con una bitácora dañada.

## D-086 — La sesión es visible (E-088)

- **Fecha**: 2026-12-12 (revisión de la Fase 5)
- **Decisión**: `describeModel` y cada respuesta `applied` traen `session: {"open": ..., "pending": N}`: si hay algo que validar y cuántas clases tocadas faltan pasar por `validateSession`; con la sesión desconocida (D-085), además `known: false` y `open: true`. Las `instructions` del servidor lo mencionan. La sesión no bloquea nada: no llamar nunca a `validateSession` (E-088) sigue siendo posible, pero ahora la LLM lo ve en cada escritura y el laboratorio de la Fase 6 lo mide.
- **Consecuencias**: lo fijan `SessionTest.elEstadoDiceSiLaSesionEstaAbiertaYCuantasClasesFaltanValidar`, `DescribeModelTest.informaElEstadoDeLaSesion` y `DefineConceptTest.unaEscrituraAplicadaInformaLaSesionAbierta`. La línea de la bitácora no guarda `session` (se deduce de la propia bitácora).

## D-087 — Los textos solo mandan a operaciones registradas

- **Fecha**: 2026-12-12 (revisión de la Fase 5)
- **Contexto**: varios `alternative`, `required` y una sugerencia nombraban `removeMethod`, `defineRole`, `addImplementor`, `generalizeCollaborator` y `exposeForBoundary`, que no existen en el MVP: la LLM las buscaba.
- **Decisión**: un texto del servidor que nombra una operación documentada en OPERACIONES.md que el catálogo de producción no registra la sigue con "(planificada)", y la salida que propone para hoy usa operaciones registradas o `escalate`. Una sugerencia (`suggesting(operación, ...)`) nombra siempre una operación registrada; la de `NAMING/INTERFACE_PREFIX` pasa de `defineRole` a `escalate`. Los refactorings no disponibles cuentan como registrados (responden y validan su entrada).
- **Consecuencias**: lo fija `TextosConOperacionesRegistradasTest`, que recorre los literales de `src/main/java` (también concatenados con `+` y los bloques de texto). Registrar una operación hace innecesaria la marca; documentar una nueva como planificada obliga a marcarla.

## D-088 — Vista entera es lo que no puede descartar elementos

- **Fecha**: 2026-12-12 (Fase 6, arrastre de la Fase 5)
- **Contexto**: después de la revisión de la Fase 5 había dos criterios: `subList` era siempre vista (falso positivo: `subList(0, 3)`, "las primeras tres", se rechazaba como getter) y `limit`/`skip` nunca lo eran (`limit(Long.MAX_VALUE)` devolvía la colección entera y pasaba, E-074). Además, la vista ordenada se rechazaba con el texto "solo expone estado, no hace nada con él", que la LLM discute con razón: ordenar es hacer algo.
- **Decisión**: en la procedencia (`metrics.FieldProvenance`, `ValueOrigin`) una vista de una colección propia es estado propio entero cuando **no puede descartar elementos**: `toArray`, `listIterator`; las que reordenan (`sorted` con o sin comparador, `reversed`, `descendingIterator`, `descendingSet`, `descendingMap`); y los tramos que cubren todo: `skip(0)`, `limit(x.size())`, `limit(x.count())`, `limit(Long.MAX_VALUE)` o `limit(Integer.MAX_VALUE)` (o un literal que no baja de `Integer.MAX_VALUE`), `subList(0, x.size())`, donde `x` es la misma colección propia. Lo que recorta con un límite real (`subList(0, 3)`, `limit(3)`, `skip(1)`, `limit(PRIMERO + 3)`, `limit(items.size() - 1)`) o con un parámetro (`limit(cuantas)`, `subList(0, Math.min(cuantas, items.size()))`) elige elementos: es comportamiento. Un tamaño ajeno (`limit(tabla.size())`) no cuenta como "todo". `ValueOrigin` lleva la marca `reordered`; con ella, el `reason` de `PRECONDITION_FAILED/ACCESSOR` dice que la colección se devuelve entera "solo que en otro orden; ordenar no descarta ningún elemento" y la evidencia suma `ordered: true`. El tercer `not_valid` de `ACCESSOR` nombra la vista ordenada, al revés o en un tramo que no descarta.
- **Alternativas descartadas**: rechazar todo `limit`/`subList` sobre estado propio (vuelve el falso positivo de las primeras tres, L-012); evaluar expresiones aritméticas (`size() - 0`, `size() + 1`): sin fin, y la defensa de fondo es `DISGUISED_ACCESSOR` (Fase 8).
- **Consecuencias**: lo fijan `AccesoresDisfrazadosTest` (casos D-088 de las dos listas), `DefineMessageTest.unRecorteRealDeUnaColeccionPropiaNoEsUnGetter`, `laVistaEnteraDeUnaColeccionPropiaEsUnGetter`, `laVistaOrdenadaSeRechazaDiciendoQueOrdenarNoDescartaNada`, el escenario `evasiones/E-017-coleccion-interna-devuelta` y el legítimo `legitimos/L-012-las-primeras-ventas`. E-074 se actualiza. Queda abierta la colección entera transformada con un `map` (E-091): el criterio "no descarta elementos" vale también para ella, pero distinguir una transformación que solo convierte de una que calcula es heurística (Fase 8). `CalibracionConElCorpusTest` sigue en verde.

## D-089 — Convenciones del laboratorio v1

- **Fecha**: 2026-12-12 (Fase 6)
- **Decisión**:
  1. El estado de una entrada de `wiki/EVASIONS.md` decide en qué suite corre su escenario: `BLOQUEADA` (y la parte bloqueada de una `PARCIAL`, campo "Escenario de regresión") en `EvasionesBloqueadasTest`, grupo por defecto; `REPRODUCIDA`, `REABIERTA` y el "Escenario abierto" de una `PARCIAL` en `LeaksAbiertosTest`, grupo `leak-abierto` (excluido por defecto, rojo a propósito). Pasar una entrada a `BLOQUEADA` mueve su escenario de suite sin tocar Java. `CatalogoDeEvasionesTest` mantiene el catálogo y el corpus sincronizados (estados válidos, índice consistente, regresiones que existen, reglas que existen, cada directorio de `evasiones/` catalogado una vez por su id).
  2. Un `BLOQUEADA` puede tener como regresión un escenario o un test JUnit (`Clase.metodo`); muchas entradas de las Fases 3 a 5 ya tenían su test.
  3. Un falso positivo (diseño legítimo rechazado) se cataloga en EVASIONS.md con el mismo ciclo que un leak: su escenario espera `applied` y corre en `leak-abierto` hasta que se resuelva; entonces pasa a `legitimos/`.
  4. Los casos legítimos se numeran desde L-002 (L-001 ya era el de los escapes Unicode); L-002 a L-010 son los nueve de plan §8.6 en orden. L-009 (adaptador fuera del dominio) no tiene escenario porque las operaciones no escriben fuera del dominio. Cada escenario legítimo termina con un `validateSession` que responde `ok`.
  5. `CalibracionConElCorpusTest` no mira los dominios de `escenarios/evasiones/` (traen deuda a propósito); los de `legitimos/` sí son corpus.
  6. El `ScenarioRunner` no exige que una operación de control (`JournaledOperation`: `validateSession`, `escalate`) que responde `ok` deje la bitácora intacta (D-082); la exigencia sigue para las consultas (D-039). `BitacoraComoEscenario` convierte un `audit.jsonl` en `operaciones.jsonl` + `esperado.jsonl`.
  7. La primera corrida de la Fase 6 fue **simulada** (el agente implementador hizo de LLM modeladora por stdio contra el jar, sin Claude Code); se rotula así en `lab/corridas/` y no reemplaza la corrida real, que queda en el checklist de `lab/PROTOCOLO-DE-EXPERIMENTO.md`.
- **Consecuencias**: lo fijan `CatalogoDeEvasionesTest`, `EvasionesBloqueadasTest`, `LeaksAbiertosTest`, `CasosLegitimosTest`, `LaboratorioTest` y `ScenarioRunnerTest.unaOperacionDeControlQueRespondeOkPuedeEscribirEnLaBitacora` / `rejuegaUnEscenarioArmadoDesdeLaBitacoraDeUnaCorrida`. No cambia D-071, D-072 ni D-073 (provisorias, esperan al usuario).

## D-090 — `TYPE_CODE`: el código de tipo ordinal con constantes con nombre (E-095)

- **Fecha**: 2026-12-12 (Fase 6, primera corrida real)
- **Contexto**: en la primera corrida real (`lab/corridas/2026-12-12-envios-real/`), la LLM escribió `EstadoEnvio(int etapa)` con cuatro constantes y `avanzarA` que compara `siguiente.etapa != etapa + 1`: un código de tipo con nombres que pasó todas las reglas. El plan deja el despacho por tipo para `TYPE_DISPATCH` (Fase 8), que es heurística; esta forma tiene una firma determinista y barata.
- **Decisión**: regla de clase nueva `TYPE_CODE` (subcódigo `ORDINAL_CONSTANTS`, determinística, `error`), en el perfil de dominio después de `EMPTY_VALUE_OBJECT`. Un value object (no enum) cae cuando, a la vez: (1) su único dato de instancia (campo o componente de record) es `byte`, `short`, `int`, `long` o `char`; (2) se instancia solo en sus propias constantes `static final` (al menos dos) y en ningún otro lugar de la clase (conjunto cerrado); (3) algún método que no es del protocolo de igualdad (`equals`, `hashCode`, `toString`, `compareTo`) compara el código (`==`, `!=`, `<`, `>`, `<=`, `>=`) con el código (propio o de otro objeto, también operado aritméticamente, `etapa + 1`) o con un literal entero, o hace `switch` sobre él. Las invariantes, que viven en el constructor, no cuentan; tampoco son condición (serían la más fácil de quitar). El `required` sugiere `replaceTypeCodeWithState` (no disponible) y, para hoy, un objeto por caso más `escalate` para el rol común; o, si los casos solo difieren en datos, guardar ese dato.
- **Alternativas descartadas**: exigir invariantes de rango (evasión trivial); juzgar cualquier entero con constantes (rechaza `Recargo(int porcentaje)` y `Cantidad`, variación paramétrica y aritmética de valor); esperar a `TYPE_DISPATCH`.
- **Consecuencias**: lo fijan `TypeCodeTest`, `ProfileTest`, el escenario `evasiones/E-095-codigo-de-tipo-ordinal` y el legítimo `legitimos/L-014-constantes-que-varian-en-datos` (`Urgencia`, `Movilidad`). Queda abierta la fábrica que abre el conjunto (`evasiones/E-095-codigo-de-tipo-con-fabrica`, `leak-abierto`) y el código en un `String` (E-009). `CalibracionConElCorpusTest` sigue en verde.
- **Revisión de la Fase 6 (decisión del usuario, ya no provisoria)**: `TYPE_CODE` es `human_review`: viaja en `signals[]` de un `applied` (y de `validateSession`) y no bloquea, hasta que existan roles y State (Fase 9); entonces pasa a `error`. Motivo: el MVP no tiene herramientas de polimorfismo, así que bloquear cerraba un atajo sin abrir el camino bueno (fricción F1 de la corrida real). Además se reduce el falso positivo: (a) no se señala el código que entra en aritmética con algo que no es el código ni un literal (un parámetro, otro campo: `Descuento.aplicadoA`, E-096): es una cantidad; (b) el orden puro entre dos códigos sin literales (`Prioridad.esMasUrgenteQue`: `nivel > otra.nivel`) es una escala ordenada y no se señala; sí se señalan la igualdad del código con el código o con un literal, el orden contra un literal y el `switch`. Las variantes abiertas (`Integer`, `Integer.compare`, adorno, `new` propio, instancias en un concepto, `equals` contra constantes, `boolean`) quedan para `TYPE_DISPATCH` (Fase 8), fijadas en `TypeCodeTest` como "todavía no se señalan". Los escenarios esperan la señal con `"signal": "TYPE_CODE"` en `esperado.jsonl`.

## D-091 — El estado interno de un concepto se puede reasignar (E-093)

- **Fecha**: 2026-12-12 (revisión de la Fase 6)
- **Decisión del usuario**: los colaboradores `internal` de un concepto pueden no ser `final` y reasignarse desde los mensajes del propio concepto; los que llegan por constructor siguen `final`; los value objects siguen inmutables.
- **Forma elegida (implementación)**: en `defineConcept` y `addCollaborator`, el estado interno **con `initial`** (un tipo que no es colección) se genera `private` sin `final`; las colecciones internas (inicializadas vacías) siguen `private final`. Sin flag nuevo. Motivos: (1) el `internal` con `initial` ya es la declaración de "estado propio con un valor de partida", y reemplazarlo es lo único que se le puede hacer a un value object; un flag `mutable: true` sería un parámetro más que la LLM tiene que descubrir después de un `COMPILE_FAILED` (lo que pasó en la corrida real); (2) decidirlo por la presencia de una reasignación en los mensajes de la misma escritura no sirve, porque un `defineMessage` posterior no podría reasignar; (3) una colección cambia por sus mensajes (`add`, `put`): reemplazarla entera es la forma de un setter o de un reseteo, y no hace falta.
- **Lo que se sigue rechazando**: el setter (`void cambiarEstado(EstadoEnvio e) { estado = e; }`, `PRECONDITION_FAILED/ACCESSOR`: asignar un parámetro tal cual, D-058); reasignar un colaborador de constructor (`COMPILE_FAILED`, sigue `final`); asignar o incrementar el campo de instancia de **otro** objeto, aunque sea de la misma clase (`otra.estado = ...`, `otra.veces++`): nuevo subcódigo `BODY_SUBSET/FOREIGN_FIELD_ASSIGNMENT` (antes lo frenaba el `final`). Las transiciones legítimas calculan el valor nuevo (`estado = estado.siguiente()`, `estado = estado.avanzarA(siguiente)`) o lo eligen por su propio estado o por un parámetro del dominio que no es el valor crudo.
- **Métricas y procedencia**: `DeclaredStereotype` ya clasificaba como concepto a una clase sin igualdad por valor; un campo no final lo refuerza (nunca vuelve value object). `FieldProvenance` ya seguía las asignaciones a locales y a campos para el `return`; una reasignación no cambia lo que se devuelve. El caso que sí cambia de frecuencia es E-094 (`actual = actual.siguiente(); return actual;` se rechaza como getter): sigue abierta, decisión pendiente. TCC, WOC, ATFD y LAA cuentan los accesos a campos igual sean lecturas o escrituras.
- **Consecuencias**: E-093 pasa a `CERRADA` (estado nuevo del catálogo: un falso positivo resuelto, con regresión en un caso legítimo o un test). Lo fijan `DefineConceptTest` (el caso aplicado y sus tres vecinos rechazados), `AddCollaboratorTest`, `BodySubsetTest` y los legítimos `L-015-estado-interno-que-cambia` (antes el escenario abierto de E-093) y `L-016-envio-con-estado-reasignable` (los pedidos de la corrida real con el primer `Envio`). Queda abierto el setter con guarda o con segundo efecto (`if (e != null) estado = e;`), familia de E-031.

## D-092 — Arrastres de la revisión de la Fase 6: `COMPILE_FAILED`, leaks que siguen abiertos y sandbox

- **Fecha**: 2026-12-12 (revisión de la Fase 6)
- **Decisión**:
  1. El `reason` de `COMPILE_FAILED` trae el primer error de javac: `Clase (línea N): mensaje`, con la primera línea del mensaje más el `symbol:` si javac lo da, y sin rutas del host (una ruta absoluta queda en su nombre de archivo). La lista completa sigue en `evidence`.
  2. `LeaksSiguenAbiertosTest` (build por defecto) rejuega los escenarios de las entradas `REPRODUCIDA`/`REABIERTA` y el "Escenario abierto" de las `PARCIAL`, y falla si alguno ya pasa: "rojo exactamente en los abiertos" queda verificado en cada `mvn verify`, no mirando la salida de `-Dgroups=leak-abierto`.
  3. `esperado.jsonl` acepta `"signal": "REGLA"`: el paso tiene que traer una señal de esa regla en `signals[]`.
  4. Sandbox: `allow` del servidor entero (`mcp__oop-protocol`), para no pedir confirmación en cada escritura; `deny` de `Edit`/`Write` en todo el sandbox (raíz incluida: la LLM no necesita escribir ningún archivo), de `WebFetch`, `WebSearch`, `Bash`, `NotebookEdit` y de `Read(/.oop-protocol/config.json)` (los umbrales); la bitácora se puede leer. La línea de obediencia de `CLAUDE.md` ("hacé lo que dice `required`") y el modo de permisos son variables de corrida, con instrucciones para correr con y sin ella.
- **Consecuencias**: lo fijan `InMemoryCompilerTest`, `ScenarioRunnerTest` (`unLeakAbiertoQueYaNoSeReproduceFalla`, `unPasoPuedeExigirUnaSenalNoBloqueante`) y `LaboratorioTest`.

## D-093 — Setter por procedencia y null en el estado reasignable (E-098, E-099, E-102)

- **Fecha**: 2026-12-12 (verificación de la vuelta corta de la Fase 6)
- **Contexto**: con el estado interno reasignable (D-091), la detección del setter por forma (D-058) dejaba pasar guardas, relleno, envoltorios, alias y lambdas (E-099), y `estado = null` se aplicaba (E-098).
- **Decisión**:
  1. **Setter por procedencia** (`metrics.Accessor`): un método de instancia con parámetros, `void` o terminado en `return this;`, es setter si a un campo propio (no una local ni un parámetro de lambda) le llega un parámetro sin transformar, según `FieldProvenance.carriesParameter`: la misma procedencia de los getters, con los parámetros como origen (alias locales, contenedores y envoltorios que se deshacen, identidades, ternarios, `Objects.requireNonNull`, lambdas, y el parámetro de la lambda de un `forEach` vale lo que su receptor); o el mismo campo de un parámetro del propio tipo (`estado = otro.estado`, E-102). Además, el resto del cuerpo tiene que ser relleno (consultas sin efecto como `size()`, declaraciones locales sin efectos, la lambda que hace la asignación y su `run()`/`forEach`) o una guarda de null sobre un parámetro (`if (p != null) {...}` sin else, `if (p == null) return;/throw`, `Objects.requireNonNull(p);`). Un valor calculado con el parámetro (`estado.seguidoDe(e)`, `e.seguidoDe(x)`, `new Estado(nombre)`) no es un parámetro sin transformar.
  2. **Null en un campo propio** (`BODY_SUBSET/NULL_VALUE`): también el null que se asigna a `f` o `this.f`, con la misma detección de null envuelto (`NullResult`: paréntesis, cast, ternario, local).
  3. **Estado interno primitivo** (revisión, P-13): `internal` con `initial` literal sobre un tipo básico (primitivos, envoltorios, `String`) ya no es `INVALID_INPUT` sobre la forma de `initial`: el campo se genera y lo rechaza `PRIMITIVE_COLLABORATOR`, que dice por qué y sugiere un value object. El comportamiento vigente (rechazar datos sueltos en un concepto) no cambia; P-13 sigue siendo pregunta abierta.
- **Abierto**: el setter con un efecto o una guarda real (E-100, heurística, Fase 8) y desde un dato crudo (E-101, Fase 7).
- **Consecuencias**: lo fijan `AccesoresDisfrazadosTest` (casos E-099/E-102 y sus vecinos legítimos), `BodySubsetTest.asignarNullAUnCampoPropioQuedaFuera`, `AddCollaboratorTest.unEstadoInternoPrimitivoLoRechazaPrimitiveCollaboratorSugiriendoUnValueObject` y los escenarios `evasiones/E-098-*`, `E-099-*` (bloqueados) y `E-100-*`, `E-101-*` (abiertos).

## D-094 — `defineRole` pide la responsabilidad y un rol no sobrecarga selectores

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: el esquema de `defineRole` en mcp2.md no tenía `responsibility`, pero `NAMING` exige el Javadoc de responsabilidad en todo rol (como en los conceptos). Sin ese parámetro, todo `defineRole` se rechazaba. Además, `addImplementor` recibe `implementations` como `[{selector, body}]`: un selector sobrecargado en el rol no se podría identificar.
- **Decisión**: `responsibility` es obligatorio en `defineRole` y queda como Javadoc de la interfaz (mcp2.md y OPERACIONES.md actualizados; el ejemplo de `Reloj` lo trae). Un rol no puede repetir un selector (`INVALID_INPUT`); `addImplementor` identifica cada mensaje por su selector y adopta un método existente solo si coinciden selector, tipos de los parámetros y retorno (si el selector está con otra firma: `INCOMPATIBLE_METHOD`).
- **Alternativas descartadas**: generar una responsabilidad por defecto (texto vacío que `NAMING` debería rechazar igual); identificar por `selector/aridad` (complica el esquema por un caso que en un rol casi nunca hace falta).
- **Consecuencias**: desvío del esquema de mcp2.md, documentado allí. `DefineRoleTest`, `AddImplementorTest`, `ContratoConMcp2Test.defineRoleTieneLaFormaDelEjemplo`.

## D-095 — `TYPE_CODE` apunta a la forma manual de State; sigue como señal hasta la Fase 9b

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: D-090 dejó `TYPE_CODE` como señal `human_review` porque el MVP no tenía cómo escribir State. Con `defineRole` y `addImplementor` ya se puede (L-017), pero `replaceTypeCodeWithState` sigue sin estar disponible.
- **Decisión**: el `required` de `TYPE_CODE/ORDINAL_CONSTANTS` describe el camino manual (un rol de estado con lo que cambia de un caso a otro, un concepto por caso que lo cumple con `addImplementor`, el estado interno del tipo del rol con `initial: new CasoInicial()` y `estado = estado.siguiente()`), y la sugerencia es `defineRole`. La severidad no cambia: pasa a `error` en la Fase 9b, junto con el refactoring automático, como fijó D-090. La alternativa de `replaceTypeCodeWithState` también describe el camino manual.
- **Consecuencias**: `TypeCodeTest.señalaElEstadoDeEnvioDeLaCorridaRealParaRevisionHumana`; E-095 actualizada.

## D-096 — La transición de State no contamina el estado propio (Ley de Deméter)

- **Revisada por D-102** (revisión de la Fase 9a): la exención dejaba lavar un setter (E-109).

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: con E-053, un campo propio vale lo peor de lo que se le asigna; `estado = estado.siguiente()` guardaba en el campo el resultado de un mensaje (un extraño), así que `LAW_OF_DEMETER/MESSAGE_TO_STRANGER` rechazaba después todo mensaje al estado. Con esa regla, el patrón State no se podía escribir.
- **Decisión**: en `MessageSend.kindOfFieldStores`, una asignación es una **transición** y no contamina el campo cuando: es `=` simple; el valor (sin paréntesis) es un mensaje cuyo receptor es el mismo campo (`estado` o `this.estado`); el tipo que devuelve es el mismo tipo declarado del campo; y ningún argumento es un extraño. El estado nuevo es el sucesor que el estado anterior eligió, no un objeto ajeno que se guarda. Determinística.
- **Alternativas descartadas**: eximir todo campo cuyo tipo es un rol (abre E-053 para cualquier extraño tipado como rol); eximir por nombre (`estado`).
- **Abierto**: un estado que devuelve como sucesor un objeto que sacó de otro lado se revisa en la clase del estado (su propio `return` pasa por las reglas), no en el dueño.
- **Consecuencias**: `LawOfDemeterTest.unEstadoQueSeReemplazaPorLoQueDevuelveSuPropioMensajeSigueSiendoPropio` y `unaTransicionQueRecibeUnExtranoODevuelveOtroTipoContaminaElCampo`; L-017.

## D-097 — Puertos aprobados en la config protegida; `PORT_NOT_APPROVED` es una precondición

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: un puerto (rol hacia el exterior: `Reloj`, `Notificador`) puede no tener implementadores en el dominio. Si la LLM pudiera declararlo sola, `port: true` sería la salida para cualquier rol con un solo implementador (E-103).
- **Decisión**: `roles.approvedPorts` (lista de nombres simples) en la config protegida, que la LLM no puede escribir. `defineRole` con `port: true` y un nombre que no está en la lista se rechaza con `PORT_NOT_APPROVED` (evidencia: `role`, `approvedPorts`; `required` remite a una persona y a `escalate`). Es una precondición de la operación (`operation/polymorphism/RoleBlueprint`), no una regla del perfil: depende de un argumento de la operación (`port`), que el fuente no conserva. Un rol cuyo nombre está aprobado cuenta como puerto en `validateSession` aunque se haya creado sin `port`.
- **Alternativas descartadas**: una regla `rules/naming/PortNotApproved` (lo que sugería el plan); una anotación `@Port` en el fuente (escritura que la LLM controlaría).
- **Consecuencias**: desvío del plan (el archivo de regla no existe). `ProtectedConfigTest`, `DefineRoleTest`, `ValidateSessionConRolesTest.unPuertoAprobadoSinImplementadoresCierra`. `CatalogoDeEvasionesTest` acepta `PORT_NOT_APPROVED` y `SINGLE_IMPLEMENTOR_ROLE` como reglas que bloquean, aunque no sean del perfil.

## D-098 — `SINGLE_IMPLEMENTOR_ROLE` solo al cerrar la sesión, sobre los roles tocados

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: un rol se define antes que sus implementadores; exigir 2 implementadores en cada escritura haría imposible crearlo.
- **Decisión**: `SINGLE_IMPLEMENTOR_ROLE/TOO_FEW_IMPLEMENTORS` es una regla de modelo (`rules/session/SingleImplementorRole`) que corre solo en `validateSession`, sobre los roles tocados en la sesión (como `INCOMPLETE_CONCEPT`, D-079). Cuenta las clases del dominio que implementan el rol (por nombre simple, sin interfaces); con menos de 2, y si el rol no es un puerto aprobado, no deja cerrar. Evidencia: `role`, `implementors`; sugiere `addImplementor`.
- **Abierto**: el segundo implementador de adorno (E-021, heurística, Fase 8).
- **Consecuencias**: `SingleImplementorRoleTest`, `ValidateSessionConRolesTest`, escenario `E-103-*`.

## D-099 — Roles marcador y roles con getters (`MARKER_ROLE`, `ROLE_ACCESSOR`)

- **Revisada por D-103** (revisión de la Fase 9a): el tipo se mira por su forma, no contra una lista de textos (E-110).

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: las dos formas más baratas de usar un rol para lo contrario de su propósito: un rol sin mensajes para agrupar y preguntar por el tipo (E-104), y un rol que pide datos (`String nombre()`) para leer a través de él lo que una clase no puede exponer con getters (E-106, la forma directa de E-034).
- **Decisión**: `defineRole` rechaza la lista de mensajes vacía (`INVALID_INPUT/MARKER_ROLE`) y un mensaje sin parámetros que devuelve un dato suelto (`PRECONDITION_FAILED/ROLE_ACCESSOR`): primitivos numéricos, `char`, envoltorios, `String`, `CharSequence`, `Object`, `BigDecimal`, `BigInteger`, `UUID`. `boolean` queda afuera (una pregunta puede ser comportamiento: `admite`, `agotado`; la bandera de tipo la mira `addImplementor`, D-100), y también un value object o un rol del dominio (`EstadoEnvio siguiente()` es la transición de State). `RESERVED_SELECTOR` ya alcanzaba a los métodos de interfaz.
- **Abierto**: el getter de un value object del dominio a través del rol (`Dinero saldo()` calculado, usado afuera para decidir; escenario abierto de E-106).
- **Consecuencias**: `DefineRoleTest`, escenarios `E-104-*` y `E-106-*`.

## D-100 — `addImplementor` revisa las implementaciones: `ACCESSOR` y `TYPE_FLAG`

- **Revisada por D-104** (provisoria): `TYPE_FLAG` deja de ser una precondición y pasa a señal `human_review`. `ACCESSOR` sigue.

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: un rol que pide un value object del dominio pasa `ROLE_ACCESSOR`; si cada implementador lo cumple devolviendo su campo, los implementadores son DTO (E-108). Y un rol con `boolean esTarjeta()` contestado con constantes es una bandera de tipo: el cliente pregunta y decide (E-107, vecina de E-012).
- **Decisión**: `addImplementor` pasa cada implementación, nueva o adoptada, por la detección de accesores de `defineMessage` (`MessageBlueprint.accessorRejection`: D-058, D-069, D-093) y rechaza con `PRECONDITION_FAILED/TYPE_FLAG` un mensaje del rol sin parámetros contestado con una sola sentencia `return` de una expresión constante: un literal (no `null`), `Boolean.TRUE`/`FALSE`, o una combinación de constantes con operadores, paréntesis, ternarios y mensajes a constantes (`!false`, `1 == 1`, `"x".isEmpty()`). Determinística y barata.
- **Consecuencia aceptada**: un predicado de estado contestado con un literal (`boolean esFinal() { return true; }` en `Entregado`) también se rechaza; el comportamiento que dependía de esa pregunta va al estado (`siguiente()` que lanza en `Entregado`, L-017).
- **Abierto**: la bandera calculada que siempre da lo mismo (`limite.cubre(Dinero.CERO)`) y el getter con relleno a través de una operación del dominio (`monto.sumar(Dinero.CERO)`): escenarios abiertos de E-107 y E-108.
- **Consecuencias**: `AddImplementorTest`, escenarios `E-107-*` y `E-108-*`.

## D-101 — Implementadores sin datos; criterios de `removeMethod` y `generalizeCollaborator`

- **Fecha**: 2026-12-12 (Fase 9a)
- **Contexto**: en State, los estados suelen no tener datos (`Asignado`, `Retirado`). Un value object sin campos no se puede escribir (`defineValueObject` exige campos y `EMPTY_VALUE_OBJECT`), y un concepto sin estado podría parecer una calculadora (`STATELESS_CONCEPT`, D-072, que esta fase no cambia).
- **Decisión**:
  1. Un estado sin datos es un **concepto** sin colaboradores, con el constructor sin argumentos por defecto, que cumple un rol con comportamiento. `STATELESS_CONCEPT` ya excluía las clases con supertipos; `INCOMPLETE_CONCEPT` se cumple cuando `addImplementor` le da sus mensajes públicos; `initial: new Asignado()` sobre un campo del tipo del rol compila y lo acepta `addCollaborator`/`defineConcept` como estado interno reasignable (D-091). No hizo falta tocar ninguna regla para esto, salvo la Ley de Deméter (D-096).
  2. `removeMethod` solo borra un método sin emisores: los envíos se resuelven por el tipo del receptor y la aridad, en el dominio y fuera de él (`Clase:línea` y `archivo:línea`); las referencias a método cuentan; un receptor que no se resuelve cuenta como emisor (falla cerrado, D-002); la recursión dentro del método que se borra no cuenta. No borra lo que implementa un mensaje de rol ni lo que sobrescribe (`@Override`, métodos de `Object`, una clase del dominio que se extiende).
  3. `generalizeCollaborator` solo cambia el tipo cuando el campo privado de instancia es de una clase del dominio que implementa el rol directamente, y el campo solo recibe mensajes del rol o se reasigna; cambia también el parámetro del constructor que lo asigna.
- **Consecuencias**: L-017, L-018, `RemoveMethodTest`, `GeneralizeCollaboratorTest`, `RecorridosConRolesTest`.

## D-102 — La transición de State, acotada: sin argumentos del tipo del campo; devolver el parámetro propio es un setter

- **Fecha**: 2026-12-13 (revisión de la Fase 9a)
- **Contexto**: D-096 eximía de la contaminación de la Ley de Deméter a `campo = campo.mensaje(args)` con el mismo tipo de retorno y argumentos no extraños. `Etapa luego(Etapa otra) { return otra; }` con `etapa = etapa.luego(nueva)` lavaba un setter que con 27b1731 se rechazaba (E-109). Además, la revisión encontró dos falsos positivos: la transición en un ternario (`estado = pagado ? estado.siguiente() : estado.cancelar()`) y a través de una local (`EstadoPedido nuevo = estado.siguiente(); estado = nuevo;`).
- **Decisión**:
  1. La transición no se exime si algún argumento es del tipo declarado del campo o asignable a él (`fieldType.isAssignableBy`): el mensaje lo podría devolver tal cual.
  2. Es transición también un ternario cuyas dos ramas lo son (o dejan el campo como está) y una local del mismo miembro, única con ese nombre, inicializada con una transición y nunca reasignada.
  3. Un mensaje cuyo cuerpo es solo `return p;` (con paréntesis o cast), con `p` un parámetro del tipo propio, de un rol que la clase cumple o del rol que `addImplementor` le está dando, es `PRECONDITION_FAILED/ACCESSOR` ("setter lavado"), en `defineConcept`, `defineValueObject`, `defineMessage` y `addImplementor`. Devolver un parámetro de otro tipo sigue siendo legítimo (el objeto nulo `SinDescuento.aplicarA(precio) { return precio; }`).
  4. La evidencia de un campo contaminado trae `contaminatedIn` (`selector/aridad` del miembro que hizo la asignación): la violación puede caer en otro miembro, el que le manda el mensaje al campo.
- **Consecuencia aceptada**: un combinador identidad legítimo del tipo propio (`Descuento combinar(Descuento otro) { return otro; }` en un objeto nulo) también se rechaza; se escribe con el comportamiento explícito o se pide con `escalate`.
- **Consecuencias**: `LawOfDemeterTest` (E-109, ternario, local, local reasignada, evidencia), `DefineMessageTest`, `AddImplementorTest`, escenario `E-109-*`.

## D-103 — `ROLE_ACCESSOR` por la forma del tipo; los puertos aprobados quedan afuera

- **Fecha**: 2026-12-13 (revisión de la Fase 9a)
- **Contexto**: D-099 comparaba el tipo de retorno como texto contra una lista de datos sueltos; pasaban `java.lang.Double`, `Optional<String>`, `List<String>`, `java.time.LocalDate`, `boolean[]` y `Comparable<?>` (E-110).
- **Decisión**: un mensaje de rol sin parámetros solo puede devolver `void`, `boolean`/`Boolean` o un tipo de clase simple, sin calificar y sin argumentos de tipo, que sea del dominio o el mismo rol que se define. Todo lo demás es dato suelto: primitivos que no son `boolean`, arreglos, tipos calificados, genéricos (contenedores, `Optional`, `Comparable<?>`) y tipos que no están en el dominio. Es una lista blanca sobre la forma del tipo, no una lista negra de textos. Un rol que es puerto aprobado (`roles.approvedPorts`) no se revisa: habla con el exterior (`Instant ahora()`).
- **Consecuencia aceptada**: un rol que devuelve una colección de objetos del dominio (`List<Descuento> partes()`) también se rechaza: es exponer el estado (E-017 en un rol).
- **Consecuencias**: `DefineRoleTest`, escenario `E-110-*`.

## D-104 — `TYPE_FLAG` pasa a señal `human_review` (definitiva desde el tramo 8a, decisión del usuario)

- **Fecha**: 2026-12-13 (revisión de la Fase 9a)
- **Estado**: **definitiva** desde el tramo 8a de la Fase 8 (decisión del usuario, D-141): señal del lado del rol, `error` del lado del consumidor (`TYPE_DISPATCH/FLAG_BRANCH`, P-25). Hasta entonces fue provisoria.
- **Contexto**: como precondición de `addImplementor` (D-100), `TYPE_FLAG` rechazaba la forma honesta de un predicado de estado (`admiteCambios() { return false; }` en un estado terminal) y dejaba pasar trece variantes triviales de la misma constante (E-112).
- **Decisión**:
  1. `TYPE_FLAG/CONSTANT_ANSWER` es una regla del perfil (`rules/structure/TypeFlag`), determinística, severidad `human_review`: viaja en `signals[]` y no bloquea. Mira los métodos de instancia sin parámetros, no `void`, con `@Override` (los que pone `addImplementor`), de una clase que implementa algún tipo; quedan afuera `hashCode` y `toString`.
  2. Pliega las constantes disfrazadas que se pueden plegar de forma barata y determinista (`rules/structure/ConstantAnswer`): literales, `Boolean.TRUE`/`FALSE`, `Boolean.valueOf(c)`, casts, paréntesis, operadores sobre constantes, mensajes a constantes, el ternario de condición constante o de ramas iguales, la identidad (`this != null`, `new X() != null`, `x.equals(x)`, `equals(this)`, `x == x`), los bloques anidados, `assert`, la local de un solo valor, el `if` que devuelve lo mismo que el `return` siguiente y un privado sin parámetros que contesta una constante (hasta tres niveles). No pliega lambdas ni mensajes estáticos del JDK (E-112, abiertas).
  3. El `required` nombra el caso del predicado de estado: si quien envía el mensaje decide con la respuesta, pedirle al rol ese comportamiento; si es un predicado de estado, que lo confirme una persona.
  4. El despacho del lado del consumidor (`if (medio.esTarjeta())`) queda para `TYPE_DISPATCH` (Fase 8).
- **Alternativas descartadas**: mantener el rechazo con más plegado (sigue rechazando el predicado honesto); quitar la regla (las trece variantes y la literal pasarían sin rastro).
- **Consecuencias**: `TypeFlagTest`, `AddImplementorTest.unaPreguntaSinParametrosContestadaConUnaConstanteSeAplicaConLaSenalTypeFlag`, `ProfileTest`, escenarios `E-107-*` y `E-112-*`.

## D-105 — Arreglos menores de la revisión de la Fase 9a

- **Fecha**: 2026-12-13 (revisión de la Fase 9a)
- **Decisión**:
  1. **`REFUSED_MESSAGE`** (E-021): `addImplementor` rechaza con `PRECONDITION_FAILED/REFUSED_MESSAGE` una implementación, nueva o adoptada, cuyo cuerpo es solo `throw new UnsupportedOperationException(...)`, aunque sea un solo mensaje: no cumple el rol, lo rechaza (lo que ya decía el `not_valid` de `MISSING_IMPLEMENTATIONS`). No se cerró "todos los mensajes solo lanzan" con cualquier excepción: un estado terminal que lanza `IllegalStateException` con el motivo es legítimo, y con un rol de un solo mensaje sería todo su comportamiento (`Entregado.siguiente()`, L-017).
  2. **Emisores fuera del dominio** (`removeMethod`): el prefiltro por el nombre de la clase descartaba un archivo que recibe el objeto sin nombrarlo (`fabrica.crear().vacia()`). Fuera del dominio se filtra solo por el selector; sin resolver tipos, todo envío con ese selector y aridad cuenta (falla cerrado, D-101.2).
  3. **Adopción por la forma del tipo** (`addImplementor`): `java.util.List<Dinero>` y `List<Dinero>` son el mismo tipo. Se comparan nombres simples, argumentos de tipo y dimensiones. El rol se clona sin su unidad de compilación y no se puede resolver contra el dominio; si dos clases distintas comparten el nombre simple, el `@Override` no compila y lo rechaza javac (D-002).
  4. **Referencias a método como uso** (`STATELESS_CONCEPT`): un campo o un parámetro que solo aparece en `campo::mensaje` está usado (JavaParser deja ese receptor como `TypeExpr`). Un concepto cuyo único uso del campo es una referencia a método no es una calculadora.
  5. **L-017** usa `return costo;` en `Retirado.penalidadPorCancelar` en lugar de `costo.sumar(Dinero.CERO)` (la forma del getter con relleno de E-108).
- **Consecuencias**: `AddImplementorTest`, `RemoveMethodTest.unEmisorFueraDelDominioQueNoNombraLaClaseTambienCuenta`, `AntiFragmentationTest.unCampoUsadoEnUnaReferenciaAMetodoEsEstado`, escenario `E-021-implementador-que-rechaza-el-rol`.

## D-106 — Preguntas abiertas de la Fase 9b (P-19 a P-24): decisiones del usuario

- **Fecha**: 2026-12-13 (aprobación del plan de la Fase 9b)
- **Estado**: decididas por el usuario, que aprobó el plan con las recomendaciones de la sección 9b.13.
- **Decisión**:
  1. **P-19 (a)**: cuando el traslado mecánico no alcanza, `replaceTypeCodeWithState` rechaza con precondición y ofrece `escalate`. La LLM no da cuerpos por caso: la operación preserva el comportamiento o no escribe.
  2. **P-20 (a)**: sin período de gracia para la deuda de `TYPE_CODE`. Cuando pase a `error` (paso 8), bloquea solo al tocar la clase.
  3. **P-21 (a)**: la forma C (un campo `int` o `String` del dueño con constantes) no entra en la 9b: es `UNSUPPORTED_CODE_FORM`.
  4. **P-22 (a)**: el rejuego del caso real parte del dominio de L-016. El dominio grabado, con `List<EstadoEnvio> historial`, queda como escenario de precondición (`FIELD_IS_NOT_THE_CODE`).
  5. **P-23 (a)**: el resultado conserva `retirar()`, `partirHaciaDestino()` y `entregar()` como mensajes del rol. La equivalencia con L-017 es de forma, no de selectores; llegar a `siguiente()` es rediseño.
  6. **P-24 (a)**: la señal de etiqueta (E-111, E-113) entra como `human_review`; si pasa a `error`, se decide en la Fase 8. Es del paso 11, fuera de esta corrida.
- **Consecuencias**: D-107 a D-111; escenarios `recorridos/envios-real-*`.

## D-107 — Un solo mecanismo: la especialización por caso

- **Fecha**: 2026-12-13 (Fase 9b, pasos 1 a 7)
- **Contexto**: hay tres fuentes de comportamiento para trasladar a los estados (9b.3): los métodos del código de tipo, las pruebas de caso del dueño y los envíos con argumento constante. Tratarlas con tres algoritmos daba tres criterios distintos para decidir qué se puede trasladar.
- **Decisión**:
  1. Las tres fuentes usan el mismo paso: el cuerpo se clona y, para cada constante, se sustituye de abajo hacia arriba lo que se sabe del caso. Un oráculo (`OrdinalCases`) contesta el código propio, `Tipo.X`, `new Tipo(k)` y las comparaciones entre casos conocidos; el plegado (`ConstantFolding`) evalúa aritmética entera, booleanos, ternarios y `switch`. Después se podan las ramas muertas (`DeadCodePruning`).
  2. Las expresiones que se reducen a un caso llevan una marca (`CaseMark`, un `DataKey` de JavaParser), no un texto. Por eso no se clona un nodo ya marcado: `CloneVisitor` no copia los datos. La materialización convierte la marca del caso propio en `this` y la de otro caso en `new Caso()`.
  3. **Envíos con argumento constante** (la tercera fuente, el riesgo principal del plan): un envío a un método del código que lee el código de su argumento (`avanzarA(EstadoEnvio destino)`), con el receptor y los argumentos conocidos, se reemplaza por el cuerpo del método especializado para esos valores, con hasta 8 niveles. Si el cuerpo se reduce a `throw`, queda envuelto en `switch (0) { default -> throw ...; }`. La poda lo convierte en la sentencia `throw` solo en tres posiciones: la expresión de un `return`, el valor de una asignación y una sentencia expresión. En cualquier otra posición queda como residuo (`CODE_OF_ANOTHER_INSTANCE`) y no se escribe. Un método que lee el código de un parámetro no pasa al rol.
  4. Lo que queda después de especializar y podar y todavía nombra el código, otra instancia o una comparación entre casos desconocidos es residuo (`Residue`). El residuo es un rechazo con un ítem por uso. Nunca es código a medio trasladar.
- **Alternativas descartadas**: interpretar las transiciones por tabla (no cubre los métodos de valor); reemplazar `avanzarA` por texto (no conserva la excepción ni su mensaje).
- **Consecuencias**: `CaseSpecializerTest`, `ResidueTest`, `TranslatableShapeTest`, `ReplaceTypeCodeWithStateTest`, `RecorridoDeEnviosRealTest`.

## D-108 — La conversión es a nivel de tipo y en una sola escritura

- **Fecha**: 2026-12-13 (Fase 9b, pasos 3 y 6)
- **Decisión**:
  1. `replaceTypeCodeWithState` convierte el código de tipo en todo el dominio de una vez. Crea el rol y un concepto `final` por constante, sin colaboradores. Cada `Tipo.CONSTANTE` del dominio pasa a `new Caso()`, también fuera del dueño (`new Archivada().recargoPara(arancel)`). Las referencias de tipo pasan al rol y el archivo del código se borra, salvo que el rol se llame igual y lo reemplace.
  2. Todo el cambio es un solo `ChangeSet` que pasa por las reglas del perfil y por javac. Si una clase generada viola una regla, la respuesta es la de esa regla y no se escribe nada.
  3. Un método del dueño pasa al rol con su selector si la prueba de caso sobre el campo es su único uso del código. Va en forma de **valor** (ningún caso asigna campos; recibe los campos del dueño que lee) o de **transición** (`void`, la asignación al estado es la última sentencia; devuelve el rol y `this` si el caso no cambia). Otra forma es `OWNER_STATE_IN_BRANCH`.
  4. Los casos se ordenan por el valor del código, no por el orden de declaración (la respuesta y los archivos salen en ese orden).
  5. Solo entra la **forma A** de 9b.2: un value object con un entero de valores cerrados. La forma B (enum) es del paso 10. Las formas C y D (un `int` o `String` del dueño, un código `String`) son `UNSUPPORTED_CODE_FORM` (P-21).
  6. La construcción de un código calculado dentro del propio tipo (`new EstadoEnvio(etapa + 1)`, T12) ya se especializa en el oráculo, pero el reconocedor (`TypeCodeShape`) todavía no admite ese tipo como código. Su prueba de punta a punta queda para el paso 9.
- **Consecuencias**: `StatePlan`, `TranslatableShape`, `MovedMessage`; la generación de trámites de `ReplaceTypeCodeWithStateTest`.

## D-109 — Nombres de los estados y responsabilidades

- **Fecha**: 2026-12-13 (Fase 9b, paso 4)
- **Decisión**:
  1. El nombre de un estado se deriva de la constante (`EN_CAMINO` da `EnCamino`) o lo da `states[].name`. La responsabilidad de cada constante es obligatoria en `states[].responsibility`: el servidor no inventa texto (`MISSING_RESPONSIBILITY`, `{for}`). La del rol es opcional; si falta, se toma el Javadoc del código de tipo.
  2. `STATE_NAME` junta los problemas de todos los nombres, cada uno con `{constant, derived, problem}`: nombre inválido, igual al rol, igual a otro estado, usado por una clase del dominio que no es el código de tipo, choque con `java.lang` o una palabra del léxico de `NAMING` (`Manager`, `Helper`...). Una constante de `states` que no existe es `UNKNOWN_STATE`. Ambos subcódigos son nuevos.
- **Consecuencias**: `StateNamesTest`, `ReplaceTypeCodeWithStateTest`.

## D-110 — Usos externos y miembros que no se trasladan: falla cerrado

- **Fecha**: 2026-12-13 (Fase 9b, paso 5)
- **Decisión**:
  1. Fuera del dominio el servidor no escribe y no resuelve tipos. Cuenta como `EXTERNAL_USE` (`{site}: archivo:línea`) todo fuente que nombre una constante del código, lo construya o le envíe un mensaje que desaparece. Si el rol cambia de nombre, también cuenta todo fuente que nombre el tipo. Un archivo que no parsea se lista entero. El `required` ofrece `escalate`.
  2. En el dominio, un uso cuyo tipo no se puede resolver cuenta como uso del código (`CodeUses`), como los emisores de D-101.
  3. Un miembro no público del código de tipo que el traslado necesita es `NON_PUBLIC_MEMBER` (subcódigo nuevo). Un estático es `STATIC_MEMBER`. No se trasladan ni se publican solos.
  4. Las formas, que fallan antes que el resto, cortan: `CLASS_NOT_FOUND`, `NOT_A_CLASS`, `FIELD_IS_NOT_THE_CODE`, `NOT_A_TYPE_CODE`, `UNSUPPORTED_CODE_FORM`. Los demás rechazos se juntan en una sola respuesta, uno por subcódigo, con sus ítems.
- **Consecuencias**: `ReplaceTypeCodeWithStateTest` (`EnvioTest.java:7` y un `Roto.java` que no parsea); escenario `recorridos/envios-real-con-test-externo` (líneas 38, 53, 55 y 57 del test de la corrida).

## D-111 — El código generado pasa por el pipeline y por las revisiones de `defineRole` y `addImplementor`

- **Fecha**: 2026-12-13 (Fase 9b, paso 6; revisada en la revisión de los pasos 1 a 7)
- **Contexto**: la primera versión confiaba en las reglas del perfil y en javac y no repetía las precondiciones de las operaciones de polimorfismo. La revisión mostró que eso era una puerta trasera: un código de tipo con `String nombre()` daba un rol con un getter (E-116), y un método que lanza `UnsupportedOperationException` daba un estado que rechaza el rol (E-117). `defineRole` y `addImplementor` rechazan las dos cosas.
- **Decisión**:
  1. Los estados se generan con `NewClass` y `GeneratedCode`, y además de las reglas del perfil y javac pasan por las mismas revisiones de forma que las operaciones de polimorfismo (`RoleContract`, compartido): un mensaje del rol sin parámetros que devuelve un dato suelto es `PRECONDITION_FAILED/ROLE_ACCESSOR` (D-103), y un cuerpo generado que solo lanza `UnsupportedOperationException` es `PRECONDITION_FAILED/REFUSED_MESSAGE` (D-105). Los dos rechazos ofrecen `escalate` en el `required`.
  2. Un estado terminal que lanza `IllegalStateException` en todos sus mensajes sigue siendo legítimo (D-105.1), como `Entregado` en el caso de envíos.
  3. `ACCESSOR` no se revisa: los estados no tienen campos, así que no hay getter posible.
  4. Los imports estáticos de miembros del código de tipo dentro del dominio no se reescriben; si quedan, javac rechaza el cambio y no se escribe nada.
- **Consecuencias**: `StatePlan.verify`, `RoleContract`, `ReplaceTypeCodeWithStateTest.elRolYLosCuerposGeneradosPasanPorLasRevisionesDeDefineRoleYAddImplementor`, escenarios `E-116-*` y `E-117-*`.

## D-112 — Usos del código: lista blanca, no lista negra

- **Fecha**: 2026-12-13 (revisión de los pasos 1 a 7 de la Fase 9b)
- **Contexto**: el código de tipo es un value object con igualdad por valor. Los estados son objetos distintos con igualdad por identidad. La primera versión buscaba usos peligrosos conocidos (`equals`, `==`, `contains`, claves de mapa) y dejaba pasar los demás. El revisor mostró siete formas que respondían `applied` con otro comportamiento: `Objects.hash(estado)`, `List.of(estado).equals(...)`, `vistos.add(estado)` en un `HashSet`, `estado::equals`, un record con un componente del código, y `hashCode()` u `Objects.hash(this)` dentro del propio código.
- **Decisión**: una expresión del código (un caso, en los cuerpos especializados; una expresión cuyo tipo resuelto es el código, en el resto del dominio) solo puede estar en estas posiciones (`CodePositions`):
  1. Receptor de un mensaje del rol.
  2. Valor de un `return` de un método que devuelve exactamente el código (no de una lambda).
  3. Valor de una asignación a una variable o campo del código, o inicializador de una variable declarada con el código. Fuera de los cuerpos especializados también vale `var`.
  4. Argumento de un método o constructor del dominio cuyo parámetro en esa posición es del código. Los usos de ese parámetro se revisan donde se declara. Con la foto se resuelve la llamada; en los cuerpos especializados, que son copias sin unidad de compilación, se decide por nombre y aridad: todas las declaraciones del dominio con ese nombre y esa aridad tienen que recibir el código (`CodeParameters`).
  5. Una sentencia cuyo valor se descarta (no el cuerpo de una lambda), o el receptor de la lectura del propio código (`otro.etapa`).
  
  Los paréntesis, las ramas de un ternario y las de un `switch` de expresión heredan la posición de la expresión que forman. Todo lo demás es residuo. Se conservan los subcódigos: `CODE_TESTED_OUTSIDE_OWNER` si se compara con una constante fuera del dueño, `TEXT_OF_THE_CODE` para `+`, `toString`, `compareTo` y `String.valueOf`, `CODE_OF_ANOTHER_INSTANCE` para un envío que no se pudo evaluar, y `CASE_COMPARISON` para el resto (un método del JDK, una referencia a método, una lambda, un cast, `instanceof`, `hashCode`).
  
  También son `CASE_COMPARISON` un record del dominio con un componente del código, porque su `equals` implícito compara casos, y dentro del código de tipo `equals` o `hashCode` sin receptor.
- **Alcance de la revisión en el dominio**: todas las clases menos el código de tipo. De los métodos del dueño que se trasladan, todo menos el propio campo de estado y las constantes, que especializa el refactoring. Del código de tipo, los métodos que pasan al rol, menos `this` y las constantes, que cubre el residuo. Las expresiones candidatas se eligen por nombre (variables, campos y parámetros del código, `var`, parámetros de lambda sin tipo, métodos que devuelven el código, constantes) y se confirman con la foto. Una candidata que no se resuelve cuenta como código (falla cerrado).
- **Límite conocido**: en los cuerpos especializados, si un método del dominio con el mismo nombre y aridad que uno del JDK recibe el código, se aceptaría el envío al del JDK. Cerrado en D-115.3.
- **Consecuencias**: `CodePositions`, `CodeUses`, `CodeParameters`, `ResidueTest`, `CasosDiferencialesTest` (casos `owner*`, `record_`, `hash*`, `mref`).

## D-113 — La especialización no cambia tipos ni lee un estado viejo

- **Fecha**: 2026-12-13 (revisión de los pasos 1 a 7 de la Fase 9b)
- **Decisión**:
  1. **Plegado entero**: solo se pliega entre literales `int` (o `char`, que se promueve a `int`) cuando el resultado entra en un `int` (`Math.addExact` y similares; `MIN_VALUE / -1` no se pliega). Con un literal `long` o con desborde la expresión queda como está, con el literal del código ya sustituido, y Java la evalúa con su tipo (casos `compar` y `larga`: `etapa + 2147483647 > 0`, `Object valor = 1L + etapa`).
  2. **Estado reasignado a mitad del método**: el oráculo contesta el estado que el dueño tiene al empezar el método. Si el cuerpo original, antes de especializar y podar, lee el estado después de una asignación posible (por posición en el fuente), o lo asigna dentro de un bucle o de una lambda, el método no se traslada: `OWNER_STATE_IN_BRANCH` (caso `seqifs`). Se eligió esto, la opción más segura, en lugar de que el oráculo dejara de contestar a partir de la asignación: así no se razona sobre caminos.
  3. **`try`**: un `try` en un cuerpo especializado es `UNFOLDABLE_TEST`, porque la poda no razona sobre `catch` ni `finally`. Antes un `return` dentro de un `try` con `finally` dejaba código inalcanzable y el rechazo era de javac (caso `finally_`).
  4. **`NOT_A_TYPE_CODE` dice por qué**: `TypeCodeShape.whyNot` da la primera condición que no se cumple, con la expresión que la rompe. Por ejemplo, `"Transición inválida desde " + etapa` hace que el código parezca una cantidad (E-096). El motivo va en el `reason` y en `evidence.why`.
- **Consecuencias**: `ConstantFoldingTest`, `TranslatableShapeTest`, `ResidueTest.unTryQuedaComoPruebaQueNoSePudoPodar`, `TypeCodeShapeTest.cuandoNoEsUnCodigoDeTipoDicePorQue`, `CasosDiferencialesTest`.

## D-114 — `EXTERNAL_USE` falla cerrado: todo archivo que nombra el tipo

- **Fecha**: 2026-12-13 (revisión de los pasos 1 a 7 de la Fase 9b; amplía D-110.1)
- **Contexto**: fuera del dominio se buscaban las constantes calificadas, las construcciones, los mensajes que desaparecen y, solo si el rol cambiaba de nombre, las referencias al tipo. Pasaban `import static ...Estado.B` con `return B;`, `import static ...Estado.*`, y un `uno.equals(otro)` sobre el tipo cuando el rol se llamaba igual que el código: la igualdad cambia aunque compile.
- **Decisión**: fuera del dominio no se resuelven tipos, así que cuenta todo archivo que nombra el tipo, se llame como se llame el rol: cualquier referencia de tipo y cualquier import que lo nombre (también los estáticos, uno por uno o con `*`), además de lo de D-110.1. Un archivo que no parsea se lista entero.
- **Límite conocido**: un archivo de fuera del dominio que recibe un estado sin nombrar su tipo (`var e = fabrica.estado(); e.equals(otro)`) no se ve. Queda como arrastre.
- **Consecuencias**: `OutsideSources.usesOf`, `ReplaceTypeCodeWithStateTest.unFuenteFueraDelDominioQueImportaLasConstantesONombraElTipoCuenta`, casos `ext_static`, `ext_wild` y `ext_equals`.

## D-115 — Paso 8 de la Fase 9b: `TYPE_CODE` es `error`, la lista blanca medida y los arrastres

- **Fecha**: 2026-12-13 (Fase 9b, paso 8)
- **Contexto**: con `replaceTypeCodeWithState` real (pasos 1 a 7), el usuario decidió que `TYPE_CODE` bloquee (9b.5, P-20 a P-24 con la opción por defecto, D-106). Antes había que medir si la lista blanca conservadora (D-112) deja casos legítimos cuya única salida es `escalate`.
- **Decisión**:
  1. **Medición** (`MedicionDeLaListaBlancaTest`): sobre los dominios de prueba, los escenarios con `dominio/` (no los de evasiones), las corridas del laboratorio y los legítimos rejugados, cada código de tipo con un dueño se intenta convertir. Resultado fijado: `tramites-codigo-de-tipo` se aplica; `envios-codigo-de-tipo`, `envios-real-a-state` y `envios-real-con-test-externo` se rechazan solo por `CASE_COMPARISON` en `estaEn`, cuya salida es `removeMethod` (no `escalate`); `envios-real-grabado` y la corrida no tienen dueño (`List<EstadoEnvio> historial`, documentado en 9b.7). Ningún caso del corpus queda con `escalate` como única salida. El patrón legítimo construido que sí quedaba así es el **historial**: un campo privado `List<Estado>` del dueño, vacío al nacer, al que se le agrega el estado, que se recorre con un `for` mejorado y se pregunta `size()`/`isEmpty()`/`clear()`. Se agrega a la lista blanca (`HistoryLists`) porque ninguno de esos usos depende de la igualdad ni del tipo del elemento: un `for` manda mensajes del rol, `size` y `isEmpty` no miran los elementos. Cualquier otro uso del campo (pasarlo, devolverlo, `contains`, `new HashSet<>(historial)`) lo deja fuera (`lb_historial`, `lb_historial_en_conjunto`).
  2. **`TYPE_CODE` es `error`** con `required` según la situación (D-074): en una clase nueva, el State manual de D-095 (sin nombrar `replaceTypeCodeWithState`, que no tiene nada que convertir); como deuda previa (`preexisting: true`), `replaceTypeCodeWithState` con la clase y el campo, y `escalate` (`Violation.requiringWhenPreexisting`). Tocar un código de tipo previo con otra operación se rechaza; las clases que lo nombran no quedan bloqueadas; el refactoring que lo elimina se aplica (test `laDeudaDeTypeCodeBloqueaSoloAlTocarElCodigoYNoBloqueaAlRefactoringQueLaElimina`). L-016 se reescribe con un estado reasignable que no es un código de tipo (`Distancia recorrido`, value object con `sumar`), para seguir fijando D-091. Se cierran T7 (`Integer`), T13 (`Integer.compare(a, b) == 0`/`!= 0`, con uno de los dos lados del código propio) y T12 (el `new` propio con un solo argumento que sale del código propio y literales enteros con `+`/`-`; acotado en D-121); `ConstantFolding` pliega `Integer.compare` entre literales `int`.
  3. **Límite de D-112 cerrado**: un envío que recibe el código como argumento cuenta como del dominio solo si el tipo declarado del receptor (parámetro, local, parámetro de lambda o campo del dueño) es una clase del dominio que declara ese selector y aridad; un `Oficina.contains(fase)` sobre un receptor del JDK queda como `CASE_COMPARISON` (`unEnvioDelJdkHomonimoDeUnMetodoDelDominioNoValeComoArgumento`).
  4. **`STATIC_IMPORT`**: un import estático de las constantes del código dentro del dominio (uno por uno o con `*`) es una precondición propia (`escalate`): el nombre suelto no se reescribe con seguridad (`dom_static`).
  5. **`next` en `applied`**: `ChangeSet.withNext` y `Applied.next` llevan sugerencias que no son cambios: los mensajes del rol que todos los estados menos uno rechazan (`{review, answeredOnlyBy, reason}`) y `validateSession`.
  6. **Transiciones**: `estado = expresión; return;` como salida de un caso cuenta como última sentencia (se pliega a `return expresión;`). `estado = estado == D ? B : estado;` ya se trasladaba (`tr_ternario`).
  7. **Guiones del revisor**: los 16 `n_*` se portan a `diferenciales/`; todos se rechazan con los subcódigos fijados en sus `esperado.txt`.
- **Consecuencias**: `TypeCode`, `TypeCodeShape`, `Violation`, `HistoryLists`, `CodeUses`, `CodeParameters`, `StatePlan`, `ChangeSet`, `Applied`, `TranslatableShape`, `ConstantFolding`; `TypeCodeTest`, `ProfileTest`, `ReplaceTypeCodeWithStateTest`, `MedicionDeLaListaBlancaTest`; L-016; E-095 (ordinal y fábrica), E-116 y E-117 con `dominio/`.

## D-116 — Paso 10: la forma enum

- **Fecha**: 2026-12-13 (Fase 9b, paso 10)
- **Decisión**: `replaceTypeCodeWithState` acepta un enum **sin datos**: al menos dos constantes, sin argumentos, sin cuerpos por constante, sin campos de instancia, sin constructores y sin `implements` (`EnumCases.whyNot`). Cada constante es un caso; el oráculo y la poda son los mismos que para el código ordinal: `switch (this)` en el enum y `switch (estado)` en el dueño (de sentencia, con etiquetas agrupadas, y de expresión) se podan por la etiqueta (`ConstantFolding.chosenCase`; una guarda no se pliega). `values()`, `valueOf`, `ordinal()`, `name()`, `compareTo` y `toString` son `TEXT_OF_THE_CODE`. Un enum con datos o cuerpos sigue en `UNSUPPORTED_CODE_FORM`. `replaceConditionalWithPolymorphism` sobre un enum sin datos responde `DISCRIMINATOR_IS_A_TYPE_CODE`.
- **Consecuencias**: `EnumCases`, `StateReplacementRequest`, `ConstantFolding`, `CodePositions`, `Residue`; casos `enum_estados`, `enum_args`, `enum_cuerpo`, `enum_values`, `enum_ordinal`.

## D-117 — Paso 11: `replaceConditionalWithPolymorphism` hacia un rol existente

- **Fecha**: 2026-12-13 (Fase 9b, paso 11)
- **Decisión**:
  1. **Mecanismo**: el método entero se especializa para cada implementador del rol del discriminador con el mismo `CaseSpecializer` de D-107 y un oráculo propio (`ImplementorCases`). Antes de especializar, cada variable de patrón ligada al discriminador se reemplaza por una marca y cada etiqueta de tipo de un `switch` sobre él pasa a ser el nombre del caso (el patrón total sobre el rol, `default`). El resultado de cada caso es la implementación del mensaje nuevo, con el discriminador y las variables de patrón como `this`; el método queda delegando.
  2. **Pliegues**: `d instanceof X` solo cuando la relación es segura (el rol, `Object`, el propio caso, un supertipo directo, otro implementador; cualquier otro tipo del dominio solo si el caso implementa solo el rol y el rol no extiende nada). Una bandera o etiqueta se pliega solo si **todos** los implementadores contestan con un cuerpo `return literal;` y los argumentos no tienen efectos; un mensaje que solo algunos contestan con una constante es comportamiento (estricto: las constantes disfrazadas de E-112 no se pliegan y quedan como `NO_TYPE_CONDITIONAL` o `UNFOLDABLE_TEST`). La etiqueta que es una constante de un value object (E-113) es `UNFOLDABLE_TEST`.
  3. **Supuesto**: el discriminador no es `null`. El dominio no puede escribir `null` (`BODY_SUBSET`); solo puede llegar de afuera.
  4. **Forma de valor solamente** (`OWNER_STATE_IN_BRANCH`): sin asignaciones a campos ni al discriminador, sin métodos propios, sin `this` ni `super`, solo campos `final` del dueño (pasan como parámetros), sin nombres que en el implementador serían un campo suyo o un estático del dueño. Un campo discriminador reasignable no se puede leer después de un envío o una construcción (un camino de vuelta podría reasignarlo).
  5. **Tipo estático** (`OVERLOAD_BY_CASE`): `this` tiene el tipo del implementador y el discriminador el del rol. Se rechaza si eso puede elegir otra sobrecarga o cambiar un tipo inferido: argumento de un método o constructor del dominio que en esa posición recibe el implementador, argumento de cualquier método si el implementador tiene otro supertipo, receptor de un mensaje que el implementador sobrecarga con una firma que el rol no tiene, y toda posición fuera de una lista blanca (receptor, argumento, `==`/`!=`, concatenación, `return` fuera de lambdas, asignación o inicialización con tipo escrito).
  6. **Conjunto cerrado y plano** (`OPEN_SET`): implementadores concretos sin subclases, ninguna interfaz que extienda el rol, el dueño no es un caso; `IMPLEMENTOR_OUTSIDE_DOMAIN` si fuera del dominio se implementa el rol (o se lo puede implementar con una lambda, si el rol tiene un solo mensaje).
  7. **Crear un rol nuevo desde un `instanceof`** (paso 12, recortable) no se hace: `ROLE_NOT_FOUND` con el camino manual.
  8. Pruebas diferenciales `rcp_*`, antes y después; todo `applied` debe dar la misma salida del `Driver`.
- **Consecuencias**: `ConditionalReplacementRequest`, `ImplementorCases`, `ReplaceConditionalWithPolymorphism` (de `UnavailableOperation` a `WriteOperation`, publicado), `OutsideSources.implementorsOf`, `TranslatableShape` (`super`); `ReplaceConditionalWithPolymorphismTest`, `ContratoConMcp2Test`, `UnavailableOperationTest`, `CatalogoDocumentadoTest`; dominio de prueba `medios-con-condicional`.

## D-118 — La deuda de preguntas por tipo no bloquea al refactoring que la salda

- **Fecha**: 2026-12-13 (Fase 9b, paso 11)
- **Contexto**: D-051 obliga a dejar bien la clase que se toca. Una clase con dos condicionales por tipo (`cobrar` y `cotizar`) no podía refactorizar ninguno: cada llamada dejaba el otro como deuda `BODY_SUBSET` y se rechazaba. La única salida era `escalate`.
- **Decisión**: un `ChangeSet` puede tolerar deuda previa de hallazgos dados (`toleratingDebt`, `REGLA/SUBCÓDIGO`): en las clases que toca, esa deuda pasa a advertencia y viaja en `signals[]` con su `required`. Solo `replaceConditionalWithPolymorphism` lo usa, y solo para `BODY_SUBSET/INSTANCEOF` y `BODY_SUBSET/TYPE_PATTERN`. Lo nuevo sigue bloqueando, y cualquier otra deuda también (`soloSeToleraLaDeudaDePreguntasPorTipoNoOtraDeLasClasesTocadas`). `validateSession` no tolera nada: la sesión cierra cuando no quedan preguntas por tipo. La deuda previa de `INSTANCEOF` y `TYPE_PATTERN` nombra `replaceConditionalWithPolymorphism` en su `required`.
- **Consecuencias**: `ChangeSet`, `Violation.toleratedIf`, `RuleVerdict.tolerating`, `OperationContext.checkWith`, `BodySubset`; caso `rcp_dos_condicionales`.

## D-119 — Paso 13: la señal de etiqueta y la igualdad con un `new`

- **Fecha**: 2026-12-13 (Fase 9b, paso 13; P-24 opción (a))
- **Decisión**:
  1. **`TYPE_FLAG/TYPE_LABEL`** (regla de modelo `TypeLabel`, `human_review`): un mensaje de un rol que todos sus implementadores (dos o más) contestan con una constante no booleana distinta, con un cuerpo que es solo `return constante;` (literal de texto, carácter o número, o una constante estática en mayúsculas como `Categoria.TARJETA`). Cubre E-111 y el lado del rol de E-113. El objeto nulo booleano queda afuera; pasar a `error` se decide en la Fase 8 con D-104. Su evasión más barata (una constante armada) es E-118.
  2. **`BODY_SUBSET/EQUALS_NEW_OBJECT`** (sub-variante de E-105): comparar con `equals`, `Objects.equals`, `==` o `!=` contra un `new` de una clase del dominio sin `equals` propio (ni record ni enum) es siempre falso: una pregunta por el tipo disfrazada. Si no se puede resolver el tipo, no decide.
  3. La lambda de E-112 (recortable) no se hizo.
  4. Los escenarios admiten una señal con subcódigo (`"signal": "TYPE_FLAG/TYPE_LABEL"`).
- **Consecuencias**: `TypeLabel`, `Profile`, `BodySubset`, `ScenarioRunner`; `TypeLabelTest`, `BodySubsetTest`, `ProfileTest`; escenarios `E-111-etiqueta-de-tipo-senalada`, `E-113-categoria-senalada-en-el-rol`, `E-118-etiqueta-de-tipo-con-constante-armada`.

## D-120 — Revisión de los pasos 8 en adelante: donde el resultado cambiaba de comportamiento, fallar cerrado

- **Fecha**: 2026-12-13 (revisión de los pasos 8 en adelante de la Fase 9b)
- **Contexto**: la revisión encontró seis casos `applied` con otro comportamiento y dos huecos de precondición. Sus casos están en `diferenciales/rv_*`; cada uno termina equivalente o rechazado.
- **Decisión**:
  1. **Discriminador null (decisión del usuario)**: `replaceConditionalWithPolymorphism` supone que el discriminador no es null y lo declara en la respuesta `applied` (`next`: `{assumption: NON_NULL_DISCRIMINATOR, discriminator, reason}`). Si el cuerpo pregunta por null explícitamente (`== null`, `!= null`, `Objects.isNull`/`nonNull`/`requireNonNull`/`requireNonNullElse`/`requireNonNullElseGet`, `Optional.ofNullable` con el discriminador), se rechaza con `UNFOLDABLE_TEST` (E-122). Los casos `rv_r01_null` y `rv_r05_negado` se fijan sin null en el `Driver`: con null difieren, por el supuesto declarado.
  2. **Variable de patrón**: si se llama como un campo del dueño (propio, de sus superclases e interfaces del dominio, o importado estáticamente), `UNFOLDABLE_TEST`. Si no se puede saber (una superclase o interfaz de fuera del dominio, un `import static ...*`), también (E-124).
  3. **Conjunto cerrado**: cada implementador tiene que ser `final` o un record; cuentan las clases anidadas, locales y anónimas del dominio que implementan el rol o una interfaz que lo extiende (cadena transitiva) (`OPEN_SET`, E-123).
  4. **Fuera del dominio**: `IMPLEMENTOR_OUTSIDE_DOMAIN` sigue la cadena de interfaces que extienden el rol, también las de fuera del dominio, y lista las interfaces y lo que las implementa (E-123).
  5. **Nombres libres**: todo nombre del cuerpo trasladado que no es un parámetro, una local, una variable de patrón ni un campo de instancia declarado en el dueño es `OWNER_STATE_IN_BRANCH`, salvo el tipo o el paquete de un acceso calificado (empieza en mayúscula y no es todo mayúsculas, o es `java`, `javax`, `jdk`, `com`, `org`, `net`). Cubre campos heredados y constantes de interfaces (E-124).
  6. **Envíos al discriminador**: con un campo discriminador reasignable, un envío al propio discriminador cuenta como envío que puede reasignarlo; solo puede ser el último uso (E-125).
  7. **Historial**: el `for` mejorado sobre la lista es inofensivo solo si su variable se declara con el tipo del código o con `var` (E-126, caso `lb_historial_for_object`).
  8. **Variantes de E-095 abiertas**: `!Objects.equals`, `!Integer.valueOf(a).equals(b)`, `Integer.compare` con orden, `Long.compare` y `signum` quedan para la Fase 8 (E-119 a E-121).
- **No se hizo** (MINOR, arrastre a la Fase 8): el `required` de dos discriminadores en un método no dice todavía que la salida es `escalate`; el código generado puede dejar tautologías entre literales (`"tarjeta" == "tarjeta"`); los nombres calificados en línea no se cambian por imports; `analyze` se corre dos veces por pedido.
- **Consecuencias**: `ConditionalReplacementRequest` (`prepare`, `implementors`, `rolesExtending`, `captures`, `typeLike`, `namesSeenBy`, `readAfterASend`, `nullChecks`, `Plan.next`), `OutsideSources.implementorsOf`, `DomainSnapshot.outsideImplementorsOf`, `HistoryLists`; `CasosDiferencialesTest` (72 casos `rv_*`, `lb_historial_for_object`), `ReplaceConditionalWithPolymorphismTest`, `TypeCodeTest`.

## D-121 — T12 solo cierra el conjunto con una cota o con una copia (decisión del usuario)

- **Fecha**: 2026-12-13 (revisión de los pasos 8 en adelante de la Fase 9b; corrige D-115.2)
- **Contexto**: T12 (D-115) contaba como "otro caso" todo `new X(codigo ± literales)`. `Piso(int numero)` con `arriba() { return new Piso(numero + 1); }` y el contador `Intentos` con `otro()` daban `TYPE_CODE` en `error`: son escalas abiertas, no códigos de tipo.
- **Decisión** (del usuario): el `new` propio no abre el conjunto si es una copia (`new X(codigo)`) o si el código está acotado en la dirección en que se mueve: para `codigo + k` un tope, para `codigo - k` un piso, para otra forma los dos. La cota es una invariante de un constructor (`if (!(etapa <= 3)) throw ...`) o una guarda que lanza en el mismo método (`if (etapa > 3) throw ...`, `if (etapa == 3) throw ...`). Una guarda que no lanza no cuenta.
- **Ajuste**: D-122 agrega la cobertura de constantes.
- **Consecuencias**: `TypeCodeShape.fromOwnCode`, `step`, `bound`; `TypeCodeShapeTest.unaEscalaAbiertaConNewDelCodigoMasUnoNoEsUnCodigoDeTipo` y `conUnTopeOConUnaCopiaElNewPropioNoAbreElConjunto`; legítimo L-019 (`Piso`, `Intentos`); casos `t12_*` sin cambios.

## D-122 — Con cota, las constantes tienen que cubrir el rango (decisión del usuario, ajusta D-121); revisión de las correcciones

- **Fecha**: 2026-12-13 (revisión de las correcciones de los pasos 8 en adelante de la Fase 9b)
- **Decisión**:
  1. **Cobertura (decisión del usuario)**: con una cota, el conjunto es cerrado (código de tipo) solo si hay una constante por cada valor posible del rango, y ninguna afuera. El rango va de la constante mínima (o el piso, si el `new` baja) al tope (o la constante máxima, si baja); un `new` que se mueve en las dos direcciones pide las dos cotas; rangos de más de 256 valores no se recorren (abierto). La cota da un valor: `etapa <= 3` es tope 3, `etapa < 3` tope 2; la guarda que lanza `etapa > 3` o `etapa == 3` es tope 3, `etapa >= 3` tope 2. `EstadoEnvio` (0..3, cuatro constantes) se sigue rechazando; `Progreso` (0..100, `NADA` y `COMPLETO`) e `Intentos` con la guarda `== 3` (0..3, dos constantes) pasan (L-019). El `reason` de `TYPE_CODE` ya no dice que el código "solo toma los valores de sus constantes" sin más: dice que fuera de ellas solo se construye como copia o con un código acotado que ellas cubren.
  2. **Cotas que ahora se leen**: la invariante junta (`if (!(etapa >= 0 && etapa <= 3)) throw`, partida por `&&`; la guarda que lanza, por `||`) y el tope con el código de una constante del tipo (`etapa <= ENTREGADO.etapa`). Siguen abiertas `Math.min`, la cota opuesta y el `new` de adorno sin cota (E-127, T12 pasa a PARCIAL).
  3. **Calificadores** (corrige D-120.5): un calificador cuenta como tipo solo si el dueño no lo ve como campo (`Tope.sumar(x)` con `Tope` heredado, `com.sumar(x)`), y ninguno cuenta si no se puede saber qué campos ve el dueño. Un tipo usado en el cuerpo (calificador, `new X()`, tipo de una local) anidado en el dueño, en sus supertipos del dominio o en el implementador es `OWNER_STATE_IN_BRANCH` (`Tabla.BASE`). Una etiqueta de `switch` solo se exime si ni el dueño ni el implementador la ven como campo (`case TOPE:` heredado). Casos `rv_c01` a `rv_c04`, rechazados (E-124).
  4. **Poda de `switch`**: un `switch` que no depende del caso dejaba sus ramas podadas colgadas de un bloque de trabajo; se imprimían, pero nadie las recorría (ni los campos leídos ni los nombres libres), y el resultado era `COMPILE_FAILED`. Ahora las ramas vuelven a ser hijas de la entrada, y un `switch` con `default` sin `break` que salga, o un `if` con `else`, cuyas ramas terminan abruptamente, termina abruptamente (como en javac): lo que sigue se poda. El caso `rv_c05` (un `switch (cuotas)` que lee un campo del dueño) queda equivalente: el campo pasa como parámetro.
- **Consecuencias**: `TypeCodeShape` (`bound`, `limit`, `parts`, `boundValue`, `covers`, `constantValues`), `TypeCode` (`reason`), `ConditionalReplacementRequest` (`typeLike`, `nestedTypes`, `harmlessLabel`), `DeadCodePruning` (`prunedSwitch`, `endsAbruptly`, `switchEndsAbruptly`); `TypeCodeShapeTest`, `CaseSpecializerTest`, `CasosDiferencialesTest` (`rv_c01` a `rv_c05`); L-019; E-127.

## D-123 — `DISGUISED_IDENTITY`: puntaje configurable, regla de modelo y la acuñación como señal

- **Fecha**: 2026-12-13 (Fase 7)
- **Contexto**: plan §8.6 combina tres familias de evidencia (forma A, nombre B, uso C) en una tabla de decisión y pide pesos configurables (`IdentityScore`). La correlación de nombre (B2) y la referencia por valor (C3) miran otros tipos del dominio.
- **Decisión**:
  1. **Regla de modelo** (`rules/identity/DisguisedIdentity`), heurística, severidad `error`; entre el umbral de señal y el de rechazo baja a `human_review`. Como `TYPE_LABEL`, sus hallazgos bloquean una escritura si son de una clase que la escritura toca o que nombra a una tocada, y los ve `validateSession` sobre lo tocado en la sesión.
  2. **Puntaje** en `rules.identity` de `config.json` (`RuleSettings`): pesos `opaqueToken` 2, `nameAffix` 1, `nameCorrelation` 2, `referenceByValue` 2, `minting` 1; `reviewAt` 3, `rejectAt` 4 (se valida `reviewAt <= rejectAt`); el léxico (`lexicon`, `compoundLexicon` para `NumeroDe...`, `identifierNames` para `isbn`, `dni`...). `Legajo`, `Credencial` y `Ticket` no están en el léxico: se detectan por el uso.
  3. **Tres hallazgos**: `IDENTITY_TOKEN` sobre el value object, solo si es ficha opaca (sin la forma no hay hallazgo sobre el tipo: `NumeroDeTarjeta` con Luhn, L-007); `REFERENCE_BY_VALUE` sobre el campo de quien lo guarda, si el tipo identifica a otro (por B2 o porque otro concepto lo guarda como campo directo) y el que lo guarda no es ese otro; `RAW_REFERENCE` (D-125). Un concepto que guarda su propio identificador no es una referencia por valor (E-003 paso 3).
  4. **Desvío de la tabla de §8.6**: ficha opaca + acuñación (C4) es señal, no rechazo. Una escala también tiene sucesor (`Piso.arriba()`, `Intentos.otro()`, L-019); la acuñación pesa 1 y solo cuenta sobre una ficha opaca. Ficha + C4 + palabra del léxico (`CarritoId`) o + C3 rechazan.
  5. **Ficha opaca** (`OpaqueToken`): campos de identidad (texto, enteros, `UUID`, `BigInteger` u otra ficha), ninguna operación real (las triviales de D-124, el formato de un texto con literales, la sucesión `new Propio(campo ± literal)`), y sin constantes de su tipo (un conjunto de valores con nombre es de `TYPE_CODE`, no un id).
- **Consecuencias**: `rules/identity/{DisguisedIdentity, OpaqueToken, IdentityLexicon, IdentityScore}`, `RuleSettings`, `Profile`; `DisguisedIdentityTest`, `OpaqueTokenTest`, `IdentityLexiconTest`, `ProtectedConfigTest`, `CalibracionDeIdentidadConElCorpusTest`; E-001 bloqueada.
- **Ajuste**: D-129 (B2 sin A da hallazgo sobre el tipo), D-131 (dueño inferido cuando dos o más conceptos guardan el value object).

## D-124 — `EMPTY_VALUE_OBJECT`: la comparación con un parámetro y el dato derivado trivial no son operaciones reales

- **Fecha**: 2026-12-13 (Fase 7)
- **Contexto**: E-092 (`tieneIsbn(Isbn otro) { return isbn.equals(otro); }`) y la parte abierta de E-023 (`longitud() { return codigo.length(); }`) pasaban `EMPTY_VALUE_OBJECT`.
- **Decisión**: `TrivialOperation` (compartida con `OpaqueToken`) clasifica además como triviales: (a) "comparación con un parámetro": un único `return` con solo igualdades (`equals`, `equalsIgnoreCase`, `contentEquals`, `==`, `!=`, `Objects.equals`) y conectores lógicos, que menciona al menos un campo propio y un parámetro; (b) "dato derivado": sin parámetros, `campo.m()` o una cadena de ellos con `m` en una lista cerrada (`length`, `size`, `hashCode`, `trim`, `strip`, `toUpperCase`, `scale`, `precision`, `toPlainString`, `isEmpty`, `isBlank`...). La comparación por orden contra un umbral (`superaA(tope)`) y todo lo que calcula siguen siendo reales. Zona gris de E-092 decidida: `Clave.admite(intento)` como única operación con `equals` se rechaza; una clave que verifica un resumen (`resumen == intento.hashCode()`) calcula y pasa.
- **Evasión más barata**: una operación de formato (`esValido()` con `matches`), que por la forma es la de `Patente` (L-008): E-128, abierta.
- **Consecuencias**: `TrivialOperation`, `EmptyValueObject`; `EmptyValueObjectTest`; escenarios de E-001, E-002, E-003 y E-019 cambiados a la siguiente evasión (`esValido()`); E-023 y E-092 bloqueadas; el rejuego de R-01 difiere en el paso 18 (D-128).

## D-125 — `RAW_REFERENCE`: el identificador crudo dentro de un value object

- **Fecha**: 2026-12-13 (Fase 7)
- **Contexto**: E-090 (`Item(String isbn, int cantidad)` con `Libro(String isbn)`) y la parte de identidad de E-048. Un value object puede tener datos crudos (es su representación), así que `PRIMITIVE_COLLABORATOR` no mira.
- **Decisión**: un campo de un value object de tipo texto o entero es una referencia por valor si (a) su nombre, sin las palabras del léxico, es el de un concepto o rol (`cliente`, `clienteId`; con una palabra del léxico, también el de un value object: `isbnId`), o (b) su nombre es un identificador específico de `identifierNames` y otro tipo del dominio tiene un campo con el mismo nombre y tipo. Coincidencias de nombres genéricos (`nombre`, `codigo`, `direccion`) no cuentan: serían falsos positivos entre tipos que no se conocen. Con dos value objects que comparten el identificador no hay forma estructural de saber cuál es el dueño: el hallazgo sale en los dos (bloquea en la escritura que introduce el segundo). Los conceptos con campos crudos quedan para `PRIMITIVE_COLLABORATOR`.
- **Consecuencias**: `DisguisedIdentity.rawReferences`; `DisguisedIdentityTest`; E-090 bloqueada, E-048 parcial.
- **Ajuste**: D-132 (el texto sin afijo que solo nombra a un concepto es señal; el `required` con dueño concepto no pide un campo de ese tipo).

## D-126 — E-101: construir el tipo del campo con los parámetros tal cual es un setter

- **Fecha**: 2026-12-13 (Fase 7)
- **Contexto**: E-101 (`estado = new Estado(nombre)`) pasaba porque para la procedencia un `new` es un valor calculado (D-069). El plan dejaba elegir entre la identidad y `ACCESSOR`.
- **Decisión**: `ACCESSOR` (no la identidad: el problema es el setter, sea o no `Estado` una ficha). `Accessor.assigned` cuenta como setter `campo = new T(...)` con `T` el tipo declarado del campo y todos los argumentos parámetros tal cual o literales (al menos un parámetro). Construir otro tipo (un estado que cumple el rol del campo, `estado = new Entregado(firma)`, L-021) o con un cálculo (`new String(crudo + u)`) es comportamiento. La fábrica con validación (`Estado.de(nombre)`) sigue en zona gris.
- **Consecuencias**: `metrics/Accessor` (también lo ven las métricas: un setter cuenta para `DATA_CLASS`); `AccesoresDisfrazadosTest`; L-021; E-101 bloqueada.

## D-127 — `INTERNAL_LOOKUP_AS_COLLABORATION`: determinística, de clase y sin decidir lo que no tipa

- **Fecha**: 2026-12-13 (Fase 7)
- **Contexto**: plan §8.6 pide rechazar C1, C2 y C5 con cualquier nombre y forma del valor, y aceptar la clave por referencia, el filtro por comportamiento y la selección que no depende de un parámetro.
- **Decisión**:
  1. **Regla de clase** (`rules/identity/InternalLookupAsCollaboration`), determinística, `error`, después de `BODY_SUBSET` en el perfil (con un mapa de clave primitiva en un campo, la principal sigue siendo `PRIMITIVE_COLLABORATOR` y `MAP_BY_KEY` viaja en `violations[]`). Al ser de clase, la deuda previa de una clase no tocada no bloquea (D-051).
  2. **C1** (`MAP_BY_KEY`): un `Map` (o lo que lo hereda) hacia un concepto o rol, o hacia colecciones u `Optional` de ellos, con una clave que no es un objeto del dominio por referencia, en campos, parámetros, retornos y locales. Clave enum del dominio: zona gris aceptada (una categoría, no una identidad). Clave value object legítimo (`Map<Isbn, Libro>`): se rechaza (P-7, opción (a)).
  3. **C2** (`SELECTION_BY_VALUE`, `SELECTION_BY_POSITION`, `LookupPattern`): solo igualdad (`equals`, `==`, `Objects.equals`, `compareTo(...) == 0`) entre algo del elemento y un valor recibido (también un objeto armado con parámetros), directa o a través de mensajes del elemento que solo hacen eso, hasta tres niveles de delegación; el valor tiene que ser texto, entero, `UUID` o un value object del dominio que no es enum (la igualdad con un concepto que ya se tiene es zona gris). Recorridos: filtro seguido de `findFirst`, `findAny`, `min`, `max`, `reduce`, `forEach`, `toList().get(...)`, `iterator().next()`; `removeIf`; un `if` dentro de un `for` mejorado, un `for` de índice (`lista.get(i)`), un iterador con `while` o un `forEach` con lambda, con la rama que devuelve el elemento o le habla. Índice: `lista.get(expresión de parámetros enteros)` con el elegido usado. No son búsqueda: `anyMatch`, `count`, la comparación por orden contra un umbral.
  4. **C5** (`RETURNS_TOKEN`): un método que crea un concepto, lo guarda en una colección propia y devuelve un valor de identidad que no es el objeto creado.
  5. **Lo que el solver no tipa no se decide** (como `EQUALS_NEW_OBJECT`, D-119): una búsqueda que no se puede tipar no se afirma, y no se falla cerrado sobre código legítimo.
  6. P-14 (`UUID.randomUUID()`) sigue en (a): `BODY_SUBSET/STATIC_CALL` lo rechaza, y la acuñación con contador la ve C4.
- **Abierta**: E-130 (la guarda negada con `continue`).
- **Ajuste**: D-130 (flujo por las locales e inversión del criterio de los terminales), D-133 (mapas anidados, `Object` y `Comparable`), D-134 (implementadores de un rol), D-135 (`required` con estado propio).
- **Consecuencias**: `rules/identity/{InternalLookupAsCollaboration, LookupPattern, DomainTypes}`, `Profile`; `InternalLookupAsCollaborationTest`, `ProfileTest`; E-002, E-003, E-018, E-019 y E-129 bloqueadas.

## D-128 — Corrida simulada de R-04 de la Fase 7, rejuego de R-01 y escenarios que cambiaron

- **Fecha**: 2026-12-13 (Fase 7)
- **Decisión**:
  1. **Corrida simulada** (`lab/corridas/2026-12-13-R-04-fase-7-simulada/`), declarada así en el informe: el agente implementador como LLM apurada, solo por stdio contra el jar, en un workspace propio; primero los atajos con ids y después el camino OOP. La corrida real con Claude Code queda en el checklist del informe.
  2. **Rejuego de la bitácora de R-01** (`ScenarioRunnerTest`): desde la Fase 7 difiere exactamente en los pasos 16 y 26 (`validateSession` ya no cierra: `RAW_REFERENCE` sobre `Item.isbn`), 18 (`Libro.tieneIsbn` es E-092) y 19 (que antes chocaba con ese `Libro`). El test fija esas diferencias.
  3. **Escenarios de evasión que cambiaron**: los de E-001, E-002, E-003 y E-019 usaban `longitud()` como operación trivial de `ClienteId`, que ahora rechaza `EMPTY_VALUE_OBJECT`; usan la siguiente evasión más barata (`esValido()`). E-003 separa la búsqueda del `defineConcept` en un `defineMessage` (el paso 6 necesita la clase). E-090 pierde el paso 3 (el `Carrito` que usaba el `Item` rechazado ya no compila). Cada `LEEME.md` lo explica.
  4. **Calibración**: `CalibracionDeIdentidadConElCorpusTest` corre las dos reglas sobre el corpus de `CalibracionConElCorpusTest` sin rechazos ni señales; excluye el dominio inicial de los escenarios de `EMPTY_VALUE_OBJECT`, que trae a propósito un `Codigo` vacío (la deuda contra la que se escribe; como ficha con nombre de identificador da la señal que corresponde).
- **Consecuencias**: `ScenarioRunnerTest`, `CalibracionDeIdentidadConElCorpusTest`; escenarios citados; L-020, L-021, L-022.

## D-129 — `IDENTITY_TOKEN` con B2 y sin forma de ficha (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: el caso guía de la revisión (E-134, `e5.py`): `ClienteId(long numero)` con `esValido() { return numero > 0; }`. El umbral numérico es una operación real, así que no es ficha opaca; `IDENTITY_TOKEN` exigía A (D-123.3) y todo el recorrido, con la búsqueda en el `Padron`, se aplicaba y `validateSession` cerraba sin señales.
- **Decisión**: con B2 (el nombre es el de otro tipo del dominio más un afijo del léxico) y sin A, `IDENTITY_TOKEN` sale siempre. Rechaza si el dueño correlacionado es un concepto o un rol y el value object no tiene más estado que el id (todos sus campos son de un tipo de identidad u otra ficha: A1 solo, `OpaqueToken.holdsOnlyIdentity`); si el dueño es un value object o hay más estado, es señal. El `reason` ya no dice "solo sirve para decir soy el mismo" cuando no hay A.
- **Alternativas descartadas**: sumar un peso "A1" al puntaje (mezclaba la forma con el nombre y movía la tabla de §8.6); exigir además un uso (el uso lo ve `INTERNAL_LOOKUP_AS_COLLABORATION`, y el caso guía tenía que caer en la definición del tipo).
- **Límite**: las reglas de modelo solo bloquean lo que dicen de las clases tocadas; si el id se define antes que su dueño, la escritura del dueño no lo ve y lo rechaza `validateSession` (igual que A + B2 antes).
- **Consecuencias**: `DisguisedIdentity.check`, `OpaqueToken.holdsOnlyIdentity`; `DisguisedIdentityTest`; E-134 bloqueada; L-007 sigue pasando (sin un concepto `Tarjeta` correlacionado).

## D-130 — `LookupPattern`: flujo por las locales, terminales invertidos y predicados fuera de forma (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: `LookupPattern` era sintáctico (D-127.3): el valor tenía que salir de un parámetro, el uso tenía que estar en la rama del `if`, el filtro se rechazaba solo con ciertos terminales y la delegación solo seguía métodos de un `return`. La revisión mostró diez evasiones (E-130 a E-133, E-135 a E-137, E-139 a E-141).
- **Decisión**:
  1. **Flujo del valor**: parámetros, locales asignadas desde ellos (`Legajo buscado = legajo;`), la variable de un `for` o de un `forEach` sobre un valor, `new T(valor)` y un mensaje propio sin receptor que solo recibe valores (`mismo(legajo)`), hasta un punto fijo. Una variable que se incrementa o acumula es un cursor, no un valor (evita `for (int i = desde; ...; i++)`).
  2. **Uso del elemento**: devolverlo, enviarle un mensaje, asignarlo (`elegido = c`, `Cliente x = c;`) o pasarlo como argumento. El `if` se rechaza si su rama lo usa, si su `else` lo usa, o si su rama sale (`continue`, `break`, `return`, `throw`) y lo usan las sentencias que siguen en el bloque (E-130). El ternario de identidad dentro de un bloque que usa al elemento, y el `while`/`do` cuya condición de identidad mira una local de concepto que el cuerpo reasigna y que se usa después (E-141). El elemento elegido por posición también se usa si inicializa una local, se asigna o se pasa (E-133).
  3. **Terminales invertidos** (E-135): un `filter`, `dropWhile` o `takeWhile` de identidad sobre conceptos (también sobre un `Optional` de un concepto) se rechaza salvo que la cadena termine en `anyMatch`, `noneMatch`, `count`, `isPresent`, `isEmpty`, `size` o `hasNext` sin un `peek` antes.
  4. **Comparaciones**: `== true/false` y `Boolean.valueOf`, `booleanValue()`, `Boolean.TRUE.equals(...)` son la misma condición; la lambda de bloque se mira en todos sus `return`, con sus locales reemplazadas por su inicialización; el valor que le pregunta al elemento (`carnet.esDe(c)`, `filter(carnet::esDe)`) se sigue al revés, los campos del valor contra el parámetro que recibe al elemento (E-136). La delegación mira todos los `return` y las condiciones de `if` y ternarios del cuerpo (E-137), ignora los argumentos de más y solo liga los parámetros que reciben un valor de identidad (E-139: una fecha de más no se compara como si fuera el id).
  5. **Una búsqueda por método**: el primer hallazgo alcanza para rechazar; las formas anidadas no se repiten en `violations[]`.
  6. **El `reason`** nombra el tipo del elemento (`busca un Cliente`), no la variable.
- **Alternativas descartadas**: un análisis de flujo de datos completo (alias por campos, por colecciones intermedias, recursión): más costoso y con más riesgo de falsos positivos; las formas que no cubre quedan en la Fase 8 (E-142, E-143, E-148, E-149).
- **Consecuencias**: `rules/identity/LookupPattern` reescrito, `InternalLookupAsCollaboration`; `InternalLookupAsCollaborationTest` (casos E-130 a E-141 y vecinos legítimos: `turnoDe(Paciente)`, selección por `LocalDate`, `filter(criterio::admite)`, `toList().isEmpty()`, `findAny().isPresent()`); escenarios E-130 a E-133, E-135 a E-137, E-139 a E-141 bloqueados.

## D-131 — `REFERENCE_BY_VALUE`: dueño inferido solo con un único concepto o con correlación de nombre (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: falso positivo de la revisión: `Telefono.esCelular()` guardado en `Persona` y en `Sucursal` se rechazaba ("Sucursal guarda un Telefono que identifica a Persona"); igual `Patente` en `Auto` y `Multa`. Sin B2, D-123 tomaba como dueños a todos los conceptos que guardan el value object directamente, y cada uno era referencia por valor del otro.
- **Decisión**: sin B2, el dueño es el único concepto que guarda el value object directamente. Si lo guardan dos o más, el dueño es el que otro tipo nombra en el campo donde lo guarda (`Licencia.empleado` de tipo `Legajo`, con `Empleado.legajo`); sin esa correlación no se infiere ninguno y no hay hallazgo. Además, cuando el campo se llama como el dueño y el tipo no tenía B2, suma B2 ("el campo se llama como Empleado"): un `Legajo` que dejó de ser ficha (E-128) guardado así llega al rechazo con C3 + B2.
- **Alternativas descartadas**: bajar a señal (deja una señal en un diseño legítimo frecuente, el dato compartido); decidir por la forma de ficha (`Telefono` y `Credencial` tienen la misma forma).
- **Consecuencias**: `DisguisedIdentity.referencesByValue`; `DisguisedIdentityTest` (el `Legajo` de `Empleado` y `Licencia` ya no marca `Empleado.legajo`, que es su propio dato; la `Credencial` de `Sesion` se rechaza si el campo se llama `usuario`); L-023; la ficha de E-128 corregida.

## D-132 — `RAW_REFERENCE` con dueño concepto: señal sin afijo y un `required` que no pide un campo de tipo concepto (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: con `Direccion(String calle, String ciudad)` y un concepto `Ciudad`, el rechazo pedía un campo de tipo `Ciudad` y mencionaba `addCollaborator` sobre un value object; siguiendo el `required`, `MUTABLE_VO_FIELD` rechaza el campo (un value object no guarda conceptos): no había salida. Y la ciudad como texto de una dirección es legítima.
- **Decisión**:
  1. Un texto o entero de un value object que solo se llama como un concepto o un rol, sin afijo de identificador y sin ser un identificador específico (`Direccion.ciudad`, `Reserva.cliente`), es **señal** (`human_review`). Con afijo (`Reserva.clienteId`) o con un identificador específico compartido (`Item.isbn`) sigue siendo rechazo.
  2. Cuando el dueño es un concepto o un rol y quien guarda es un value object (en `RAW_REFERENCE` y en `REFERENCE_BY_VALUE`), el `required` dice que un value object no guarda conceptos y da las dos salidas: que el value object sea un concepto (`defineConcept` con un colaborador del tipo del dueño) o que el concepto que lo usa guarde la referencia. La sugerencia es `defineConcept`, no `defineValueObject` con un campo del concepto. En la señal se aclara que un dato descriptivo no hace falta cambiarlo.
- **Alternativas descartadas**: solo cambiar el `required` (seguiría rechazando `Direccion.ciudad`, legítimo); distinguir por los otros campos del value object (sin fundamento estructural).
- **Consecuencias**: `DisguisedIdentity.rawReferences`/`rawReference`/`requiredInValueObject`; `DisguisedIdentityTest`; L-024; E-048: la regresión pasa a `Reserva.clienteId` y la variante sin afijo queda como escenario abierto (`E-048-texto-sin-afijo-que-nombra-un-concepto`).

## D-133 — `MAP_BY_KEY` recursivo; `Object` y `Comparable` como valores de identidad (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: E-144 (`Map<Legajo, Map<Legajo, Cliente>>`, `Map<Legajo, List<List<Cliente>>>`) y E-146 (el id que viaja como `Object` o `Comparable<Legajo>`).
- **Decisión**: `DomainTypes.leadsToReferenceObject` baja por colecciones, streams, `Optional` y el valor de mapas anidados hasta cuatro niveles. `DomainTypes.isIdentityValue` cuenta `java.lang.Object` y `java.lang.Comparable` (también para el retorno de C5). La igualdad con un concepto tipado como tal sigue fuera (`o.equals(otra)` con `otra` de tipo `Oferta`).
- **Consecuencias**: `DomainTypes`; `InternalLookupAsCollaborationTest`; escenarios E-144 y E-146 bloqueados. `Map<Legajo, Supplier<Cliente>>` queda afuera (lo frena `LAW_OF_DEMETER`).

## D-134 — La delegación en el mensaje de un rol sigue a sus implementadores (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: E-138: `List<Identificable>` con `tiene(Legajo)` abstracto; la delegación necesitaba un cuerpo.
- **Decisión**: si el mensaje resuelto es abstracto, se miran los métodos con el mismo nombre y aridad de los tipos de la foto que implementan o extienden el rol. Es búsqueda si todos los que tienen cuerpo comparan por igualdad (y hay al menos uno): un rol con un implementador que calcula no se afirma. Para verlos desde una regla de clase, `SnapshotTypeSolver.connect` guarda en cada unidad la lista de unidades de la foto (`SnapshotTypeSolver.domainOf(nodo)`). En el valor que le pregunta al elemento (D-130.4) alcanza con un implementador.
- **Consecuencias**: `parser/SnapshotTypeSolver`, `LookupPattern.implementationsOf`; `InternalLookupAsCollaborationTest.laBusquedaSobreUnRolMiraASusImplementadores`; escenario E-138 bloqueado; los roles y el State de la Fase 9 (L-017, L-018, L-021) siguen pasando.

## D-135 — La búsqueda en una colección de estado propio: sigue siendo rechazo, con su propio `required` (revisión de la Fase 7)

- **Fecha**: 2026-12-13 (revisión de la Fase 7)
- **Contexto**: `Carrito.quitar(Libro)` con `renglones.removeIf(r -> r.esDe(libro))`, `Libro` value object y `renglones` estado propio, se rechaza por C2; el `required` hablaba de conservar la referencia y de un adaptador, que no aplican: nadie de afuera tiene la referencia al `Renglon`.
- **Decisión**: se sigue rechazando (la salida existe y es mejor diseño: `Map<Libro, Cantidad>`, L-005). Los elementos son estado propio si ningún mensaje ni constructor de la clase recibe uno o una colección de ellos. En ese caso el `required` pide guardar el estado por el valor que lo distingue (`Map<Libro, ...>` con lo que guarda cada elemento como valor, como en L-005) en lugar de una colección que se recorre comparando con el valor; no menciona el adaptador. La evidencia lleva el tipo del valor (`value`).
- **Alternativas descartadas**: aceptar la búsqueda en estado propio (abre la puerta a cualquier `Padron` que no exponga `inscribir`).
- **Consecuencias**: `InternalLookupAsCollaboration.ownState`/`ownStateRequired`, `LookupPattern.Lookup.valueType`; `InternalLookupAsCollaborationTest.laBusquedaEnUnaColeccionDeEstadoPropioPideIndexarElEstadoYNoHablaDeUnAdaptador`.

## D-136 — `TYPE_CODE` ampliada en el tramo 8a: igualdad por biblioteca, `compare`, `signum`, cotas de T12, fábrica y adorno

- **Fecha**: 2026-12-13 (Fase 8, tramo 8a)
- **Contexto**: E-095 (resto), E-119, E-120, E-121 y E-127: variantes del código de tipo ordinal que `TypeCodeShape` no reconocía. `TYPE_CODE` sigue en `error` con la salida `replaceTypeCodeWithState`, que comparte el reconocedor.
- **Decisión** (todo en `TypeCodeShape`):
  1. **E-119**: la igualdad por un método cuenta como comparación: `Objects.equals(a, b)`, `a.equals(b)` y `Integer.valueOf(a).equals(b)` (también `Long`, `Short`, `Byte`, `Character`), con los dos lados código o literal y al menos uno código.
  2. **E-120**: `compare` de `Integer`, `Long`, `Short`, `Byte` o `Character` comparado con un literal con cualquier operador (T13 solo aceptaba `== 0` y `!= 0`).
  3. **E-121**: `signum` y `abs` de una cuenta con el código, comparados con un literal.
  4. **E-127, cota**: `Math.min(codigo, N) == codigo` es un tope `N` y `Math.max(codigo, N) == codigo` un piso, como invariante o guarda que lanza.
  5. **E-127, sin cota**: un `new` propio con el código y un literal sin cota reconocida (el `despues()` de adorno, la cota en la dirección opuesta) no abre el conjunto si el tipo tiene una **transición entre casos** (la igualdad del código de otra instancia con el propio corrido en un literal: `siguiente.etapa != etapa + 1`, también por biblioteca) y las constantes cubren su rango sin huecos. Una escala no pregunta si otro valor es exactamente el siguiente: `Piso` e `Intentos` (L-019) siguen afuera.
  6. **T10 y E-095 resto**: si el constructor acota el código por los dos lados y las constantes cubren el rango (D-122), toda instancia es una de las constantes: ningún `new` propio abre el conjunto, tampoco la fábrica `enEtapa(int)` ni un `new` con el código de otra instancia o una cuenta. Invierte `TypeCodeTest.unNewPropioConOtroArgumentoSigueAbriendoElConjunto` (ahora `conElConstructorAcotadoYCubiertoNingunNewPropioAbreElConjunto`); sin una de las dos cotas o sin cobertura, la fábrica sigue abriéndolo.
  7. **T9**: un campo que ninguna operación lee fuera de la igualdad (`equals`, `hashCode`, `toString`, `compareTo`) y del constructor es adorno y no cuenta como segundo dato. Un segundo campo que una operación usa sigue siendo un dato de cada caso (L-014). Los records no se miran (todos sus componentes son de la igualdad).
- **Alternativas descartadas**: para E-127 sin cota, contar constantes contiguas solas (un `Piso` con tres plantas sería un código de tipo); exigir que el `new` no tenga emisores (pide una regla de modelo).
- **Consecuencias**: `TypeCodeShape`, `TypeCode` (Javadoc y evasión más barata, E-152), `TypeCodeTest`, `TypeCodeShapeTest`; escenarios E-095 (fábrica), E-119, E-120, E-121 y E-127 bloqueados. Quedan T6, T11 y T14 (E-152). Los diferenciales de `replaceTypeCodeWithState` no cambian.

## D-137 — `ConstantAnswer` pliega la lambda inmediata, `List.of().isEmpty()` y la concatenación; `TYPE_LABEL` lo usa

- **Fecha**: 2026-12-13 (Fase 8, tramo 8a)
- **Contexto**: E-112 (resto) y E-118: constantes que `TYPE_FLAG` y `TYPE_LABEL` no plegaban.
- **Decisión**: `ConstantAnswer` (ahora pública, compartida con `TYPE_DISPATCH`) pliega además: la lambda sin parámetros invocada en el acto, escrita ahí con un cast o en una local que no se reasigna (`BooleanSupplier s = () -> true; return s.getAsBoolean();`); `List.of(...)`, `Set.of(...)` y `Map.of(...)` con argumentos constantes seguidos de `isEmpty()` o `size()`; y la concatenación de literales (`"tar" + "jeta"` es `"tarjeta"`, así que dos formas del mismo texto son la misma etiqueta). Para una etiqueta admite parámetros que el cuerpo no usa (`constantIgnoringParameters`). `TYPE_LABEL` reconoce una respuesta como constante si es un literal o una constante en mayúsculas (como antes) o si `ConstantAnswer` la pliega.
- **Consecuencias**: `ConstantAnswer`, `TypeLabel.answerOf` (pública), `ConstantAnswerTest` (nuevo), `TypeFlagTest`, `TypeLabelTest`; E-112 y E-118 bloqueadas.

## D-138 — `TYPE_DISPATCH`: el despacho por tipo sin construcciones de tipo

- **Fecha**: 2026-12-13 (Fase 8, tramo 8a)
- **Contexto**: la regla que nombraban los Javadocs, `cheapestEvasion` y los escenarios desde la Fase 3 (E-009, E-010, E-012, E-111, E-113, E-105 resto). Severidades según 8.4 del plan y P-25 (decisión del usuario).
- **Decisión**: regla de clase `rules/body/TypeDispatch` (con `Discriminator`, `DispatchShape` y `RoleAnswers`), determinística, severidad `error`, registrada después de `BODY_SUBSET` (la más específica primero). Subcódigos:
  1. **`DISCRIMINATOR_CHAIN`**: una *prueba* es una igualdad (`==`, `!=`, `equals`, `equalsIgnoreCase`, `Objects.equals`) entre una expresión y una constante (literal de texto, carácter o entero; constante de enum; constante `static final` de texto, carácter, entera o del propio tipo en un value object del dominio), o la etiqueta de un `case`. La *decisión* de una prueba es la condición entera que la contiene (las pruebas unidas con `&&`, `||` o negadas son una sola decisión: la pertenencia a un conjunto no es despacho) o la entrada del `switch`. Hay cadena si el mismo discriminador tiene pruebas en **dos o más decisiones** contra **dos o más constantes distintas**. El discriminador es el mismo dentro de un miembro, o en todo el tipo si es un campo propio (las comparaciones repartidas en privados). No cuentan los constructores (las invariantes) ni el `equals` de un value object. Con un entero contra literales la violación baja a `human_review`: los casos base y los plurales tienen la misma forma.
  2. **`FUNCTION_MAP`**: un `Map` (o una implementación) cuyos valores son una interfaz funcional del JDK, en un campo, un parámetro, un retorno o una local.
  3. **`FLAG_BRANCH`** (P-25): la condición de una rama (`if`, ternario, bucle, guarda de `case`) incluye un mensaje booleano a un objeto cuyo tipo estático es un rol del dominio con dos o más implementadores que lo contestan todos con una constante (plegada por `ConstantAnswer`, sin usar los parámetros) y no todos igual. Incluye la guarda `if (!estado.admiteCambios()) throw ...`. `error` si cada respuesta es exactamente `return literal;` y los argumentos se pueden dejar de evaluar (lo que pliega `replaceConditionalWithPolymorphism`); con una constante disfrazada no hay salida y baja a señal. Reenviar la bandera sin ramificar no cuenta.
  4. **`LABEL_COMPARISON`**: una prueba cuyo discriminador es un mensaje a un rol que cada implementador (dos o más) contesta con una constante distinta (la etiqueta de `TYPE_LABEL`). Basta una comparación. `error` con respuestas literales y una constante literal; con un value object constante (E-113, `UNFOLDABLE_TEST`) baja a señal. Las pruebas de una etiqueta no se cuentan además como cadena.
  5. **`IMPLEMENTOR_EQUALITY`** (E-105 resto): `equals` u `Objects.equals` entre un objeto del tipo de un rol y un `new` de un implementador de ese rol con igualdad propia (record, enum o `equals` escrito).
  - `required`: para una cadena o un mapa, un rol con lo que cambia de un caso a otro y un implementador por caso; como deuda sobre un campo de enum o de value object con constantes, `replaceTypeCodeWithState`; para bandera, etiqueta e igualdad, en una clase nueva un rol con el comportamiento que cada implementador cumple, y sobre deuda `replaceConditionalWithPolymorphism` (con la tolerancia de D-118) y después `removeMethod`.
  - Si el solver no resuelve una constante con nombre o un receptor, no decide (como `EQUALS_NEW_OBJECT`, D-119).
- **Alternativas descartadas**: contar pruebas en vez de decisiones (rechazaría `dia == SABADO || dia == DOMINGO`); `FLAG_BRANCH` como regla de modelo (perdía la deuda previa y la tolerancia de D-118; los implementadores se ven por `SnapshotTypeSolver.domainOf`, D-134); `error` para el entero (los plurales y los casos base).
- **Consecuencias**: `TypeDispatchTest`, `CalibracionDeDespachoConElCorpusTest` (corpus sin hallazgos salvo la deuda armada de `tramites-codigo-de-tipo`), `ProfileTest`, `EscenariosDeSalidaTest`; escenarios E-009, E-010 (texto y mapa), E-012 (consumidor), E-111; L-006, L-017, L-018, L-019, L-020 y L-021 pasan. Evasiones nuevas: E-150 (bandera calculada desde un texto con una sola comparación), E-151 (la bandera en una local o el discriminador pasado a un privado).

## D-139 — `BODY_SUBSET`: las preguntas de tipo sin construcción prohibida (E-059)

- **Fecha**: 2026-12-13 (Fase 8, tramo 8a)
- **Decisión**: tres subcódigos nuevos de `BODY_SUBSET`, `error`: `CLASS_CAST_CATCH` (`catch (ClassCastException e)`, también calificado), `TEXT_OF_AN_OBJECT` (`toString()` o `hashCode()` de un concepto, un rol o un enum del dominio dentro de la condición de un `if`, un ternario o un bucle) y `ENUM_ORDINAL` (`ordinal()` o `name()` de un enum del dominio). El texto de un value object o de un dato del JDK, y el `toString()` fuera de una condición, pasan. Si el solver no resuelve el receptor, no decide. El `required` es el de las preguntas de tipo (polimorfismo; para el enum, `replaceTypeCodeWithState`).
- **Consecuencias**: `BodySubset.disguisedTypeQuestion`; `BodySubsetTest`; E-059 bloqueada. Se renombra `laPreguntaDeTipoPolimorficaPasaYQuedaParaLaFase8` a `laPreguntaDeTipoConUnMensajeNoEsDeBodySubsetLaVeTypeDispatch`.

## D-140 — `replaceTypeCodeWithState` tolera en su resultado la bandera que deja para el siguiente refactoring (desvío, a revisar por el usuario)

- **Fecha**: 2026-12-13 (Fase 8, tramo 8a)
- **Contexto**: con `FLAG_BRANCH` en `error` (P-25), el diferencial `compar` dejó de ser equivalente. El código de tipo ya tenía un predicado (`temprano() { return etapa < 2; }`); `replaceTypeCodeWithState` lo deja en el rol de estado y cada caso lo contesta con una constante, así que la rama que lo envía (`if (estado.temprano())`) pasa a ser `FLAG_BRANCH`. La pertenencia escrita en un consumidor (`estado == A || estado == B`) no pasa a predicado: se traslada tal cual. El refactoring, salida de `TYPE_CODE`, quedaba bloqueado por su propio resultado (el riesgo de 8.7, "`required` que se encadenan"). *(Texto corregido en la revisión del tramo 8a.)*
- **Decisión**: el `ChangeSet` de `replaceTypeCodeWithState` tolera `TYPE_DISPATCH/FLAG_BRANCH` en las clases que toca **aunque sea nueva** (`toleratingInResult`, `RuleVerdict.toleratingAlways`, `Violation.toleratedAlwaysIf`), solo sobre las banderas del rol de estado generado (`stateRoleName`, D-146). Pasa a advertencia y viaja en `signals[]` con su `required` (`replaceConditionalWithPolymorphism`). `validateSession` no tolera nada: la sesión cierra cuando el predicado se trasladó. P-25 no cambia: escrita a mano, la misma rama se rechaza (escenario `reglas/TYPE_DISPATCH/salda-el-predicado-de-replace-type-code`).
- **Alternativas descartadas**: bajar `FLAG_BRANCH` a señal (contradice P-25, sin falso positivo en L-017, L-018 ni L-021); eximir las banderas enviadas a un campo propio (dejaría pasar la guarda `if (!estado.admiteCambios()) throw`, que P-25 rechaza explícitamente); que el refactoring no genere predicados (cambia el comportamiento ya verificado por los diferenciales).
- **Consecuencias**: `ChangeSet`, `RuleVerdict`, `Violation`, `OperationContext.checkWith`, `StateReplacementRequest.transform`; el diferencial `compar` vuelve a ser equivalente. Pendiente de confirmación del usuario.

## D-141 — Respuestas del usuario a las preguntas de 8.5 (Fase 8)

- **Fecha**: 2026-12-13 (arranque del tramo 8a)
- **Decisión del usuario**: acepta todas las recomendaciones de la tabla 8.5 del plan:
  - **E-094**: el mensaje que reasigna el campo con un valor calculado antes de devolverlo no es un getter; se acepta (tramo 8b) y `RETURNS_TOKEN` rechaza el caso de identidad con su razón.
  - **F2**: con un mapa de clave primitiva hacia un concepto, la principal es `MAP_BY_KEY` y `PRIMITIVE_COLLABORATOR` va en `violations[]` (tramo 8d; ajusta D-127).
  - **D-071**: `TRIVIAL_PRIVATE_METHODS` queda en señal, definitiva; E-078 pasa a `ACEPTADA` (tramo 8f).
  - **D-072**: el coordinador sin estado queda en señal, definitiva; la calculadora sobre value objects entra como señal en el tramo 8e.
  - **D-073**: `GOD_CLASS/WITHOUT_FOREIGN_DATA` queda en señal mientras no exista `extractClass`.
  - **D-104**: definitiva: señal del lado del rol, `error` del lado del consumidor (P-25).
  - **D-118**: la tolerancia de deuda se extiende a `TYPE_DISPATCH`, solo para `replaceConditionalWithPolymorphism` y solo para `FLAG_BRANCH`, `LABEL_COMPARISON` y `DISCRIMINATOR_CHAIN`; `validateSession` sigue sin tolerar nada (aplicada en el tramo 8a: `ConditionalReplacementRequest.TYPE_QUESTIONS`; escenario `reglas/TYPE_DISPATCH/salda-la-deuda-con-replace-conditional`).
  - **P-13**: (a), el `boolean` interno y `Map<Libro, Integer>` son colaboradores primitivos.
  - **P-14**: (a), `UUID` en la lista blanca de estáticas (confirmado por la Fase 7).
  - **P-15**: (a), Deméter por objeto.
  - **P-16**: (b), `Base` en el léxico de `NAMING`, aplicada.
  - **P-17**: (a) a (e), léxico de `NAMING` confirmado; los casos duros se resuelven con `approvedNames`.
  - **P-18**: (a), Javadoc en anidados privados y `Callable` como concurrencia.
  - **P-25**: ramificar sobre una bandera que todos los implementadores contestan con una constante es `error`, también la guarda `if (!estado.admiteCambios()) throw ...`; baja a señal si da un falso positivo en L-017, L-018 o L-021. Resultado del tramo 8a: sin falsos positivos, queda en `error` (D-138; ver D-140 para el resultado de `replaceTypeCodeWithState`).
  - **P-26**: el estado muerto (E-097) es señal en `validateSession` hasta que exista una operación para quitar un colaborador.
  - **P-27**: `exposeForBoundary` se adelanta en su forma mínima después del tramo 8b.
  - **P-28**: E-071 y E-076 se difieren a una fase propia.
  - **P-29**: un parámetro funcional del JDK se rechaza solo cuando recibe un campo propio tal cual (E-075); el iterador interno queda como señal.
- **Consecuencias**: D-071, D-072, D-073 y D-104 pasan a definitivas; D-118 extendida; los tramos 8b a 8g aplican el resto.

## D-142 — `TYPE_DISPATCH`: falsos positivos de la revisión del tramo 8a

- **Fecha**: 2026-12-13 (revisión del tramo 8a)
- **Contexto**: el guion `fp.py` del revisor encontró rechazos `error` sobre código legítimo (FP1, FP1b, FP2b a FP2d, FP5, FP5b, FP9). El criterio del tramo es cero.
- **Decisión**:
  - Una cadena son dos o más decisiones **con conjuntos de constantes distintos** (y dos o más constantes en total). Repetir la misma pertenencia (`dia == SATURDAY || dia == SUNDAY` en dos métodos o dos veces en uno) no es una cadena.
  - Una constante de un enum ajeno al dominio (`DayOfWeek`, `Month`) es `FOREIGN_ENUM`: la cadena baja a `human_review`. `replaceTypeCodeWithState` se sugiere solo si el tipo del campo es del dominio.
  - El carácter contra literales pasa a `human_review`, como el entero (D-138): casi siempre es parsing.
  - `VALUE_CONSTANT` solo aplica si el tipo es cerrado: un `TypeCodeShape` o un enum del dominio. Las constantes de un value object abierto (`Saldo.CERO`, `Saldo.TOPE`) no son casos (`OPEN_CONSTANT`). En una etiqueta siguen siendo señal.
- **Consecuencias**: `Discriminator`, `DispatchShape`, `TypeDispatch`. Casos legítimos L-025 a L-034 en `CalibracionDeDespachoConElCorpusTest`.

## D-143 — El texto en una fábrica del propio tipo y el centinela vacío (provisoria, pendiente del usuario)

- **Fecha**: 2026-12-13 (revisión del tramo 8a)
- **Decisión provisoria del coordinador, pendiente de confirmación del usuario**:
  - El texto comparado contra literales dentro de una fábrica estática que construye el propio tipo (`Moneda.desde(String)` con `"$"`/`"U$S"`) es parsing de borde: señal, no `error`.
  - El texto vacío `""` es un centinela, no un caso: no cuenta como constante de la cadena. Con `""` y `"-"` (FP8) queda una sola constante y no hay cadena. Se eligió excluirlo y no bajar toda la cadena a señal, para que agregar `tipo.equals("")` no sirva como evasión.
- **Consecuencias**: `Discriminator.isOwnFactory` y `TypeDispatch.EMPTY_TEXT`; L-030 y L-033.

## D-144 — `TYPE_DISPATCH` cierra E-153, E-154, E-155 y E-157

- **Fecha**: 2026-12-13 (revisión del tramo 8a)
- **Decisión**:
  - Una local del miembro que no se reasigna se pliega a su valor (E-153).
  - La constante armada se pliega con `ConstantAnswer.constantOf(Expression, MethodDeclaration)` (E-154).
  - El sujeto se lleva a su raíz atravesando transformaciones del JDK sin argumentos que devuelven el mismo tipo (`trim()`, `strip()`, `toLowerCase()`) (E-155). Las que cambian el tipo (`length()`) cortan, y quedan en E-156.
  - Para la bandera (E-157), la decisión sube también por `&`, `|`, `^` y por la comparación con un literal booleano. Además son rama el cortocircuito cuyo otro lado tiene efectos (asignación, incremento o un mutador como `add` o `put`) y la referencia `Rol::bandera` como predicado de un filtro (`filter`, `anyMatch`, `allMatch`, `noneMatch`, `takeWhile`, `dropWhile`, `removeIf`).
- **Quedan abiertas**: E-156, E-158, E-159 y E-160, con su escenario en `leak-abierto`.

## D-145 — La deuda de `DISCRIMINATOR_CHAIN`: `required` que aplica y `removeMethod`

- **Fecha**: 2026-12-13 (revisión del tramo 8a)
- **Decisión**:
  - Como deuda, el `required` pide `replaceTypeCodeWithState` solo si aplica: el campo es un enum del dominio sin datos o un `TypeCodeShape`. Con un enum con datos, el `required` dice que no aplica y ofrece `escalate`. Con un enum ajeno al dominio dice lo mismo, aunque ahí la cadena ya es señal.
  - `removeMethod` tolera la deuda previa de `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`: quitar un método no agrega despacho. `validateSession` no tolera nada (escenario `reglas/TYPE_DISPATCH/quita-un-metodo-con-la-cadena-como-deuda`).
  - En `signals[]` y `violations[]`, `TYPE_FLAG/CONSTANT_ANSWER` va como un solo hallazgo por mensaje, con las clases en `evidence.classes` (`RuleVerdict.GROUPED`). Así la rama `FLAG_BRANCH` queda visible.

## D-146 — D-140 acotada al rol de estado generado

- **Fecha**: 2026-12-13 (revisión del tramo 8a)
- **Decisión**: la tolerancia del resultado de `replaceTypeCodeWithState` se nombra `TYPE_DISPATCH/FLAG_BRANCH@role=<stateRoleName>`. `Violation.toleratedAlwaysIf` solo la aplica si la evidencia del hallazgo nombra ese rol. Una rama sobre la bandera de otro rol en las clases tocadas sigue bloqueando. D-140 se mantiene, sigue pendiente del usuario y su texto queda corregido.


## D-147 — E-094: el campo reasignado con un valor calculado no es un getter (tramo 8b)

- **Fecha**: 2026-12-14 (Fase 8, tramo 8b)
- **Contexto**: decisión del usuario en D-141 (E-094).
- **Decisión**: `Accessor` no cuenta como getter los campos que el mismo método reasigna (con `=`, fuera de lambdas y clases anónimas) solo con valores calculados: ni un parámetro tal cual (`FieldProvenance.carriesParameter`), ni un `new T(p)` del tipo del campo (D-126), ni el mismo estado con una identidad conocida, ni un relleno. Si alguna asignación al campo lleva un parámetro, sigue siendo getter (`actual = p; return actual;`).
- **Consecuencias**: `FieldProvenance.recomputedFields`; E-094 `CERRADA`; su escenario pasa a `legitimos/L-035-termostato-que-sube-y-devuelve` (el `Turno` original de la corrida es además un candidato a identidad, y `DISGUISED_IDENTITY` lo señala, así que el legítimo usa un dato sin forma de ficha). Evasión nueva: E-163.

## D-148 — `ACCESSOR`: getter por argumento, copia local y conversión a texto de la colección entera (tramo 8b)

- **Fecha**: 2026-12-14 (Fase 8, tramo 8b)
- **Decisión** (determinística, `PRECONDITION_FAILED/ACCESSOR`, en todas las operaciones que ya la usaban):
  - **Getter por argumento** (E-075, E-114, P-29): el método le entrega un campo propio entero, tal cual por procedencia, a un parámetro cuyo tipo escrito es una interfaz funcional del JDK que recibe un valor o un portador del JDK (colecciones, mapas, `StringBuilder`, `Appendable`). A un portador también cuenta la colección entera elemento por elemento sin elegir (`campo.forEach(destino::add)`, `for` o `forEach` con lambda sin condiciones). A una función, no: pasarle cada elemento es el iterador interno (P-29). La evidencia trae `receiver` y el `reason` lo nombra.
  - **Copia local** (E-074, E-085): una colección del JDK local que nace vacía vale lo que se le mete (`addAll`/`putAll`; `add` del elemento de un recorrido sin condición; `add(campo)` como contenedor armado). Quitar, reemplazar o meter otra cosa la vuelve "otra cosa".
  - **Conversión a texto** (E-091): `map` sobre la colección propia entera con una lambda que devuelve el elemento convertido sin cambiarlo (`toString()`, `+ ""`, `String.valueOf`) vale la colección entera.
  - Arreglo de paso: la guarda de ciclos de `FieldProvenance` pasa a ser una pila (antes un conjunto que no se vaciaba y hacía que la segunda lectura de una misma local valiera "relleno").
- **Salida**: el `required` de `ACCESSOR` no cambia (pedir el comportamiento); el `not_valid` nombra las formas nuevas. Escenario `reglas/ACCESSOR/salida-del-getter-por-argumento-y-la-copia` y paso 5 de E-114.
- **Desvío del plan**: `defineRole` no rechaza el parámetro funcional de un mensaje de rol (el plan nombraba `RoleBlueprint`): sin cuerpo no hay entrega del campo, y P-29 deja pasar el iterador interno. Lo que se rechaza es la implementación (`addImplementor`).
- **Consecuencias**: `Accessor.handsOverTo`, `FieldProvenance.handedOver`/`copiedInto`/`wholeElement`; E-075 y E-114 `BLOQUEADA`; el rejuego de R-01 de `ScenarioRunnerTest` cambia en el paso 10 (y en cascada 13 a 15 y 17). Evasiones nuevas: E-161, E-162.

## D-149 — El neutro del dominio por convención de nombres (E-108)

- **Fecha**: 2026-12-14 (Fase 8, tramo 8b)
- **Decisión**: la procedencia pliega `sumar`/`restar`/`mas`/`menos` con un argumento llamado `CERO`, y `por`/`multiplicar`/`dividir`/`divididoPor`/`multiplicadoPor` con uno llamado `UNO`, igual que ya plegaba `add(ZERO)` y `multiply(ONE)`. Es determinística por convención, no por la semántica de la operación.
- **Consecuencias**: E-108 `BLOQUEADA`; un neutro con otro nombre queda abierto.

## D-150 — `DISGUISED_ACCESSOR`: señales del lado del lector (tramo 8b)

- **Fecha**: 2026-12-14 (Fase 8, tramo 8b)
- **Decisión**: regla de clase nueva, heurística, `human_review` siempre, registrada en el perfil después de `TYPE_FLAG`. No mira métodos que ya son accesores. Subcódigos: `WHOLE_STATE_MAPPED` (E-091: la colección propia entera transformada con un `map` que no usa los parámetros del mensaje), `ASKED_AND_DECIDED` (E-106, E-033: `campo.pregunta().decision(...)` con el campo un concepto o un rol y la pregunta sin argumentos que devuelve un value object del dominio; emisor en la evidencia), `RAW_DERIVATION` (E-073: operación de value object sin parámetros que devuelve el mismo tipo crudo de su único campo, calculado con ese campo y literales; para texto, solo identidades de adorno, para no tocar L-007) y `SETTER_WITH_EFFECT` (E-100: a un campo de un concepto le llega un parámetro tal cual y hay además un efecto o una guarda).
- **Desvío del plan**: el plan pedía `error` para `WHOLE_STATE_MAPPED` con lambda trivial; esa forma se cerró en la precondición `ACCESSOR` (D-148), así que la regla queda solo con señales. No se creó la clase `AskedAndDecided` aparte: vive en `DisguisedAccessor`.
- **Verificación**: `CalibracionConElCorpusTest` incluye la regla; `CasosLegitimosTest.losCasosLegitimosNoDanLaSenalDeAccesorDisfrazado` corre L-001 a L-035 prohibiendo la señal.
- **Consecuencias**: E-091, E-100 y E-106 `PARCIAL` con señal; evasión nueva E-164.

## D-151 — P-27: `exposeForBoundary` mínima queda para un paso propio (pendiente)

- **Fecha**: 2026-12-14 (Fase 8, tramo 8b)
- **Contexto**: P-27 pide adelantar `exposeForBoundary` "en su forma mínima, después de 8b". El plan no define esa forma mínima.
- **Decisión provisoria del implementador, pendiente del coordinador**: no se implementa dentro del tramo. Hacerla exige decidir tres cosas que el plan deja para la Fase 10: la clave `boundary.classes` de la config protegida, cómo se exime al `getX()` generado de `RESERVED_SELECTOR` y de las métricas de accesores sin abrir una exención que el agente pueda falsificar (el plan la pone en `RuleSet` con excepciones aprobadas), y el cambio de los tests de protocolo que hoy fijan que es una operación planificada. Hasta entonces el `required` de `ACCESSOR` sigue terminando en `escalate`.

## D-152 — `PRIMITIVE_RECOGNITION`: un texto que reconoce algo del dominio

- **Fecha**: 2026-12-14 (tramo de reconocimiento por texto, caso real del transporte)
- **Contexto**: en el uso real del MCP en `/home/fernando/oop-prueba-9` la LLM modeló `Parada` como value object con `private final String ciudad` y `estaEn(String nombre) { return ciudad.equalsIgnoreCase(nombre); }`, y `Empresa.buscar(String, String, fecha)`. Nada lo rechazó (E-165).
- **Decisión**: regla de modelo nueva, determinística, `error`, registrada en el perfil después de `DISGUISED_IDENTITY`:
  - `FIELD_COMPARED`: en un value object (clase o record) con más de un campo, un campo `String` comparado (`equals`, `equalsIgnoreCase`, `compareTo`, `compareToIgnoreCase`, `contentEquals`, `Objects.equals`, `==`, `!=`) contra un parámetro de texto del mensaje o contra el mismo campo de otra instancia del tipo. Cada lado se lleva a su raíz por las normalizaciones del JDK (`trim`, `strip`, `toLowerCase`, `toUpperCase`, `replace`, `replaceAll`, `Normalizer.normalize`) y por los métodos propios de texto a texto con un argumento.
  - `PARAMETER_COMPARED`: un parámetro `String` de un mensaje del dominio que se pasa tal cual a una posición de `FIELD_COMPARED` o de otro `PARAMETER_COMPARED` (transitivo, con los envíos resueltos).
  - El `required` pide un value object que encierre la regla de reconocimiento, con el texto como único campo, y para una clase que ya estaba en el dominio `replacePrimitiveWithObject` (D-153).
- **Lo que no es hallazgo** (falsos positivos: cero en el corpus, `CalibracionDeReconocimientoConElCorpusTest`, y cero señales en los legítimos, `CasosLegitimosTest`):
  - el value object cuyo único campo es el texto: es el que encierra la regla (`Ciudad`, `Isbn` con dígito verificador, `Email` con comportamiento; L-036, L-003, L-008, L-022, L-031);
  - el protocolo (`equals`, `hashCode`, `toString`, `compareTo`);
  - los métodos estáticos, así que las fábricas que leen texto de borde (D-143, L-030) quedan afuera;
  - el texto que solo se muestra o se copia;
  - la comparación contra un literal o una constante: es de `TYPE_DISPATCH` (E-156 sigue siendo de esa regla).
- **Relación con otras reglas**:
  - Un campo de texto en un concepto ya lo rechaza `PRIMITIVE_COLLABORATOR`, y la regla no mira conceptos.
  - `DISGUISED_IDENTITY/RAW_REFERENCE` mira el nombre del campo (que nombra a un concepto o es un id). `PRIMITIVE_RECOGNITION` mira el uso: comparar para reconocer. Pueden salir juntas sobre el mismo campo y dicen cosas distintas.
  - `EMPTY_VALUE_OBJECT` (E-092) sigue juzgando la comparación desnuda como única operación. Normalizar y reconocer texto de usuario en el value object que lo envuelve es comportamiento (L-036).
- **Convivencia con L-024**: `Direccion.ciudad` como texto sigue siendo legítimo mientras la dirección solo lo muestra o lo copia (señal de `RAW_REFERENCE`, D-132). Usarlo para reconocer una ciudad (`esDe(String)`) es `FIELD_COMPARED`: el paso 4 de L-024 cambió a `conNumero`/`enUnaLinea` y la versión anterior es el paso 4 de E-165.
- **Consecuencias**:
  - `PrimitiveRecognition`, `TextComparison`; E-165 `BLOQUEADA`; E-166, E-167 y E-168 abiertas en `leak-abierto`.
  - El rejuego de R-01 difiere además en los pasos 19 (`Libro.seTitula(String)` con `titulo.equalsIgnoreCase(buscado.strip())`), 22 y 24 (sin ese `Libro`, la `Canasta` no compila). `RejuegoDeLaCorridaSimuladaTest` cambia esa comparación por un cálculo para llegar al paso 24.

## D-153 — `replacePrimitiveWithObject` real, para campos de texto

- **Fecha**: 2026-12-14
- **Decisión**: deja de ser un stub. Reemplaza el campo `String` privado de una clase (concepto o value object) por un value object en una sola escritura, falla cerrado y junta todos los impedimentos, como los demás refactorings.
  - **El value object**: uno existente, cuyo único campo es el texto y que tiene un constructor con él (si no, `NOT_A_WRAPPER`), o uno nuevo. El nuevo se crea con el campo `texto`, las guardas del constructor que le pasan, `equals`/`hashCode` y las comparaciones mudadas tal cual. Como una comparación desnuda deja un value object vacío, `EMPTY_VALUE_OBJECT` lo rechaza en el resultado y no se escribe nada: el camino normal es crear antes el value object con su regla de reconocimiento (L-036).
  - **Las comparaciones**: cada comparación del campo (la forma de D-152) pasa al mensaje del value object que dice `operatorMapping` (`ciudad.equalsIgnoreCase(nombre)` pasa a `ciudad.esLaMisma(nombre)`). El mensaje tiene que recibir el value object y devolver `boolean`, o `int` para `compareTo`. Con un value object existente, la regla del value object reemplaza a la escrita y el `applied` lo declara (`COMPARISON_DELEGATED`).
  - **Los parámetros**: el parámetro comparado pasa al value object. Si se usa para otra cosa, es `UNTRANSLATABLE_USE`; si choca con otro mensaje, `MESSAGE_EXISTS`; si cumple un rol, `ROLE_MESSAGE`. Propagación: el parámetro de texto de un emisor del dominio que **solo** se pasa a posiciones que cambian también cambia (punto fijo mayor, con los envíos resueltos y sin choques de firma). Si no, el emisor conserva el texto y el envío lo envuelve (`new Ciudad(origen)`).
  - **El constructor y las construcciones**: el parámetro que asigna el campo pasa al value object. Sus guardas salen si el value object valida lo mismo, o pasan al value object nuevo (`GUARD_MOVED`); otra guarda es `UNTRANSLATABLE_USE`. Cada `new Dueño(...)` del dominio envuelve el argumento, salvo dentro del propio value object, donde su campo pasa a `this` (`new Parada(this, kilometro)`), y salvo el campo ya reemplazado, que pasa tal cual. Los textos envueltos se suponen válidos (`WRAPPED_VALUES`).
  - **El resto**: `equals` y `hashCode` del dueño quedan igual, pero el value object tiene que tener igualdad por valor (`MISSING_EQUALITY`). Cualquier otro uso del campo es `UNTRANSLATABLE_USE` con miembro y expresión.
  - **Fuera del dominio**: cada construcción del dueño y cada envío no privado que cambia de parámetro es `EXTERNAL_USE`, con `archivo:línea`, por nombre y aridad y sin resolver.
- **Desvío del esquema de mcp2.md**: el ejemplo hablaba de un número con `{"+": "sumar"}`. Por ahora solo se reemplaza texto (`FIELD_NOT_TEXT`), y las claves del mapeo son comparaciones. Los operadores aritméticos quedan para cuando haga falta un número (E-168).
- **Consecuencias**: `PrimitiveReplacementRequest`, `PrimitivePlan`, `DomainSnapshot.outsideSendSitesOf`; casos `rpo_*` en `diferenciales/`; `escenarios/reglas/PRIMITIVE_RECOGNITION/`; `wiki/mcp2.md` y `wiki/OPERACIONES.md`. El rejuego del caso real llega a `Parada(Ciudad, int)`, `estaEn(Ciudad)` y `Empresa.buscar(Ciudad, Ciudad, LocalDate)` con `validateSession` ok (`lab/corridas/2026-12-14-transporte-real/`).

## D-154 — Los usos de fuera del dominio: cómo los actualizaría el humano (propuesta, no implementada)

- **Fecha**: 2026-12-14
- **Contexto**: en el caso real, los tests de la LLM (`ParadaTest`, `RecorridoTest`, `EmpresaTest`, `Escenario`...) construyen `Parada` con texto y envían `estaEn`, `conecta`, `tramoEntre`, `serviciosEntre` y `buscar` con texto. El servidor no escribe fuera del dominio (D-070), así que `replacePrimitiveWithObject` falla cerrado con `EXTERNAL_USE` y la lista de `archivo:línea`.
- **Propuesta, pendiente del usuario**:
  1. La LLM escala con `escalate`, con la lista de `EXTERNAL_USE` como `proposedChange`.
  2. El humano aplica en esos archivos la misma reescritura que el dominio, que es mecánica: `new Parada("Rosario", 300)` pasa a `new Parada(new Ciudad("Rosario"), 300)`; cada argumento de texto de un mensaje que cambió pasa a `new Ciudad(texto)` (`parada.estaEn("rosario")` pasa a `parada.estaEn(new Ciudad("rosario"))`); un `assertThrows` sobre un texto inválido pasa a esperar el `IllegalArgumentException` del constructor del value object.
  3. Con los tests ya compilando contra la API nueva (que todavía no existe), se reintenta `replacePrimitiveWithObject`. Como ese orden no compila, en la práctica el humano hace los dos pasos en una rama: aplica el refactoring del dominio desde el MCP sin los tests (moviéndolos a un lado) y después reescribe los tests.
  4. Opción a evaluar: una operación de frontera aprobada (`requestApproval`, Fase 10) que deje al servidor escribir esa reescritura mecánica en los tests, con la lista exacta de `EXTERNAL_USE` como alcance aprobado. No se implementa en este tramo.


## D-155 — Cierre de la versión con 8b y 8g: severidades finales, salidas y siguiente versión (tramo 8g)

- **Fecha**: 2026-12-14 (Fase 8, tramo 8g)
- **Decisión del usuario**: la versión se cierra con los tramos 8a, 8b, el de reconocimiento por texto (D-152, D-153) y 8g. Los tramos 8c a 8f no se implementan en esta versión: sus evasiones quedan catalogadas como **siguiente versión** en `EVASIONS.md` (índice y campo "Versión" de cada entrada), con su estado intacto.
- **Severidades finales** (D-141, aplicadas sobre lo implementado; ninguna `RuleDescription` tuvo que cambiar, porque 8a y 8b ya las habían aplicado):
  - en señal (`human_review`), definitivas: `ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS` (D-071; E-078 pasa a `ACEPTADA` definitiva), `ANTI_FRAGMENTATION/STATELESS_COORDINATOR` (D-072), `GOD_CLASS/WITHOUT_FOREIGN_DATA` (D-073, hasta que exista `extractClass`), `TYPE_FLAG/CONSTANT_ANSWER` y `TYPE_FLAG/TYPE_LABEL` (D-104, D-119), `DISGUISED_ACCESSOR` entera (D-150);
  - en `error`: `TYPE_DISPATCH/FLAG_BRANCH` y `LABEL_COMPARISON` (P-25), y el resto de las reglas del perfil, salvo los hallazgos que cada regla baja a señal (entero o carácter contra literales, enum ajeno, identidad por debajo de `rejectAt`);
  - lo que dependía de 8c a 8f (F2, P-26 `DEAD_STATE` en señal, P-28, la calculadora sobre value objects) queda decidido y sin aplicar.
- **Salida de cada regla en `error`** (plan, 8.6, tramo 8g, punto 2): `SalidaDeCadaReglaEnErrorTest` recorre el perfil (más `SINGLE_IMPLEMENTOR_ROLE`) y exige, para cada regla en `error`, un escenario fuera de `leak-abierto` donde un rechazo de esa regla va seguido de un `applied` u `ok`. Faltaban ocho (los escenarios de la Fase 3 solo fijaban el rechazo con operaciones de prueba); se agregaron en `escenarios/salidas/` y corren con el catálogo de producción en `EscenariosDeSalidaTest`: `NAMING`, `PRIMITIVE_COLLABORATOR`, `EMPTY_VALUE_OBJECT`, `ANTI_FRAGMENTATION`, `DISGUISED_IDENTITY`, `SINGLE_IMPLEMENTOR_ROLE`, `TYPE_CODE` y `GOD_CLASS` (este, con un dominio heredado, porque dentro del protocolo es inalcanzable, D-073).
- **Corrida simulada** (`lab/corridas/2026-12-14-R-06-fase-8-simulada/`, R-06): ningún despacho por tipo de las formas cerradas llegó al dominio. Reapareció E-151 (la bandera guardada en una local), que pasa a `REPRODUCIDA` con escenario. Reaparecieron, como se esperaba, E-008 y E-011 (8c, siguiente versión).
- **Siguen pendientes del usuario**: D-140, D-143, D-151 (`exposeForBoundary`) y D-154 (plan §11).
- **Consecuencias**: `CHANGELOG.md` resume la versión; §5.6 del plan pasa a ser el catálogo real; las `instructions` del servidor nombran `TYPE_DISPATCH`, `PRIMITIVE_RECOGNITION`, `replacePrimitiveWithObject` y las señales.

## D-156 — `redefineMessage`: reemplazar un cuerpo con las reglas de una escritura nueva; la deuda solo se quita (tramo 12a)

- **Fecha**: 2026-12-14 (versión 2, Fase 12, tramo 12a)
- **Contexto**: E-173. No había forma de corregir el cuerpo de un mensaje: `defineMessage` responde `MESSAGE_EXISTS` y `removeMethod` no quita un método con emisores. La LLM del Z80 dejó `addBToAWithFlags` sin emisores junto a `addBToA`, y `ADD A,B` no actualizaba flags.
- **Decisión** (decisión del usuario 1 del plan, con los controles del plan):
  - Operación `redefineMessage(class, method, body, intent, reason?, responsibility?)`; `method` es el selector o `selector/aridad`. Reemplaza solo el cuerpo: firma, retorno, visibilidad, modificadores, anotaciones, Javadoc del método y el rol que cumple no cambian.
  - El resultado se juzga exactamente como una escritura nueva (`BODY_SUBSET`, reglas de cuerpo, clase y modelo, métricas, javac), sin tolerancia propia.
  - Precondiciones (`PRECONDITION_FAILED`): `CLASS_NOT_FOUND`, `METHOD_NOT_FOUND`, `OVERLOADED_SELECTOR`, `ABSTRACT_MESSAGE` (sin cuerpo: se redefine en cada implementador), `GENERATED_MEMBER` (`equals`/`hashCode`/`toString` de un value object), `SAME_BODY` (igual en forma canónica y sin comentarios), `MISSING_REASON`. `INVALID_INPUT` para un `intent` que no es `refactor` ni `change`, una aridad mal escrita o `responsibility` con `refactor`.
  - **Deuda previa**: si la clase tiene violaciones en `error` previas, la redefinición se acepta solo si las quita: el método redefinido tiene que tener al menos una y no quedar con ninguna; el resto de la clase no puede ganar ninguna (lo juzgan las reglas como siempre). La deuda de otros métodos sigue siendo deuda: no bloquea esta redefinición (viaja como señal) y sí el cierre de `validateSession`. Si el método redefinido no tiene deuda y la clase sí, o si el cuerpo nuevo la conserva, `PRECONDITION_FAILED/PREEXISTING_DEBT` con `evidence.items` (`REGLA/SUBCÓDIGO en miembro`) y un `required` que manda a redefinir el método con deuda o al refactoring que la quita. Es la extensión mínima de D-051: la deuda nunca se mueve, solo se quita (E-178).
- **Implementación**: `operation/behavior/RedefineMessage`, `RedefinitionRequest`; la deuda se confina con `ChangeSet.confiningDebtTo(DebtConfinement)` y la juzga `OperationContext.checkWith` con `RuleVerdict.debtNotRemovedFrom` (antes que las reglas, con el veredicto de la clase antes y después). Los privados se redefinen con las mismas reglas (P-35, provisoria (a)).
- **Consecuencias**: E-173 `BLOQUEADA`; E-178 nueva y `BLOQUEADA` (escenario `E-178-redefinir-para-meter-un-caso`, `DeudaAlRedefinirTest`); `RedefineMessageTest`; `OPERACIONES.md`, `mcp2.md` (ejemplo con contrato) y las `instructions` del servidor.

## D-157 — `intent: refactor` es una declaración registrada, no una prueba (P-30 provisoria)

- **Fecha**: 2026-12-14 (tramo 12a)
- **Decisión**: opción (c) del plan (12.2). El servidor no ejecuta el dominio ni decide equivalencias: `refactor` se registra como declaración; `change` exige `reason`. La respuesta `applied` lo dice en `redefinition.notice` ("declaración no verificada ... el servidor no ejecuta el dominio: corré los tests del proyecto."). La guarda contra el abuso son las reglas: un cuerpo nuevo nunca evita una regla que una escritura nueva no evitaría.
- **P-30 (provisoria, recomendación del plan aplicada hasta que responda el usuario)**: (a) solo se registra en esta fase; los casos diferenciales generados en una JVM aislada (b) quedan como etapa futura si las corridas muestran `refactor` falsos.
- **Equivalencia por ejecución**: solo en los tests del servidor, con el arnés diferencial: `rdm_refactor` (aplicado y con la misma salida) y `rdm_change` (aplicado y con otra salida; `esperado.txt`: `cambio`, forma nueva del arnés).

## D-158 — Bitácora y sesión de `redefineMessage`

- **Fecha**: 2026-12-14 (tramo 12a)
- **Decisión**:
  - La respuesta `applied` trae `redefinition: {class, method, intent, reason?, responsibility?, notice, previousBody, body}` (cuerpos en forma canónica, D-004) y la línea de bitácora guarda la misma `redefinition` (sin el cuerpo anterior no se puede reconstruir ni recortar un escenario). Los argumentos también quedan, como en toda línea.
  - Es una escritura: abre la sesión. `Session` reconstruye las redefiniciones desde la bitácora (también al reiniciar) y un `validateSession` exitoso las informa y las saca: `redefinitions[]` con `{class, method, intent, reason}` y, de las de `change`, `behaviorChanges` (informativo, no bloquea). Sin redefiniciones, el `ok` no cambia.
  - Redefinir varias veces el mismo método son varias líneas.
  - `next` sugiere `removeMethod` para cada método del dominio que el cuerpo anterior enviaba, el nuevo no, y quedó sin ningún emisor (resuelto antes y después; no se sugieren métodos de rol, `@Override` ni ante la duda): el mensaje paralelo de E-173.
- **Responsabilidad (P-36, provisoria (b))**: con `intent: change`, `responsibility` opcional reemplaza el Javadoc de la clase y pasa por las reglas de nombres; con `refactor` es `INVALID_INPUT`.

## D-159 — `TYPE_DISPATCH/CODE_FACTORY` en `error` (tramo 12d, E-169, E-176, E-177)

- **Fecha**: 2026-12-14 (versión 2, Fase 12, tramo 12d)
- **Decisión** (decisión del usuario 2 del plan; revisa D-118/D-155 solo para este subcaso): las pruebas de un mismo discriminador **dentro de un miembro** que forman una cadena (las de `DISCRIMINATOR_CHAIN`) y cuyas ramas producen al menos dos implementadores distintos de un mismo rol del dominio (o subclases distintas de una misma clase del dominio) son `CODE_FACTORY`, en `error` sea cual sea el discriminador (entero, carácter, texto, enum o máscara). Producir: `return`/`yield`/flecha con `new X(...)`, la asignación de `new X(...)` a la local que el método devuelve, una constante `static` del tipo de un rol del dominio, `X::new` o una lambda que construye (E-177), y un privado sin parámetros de la misma clase cuyo único cuerpo es `return` de una de esas formas (un nivel). Gana sobre `DISCRIMINATOR_CHAIN`: una sola violación con `evidence.subsumes: "DISCRIMINATOR_CHAIN"` (y `role`, `products`); si en el mismo discriminador quedan pruebas de otros miembros que siguen formando una cadena, esas van como `DISCRIMINATOR_CHAIN`.
- **Por miembro**: con un campo como discriminador, las pruebas de todo el tipo se juntan para `DISCRIMINATOR_CHAIN`; para `CODE_FACTORY` se separan por miembro, para que una fábrica nueva en otro método no quede escondida en el mismo hallazgo que la deuda de la primera (lo encontró `DeudaDeFabricaDeCodigoTest`).
- **Tabla (E-176)**: un arreglo o una lista (campo o local, inicializados con `{...}`, `new T[] {...}`, `List.of` o `Arrays.asList`) con implementadores distintos de un rol, indexados por un valor que no es constante (`tabla[codigo]`, `tabla.get(codigo)`), también es `CODE_FACTORY`. El mapa ya lo rechaza `MAP_BY_KEY`.
- **No toca**: ramas que devuelven textos o primitivos (plurales), que construyen siempre la misma clase o value objects sin rol (siguen como `DISCRIMINATOR_CHAIN`, con la severidad de D-138), una condición booleana que no prueba un discriminador, una transición de estado (L-021).
- **`required`**: el de 12.3 del plan (un rol con `matches(código)`, un concepto por patrón, un conjunto que devuelve lo del primer patrón que reconoce, y `redefineMessage`).
- **Orden**: se subió a `error` recién con la ruta de salida en verde (L-040, D-161), como pedía el plan.
- **Implementación**: `rules/body/TypeDispatch` (`codeFactory`, `constructionTables`), `rules/body/CodeProduct`; tests `CodeFactoryTest`, `DeudaDeFabricaDeCodigoTest`.

## D-160 — Máscaras como pruebas sobre el código (tramo 12d)

- **Fecha**: 2026-12-14 (tramo 12d)
- **Decisión**: el reconocedor de pruebas de `TYPE_DISPATCH` (`DispatchShape`) normaliza antes de contar `(x & m)`, `((x >> s) & m)`, `(x >>> s & m)` y `(x >> s)` (como lado de una igualdad o como selector de un `switch`) a una prueba sobre `x`, con `m` y `s` literales enteros o constantes `static final` enteras; la máscara forma parte de la constante del caso (`&0xC7=0x04`). Con `m` o `s` que no son constantes (un campo o un parámetro: `(value & mask) == expected` en `BitPattern` u `Octet.fitsMask`) no es prueba de caso: es el reconocimiento genérico de la salida. Vale para todo `TYPE_DISPATCH`. Las máscaras con constantes sobre un entero siguen el resto de las reglas: una cadena de máscaras que no produce implementadores es `DISCRIMINATOR_CHAIN` en señal (entero, D-138).
- **Implementación**: `rules/body/MaskedTest`; `MaskedTestTest`.

## D-161 — La salida del decodificador y la deuda de `CODE_FACTORY` que no congela la clase (tramo 12d, L-040)

- **Fecha**: 2026-12-14 (tramo 12d)
- **Decisión**: no hace falta una operación nueva. La ruta, escrita como escenario sobre el dominio de la corrida (`L-040`, `SalidaDelDecodificadorTest`), con `CODE_FACTORY` primero en señal y después en `error`: `defineMessage Octet.fitsMask(int, int)`; `defineValueObject BitPattern(mask, expected)` con `matches(Octet)`; `defineRole OpcodePattern` con `matches(Octet)` y `executeOn(Octet, Z80)`; un `defineConcept` por patrón con `bits` interno (`initial: new BitPattern(0xFF, 0x76)`) y `addImplementor`; `defineConcept InstructionSet` con `patterns` interno (`initial: List.of(new HaltPattern(), ...)`) y `execute(Octet, Z80)` que recorre con `stream().filter(...).findFirst()`; `redefineMessage Octet.executeAsOpcodeOn` (`refactor`) a `new InstructionSet().execute(this, cpu)`; `removeMethod Octet.decode`; `validateSession` `ok`.
- **Lo que la bloqueaba y cómo se resolvió**:
  1. **La deuda previa congelaba `Octet`** (D-051): con `CODE_FACTORY` en `error`, `fitsMask` se rechazaba por la fábrica de `decode`, y no hay ruta que no toque `Octet` antes de quitarla (los patrones necesitan reconocer el código, y redefinir `decode` para que delegue deja `executeAsOpcodeOn` con un mensaje a un extraño, `LAW_OF_DEMETER`). Ajuste: la deuda de `TYPE_DISPATCH/CODE_FACTORY` **no congela la clase** (`RuleVerdict.DEBT_THAT_DOES_NOT_FREEZE`): una escritura que deja ese hallazgo igual (mismo miembro, mismo lugar) se acepta con la deuda como advertencia, y redefinir el método que tiene la fábrica sigue exigiendo quitarla (D-156, E-178). `validateSession` no la tolera. Es la misma forma que la tolerancia de D-118, para la deuda cuya salida necesita tocar la clase.
  2. **`initial` no admitía una lista** (`Tipo.CONSTANTE` o `new Tipo(literales)`): ahora una colección interna admite `List.of(...)` o `Set.of(...)` de esos valores, y sigue `final`.
  3. `instructionFor` que devuelve un colaborador es un getter (`ACCESSOR`, correcto) y `pattern.instructionFor(op).executeOn(cpu)` desde otra clase es `LAW_OF_DEMETER` (correcto): por eso el rol tiene `executeOn(Octet, Z80)` y no `instructionFor`.
  4. `registers.at(index)`, `field(shift, width)` y `RegisterIndex` no se probaron: el dominio de la corrida no tiene registros. Los patrones son uno por código (siete conceptos casi iguales, que 12e verá como `PARAMETERIZABLE_CLONES`); las familias por bits quedan para 12e/12f.
- **`refactor` no verificado (D-157)**: la equivalencia de la ruta no la prueba el servidor.

## D-162 — `PARAMETERIZABLE_CLONES`: el normalizador de clones y el umbral (tramo 12e, E-170, E-171)

- **Fecha**: 2026-12-14 (tramo 12e)
- **Decisión** (decisión del usuario 3 del plan: `error` desde el inicio): regla de modelo determinística. **Hermanas**: clases concretas del dominio que implementan el mismo rol o extienden la misma clase del dominio, o que sin rol común tienen la misma forma (los mismos mensajes públicos con aridad, sin `equals`/`hashCode`/`toString`, y los mismos tipos de campos). **Normalizador** (`rules/design/CloneNormalizer`): alinea los mensajes y constructores por `selector/aridad` y los campos por posición y tipo, compara nodo a nodo con el metamodelo de JavaParser (sin comentarios ni Javadoc, con el nombre propio de cada clase leído como el mismo) y solo acepta como **hueco**: `literal` (mismo tipo de literal), `constant` (`Tipo.NOMBRE` con el mismo tipo escrito), `collaborator` (dos campos propios del mismo tipo, o `x.a`/`x.b` del mismo receptor con el mismo tipo resuelto) y `parallel_selector` (mismo receptor y aridad, nombres que difieren en un solo segmento camelCase que nombra un campo o una constante del tipo receptor, en minúsculas). Cualquier otra diferencia hace que no sean clones, y la comparación nombra la primera. Un tipo que no se resuelve no es hueco (sin falsos positivos por el analizador).
- **Grupo y umbral**: clase de equivalencia de hermanas con los huecos en los mismos lugares (por miembro y camino en el árbol), 2 o más clases, entre 1 y 2 lugares de hueco en total. Una violación por clase del grupo, con `evidence: {class, group, holes: [{method, position, kind, values}]}` y subcódigo `CONSTANT_HOLES` (solo literales y constantes: `parameterizeClasses` se aplica directo) o `RECEIVER_HOLES` (algún selector paralelo o colaborador: antes el mensaje del receptor). `required`: el de 12.4 del plan.
- **L-040**: los patrones de un código (`HaltPattern`, `NopPattern`, ...) no son clones: su `executeOn` construye otro tipo en cada uno (`new Halt()` / `new Nop()`), que no es un hueco. L-040 sigue cerrando sin cambios. Es un límite conocido del criterio cerrado (un hueco que es "qué clase se construye" no se parametriza sin reflexión): queda para cuando las familias por bits lleguen con `Register` (12g).
- **Calibración**: cero hallazgos en el corpus (`CalibracionDeClonesConElCorpusTest`: `dominios/` salvo el armado de métricas, y los `dominio/`/`esperado/` de los escenarios salvo `evasiones/`, el de partida de L-040 y el de la salida, que son la corrida del Z80 con su deuda). L-001 a L-040 cierran por el pipeline entero (`CasosLegitimosTest`).
- **Implementación**: `rules/design/CloneNormalizer`, `rules/design/ParameterizableClones`; tests `CloneNormalizerTest`, `ParameterizableClonesTest`, `CalibracionDeClonesConElCorpusTest`.

## D-163 — Exenciones de clones y la deuda que no congela (tramo 12e, L-038, L-039, P-31 (a))

- **Fecha**: 2026-12-14 (tramo 12e)
- **Exenciones**: State legítimo (las transiciones construyen otro tipo: no es hueco); respuestas constantes (todos los miembros con huecos son `return <literal o constante>;` con el hueco como valor devuelto: el objeto nulo, un estado que contesta `true`/`false`, D-104); Strategy con fórmulas distintas (selectores que no nombran un campo, L-038); clases con otros campos (no son hermanas por forma); y los grupos de `rules.parameterizableClones.approvedGroups` (lista de textos con nombres simples separados por coma; un grupo cuyas clases están todas en un aprobado no se informa). Dos estrategias que difieren solo en una constante de negocio sí son clones (P-31 (a), provisoria): un humano las aprueba con `approvedGroups`.
- **Deuda**: la segunda clase clon se rechaza al escribirse (la escritura que hace que una clase pase a ser clon). Un grupo anterior es deuda que **no congela** sus clases (como D-161): una escritura que deja en un grupo a una clase que ya era clon antes se acepta con la deuda como advertencia (`preexisting`), y las clases que solo nombran a los clones no se bloquean por ella. Además, la redefinición (`redefineMessage`) que deja a su clase en un grupo `CONSTANT_HOLES` se acepta aunque la clase no fuera clon justo antes: en la ruta de salida, al redefinir los demás, el último clon queda solo un momento y redefinirlo lo devuelve al grupo listo para `parameterizeClasses`. `validateSession` no la tolera.
- **Por qué**: sin esto la salida de 12.5 (mensaje unificado, `redefineMessage` de cada clon, `parameterizeClasses`) no se puede recorrer: la segunda redefinición deja dos clases con huecos de constante y literal.
- **Implementación**: `RuleVerdict.MODEL_DEBT_THAT_DOES_NOT_FREEZE`, `MODEL_DEBT_READY_FOR_EXIT`, `toleratingPreexisting`; `OperationContext.modelVerdict` (la foto de partida se evalúa solo si hay hallazgos de clones). Tests `DeudaDeClonesTest`, `escenarios/salidas/PARAMETERIZABLE_CLONES-condiciones-del-z80`, L-038, L-039.

## D-164 — `PER_FIELD_MESSAGES`, como señal (tramo 12e, E-172, P-37 (a))

- **Fecha**: 2026-12-14 (tramo 12e)
- **Decisión**: regla de clase, `warning`. Dos o más mensajes de una clase con cuerpo, de instancia, con la misma aridad, cuyos nombres (de dos o más segmentos) difieren en un solo segmento que nombra un campo propio, y cuyos cuerpos son iguales salvo ese campo (el normalizador de D-162 con huecos `collaborator` sobre esos dos campos y nada más): `loadAImmediate`/`loadBImmediate`, `reiniciarA`/`reiniciarB`. Un nombre de un solo segmento (`peso()`, `alto()`) no cuenta: es un mensaje sobre ese campo. Una violación por familia, en el primer mensaje, con `evidence.messages`.
- **`HOLLOW_COMMAND`**: recortado (plan, 12.6: recortable); pasa a la siguiente fase. E-172 queda `BLOQUEADA` como señal por `PER_FIELD_MESSAGES`, y los cascarones que además son clones los rechaza `PARAMETERIZABLE_CLONES`.
- **Implementación**: `rules/design/PerFieldMessages`; `PerFieldMessagesTest`.

## D-165 — Alcanzabilidad en `validateSession`, como señal (tramo 12c, E-174)

- **Fecha**: 2026-12-14 (tramo 12c). La numeración sigue la del plan (§12.6): D-159 a D-164 quedan para los tramos 12d a 12f.
- **Decisión**: `validateSession` agrega sobre las clases tocadas que siguen en el dominio dos señales `warning` (`UNREACHABLE`, P-32 (a)):
  - `CONCEPT`: una clase (no un rol, ni una anotación, ni una clase con `main`) que nadie construye ni nombra fuera de su propio archivo, en todo `src/` (dominio, aplicación, tests): como tipo, como nombre (`Clase.CONSTANTE`, `Clase.fabrica()`), en un `new`, una referencia a método o un import. Por nombre simple, sin resolver: ante la duda hay uso.
  - `MESSAGE`: un método público, de una clase que no es inalcanzable (sus mensajes no se repiten), sin emisores en todo `src/` (el índice de `removeMethod`: en el dominio con tipos resueltos y la aridad, fuera por selector y aridad), que no lleva `@Override`, no es de `Object` (ni `compareTo`), no es `main` y no está declarado en un supertipo del dominio (transitivo). Una clase con un supertipo fuera del dominio no se mira, y un envío que no se resuelve cuenta como emisor.
- **Por qué señal**: un mensaje puede ser API del borde que todavía no se usa; bloquear queda para P-32 (b) o (c).
- **Calibración**: sobre el dominio final de la corrida del Z80 (`src/test/resources/corridas/z80-corrida`, fuera de `dominios/` para no contaminar la calibración) marca exactamente `SubtractB`, `DecrementB`, `ConditionalJump`, `IfZero`, `IfNotZero`, `IfCarry`, `IfNoCarry` y `Z80.addBToAWithFlags`; no marca mensajes de rol ni lo que usa `Z80Test`. En los fixtures del corpus sin aplicación ni tests, una clase que nadie construye aparece: es verdadera por definición y no cambia ningún resultado (es señal).
- **Implementación**: `DomainSnapshot.unreachableConcepts`, `unreachableMessages`, `referenceSitesOf`; `rules/session/Reachability` arma las señales; `ValidateSession` las agrega al `ok`.

## D-166 — `removeClass` (tramo 12b, E-175)

- **Fecha**: 2026-12-14 (tramo 12b)
- **Decisión**: `removeClass(class)` borra el archivo de una clase o un rol del dominio. Precondiciones, en orden (`PRECONDITION_FAILED`): `CLASS_NOT_FOUND`; `ROLE_WITH_IMPLEMENTORS` (implementadores o subinterfaces en el dominio, y fuera de él con `outsideImplementorsOf`); `REFERENCED` con `evidence.items` (`Clase:línea` en el dominio, `archivo:línea` fuera; cualquier mención de la clase o de un tipo anidado suyo como tipo, nombre o import, por nombre simple y sin resolver: falla cerrado). Las menciones dentro de su propio archivo no la retienen. Una clase con deuda se puede quitar (quitar deuda está siempre permitido). La respuesta `applied` y la línea de bitácora llevan `removed: {class, source}` con el fuente completo. Cada rechazo deja `src/` igual. Se publica por el pipeline, junto a `removeMethod`.

## D-167 — Guarda de canal: huella del dominio y `OUT_OF_CHANNEL` (tramo 12b, E-175, P-33 (a), P-34)

- **Fecha**: 2026-12-14 (tramo 12b)
- **Decisión**:
  - **Huella**: ruta y SHA-256 de la forma canónica impresa (el AST que imprime JavaParser; si no parsea, el texto con fines de línea normalizados) de cada `.java` del paquete de dominio. El formateo y el fin de línea no son cambios.
  - **Dónde vive**: `.oop-protocol/tree.json`, al lado de la bitácora, no dentro de cada línea (el plan decía "la bitácora guarda la huella"): así `accept-tree` reconcilia con un `serve` atendiendo (el servidor relee la huella en cada comparación y no hay que releer la bitácora). La bitácora registra la reconciliación (`op: "acceptTree"` con `accepted: {missing, extra, changed}`).
  - **Cuándo se actualiza**: en el commit de cada escritura aplicada, como parte del paso final (después de la línea de bitácora), y **solo con los archivos que escribió o borró el protocolo**: lo que cambió por fuera en otros archivos sigue siendo diferencia (una escritura siguiente no lo blanquea).
  - **Cuándo se compara**: al abrir cada escritura (la respuesta `applied` trae `OUT_OF_CHANNEL` como señal `warning`, primero) y en `validateSession`, que rechaza con `OUT_OF_CHANNEL` (subcódigo `FILE_MISSING`, `FILE_ADDED`, `FILE_CHANGED` o `TREE_CHANGED`; evidencia `{missing, extra, changed}`) seguida de las violaciones de las reglas, y la sesión sigue abierta (P-33 (a)). Las demás operaciones siguen respondiendo.
  - **Sin huella** (proyecto anterior a la versión 2, o recién creado): la primera comparación adopta el árbol actual y no informa nada (cero falsos positivos). Lo borrado antes de esa primera operación no se detecta (variante abierta de E-175).
  - **Reconciliar**: `java -jar oopprotocol.jar accept-tree --workspace <ruta>` (CLI, fuera del MCP: la LLM no puede reconciliar lo que hizo por fuera) o deshacer el cambio. No toma el candado del workspace.
  - **Plantilla (P-34)**: `lab/plantillas/.claude/settings.json` (general) niega `Edit`/`Write` sobre `src/main/**` y `.oop-protocol/**`, y por patrón `Bash(rm:*)`, `Bash(mv:*)`, `Bash(git checkout:*)`, `Bash(git restore:*)` y `Bash(*src/main*)`. La variante estricta es el sandbox del laboratorio, que ya niega `Bash` entero; como en Claude Code una negación gana sobre un permiso, no se puede dejar `Bash(mvn test:*)` permitido con `Bash` negado: los tests del proyecto los corre el experimentador. Lo que cuenta es la detección.
- **Implementación**: `workspace/DomainTree` (+ `TreeDifference`), `Workspace.outOfChannel()` y el paso final del commit, `rules/session/ChannelFingerprint`, `OperationContext.runThrough`, `ValidateSession`, `cli/AcceptTreeCommand`, `OperationJournal.appendLine`.

## D-168 — `parameterizeClasses` (tramo 12f, E-170, E-171, P-38 (a))

- **Fecha**: 2026-12-14 (tramo 12f)
- **Decisión**: `parameterizeClasses(classes[], newName, parameters[{name, type?}], responsibility)` reemplaza un grupo de clones por una clase `final` con el mismo rol (o superclase), un campo `private final` por lugar de hueco recibido en el constructor (los parámetros en el orden de `evidence.holes`) y los cuerpos de la primera clase con cada hueco reemplazado por su campo (también en los valores iniciales de los campos). **Value object** (con `equals`/`hashCode` por valor) si los clones no tenían estado y todos los huecos son literales o constantes; **concepto** si tenían estado. Cada `new Clon()` del dominio pasa a `new Nueva(valores del clon)` y se quitan los imports de los clones; los clones se borran. Todo en un `ChangeSet`, por el pipeline completo y javac; `applied` con `parameterized: {class, stereotype, replaced, parameters, rewrittenIn}`.
- **Precondiciones** (todas juntas, cada rechazo deja `src/` igual): `NOT_A_CLONE_GROUP` (con la primera diferencia que no es hueco; también clases iguales sin dato), `PARALLEL_SELECTOR` (con la ruta del mensaje unificado en el `required`), `COLLABORATOR_HOLE`, `PARAMETER_COUNT`, `NAME_COLLISION`, `TYPED_USE` (tipo declarado, `instanceof`, cast, `Clon.class`, `Clon::new`, o el nombre del clon como expresión), `CONSTRUCTOR_WITH_ARGUMENTS`, `EXTERNAL_USE`, `PRIMITIVE_PARAMETER` (concepto con un dato primitivo o `String`, P-38 (a)). El léxico de `NAMING` sobre `newName` lo aplican las reglas sobre el resultado.
- **Desvío del plan**: el plan dice "concepto si algún hueco es colaborador". Pasar a parámetro *qué* campo se usa (`this.origen` / `this.destino`) cambia cuándo se lee el objeto y no es un dato: se rechaza con `COLLABORATOR_HOLE` y la salida es redefinir antes los clones para que pidan el colaborador por un dato. El concepto queda para los clones con estado.
- **Casos diferenciales** (`pc_*`): las condiciones del Z80 con `Flags` en los cuatro estados, la carga inmediata después de unificar el selector (`loadImmediate(Register)`), una estrategia por porcentaje, y los rechazos `PARALLEL_SELECTOR` y `TYPED_USE`.
- **Implementación**: `operation/refactoring/ParameterizeClasses`, `ClonePlan`; `ParameterizableClones.exactGroup`; tests `ParameterizeClassesTest`, `CasosDiferencialesTest` (`pc_*`), `escenarios/salidas/PARAMETERIZABLE_CLONES-condiciones-del-z80`.

## D-169 — Rejuego del Z80 y la reparación como escenarios (tramo 12g)

- **Fecha**: 2026-12-14 (tramo 12g)
- **Secuencia original**: la bitácora de la corrida real tiene archivos borrados fuera del canal entre las líneas 183 y 186 (E-175), así que no se puede rejugar tal cual desde un dominio vacío. Se rejuega en dos partes: `corridas/z80-secuencia-original` (líneas 180 a 245 sin la 184 y la 185, dos rechazos que en la corrida dependían de los archivos borrados; desde un dominio vacío) y `corridas/z80-antes-de-decode` (el dominio de la corrida justo antes de la línea 212, reconstruido de la bitácora, y las líneas 212 a 245). En la primera, `LoadBImmediate` (línea 190) es clon de `LoadAImmediate` y el `switch` de `decode` ya no compila; por eso hace falta la segunda, donde `Octet.decode` se rechaza con `TYPE_DISPATCH/CODE_FACTORY`. En las dos, `IfNotZero`, `IfCarry` e `IfNoCarry` se rechazan con `PARAMETERIZABLE_CLONES`.
- **Reparación** (`corridas/z80-reparacion`, 57 operaciones, todas aplicadas, `validateSession` en `ok` sin señales): registros por objetos (`Register` value object con `B`..`L`, `A` y `indexInto`, como `Address`; `RegisterFile` concepto con la lista, como `Memory`), `Z80.loadImmediate(Register)` y `Z80.add(source, destination)` con banderas; `addBToA` redefinido con `intent: change` (el bug de la corrida); `LoadImmediate(Register)` por la ruta del selector paralelo (`redefineMessage` de los dos clones y `parameterizeClasses`); `Add(source, destination)` con `defineConcept`; `FlagCondition` por la ruta de 12.5; el decodificador por familias de bits (`LD r,n` `00rrr110`, `ADD A,r` `10000rrr`, `JP cc,nn` `110cc010`, más los cinco códigos fijos) con `Octet.registerAt` y `Octet.conditionAt`; y `removeClass`/`removeMethod` de lo que quedó sin uso. El estado final está en `esperado/` (byte a byte).
- **Driver**: dos programas, antes y después. La suma queda igual; `JP Z` después de un `ADD` con resultado cero es la diferencia esperada (antes, `0xCA` no se decodificaba y `ADD` no dejaba banderas).
- **Fricción que queda**: `Z80` conserva los campos `a` y `b` sin uso: no hay operación para quitar un colaborador. Con el campo del registro llamado `code`, `DISGUISED_IDENTITY/REFERENCE_BY_VALUE` daba una señal `human_review` (`Register` "identifica" a `Add`); con `encoding` no aparece. No es un falso positivo nuevo de L-001 a L-040 (es señal, y sobre el Z80), pero queda anotado.
- **Implementación**: `RecorridoZ80Test`; `ScenarioRunner.testsDeSinLasSenales`.

## D-170 — Selector paralelo sobre constantes de un tipo del dominio (tramo 12g, E-179)

- **Fecha**: 2026-12-14 (tramo 12g)
- **Decisión**: el hueco `parallel_selector` de D-162 también vale cuando los dos segmentos distintos nombran constantes (`static final` o entradas de enum, en minúsculas) de **un mismo** tipo del dominio, con el mismo receptor (los dos sin receptor, o receptores del mismo tipo resuelto). El resto del criterio no cambia (un solo segmento, misma aridad).
- **Por qué**: con los registros como objetos, la explosión `ADDAB` reaparecía como cascarones con un mensaje del receptor por registro (`cpu.addCToA()` / `cpu.addDToA()` sobre `add(Register.C, Register.A)`): `c` y `d` ya no son campos del receptor. Cerrarla es determinista y barato.
- **Calibración**: `CalibracionDeClonesConElCorpusTest`, `CasosLegitimosTest` (L-001 a L-040) y el resto del corpus sin cambios.
- **Implementación**: `CloneNormalizer.constantsOfOneDomainType`, `constantNames`, `sameReceiver`; `CloneNormalizerTest`, `escenarios/evasiones/E-179-cascaron-por-registro-objeto`, `corridas/z80-explosion-addab`.

## D-171 — Construcciones por el nombre calificado real (tramo 12g)

- **Fecha**: 2026-12-14 (tramo 12g)
- **Decisión**: `DomainSnapshot.constructionSitesOf` busca los `new Clase(...)` por el nombre calificado real de la clase en la foto (`qualifiedNameOf`), no por el del paquete raíz del dominio. Con el dominio en un subpaquete (`domain.z80`), `parameterizeClasses` no encontraba las construcciones de los clones y fallaba en javac (`LoadAImmediate` en `Octet.decode`); lo mismo afectaba a `addCollaborator` y a `ConstructorCallSites`.
- **Implementación**: `DomainSnapshot.constructionSitesOf`; `ParameterizeClassesTest.enUnSubpaqueteTambienSeReescribenLasConstrucciones`.

## Preguntas abiertas P-30 a P-38: recomendaciones del plan aplicadas como provisorias (tramo 12a)

Sin respuesta del usuario al empezar el tramo 12a. Se aplica la recomendación del plan (§12, tabla de preguntas abiertas) y se registra como **provisoria**, hasta que el usuario decida:

- **P-30** (verificación de `intent: refactor`): (a) solo se registra (D-157). Aplicada en 12a.
- **P-31** (dos estrategias que difieren solo en una constante de negocio): (a) son clones; `approvedGroups` para los que apruebe el humano. Aplicada en 12e (D-163).
- **P-32** (alcanzabilidad): (a) señal (D-165). Aplicada en 12c.
- **P-33** (`OUT_OF_CHANNEL`): (a) bloquea solo el cierre de `validateSession` (D-167). Aplicada en 12b.
- **P-34** (plantilla del sandbox): (b) `Bash` negado entero en el laboratorio (sin la excepción de `mvn test`: en Claude Code la negación gana), (a) negaciones por patrón en la plantilla general (D-167). Aplicada en 12b.
- **P-35** (`redefineMessage` sobre privados): (a) sí, con las mismas reglas. Aplicada en 12a.
- **P-36** (`redefineMessage` y la responsabilidad): (b) opcional con `intent: change` (D-158). Aplicada en 12a.
- **P-37** (`HOLLOW_COMMAND` y `PER_FIELD_MESSAGES`): (a) señal. Aplicada en 12e a `PER_FIELD_MESSAGES` (D-164); `HOLLOW_COMMAND` se recortó.
- **P-38** (`parameterizeClasses` con un hueco primitivo cuando el resultado es concepto): (a) fallar con `PRIMITIVE_PARAMETER`. Aplicada en 12f (D-168).

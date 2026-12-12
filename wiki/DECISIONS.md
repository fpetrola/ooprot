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

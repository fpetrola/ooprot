# Registro de decisiones

Registro de decisiones del servidor MCP "OOP Protocol". Cada entrada tiene: id, fecha, contexto, decisión, alternativas descartadas y consecuencias.

**Origen del registro.** `mcp2.md` menciona un `DECISIONS.md` original con D-001 a D-049, pero no está en el repositorio y solo se conoce el contenido de D-046. Este registro arranca de nuevo: conserva **D-046** con su contenido conocido y numera las decisiones nuevas desde D-001, salteando 046. Si aparece el original, se fusiona (pregunta abierta P-2 del plan). Las decisiones que llenan un vacío de la especificación se marcan **reconstruida**.

Plan de referencia: [`plans/oop-protocol-mcp-plan.md`](plans/oop-protocol-mcp-plan.md).

## Índice

| Id | Decisión | Fecha | Estado |
|---|---|---|---|
| D-001 | Un solo módulo Maven; el sandbox queda fuera del reactor | 2026-12-12 | vigente |
| D-002 | JavaParser transforma, javac decide; las reglas fallan cerrado | 2026-12-12 | vigente |
| D-003 | Resolución de tipos sobre la foto del dominio en memoria | 2026-12-12 | pendiente de spike (Fase 1) |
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
- **Consecuencias**: hasta la Fase 1 los argumentos no se validan (la única operación, `describeModel`, los ignora).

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

## D-046 — Sin commits, sin Maven, sin tests del usuario (original)

- **Fecha**: anterior a este registro (contenido conocido por `mcp2.md`, punto 8).
- **Decisión**: el servidor no hace commits, no usa Maven sobre el proyecto gobernado y no corre los tests del usuario. Valida, compila en memoria y escribe.
- **Consecuencias**: los tests y commits los hacen el usuario, el IDE o el CI. La verificación fuera del servidor (comando `check`) queda para una etapa futura.

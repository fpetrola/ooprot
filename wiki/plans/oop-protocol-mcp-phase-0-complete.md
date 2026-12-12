## Phase 0 Complete: Esqueleto andante

El servidor MCP arranca por stdio desde `target/oopprotocol.jar`, se puede registrar en Claude Code y expone `describeModel` mínimo (responde `classes: []`). Un filtro delante del SDK descarta las líneas vacías o no JSON-RPC, así el servidor no se cuelga ante entrada inválida. Quedaron creados los documentos base `DECISIONS.md`, `OPERACIONES.md` y `EVASIONS.md`.

**Files created/changed:**
- pom.xml
- README.md
- AGENTS.md
- wiki/DECISIONS.md
- wiki/OPERACIONES.md
- wiki/EVASIONS.md
- wiki/plans/oop-protocol-mcp-plan.md
- wiki/plans/oop-protocol-mcp-status.md
- src/main/java/com/github/fpetrola/ooprot/cli/{Main, Command, ServeCommand, InvalidUsageException}.java
- src/main/java/com/github/fpetrola/ooprot/protocol/{McpServerBootstrap, ToolAdapter, JsonRpcInputFilter}.java
- src/main/java/com/github/fpetrola/ooprot/operation/{Operation, OperationDescriber, OperationCatalog, OperationRequest, ParameterSpec}.java
- src/main/java/com/github/fpetrola/ooprot/operation/query/DescribeModel.java
- src/main/java/com/github/fpetrola/ooprot/outcome/{Outcome, Ok, ResponseWriter}.java

**Functions created/changed:**
- `Main.run`, `ServeCommand` (`serve --workspace <dir>`; código 2 ante uso inválido)
- `McpServerBootstrap.serve(InputStream, OutputStream)` (SDK MCP 2.2.1, API legacy sync + stdio)
- `JsonRpcInputFilter.forwardUntilEnd()` (descarta líneas inválidas y cierra el pipe en el EOF real)
- `ToolAdapter` (operación → herramienta MCP; `isError: true` en fallos)
- `Operation.describeOn`, `Operation.execute`, `Outcome.renderOn` (sin getters ni `instanceof`)
- `OperationCatalog.standard()`, `named()`; rechaza nombres duplicados
- `ParameterSpec.jsonSchema()` (inmutable)

**Tests created/changed:** (33 en total, todos pasan)
- ServidorPorStdioTest (9): initialize, tools/list, describeModel, stdout limpio, cierre de stdin, línea malformada, JSON no JSON-RPC, llamada sin argumentos, herramienta desconocida
- MainTest (7)
- OperationCatalogTest (5)
- ParameterSpecTest (5)
- DescribeModelTest (3)
- OkTest (3)
- OperationRequestTest (1)

**Review Status:** APPROVED with minor recommendations (tope de tamaño de línea y test de mensajes mayores a 64 KB, pasados a la Fase 1; prueba manual de `claude mcp add` pendiente).

**Git Commit Message:**
```
feature: Add MCP server skeleton with describeModel

- Serve MCP over stdio with SDK 2.2.1 from a shaded jar
- Expose a minimal describeModel tool returning an empty model
- Filter blank and non JSON-RPC input lines so the server never hangs
- Add serve --workspace CLI with usage errors (exit code 2)
- Add DECISIONS, OPERACIONES and EVASIONS docs, README and plan
```

# OOP Protocol (`ooprot`)

Servidor MCP por stdio, en Java 25, que es el único canal de escritura sobre el paquete de dominio de un proyecto Java gobernado. No ofrece escritura libre: ofrece operaciones OOP (consultas, modelado, comportamiento, polimorfismo, refactorings, control), y cada escritura se valida antes de llegar al disco.

- Especificación: [`wiki/mcp1.md`](wiki/mcp1.md), [`wiki/mcp2.md`](wiki/mcp2.md)
- Plan de implementación: [`wiki/plans/oop-protocol-mcp-plan.md`](wiki/plans/oop-protocol-mcp-plan.md)
- Operaciones: [`wiki/OPERACIONES.md`](wiki/OPERACIONES.md) · Decisiones: [`wiki/DECISIONS.md`](wiki/DECISIONS.md) · Evasiones: [`wiki/EVASIONS.md`](wiki/EVASIONS.md)

**Estado: versión 1 cerrada** (Fases 0 a 7, 9a, 9b y los tramos 8a, 8b y 8g de la Fase 8). Operaciones disponibles, reglas, decisiones pendientes del usuario y cómo usar el jar: [`CHANGELOG.md`](CHANGELOG.md). Lo que sigue de esta página describe la construcción y el arranque; la sección "Estructura del código" es de las primeras fases.

## Requisitos

- JDK 25 (un JDK, no un JRE: el servidor compila en memoria con `javax.tools`). Sin javac, `serve` falla al arrancar con código 1.
- Maven 3.9+.

## Construcción

```bash
mvn -q verify          # compila, corre los tests y genera el jar
ls target/oopprotocol.jar
```

Los escenarios de leaks abiertos (grupo JUnit `leak-abierto`) están en rojo a propósito y se excluyen por defecto. Para correrlos:

```bash
mvn test -Dgroups=leak-abierto
```

## Uso

```bash
java -jar target/oopprotocol.jar serve --workspace <ruta del proyecto gobernado>
```

- `stdout` queda reservado al protocolo (JSON-RPC, una línea por mensaje). Los mensajes del servidor y los logs van a `stderr`.
- El workspace tiene que ser un directorio existente. Sin argumentos válidos, el comando imprime el uso en `stderr` y sale con código 2. Sin JDK, con una `.oop-protocol/config.json` inválida, si otro `serve` ya atiende el mismo workspace (candado `.oop-protocol/serve.lock`, [D-037](wiki/DECISIONS.md)) o si la entrada termina por un error de lectura, sale con código 1.
- El servidor atiende hasta que el cliente cierra la entrada estándar. Las líneas vacías, las que no son mensajes JSON-RPC y las de más de 4 MiB se descartan con un aviso en `stderr`.
- Configuración opcional del proyecto gobernado en `.oop-protocol/config.json` (solo la editan humanos): `domainPackage` (por defecto `com.empresa.proyecto.domain`), `sourceDirectory` (por defecto `src/main/java`) y `languageLevel` (por defecto 25). El servidor solo escribe dentro del paquete de dominio y en `.oop-protocol/` (bitácora `audit.jsonl`, huella del dominio `tree.json` y candado `serve.lock`).
- Si el dominio cambió fuera del protocolo (un `.java` borrado, agregado o editado a mano), cada escritura trae la señal `OUT_OF_CHANNEL` y `validateSession` no cierra ([D-167](wiki/DECISIONS.md)). Lo reconcilia un humano, también con el servidor atendiendo:

  ```bash
  java -jar target/oopprotocol.jar accept-tree --workspace <ruta del proyecto gobernado>
  ```

  Plantilla de permisos para un proyecto propio: `lab/plantillas/.claude/settings.json`.
- **Limitación del SDK MCP 2.2.1** ([D-017](wiki/DECISIONS.md#d-017--fin-de-la-sesión-stdio-y-líneas-inválidas)): al cerrarse stdin, el SDK descarta las respuestas que todavía no escribió, a veces incluso la de `initialize`. Para probar a mano por pipe hay que mantener stdin abierto hasta recibir las respuestas:

  ```bash
  { printf '%s\n' \
      '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"prueba","version":"0"}}}' \
      '{"jsonrpc":"2.0","method":"notifications/initialized"}' \
      '{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"describeModel","arguments":{}}}'; \
    sleep 2; } | java -jar target/oopprotocol.jar serve --workspace /tmp
  ```

  Claude Code no se ve afectado (mantiene stdin abierto). Desde la Fase 1, una escritura puede aplicarse aunque su respuesta se pierda; el registro es la bitácora `.oop-protocol/audit.jsonl`.

## Conexión con Claude Code

El sandbox del laboratorio vive en `lab/sandbox/` (se arma en la Fase 6; mientras tanto alcanza con que el directorio exista):

```bash
mvn -q package
mkdir -p lab/sandbox
cd lab/sandbox
claude mcp add oop-protocol --scope project -- java -jar /home/fernando/detodo/ia/mcp/target/oopprotocol.jar serve --workspace /home/fernando/detodo/ia/mcp/lab/sandbox
```

`--scope project` deja la conexión en `lab/sandbox/.mcp.json`, versionable. Sin `--scope`, la conexión queda en el ámbito local del usuario:

```bash
claude mcp add oop-protocol -- java -jar /home/fernando/detodo/ia/mcp/target/oopprotocol.jar serve --workspace /home/fernando/detodo/ia/mcp/lab/sandbox
```

Para verificar: `claude mcp list` debe mostrar `oop-protocol` conectado y, dentro de Claude Code, las herramientas `describeModel`, `readSource` y `smells` se pueden invocar (`/mcp` lista las herramientas del servidor).

## Estructura del código

Paquete base `com.github.fpetrola.ooprot`:

| Paquete | Responsabilidad |
|---|---|
| `cli` | Punto de entrada (`Main`) y subcomandos (`ServeCommand`). |
| `protocol` | Adaptador MCP: único paquete que conoce el SDK. `McpServerBootstrap` arma el servidor; `ToolAdapter` presenta cada operación como herramienta (y una excepción como `INTERNAL_ERROR`); `JsonRpcInputFilter` descarta las líneas de entrada que no son JSON-RPC o que superan el tope. |
| `operation` | `Operation`, `OperationCatalog`, `OperationRequest`, `ParameterSpec`, `QueryOperation`, `WriteOperation`, `Precondition`. Subpaquete `query`: `DescribeModel`, `ReadSource`, `Smells` (con `SmellDetector` y `Smell`). |
| `pipeline` | `WritePipeline` y sus etapas (`GuardStage`, `ParameterParsingStage`, `PreconditionStage`, `TransformationStage`, `RuleStage` (métricas antes/después; reglas desde la Fase 3), `CompilationStage`, `CommitStage`); `PipelinedOperation` publica una `WriteOperation` como `Operation`. |
| `workspace` | `Workspace` (el proyecto gobernado; no sigue enlaces simbólicos con `NoLinksPath`; candado entre procesos y lectura/escritura coordinadas), `DomainSnapshot` (foto inmutable del dominio con tipos resueltos; entrega vistas de lectura y la declaración de un tipo a un `TypeInspector`), `ConceptReader`, `ChangeSet`, `AtomicWriter`. |
| `parser` | `SnippetParser` (fragmentos del agente → AST, sin inyección ni escapes Unicode: `UnicodeEscapes`), `ParsedBody`, `ParsedType`, `SnapshotTypeSolver`. |
| `model` | Value objects: `ClassName`, `Selector`, `TypeName`, `PackageName`, y las vistas de lectura `ConceptView`, `MessageSignature`, `Collaborator`, `Responsibility`, `Stereotype`, `ClassSource`. |
| `metrics` | `MetricsCalculator` (Lanza y Marinescu, definiciones en D-036), `ClassMetrics`, `MethodMetrics`, `ForeignDataAccess`, `UnresolvedSymbolException`. |
| `compile` | `InMemoryCompiler` (javac en memoria, aislado del classpath del servidor) y `CompilationDiagnostics`. |
| `audit` | `OperationJournal` y `JournalEntry`: la bitácora `.oop-protocol/audit.jsonl`. |
| `durability` | `DirectorySync`: el `fsync` de directorios que comparten la escritura atómica y la bitácora. |
| `config` | `ProtectedConfig`: `.oop-protocol/config.json`, de solo lectura. |
| `outcome` | `Outcome` (`Ok`, `Applied`, `Rejected`, `ServerFault`), `Rejection`, `RejectedException`, `Timings`, `OperationId`, `RuleId` y `ResponseWriter`. |

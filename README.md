# OOP Protocol (`ooprot`)

Servidor MCP por stdio, en Java 25, que es el único canal de escritura sobre el paquete de dominio de un proyecto Java gobernado. No ofrece escritura libre: ofrece operaciones OOP (consultas, modelado, comportamiento, polimorfismo, refactorings, control), y cada escritura se valida antes de llegar al disco.

- Especificación: [`wiki/mcp1.md`](wiki/mcp1.md), [`wiki/mcp2.md`](wiki/mcp2.md)
- Plan de implementación: [`wiki/plans/oop-protocol-mcp-plan.md`](wiki/plans/oop-protocol-mcp-plan.md)
- Operaciones: [`wiki/OPERACIONES.md`](wiki/OPERACIONES.md) · Decisiones: [`wiki/DECISIONS.md`](wiki/DECISIONS.md) · Evasiones: [`wiki/EVASIONS.md`](wiki/EVASIONS.md)

**Estado: Fase 0 (esqueleto andante).** El servidor habla MCP por stdio y publica una sola herramienta, `describeModel`, que por ahora responde `{"op":"describeModel","status":"ok","classes":[]}`.

## Requisitos

- JDK 25 (un JDK, no un JRE: a partir de la Fase 1 el servidor compila en memoria con `javax.tools`).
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
- El workspace tiene que ser un directorio existente. Sin argumentos válidos, el comando imprime el uso en `stderr` y sale con código 2.
- El servidor atiende hasta que el cliente cierra la entrada estándar. Las líneas vacías o que no son mensajes JSON-RPC se descartan con un aviso en `stderr`.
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

Para verificar: `claude mcp list` debe mostrar `oop-protocol` conectado y, dentro de Claude Code, la herramienta `describeModel` se puede invocar (`/mcp` lista las herramientas del servidor).

## Estructura del código

Paquete base `com.github.fpetrola.ooprot`:

| Paquete | Responsabilidad |
|---|---|
| `cli` | Punto de entrada (`Main`) y subcomandos (`ServeCommand`). |
| `protocol` | Adaptador MCP: único paquete que conoce el SDK. `McpServerBootstrap` arma el servidor; `ToolAdapter` presenta cada operación como herramienta; `JsonRpcInputFilter` descarta las líneas de entrada que no son JSON-RPC. |
| `operation` | `Operation`, `OperationCatalog`, `OperationRequest`, `ParameterSpec`. Subpaquete `query`: `DescribeModel`. |
| `outcome` | `Outcome` (por ahora solo `Ok`) y `ResponseWriter`. |

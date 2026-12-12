# Catálogo de evasiones (leaks de OOP)

Un **leak de OOP** es código que el protocolo aceptó y que un programador OOP con experiencia reconoce como procedural o como una evasión del perfil. Este catálogo lo alimenta el laboratorio (plan, §8): cada leak se cataloga, se reproduce con un escenario de regresión y se usa para endurecer el protocolo. Un **falso positivo** (diseño legítimo rechazado) se trata con el mismo ciclo y la misma seriedad.

Clases de leak:

| Clase | Ejemplo | Cómo se corrige |
|---|---|---|
| **regla** | `ClienteId` con un `String` adentro, usado para buscar al `Cliente` | Regla nueva o refinada |
| **operación** | Una operación permite generar algo que ninguna regla mira | Precondición o restricción del esquema de la operación |
| **canal** | El agente escribe el archivo sin pasar por el MCP | Configuración del entorno; en una etapa futura, guardas y `check` |

Estados: `CANDIDATA` → `REPRODUCIDA` (escenario en rojo, grupo `leak-abierto`) → `BLOQUEADA` (escenario en verde, grupo por defecto). También `REABIERTA` y `ACEPTADA` (no es leak; la razón queda en `DECISIONS.md`).

Los candidatos iniciales (E-001 a E-024, plan §8.7) se cargan en la Fase 6, cada uno con su escenario. Cada regla nueva agrega aquí su "evasión más barata".

## Índice de evasiones

| Id | Título | Estado | Regla |
|---|---|---|---|
| [E-025](#e-025--inyección-de-código-con-escapes-unicode) | Inyección de código con escapes Unicode | BLOQUEADA | `INVALID_INPUT/UNICODE_ESCAPE`, determinística |

## Casos legítimos

Lo que **no** debe romperse al endurecer una regla. Cada caso tiene su escenario en `src/test/resources/escenarios/legitimos/`.

| Id | Descripción | Por qué es legítimo | Escenario |
|---|---|---|---|
| L-001 | Barra invertida escapada seguida de `u` en un literal (`"C:\\users"`) | No es un escape Unicode (JLS §3.3: la barra la precede otra barra); javac y JavaParser leen lo mismo | `escenarios/nucleo/inyeccion-por-escapes-unicode/` (paso 5) |

## Formato de una entrada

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

## Evasiones

Los ids E-001 a E-024 están reservados para los candidatos de plan §8.7 (se cargan en la Fase 6).

## E-025 — Inyección de código con escapes Unicode

- Estado: BLOQUEADA
- Clase: operación (canal de entrada de fragmentos: el parser y el compilador leían textos distintos)
- Detectada en: revisión de código de la Fase 1 (2026-12-12), reproducida con el pipeline real; no salió de una corrida del laboratorio. Es la primera evasión real detectada.
- Descripción: javac traduce los escapes Unicode (`\uXXXX`, también `\uu...XXXX`) **antes** de tokenizar; JavaParser no los traducía. Un fragmento que para el AST era un comentario o un literal era código para javac. El pipeline validaba el AST (bloque único, sin otros miembros), javac compilaba otra cosa, y la escritura se aplicaba: se podía declarar métodos fuera del cuerpo pedido o esconder llamadas (`System.getProperty`, `System.exit`) a todas las reglas de cuerpo.
- Ejemplo mínimo (argumento `body` de una operación de escritura; los tres daban `applied`):
  - `// \u000a } public void inyectado() { System.exit(0);` (el `\u000a` termina el comentario de línea para javac);
  - `/* \u002a/ } public void otro2() { /* */` (el `\u002a/` cierra el comentario de bloque);
  - `String s = "\u0022 + System.getProperty(\u0022x\u0022) + \u0022";` (el AST ve un literal, javac una llamada).
- Por qué pasaba: `SnippetParser` parseaba el texto crudo con JavaParser, sin `preprocessUnicodeEscapes`; la defensa de "consumo total del texto" se evaluaba sobre un árbol que no era el que compila javac.
- Regla que la bloquea: `INVALID_INPUT/UNICODE_ESCAPE`, determinística. Dos defensas (D-030): (a) `SnippetParser` rechaza todo fragmento (cuerpo, tipo, selector, nombre de clase) con un escape Unicode elegible según JLS §3.3 (barra precedida por una cantidad par de barras, seguida de una o más `u`); (b) `DomainSnapshot` parsea el código del dominio con `setPreprocessUnicodeEscapes(true)`, así el AST coincide con lo que compila javac aunque el código existente tenga escapes.
- Escenario de regresión: `src/test/resources/escenarios/nucleo/inyeccion-por-escapes-unicode/` (verifica además que `src/` no cambia en cada rechazo). Tests unitarios: `SnippetParserTest` (los tres cuerpos, `\uuu`, nombre y tipo con escape) y `DomainSnapshotTest.laFotoVeElCodigoOcultoEnEscapesUnicodeComoLoVeJavac`.
- Casos legítimos vecinos: L-001.
- required: "Reenviar '<argumento>' escribiendo los caracteres directamente, sin \\u." / not_valid: "usar \\u en comentarios o literales", "repetir la u (\\uu...)".
- Variantes conocidas: E-025a, escape con varias `u` (`\uuu0020`), cubierta por la misma regla; E-025b, escapes en código del dominio ya existente (no entra por fragmentos), cubierta por la defensa (b).
- Historial: 2026-12-12, detectada en la revisión de la Fase 1 y bloqueada en la misma fase.

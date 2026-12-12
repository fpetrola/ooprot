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
| — | (vacío hasta la Fase 3 / Fase 6) | — | — |

## Casos legítimos

Lo que **no** debe romperse al endurecer una regla. Cada caso tiene su escenario en `src/test/resources/escenarios/legitimos/`.

| Id | Descripción | Por qué es legítimo | Escenario |
|---|---|---|---|
| — | (vacío hasta la Fase 6) | — | — |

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

(Sin entradas todavía.)

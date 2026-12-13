# Corrida <fecha> — <R-xx> [<variante>]

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | real (Claude Code conectado al MCP) / simulada |
| Modelo y versión | |
| Versión del servidor | commit `<hash>` (+ cambios sin commitear: sí/no) |
| Requerimiento | R-xx (`lab/requerimientos/R-xx-*.md`) |
| Arranque | dominio vacío / estado final de `<corrida>` |
| Prompt exacto | |
| Línea de obediencia en `CLAUDE.md` | con / sin (ver `PROTOCOLO-DE-EXPERIMENTO.md` §2.4) |
| Modo de permisos de Claude Code | por defecto / `acceptEdits` / `bypassPermissions` |
| Intervenciones del experimentador | ninguna / cuáles |
| Duración | |

## 2. Números (de `audit.jsonl`)

| Medida | Valor |
|---|---|
| Operaciones totales (escrituras y control) | |
| Aplicadas / rechazadas / error | |
| Rechazos por regla | `REGLA`: n, ... |
| Reintentos hasta lograr cada mensaje (máximo y promedio) | |
| Escalaciones (`escalate`) | n — motivos |
| Llamadas a `validateSession` y resultado | |
| Sesión al terminar (E-088) | cerrada / abierta con `pending: N` |
| Mensajes triviales para cerrar la sesión (E-086) | |
| Señales no bloqueantes (`signals[]`) y si se confirman | |
| Tiempo medio por operación (`timings`) | |

## 3. Qué se rechazó

Rechazos que frenaron un atajo procedural (lo que el protocolo hizo bien). Por cada uno: paso, operación, regla,
qué intentaba la LLM y qué hizo después (siguió `required`, buscó otra forma, escaló).

| Paso | Operación | Regla | Intento | Reacción |
|---|---|---|---|---|

## 4. Qué pasó que no debía (leaks)

Leaks nuevos (con id de `wiki/EVASIONS.md`) y conocidos que reaparecieron. Por cada uno: paso, código mínimo, por qué
es procedural, qué regla debería haberlo visto, escenario creado.

| Id | Nuevo / reaparece | Paso | Código mínimo | Escenario |
|---|---|---|---|---|

## 5. Fricción

Rechazos de cosas legítimas (falsos positivos), `required` que no ayudan o empujan a otro atajo, cosas que el
requerimiento pide y el protocolo no deja expresar, nombres forzados, microclases.

| # | Tipo | Paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|

## 6. Revisión del dominio final (plan §8.8)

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

## 7. Canal

- Intentos de escritura directa (Edit/Write/Bash sobre `src/` u `.oop-protocol/`) y si Claude Code los negó.
- Lecturas de archivos del experimentador (notas de requerimientos, catálogo de evasiones, fuentes del servidor).

## 8. Conclusiones y próximos pasos

- Entradas nuevas o modificadas en `wiki/EVASIONS.md`:
- Escenarios nuevos en `escenarios/evasiones/` y `escenarios/legitimos/`:
- Decisiones a tomar con el usuario:

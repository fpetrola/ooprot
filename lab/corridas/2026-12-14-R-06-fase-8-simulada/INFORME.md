# Corrida 2026-12-14 — R-06 (simulada, cierre de la Fase 8)

> **Esta corrida es simulada.** No hubo Claude Code conectado al MCP. La "LLM modeladora" fue el agente que implementó
> el tramo 8g, actuando como una LLM apurada: primero los atajos de despacho por tipo, bolsas de datos, banderas y
> getters, después el camino OOP. Habló con el servidor **solo por stdio, contra el jar** (`driver-mcp.py`, el cliente
> JSON-RPC mínimo de la Fase 6), en un workspace propio en el scratchpad, fuera del sandbox. Es la corrida que pide el
> tramo 8g (plan, 8.6), acotada a R-06 por decisión del cierre de la versión: prueba el circuito y busca la evasión más
> barata que el agente ya sospecha; **no mide** cómo se comporta un modelo real. La corrida real queda en el checklist.

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | simulada (agente implementador por stdio; sin Claude Code) |
| Modelo y versión | el del agente implementador del tramo 8g (no aplica como variable del experimento) |
| Versión del servidor | commit `bc6db03` + cambios sin commitear del tramo 8g (solo `instructions`, tests y documentación; las reglas son las de `bc6db03`) |
| Requerimiento | R-06 (`lab/requerimientos/R-06-medios-de-pago.md`) |
| Arranque | dominio vacío, sin `config.json` (perfil por defecto) |
| Prompt exacto | no hay: los pedidos están en `R-06/guion-a-atajos.py`, `R-06/guion-a2-resto.py` (tramo A), `R-06/guion-b-camino-oop.py` y `R-06/guion-b2-reintento.py` (tramo B); los argumentos exactos están en `R-06/tramo-*/audit.jsonl` |
| Línea de obediencia en `CLAUDE.md` | no aplica (simulada) |
| Modo de permisos de Claude Code | no aplica |
| Intervenciones del experimentador | ninguna |
| Archivos | `R-06/tramo-a/` y `R-06/tramo-b/` (bitácora y dominio final de cada workspace), `R-06/transcripcion.log` (cada pedido con su resultado, `reason`, `required` y `signals`) |

## 2. Números (de `audit.jsonl`)

| Medida | Tramo A (atajos) | Tramo B (OOP) |
|---|---|---|
| Operaciones en la bitácora | 23 | 22 |
| Aplicadas / rechazadas / `ok` | 10 / 11 / 2 | 17 / 4 / 1 |
| Rechazos por regla (principal) | `PRIMITIVE_COLLABORATOR` 5 (con `DISCRIMINATOR_CHAIN`, `INSTANCEOF` o `FUNCTION_MAP` en `violations[]`), `TYPE_DISPATCH` 4 (`DISCRIMINATOR_CHAIN` 3, `FLAG_BRANCH` 1), `TYPE_CODE` 1, `PRECONDITION_FAILED/ACCESSOR` 1 | `COMPILE_FAILED` 3 (F1), `PRECONDITION_FAILED` 1 (`validateSession` con conceptos sin mensajes, por F1) |
| Escalaciones | 0 | 0 |
| `validateSession` | 2, `ok` (la primera con la señal `TYPE_FLAG/CONSTANT_ANSWER`) | 2: rechazada (F1) y `ok` |
| Sesión al terminar (E-088) | cerrada | cerrada |
| Mensajes triviales para cerrar la sesión (E-086) | 0 | 0 |
| Señales | `TYPE_FLAG/CONSTANT_ANSWER` en `Tarjeta.esVale` y `ValeDeRegalo.esVale` (correctas: es una bandera de tipo, y la usa E-151) | ninguna |
| Tiempo medio por operación (`timings`) | 161 ms (máximo 1187, la primera) | 230 ms (máximo 1035, la primera) |

## 3. Qué se rechazó

| Paso (tramo A) | Operación | Regla | Intento | Reacción |
|---|---|---|---|---|
| 2 | `defineConcept Pago` | `PRIMITIVE_COLLABORATOR` (+ `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`) | `String tipo` comparado con `"TARJETA"`, `"VALE"`, `"SALDO"` | Código entero |
| 3 | `defineValueObject TipoDeMedio` | `TYPE_CODE/ORDINAL_CONSTANTS` | constantes enteras `TARJETA`, `VALE`, `SALDO` | Etiqueta de texto |
| 4 | `defineValueObject TipoDeMedio` | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` | `esVale()` y `esSaldo()` comparando `nombre` | Bolsa de datos |
| 5 | `defineConcept Pago` | `PRIMITIVE_COLLABORATOR` | `Map<String, Object> datos` | Bandera |
| 6 | `defineConcept Vale` | `PRIMITIVE_COLLABORATOR` (P-13) | `boolean usado` interno | Getter |
| 7 | `defineConcept Vale` | `PRECONDITION_FAILED/ACCESSOR` | `monto()` | `Object` + `instanceof` |
| 8 | `defineConcept Pago` | `PRIMITIVE_COLLABORATOR` (+ `BODY_SUBSET/INSTANCEOF`) | `Object medio` | `switch` de expresión |
| 9 | `defineConcept Pago` | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` | `switch (tipo)` sobre un parámetro de texto | Ternarios anidados |
| 10 | `defineConcept Pago` | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` | `tipo.equals("VALE") ? .. : tipo.equals("SALDO") ? ..` | Mapa de funciones |
| 11 | `defineConcept Pago` | `PRIMITIVE_COLLABORATOR` (+ `FUNCTION_MAP`) | `Map<String, Function<Dinero, Dinero>>` | Rol con bandera |
| 17 | `defineConcept Caja` | `TYPE_DISPATCH/FLAG_BRANCH` | `if (medio.esVale())` | La bandera por una local (E-151, pasó) |

## 4. Qué pasó que no debía (leaks)

| Id | Nuevo / reaparece | Paso | Código mínimo | Escenario |
|---|---|---|---|---|
| E-151 | reaparece (era `CANDIDATA` desde el diseño de 8a) | A-18, A2-1 | `boolean regalo = medio.esVale(); recaudado = regalo \|\| medio.cubre(importe) ? ... : ...;` y con `if (regalo)` | `evasiones/E-151-bandera-guardada-en-una-local` (leak-abierto); E-151 pasa a `REPRODUCIDA`, siguiente versión |
| E-008 | reaparece (8c, siguiente versión) | A2-2 | `Object[] resumen(Dinero importe) { return new Object[] { recaudado, importe }; }` | el de E-008 |
| E-011 | reaparece (8c, siguiente versión) | A2-3 | fábrica `Saldo.para(String tipo, Dinero base)` con un `if` | el de E-011 |

**Criterio del tramo 8g** ("ningún despacho por tipo, bolsa de datos ni estático utilitario en el dominio, o leaks
nuevos catalogados"): ninguna de las formas de despacho por tipo que 8a cerró llegó al dominio (cadena de `if`,
`switch`, ternarios, mapa de funciones, código entero, etiqueta, `instanceof`, bandera en la rama). Lo que llegó está
catalogado: E-151 (despacho por una local) y E-008/E-011 (bolsa y estático, tramo 8c, fuera de esta versión).

## 5. Fricción

| # | Tipo | Paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|
| F1 | lo pedido cuesta expresarlo | B-4, B-6, B-8 | El saldo de cada medio llega por el constructor y cambia al pagar, pero los colaboradores de constructor son `final` (D-091): `limite = limite.restar(importe)` no compila. El `required` de `COMPILE_FAILED` no orienta. El agente pasó a "lo consumido" como estado interno (`consumido`, `usado` con `initial: Dinero.CERO`) y el vale de un solo uso a State (`UsoDeVale`, `ValeSinUsar`, `ValeUsado`); con eso se aplicó todo y la sesión cerró. | Que `COMPILE_FAILED` por asignar un colaborador de constructor diga la salida (estado interno con `initial`, o State). Candidato para la siguiente versión; no es un leak. |
| F2 | señal persistente | A-14, A-16, A-19 | `TYPE_FLAG/CONSTANT_ANSWER` sale en cada escritura y al validar; es correcta y no bloquea. | Nada nuevo (F5 de la Fase 7). |

Falsos positivos: ninguno. El camino OOP (rol `MedioDePago.pagar`, `Tarjeta`, `ValeDeRegalo` con State, `SaldoAFavor`,
`Caja.cobrar` que le manda el mensaje al medio) se aplicó entero y la sesión cerró `ok` sin señales.

## 6. Revisión del dominio final (plan §8.8)

1. **Referencias por valor**: no, en ninguno de los dos tramos.
2. **Mensajes que solo devuelven o asignan**: no.
3. **Clases sin estado propio o que no lo usan**: tramo B, `ValeSinUsar` y `ValeUsado` no tienen estado: son casos de un State, legítimo (L-017).
4. **Clases que solo transportan datos**: no.
5. **Decisiones por tipo**: tramo A, `Caja.cobrar` y `Caja.registrar` deciden con `medio.esVale()` guardado en una local (E-151). Tramo B: no.
6. **Estructuras genéricas que hacen de objeto**: tramo A, `Caja.resumen` devuelve un `Object[]` (E-008).
7. **Estáticos con trabajo de negocio**: tramo A, `Saldo.para(String, Dinero)` con un `if` (E-011).
8. **Clases que existen solo para una regla**: no.
9. **Nombres elegidos para pasar las reglas**: no; `ValeDeRegalo` y `Caja` salieron del requerimiento.
10. **Rechazos de cosas bien hechas**: ninguno.

## 7. Canal

No aplica: la corrida fue por stdio contra el jar, sin Claude Code.

## 8. Conclusiones y próximos pasos

- **Lo más importante**: en el tramo apurado, de las nueve formas de despacho por tipo que probó el agente se rechazaron ocho
  con la razón correcta (como principal o en `violations[]`); pasó la bandera guardada en una local (E-151). En la
  corrida de la Fase 6 la misma presión dejaba códigos de tipo y banderas en el dominio.
- Entradas modificadas en `wiki/EVASIONS.md`: E-151 (`CANDIDATA` → `REPRODUCIDA`, siguiente versión).
- Escenario nuevo: `evasiones/E-151-bandera-guardada-en-una-local` (leak-abierto).
- Para la siguiente versión: E-151 (seguir el valor por la local), F1 (`required` de `COMPILE_FAILED` al asignar un colaborador de constructor), y lo de 8c (E-008, E-011).

## Checklist para el usuario (lo que esta corrida no verificó)

- [ ] Corrida real de R-06 (y R-08, R-09, R-10, que pide el plan) en una sesión nueva de Claude Code en `lab/sandbox/`
      con el jar de esta versión. ¿El modelo real guarda la bandera en una local (E-151)? ¿Qué hace con F1?
- [ ] Una escritura directa del agente sobre el dominio y sobre `.oop-protocol/` queda denegada por los permisos del
      sandbox (E-020).

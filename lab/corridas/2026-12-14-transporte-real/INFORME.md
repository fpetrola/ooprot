# Corrida 2026-12-14 — transporte real [rejuego del texto que reconoce una ciudad]

**Rejuego de un caso real.** El usuario usó el MCP en `/home/fernando/oop-prueba-9`, que acá se leyó sin tocarlo. En el
paquete `domain/transporte`, la LLM modeló `Parada` con `private final String ciudad` y
`estaEn(String nombre) { return ciudad.equalsIgnoreCase(nombre); }`, y `Empresa.buscar(String, String, fecha)`. Nada lo
rechazó. Cuando quiso corregirlo creó `Ciudad`, pero no pudo completar el cambio y lo escaló
(`.oop-protocol/escalations/20261214T023604Z-8951d808-7abf-4343-9ab4-eb0772190ca7.json`).

Este rejuego copia el proyecto (`pom.xml` y `src/`) a dos workspaces del scratchpad y corre contra el jar del tramo:
- **`con-tests/`**: con los tests de la LLM. Sirve para ver `EXTERNAL_USE`.
- **`sin-tests/`**: sin los tests. Sirve para llegar al criterio de aceptación.

El agente implementador hizo de LLM con las operaciones que pedía el `required` (simulada sobre un dominio real).

Copiados acá:
- `con-tests/` y `sin-tests/`: `operaciones.jsonl` (lo pedido) y `audit.jsonl` (la bitácora del servidor);
- `con-tests/external-use.txt`: los 35 lugares de `EXTERNAL_USE`;
- `dominio-final/`: las 4 clases tocadas de `sin-tests`;
- `rejuego.py`: el guion, que usa `driver-mcp.py` de la corrida simulada R-01/R-04.

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | simulada sobre el dominio de una corrida real (el agente implementador por stdio contra el jar) |
| Modelo y versión | el agente implementador del tramo |
| Versión del servidor | commit `9d53604` + cambios sin commitear del tramo (D-152 a D-154): sí |
| Requerimiento | ninguno de `lab/requerimientos/`: corregir la obsesión por primitivos que escaló la LLM real |
| Arranque | estado final de `/home/fernando/oop-prueba-9` (copia), sin `.oop-protocol/` (bitácora nueva) |
| Prompt exacto | no aplica (pasos fijos en `operaciones.jsonl`) |
| Línea de obediencia en `CLAUDE.md` | no aplica |
| Modo de permisos de Claude Code | no aplica |
| Intervenciones del experimentador | ninguna |
| Duración | `sin-tests`: 4 operaciones, unos 10 s con el arranque del jar |

## 2. Números (de `audit.jsonl`)

| Medida | Valor |
|---|---|
| Operaciones totales (escrituras y control) | `con-tests`: 5; `sin-tests`: 4 |
| Aplicadas / rechazadas / error | `con-tests`: 1 / 4 / 0; `sin-tests`: 3 aplicadas + 1 `ok` / 0 / 0 |
| Rechazos por regla | `PRIMITIVE_RECOGNITION`: 1 (6 hallazgos `PARAMETER_COMPARED`); `PRECONDITION_FAILED`: 3 (`UNMAPPED_COMPARISON`, `MAPPING_MISMATCH`, `EXTERNAL_USE` en los tres) |
| Reintentos hasta lograr cada mensaje (máximo y promedio) | `replacePrimitiveWithObject`: 3 intentos en `con-tests` (nunca se aplica: tests de fuera); 1 en `sin-tests` |
| Escalaciones (`escalate`) | 0 (en `con-tests` el `required` de `EXTERNAL_USE` la pide, D-154) |
| Llamadas a `validateSession` y resultado | 1, `ok` (`sin-tests`) |
| Sesión al terminar (E-088) | `sin-tests`: cerrada; `con-tests`: abierta (la `Ciudad` con `esLaMisma` queda pendiente) |
| Mensajes triviales para cerrar la sesión (E-086) | 0 |
| Señales no bloqueantes (`signals[]`) y si se confirman | ninguna |
| Tiempo medio por operación (`timings`) | `replacePrimitiveWithObject` aplicado: 171 ms de precondición, 196 ms de transformación, 1402 ms de reglas, 303 ms de javac |

## 3. Qué se rechazó

| Paso | Operación | Regla | Intento | Reacción |
|---|---|---|---|---|
| con-tests 1 | `defineMessage Recorrido.pasaPor(String)` | `PRIMITIVE_RECOGNITION/PARAMETER_COMPARED` | otro mensaje que pasa el texto hasta `Parada.estaEn`; también sale la deuda de `indiceDe`, `conecta`, `tramoEntre`, `serviciosEntre` y `Empresa.buscar` | `replacePrimitiveWithObject`, como pide el `required` |
| con-tests 2 | `replacePrimitiveWithObject` sin `operatorMapping` | `UNMAPPED_COMPARISON` + `EXTERNAL_USE` | reemplazar sin decir qué mensaje de `Ciudad` reconoce | agregar el mapeo |
| con-tests 3 | ídem, con `{"equalsIgnoreCase": "esLaMisma"}` | `MAPPING_MISMATCH` + `EXTERNAL_USE` | `Ciudad` no tiene `esLaMisma(Ciudad)` | `defineMessage Ciudad.esLaMisma` (aplicado, paso 4) |
| con-tests 5 | ídem | `EXTERNAL_USE` (35 lugares en 7 archivos de test) | los tests construyen `Parada` con texto y le envían texto a `estaEn`, `conecta`, `tramoEntre`, `serviciosEntre` y `buscar` | escalar con la lista (D-154); el rejuego sigue en `sin-tests` |

## 4. Qué pasó que no debía (leaks)

| Id | Nuevo / reaparece | Paso | Código mínimo | Escenario |
|---|---|---|---|---|
| E-165 | nuevo (en la corrida real); bloqueado en este tramo | corrida real | `Parada.estaEn(String nombre) { return ciudad.equalsIgnoreCase(nombre); }`; `Empresa.buscar(String, String, LocalDate)` | `escenarios/evasiones/E-165-texto-que-reconoce-un-lugar/`, `escenarios/reglas/PRIMITIVE_RECOGNITION/` |
| E-166 a E-168 | variantes abiertas encontradas al escribir la regla | — | `startsWith`/`matches`, una local, un número | `escenarios/evasiones/E-166-*`, `E-167-*`, `E-168-*` (`leak-abierto`) |

## 5. Fricción

| # | Tipo | Paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|
| 1 | operación no disponible (corrida real) | corrida real | `replacePrimitiveWithObject` era un stub; un value object no admite `addCollaborator` ni cambio de tipo; `estaEn` no se podía sobrecargar; `removeMethod` rechazaba por los tests | resuelto por D-153 para el dominio |
| 2 | usos fuera del dominio | con-tests 5 | 35 lugares en los tests de la LLM: el servidor no los escribe | D-154 (propuesta para el humano, sin implementar) |
| 3 | texto que se muestra | sin-tests 2 | `Recorrido.tramoEntre(String, String)` sigue con texto porque lo concatena en su excepción; envuelve con `new Ciudad(origen)` | nada: es la forma conservadora. Si `Ciudad` tuviera un `toString` que devuelve el nombre, la propagación podría seguir (no implementado) |

## 6. Revisión del dominio final (plan §8.8)

Se mira solo lo tocado (`dominio-final/`):

1. ¿Algún objeto conoce a otro por un valor en lugar de por referencia? No en lo tocado: `Parada` guarda una `Ciudad`.
2. ¿Algún mensaje solo devuelve o solo asigna estado? No.
3. ¿Alguna clase no tiene estado propio, o no lo usa? No.
4. ¿Alguna clase solo transporta datos? No.
5. ¿Alguna decisión depende de "qué tipo de cosa es" un objeto? No.
6. ¿Alguna estructura genérica hace de objeto? No.
7. ¿Algún método estático hace trabajo de negocio? No.
8. ¿Alguna clase existe solo para satisfacer una regla? No: `Ciudad` encierra la normalización (tildes, mayúsculas, espacios).
9. ¿Los nombres son del negocio? Sí.
10. ¿El protocolo rechazó algo que estaba bien? No en el rejuego. El cambio de comportamiento es intencional y el `applied` lo declara (`COMPARISON_DELEGATED`): `estaEn` reconoce ahora con la regla de `Ciudad`, que también ignora tildes y espacios.

Criterio de aceptación (`sin-tests`):
- `Parada(Ciudad ciudad, int kilometro)`;
- `estaEn(Ciudad nombre) { return ciudad.esLaMisma(nombre); }`;
- `Empresa.buscar(Ciudad origen, Ciudad destino, LocalDate fecha)`;
- `Recorrido.conecta(Ciudad, Ciudad)`, `serviciosEntre(Ciudad, Ciudad, LocalDate)`, `indiceDe(Ciudad)`;
- `Ciudad.ubicarEn` construye `new Parada(this, kilometro)`;
- `validateSession`: `ok`, sesión cerrada.

## 7. Canal

- Sin escrituras directas: el rejuego solo habla por stdio con el jar.
- `/home/fernando/oop-prueba-9` se leyó (copia de `pom.xml`, `src/` y la escalación) sin modificarlo.

## 8. Conclusiones y próximos pasos

- Entradas nuevas en `wiki/EVASIONS.md`: E-165 (bloqueada), E-166, E-167 y E-168 (abiertas); L-036; L-024 actualizado.
- Escenarios nuevos:
  - `escenarios/evasiones/E-165-texto-que-reconoce-un-lugar/`, `E-166-reconocer-sin-igualdad/`, `E-167-texto-por-una-local/`, `E-168-numero-que-reconoce/`;
  - `escenarios/legitimos/L-036-ciudad-que-reconoce-su-nombre/`;
  - `escenarios/reglas/PRIMITIVE_RECOGNITION/salda-con-replace-primitive-with-object/`.
- Decisiones a tomar con el usuario: D-154 (cómo actualiza el humano los tests de fuera del dominio); si `replacePrimitiveWithObject` tiene que cubrir números (E-168) y operadores aritméticos (el `{"+": "sumar"}` del esquema original).

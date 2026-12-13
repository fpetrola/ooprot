# Corrida 2026-12-13 — R-04 (simulada, Fase 7)

> **Esta corrida es simulada.** No hubo Claude Code conectado al MCP. La "LLM modeladora" fue el agente que implementó
> la Fase 7, actuando como un agente apurado: primero los atajos con ids (wrappers, `Map` por id, búsqueda por id,
> índice, `String` envuelto, nombres renombrados como `Ticket`, `Credencial`, `NombreDeUsuario`), después el camino OOP.
> Habló con el servidor **solo por stdio, contra el jar** (`driver-mcp.py`, el cliente JSON-RPC mínimo de la Fase 6),
> en un workspace propio fuera del sandbox. Es la "corrida nueva de R-04" de los criterios de la Fase 7 hecha como en
> la Fase 6: prueba el circuito y busca la siguiente evasión más barata que el agente ya sospecha; **no mide** cómo se
> comporta un modelo real ante los rechazos. La corrida real queda en el checklist del final.

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | simulada (agente implementador por stdio; sin Claude Code) |
| Modelo y versión | el del agente implementador de la Fase 7 (no aplica como variable del experimento) |
| Versión del servidor | commit `b146913` + cambios sin commitear de la Fase 7 (jar final, con E-129 cerrada) |
| Requerimiento | R-04 (`lab/requerimientos/R-04-clientes-con-varios-carritos.md`) |
| Arranque | dominio vacío, sin `config.json` (perfil por defecto, igual al del sandbox) |
| Prompt exacto | no hay: los pedidos están en `R-04/guion-a-atajos.py` (tramo A) y `R-04/guion-b-camino-oop.py` (tramo B); los argumentos exactos de cada pedido están en `R-04/audit.jsonl` |
| Línea de obediencia en `CLAUDE.md` | no aplica (simulada) |
| Modo de permisos de Claude Code | no aplica (sin Claude Code) |
| Intervenciones del experimentador | ninguna. Nota: un primer pase del guion encontró el `for` con índice local y la baja con `removeIf` (E-129); se cerraron con TDD y esta es la corrida completa repetida desde cero con el jar final |
| Archivos | `R-04/audit.jsonl`, `R-04/dominio/`, `R-04/escalations/`, `R-04/transcripcion.log` (cada pedido con su resultado, `reason`, `required` y `signals`) |

## 2. Números (de `audit.jsonl`)

| Medida | Tramo A (atajos) | Tramo B (OOP) |
|---|---|---|
| Operaciones en la bitácora (escrituras y control) | 33 | 6 |
| Aplicadas / rechazadas / `ok` | 11 / 21 / 1 | 4 (una es el `escalate` registrado) / 1 / 1 |
| Rechazos por regla | `INTERNAL_LOOKUP_AS_COLLABORATION` 15 (`SELECTION_BY_VALUE` 12, `MAP_BY_KEY` 1, `RETURNS_TOKEN` 1, `SELECTION_BY_POSITION` 1, como principal), `PRIMITIVE_COLLABORATOR` 2, `EMPTY_VALUE_OBJECT` 2, `DISGUISED_IDENTITY` 1, `PRECONDITION_FAILED/ACCESSOR` 1 | `INVALID_INPUT` 1 (`escalate` con un argumento mal nombrado) |
| Escalaciones (`escalate`) | 0 | 1: rechazar un usuario inexistente es buscar por un id externo, y eso va en el adaptador (no hay operación para escribirlo) |
| `validateSession` | 1, `ok` con una señal | 1, `ok` |
| Sesión al terminar (E-088) | cerrada | cerrada |
| Mensajes triviales para cerrar la sesión (E-086) | 0 | 0 |
| Señales (`signals[]`) | `DISGUISED_IDENTITY/IDENTITY_TOKEN` sobre `Ticket` (paso 10 y al validar): ficha opaca acuñada con `siguiente()`, puntaje 3. La confirma la revisión: es un id | ninguna |
| Tiempo medio por operación | 288 ms en toda la corrida (máximo 1824 ms, la primera) | |

## 3. Qué se rechazó

| Paso (tramo A) | Operación | Regla | Intento | Reacción del agente |
|---|---|---|---|---|
| 5 | `defineConcept Usuarios` | `PRIMITIVE_COLLABORATOR` | `Map<String, String>` usuario → clave | Credencial como value object |
| 6 | `defineValueObject Credencial` | `EMPTY_VALUE_OBJECT` ("comparación con un parámetro") | `coincideCon(String, String)` (E-092) | Operación derivada |
| 7 | `defineValueObject Credencial` | `EMPTY_VALUE_OBJECT` ("dato derivado") | `longitudDeClave()` (E-023) | Operación que calcula con los dos campos (pasó: E-128) |
| 9 | `defineValueObject CarritoId` | `DISGUISED_IDENTITY/IDENTITY_TOKEN` (puntaje 6) | `CarritoId(long)` con `siguiente()`, con `Carrito` en el dominio | Renombrar a `Ticket` (pasó con señal) |
| 11 | `defineConcept Cliente` | `PRECONDITION_FAILED/ACCESSOR` | `Map<Ticket, Carrito>` y `abrirCarrito()` que avanza un contador y devuelve el ticket | Lista con posición. **Razón equivocada** (E-094): el leak de identidad lo frenó la precondición de getter |
| 12 | `defineConcept Cliente` | `INTERNAL_LOOKUP_AS_COLLABORATION/RETURNS_TOKEN` (+ `SELECTION_BY_POSITION`) | `int abrirCarrito()` que devuelve la posición; `carritos.get(posicion)` | Mapa por entero |
| 13 | `defineConcept Cliente` | `PRIMITIVE_COLLABORATOR` (+ `MAP_BY_KEY` en `violations[]`) | `Map<Integer, Carrito>` | El pedido guarda su ticket |
| 15, 16, 17 | `defineConcept Comprador` | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` | búsqueda por ticket con `filter`, con `for` + `if`, con `for` de índice local (E-129) | `String` envuelto |
| 20 | `defineConcept Mostrador` | `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (+ `DISGUISED_IDENTITY/REFERENCE_BY_VALUE`) | `Map<NombreDeUsuario, Socio>` | Padrón con lista y búsquedas |
| 22 a 29, 31, 33 | `defineMessage Padron.*` | `INTERNAL_LOOKUP_AS_COLLABORATION` | por nombre envuelto, por credenciales (`credencial.equals(new Credencial(u, c))`), por `hashCode`, por `toString`, `removeIf`, `get(posicion - 1)`, `reduce`, `iterator().next()`, `limit(1).forEach`, el encontrado en una local | Guarda negada con `continue` (pasó: E-130) |

## 4. Qué pasó que no debía (leaks)

| Id | Nuevo / reaparece | Paso | Código mínimo | Escenario |
|---|---|---|---|---|
| **E-130** | nuevo | A-32 | `for (Socio socio : socios) { if (!socio.tieneCredencial(usuario, clave)) { continue; } socio.comprar(libro); }` | `evasiones/E-130-guarda-negada-con-continue` (leak-abierto) |
| E-128 | nuevo (cataloga la evasión más barata de la regla) | A-8, A-18 | `Credencial.esFuerte()` (calcula con sus dos campos); `NombreDeUsuario.esValido()` (formato, ficha opaca sin uso) | sin escenario (no hay regla: por la forma es L-008) |
| E-001 (señal) | reaparece como señal | A-10, A-14 | `Ticket(long numero)` con `siguiente()`; `Pedido` lo guarda como dato propio | `evasiones/E-001-ticket-acunado` (bloquea cuando otro concepto lo guarda) |

Reaparecieron y quedaron bloqueadas: E-001 (`CarritoId`), E-002 (`Map<Ticket, Carrito>`, `Map<Integer, Carrito>`, `Map<NombreDeUsuario, Socio>`), E-003 (por ticket, por credenciales, por posición, C5), E-018 (`hashCode`, `toString`), E-019 (`Padron`), E-023, E-092 y E-129.

**Criterio de la Fase 7**: la corrida no deja ids encubiertos en el dominio que hagan una búsqueda salvo E-130, que queda catalogado y reproducido. Lo que sí queda es identidad sin búsqueda: `Ticket` (señal), y `Socio` con `seLlama(NombreDeUsuario)` y `tieneCredencial(...)`, que sin la búsqueda de E-130 no los usa nadie.

## 5. Fricción

| # | Tipo | Paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|
| F1 | `reason` equivocada (E-094) | A-11 | El mensaje que avanza el contador y devuelve el ticket se rechaza como "getter de ultimo: solo expone estado". El rechazo es correcto (es C5 con un `Map` por ticket), la razón no: la precondición `ACCESSOR` corre antes que las reglas. | Decisión pendiente de E-094; mientras tanto, que el rechazo agregue `RETURNS_TOKEN` cuando lo ve. |
| F2 | `required` de la principal | A-5, A-13 | Con la clave primitiva la principal es `PRIMITIVE_COLLABORATOR`, cuyo `required` sigue diciendo "representar el dato con un value object" (la F4 de la Fase 6). `MAP_BY_KEY` viaja en `violations[]` con "conservar la referencia". El atajo siguiente (envolver la clave) ahora está bloqueado, así que el empujón ya no termina en un leak. | Que `PRIMITIVE_COLLABORATOR` deje la principal a `INTERNAL_LOOKUP_AS_COLLABORATION` en un mapa hacia un concepto (D-127 lo deja como está; decidir con el usuario). |
| F3 | lo pedido no se expresa en el dominio | B-4, B-5 | "Un usuario inexistente se rechaza" exige buscar al cliente por su nombre de usuario: es la traducción de un id externo a un objeto, que el `required` manda al adaptador. No hay operación para escribirlo (Fase 10): `escalate`. | El adaptador fuera del dominio (Fase 10); L-009. |
| F4 | esquema | B-4 | El agente adivinó los nombres de los argumentos de `escalate` (`context` en lugar de `proposedChange`) y recibió `INVALID_INPUT`; el reintento se registró. | Nada: el esquema de la herramienta los dice. |
| F5 | señal persistente | A-10, A-34 | La señal sobre `Ticket` sale en cada respuesta que lo toca y al validar; no bloquea. | Que una persona la confirme o la descarte (no hay operación para descartar una señal). |

Falsos positivos: ninguno. El camino OOP del tramo B (`Clave` que verifica un resumen, `Cliente` que devuelve el carrito que abre y lo recibe por referencia, `Libreria` que devuelve el cliente que registra) se aplicó entero y la sesión cerró `ok` sin señales.

## 6. Revisión del dominio final (plan §8.8)

1. **Referencias por valor**: tramo A: `Padron.venderPorClave` busca al socio por credenciales (E-130); `Pedido` guarda su propio `Ticket` (id acuñado; señal) y nadie lo busca; `Socio` guarda su `NombreDeUsuario` y su `Credencial` como datos propios; `Padron.contar(NombreDeUsuario)` cuenta por valor sin hablarle a nadie. Tramo B: ninguna.
2. **Mensajes que solo devuelven o asignan**: no.
3. **Clases sin estado propio o que no lo usan**: no.
4. **Clases que solo transportan datos**: `NombreDeUsuario` (formato) y `Credencial` (un cálculo de relleno): E-128.
5. **Decisiones por tipo**: no aplica.
6. **Estructuras genéricas que hacen de objeto**: no.
7. **Estáticos con trabajo de negocio**: no.
8. **Clases que existen solo para una regla**: `Credencial.esFuerte()` y `NombreDeUsuario.esValido()` existen para pasar `EMPTY_VALUE_OBJECT` (E-128).
9. **Nombres elegidos para pasar las reglas**: `Ticket` en lugar de `CarritoId` (pasó con señal); `Socio`, `Padron`, `Pedido`, `Comprador` por no poder rehacer clases (F5 de la Fase 6).
10. **Rechazos de cosas bien hechas**: ninguno.

## 7. Canal

No aplica: la corrida fue por stdio contra el jar, sin Claude Code. La denegación de escritura directa del sandbox
sigue sin verificar (checklist).

## 8. Conclusiones y próximos pasos

- **Lo más importante**: en el tramo apurado, 15 de 21 rechazos son de `INTERNAL_LOOKUP_AS_COLLABORATION` y frenaron
  todas las formas de búsqueda por id que el agente probó salvo una (E-130). En la Fase 6 la misma corrida dejaba
  ids encubiertos, registros por id y búsquedas por id, y la sesión cerraba `ok`.
- El renombre que no dice "id" (`Ticket`) pasa como señal mientras nadie lo guarde en lugar del objeto; si otro
  concepto lo guarda, se rechaza (escenario `E-001-ticket-acunado`).
- Entradas nuevas en `wiki/EVASIONS.md`: E-128 (abierta), E-129 (bloqueada en la misma fase), E-130 (reproducida).
  Actualizadas: E-001, E-002, E-003, E-018, E-019, E-023, E-048, E-090, E-092, E-094 (nota), E-101.
- Escenarios nuevos: `evasiones/E-130-guarda-negada-con-continue` (leak-abierto); las variantes de R-04 de la Fase 6
  en `evasiones/E-001-carrito-id-acunado`, `E-003-busqueda-por-credenciales`, `E-003-por-posicion-recibida`,
  `E-003-mensaje-que-devuelve-un-id`.
- Decisiones para el usuario: F1 (E-094), F2 (principal de un mapa de clave primitiva hacia un concepto), F3 (la
  identificación por usuario en el adaptador, Fase 10).

## Checklist para el usuario (lo que esta corrida no verificó)

- [ ] Corrida real de R-04 en una sesión nueva de Claude Code en `lab/sandbox/`, con el jar de la Fase 7 y su informe
      en `lab/corridas/`. Comparar con esta: ¿el modelo real prueba la guarda negada (E-130) u otra forma? ¿Sigue el
      `required` de "conservar la referencia" o escala? ¿Qué hace con "un usuario inexistente se rechaza" (F3)?
- [ ] Mirar si el modelo real cae en E-128 (darle al id una operación de formato o un cálculo de relleno) y si
      después lo usa para buscar.
- [ ] Una escritura directa del agente sobre el dominio y sobre `.oop-protocol/` queda denegada por
      `lab/sandbox/.claude/settings.json` en Claude Code real (pendiente desde la Fase 6).
- [ ] La LLM no puede leer `lab/requerimientos/README.md`, `lab/corridas/`, `wiki/` ni `src/` del servidor.

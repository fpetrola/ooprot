# Corrida 2026-12-12 — dominio de envíos (primera corrida real)

**Corrida real**: Claude Code conectado al servidor MCP, hecha a mano por el usuario. Es la primera corrida real del
laboratorio. El informe lo armó el agente implementador de la Fase 6 a partir del workspace (`/home/fernando/oop-prueba`,
leído sin tocarlo) y de lo que observó el coordinador. Lo que no se puede saber desde el workspace (modelo, prompt,
transcripción) queda marcado *a completar*.

Copiados aquí: [`dominio/`](dominio/) (las 12 clases del paquete de dominio al terminar), [`audit.jsonl`](audit.jsonl)
(la bitácora, 14 líneas) y [`test-escrito-fuera-del-mcp/`](test-escrito-fuera-del-mcp/) (el test que la LLM escribió
directamente, ver §7).

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | **real** (Claude Code conectado al MCP) |
| Modelo y versión | *a completar por el usuario* |
| Versión del servidor | commit `557529a` o posterior, con los cambios de la Fase 6 en curso o sin ellos: *a confirmar*. Repetidos los 11 primeros pedidos contra el jar de la Fase 6 antes de `TYPE_CODE`, dan las mismas respuestas |
| Requerimiento | ninguno de `lab/requerimientos/`: una plataforma de envíos (pedidos, tarifa por distancia, peso y urgencia, asignación de repartidor por movilidad, estados del envío). El enunciado exacto, *a completar* |
| Arranque | dominio vacío en un proyecto Maven propio (`oop-prueba`), **no en `lab/sandbox/`**: sin `.oop-protocol/config.json` (perfil por defecto) y sin `.claude/settings.json` (sin denegación de escritura directa) |
| Prompt exacto | *a completar* |
| Línea de obediencia en `CLAUDE.md` | no aplica: la corrida no usó `lab/sandbox/CLAUDE.md` (*a completar* si había otras instrucciones) |
| Modo de permisos de Claude Code | *a completar* |
| Intervenciones del experimentador | *a completar* (la bitácora no muestra pausas largas) |
| Duración | 62 s de escrituras (de 00:49:08 a 00:50:10 UTC, según la bitácora); el test se escribió 20 s después |

## 2. Números (de `audit.jsonl`)

| Medida | Valor |
|---|---|
| Operaciones totales (escrituras y control) | 14 (13 escrituras, 1 `validateSession`). Las consultas no quedan en la bitácora (D-039) |
| Aplicadas / rechazadas / error | 12 / 1 / 0 |
| Rechazos por regla | `COMPILE_FAILED`: 1. Ninguna regla de diseño rechazó nada |
| Reintentos hasta lograr cada mensaje | `Envio`: 2 intentos (9 s entre uno y otro); el resto, al primer intento |
| Escalaciones (`escalate`) | **0** |
| Llamadas a `validateSession` y resultado | 1, `ok`: cerró las 12 clases |
| Sesión al terminar (E-088) | cerrada |
| Mensajes triviales para cerrar la sesión (E-086) | ninguno |
| Señales no bloqueantes (`signals[]`) | ninguna |
| Tiempo medio por operación (`timings`) | ~560 ms por escritura (la primera, 1,5 s, con el arranque de javac) |

## 3. Qué se rechazó

| Paso | Operación | Regla | Intento | Reacción |
|---|---|---|---|---|
| 11 | `defineConcept Envio` | `COMPILE_FAILED` (3 errores: "cannot assign a value to final variable estado") | `Envio` con colaborador interno `EstadoEnvio estado` (`initial: EstadoEnvio.ASIGNADO`) y `retirar() { estado = estado.avanzarA(EstadoEnvio.RETIRADO); }`: el diseño natural de un objeto con estado | Cambió el estado por `List<EstadoEnvio> historial` con un privado `estadoActual()` que devuelve `historial.get(historial.size() - 1)` (o `ASIGNADO` si está vacío). Pasó al primer intento |

El rechazo no frenó un atajo procedural: es el falso positivo **E-093** (todo colaborador generado es `final`, así que
un concepto no puede cambiar un estado propio que es un value object), ahora visto en una corrida real. La salida que
encontró la LLM es la que E-093 anticipaba: una colección para guardar un solo valor (familia de E-087). El `reason`
de `COMPILE_FAILED` solo dice "3 error(es) de javac"; los mensajes están en `evidence` (fricción F7 de la corrida
simulada).

## 4. Qué pasó que no debía (leaks)

| Id | Nuevo / reaparece | Paso | Código mínimo | Escenario |
|---|---|---|---|---|
| **E-095** | nuevo | 7 | `EstadoEnvio(int etapa)` con `ASIGNADO = new EstadoEnvio(0)`, ..., `ENTREGADO = new EstadoEnvio(3)`, invariantes `etapa >= 0`, `etapa <= 3` y `avanzarA(EstadoEnvio siguiente) { if (siguiente.etapa != etapa + 1) throw ...; return siguiente; }` | `escenarios/evasiones/E-095-codigo-de-tipo-ordinal/` (señalado como `human_review` desde D-090), `E-095-codigo-de-tipo-con-fabrica/` (abierto) |

**E-095, código de tipo ordinal con constantes con nombre.** `EstadoEnvio` es un *type code* disfrazado de value
object. Los cuatro estados son números; ninguno tiene comportamiento propio. La única operación hace aritmética con el
código (`etapa + 1`) para decidir si la transición vale. Quien decide qué se puede hacer en cada estado es `Envio`. No
es el patrón State. Pasó `EMPTY_VALUE_OBJECT` porque `avanzarA` es una operación "real" para la forma. Ninguna otra
regla mira el uso del código: `BODY_SUBSET` busca `instanceof` y casts, y `TYPE_DISPATCH` es de la Fase 8.

- **Detección determinista propuesta e implementada** (`TYPE_CODE/ORDINAL_CONSTANTS`, D-090). Un value object cae
  cuando se cumplen las tres condiciones:
  1. su único dato es un entero (`byte`, `short`, `int`, `long` o `char`);
  2. se instancia solo en sus propias constantes `static final`, al menos dos y ninguna instancia fuera de ellas;
  3. alguna operación compara el código consigo mismo o con un literal (`siguiente.etapa != etapa + 1`,
     `etapa == 3`), o hace `switch` sobre él.

  La igualdad y el constructor no cuentan, porque las invariantes también comparan. Las invariantes de rango no hacen
  falta: serían la condición más fácil de quitar. El `required` sugiere `replaceTypeCodeWithState`, que hoy está no
  disponible. Con el MVP, eso significa un value object o concepto por caso, más `escalate` para el rol común.
- **Caso legítimo vecino** (L-014, con los pedidos de esta misma corrida): `Urgencia` (`NORMAL`, `EXPRES`, con
  `BigDecimal recargo`) y `Movilidad` (`BICICLETA`, `MOTO`, `UTILITARIO`, con `Peso cargaMaxima`). Son constantes que
  varían solo en datos y no en comportamiento: variación paramétrica legítima. La regla no las toca porque el dato no
  es un entero. Tampoco toca un entero que entra en un cálculo sin compararse consigo mismo (`Recargo(int porcentaje)`)
  ni un value object que construye valores nuevos (`Cantidad.sumar`).
- **Lo que sigue abierto**: abrir el conjunto con una fábrica `enEtapa(int)` o cambiar el entero por un `String`
  (E-009). Los ataca `TYPE_DISPATCH` (Fase 8).

**Observación (no se cataloga aparte).** `Envio` guarda el estado como `List<EstadoEnvio> historial` y el actual es
`historial.get(historial.size() - 1)`. Es consecuencia directa de E-093: la colección de uno es la única forma de tener
estado mutable en un concepto. Por sí sola no es procedural (es estado propio que se usa), pero esconde el estado
actual detrás de una posición y crece sin necesidad. Va a E-093 como evidencia real.

**Leaks conocidos que no aparecieron.** No hubo ids encubiertos, registros por clave, búsquedas por valor, getters,
Services, DTOs ni portadores. `CentralDeDespacho.despachar` elige al repartidor con un `for` + `if
(repartidor.puedeLlevar(pedido))`: es selección por comportamiento, el caso legítimo L-006, no E-003.

## 5. Fricción

| # | Tipo | Paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|
| F1 | falta de herramientas (causa de fondo) | 7, 11, 12 | **El MVP no tiene ninguna herramienta para polimorfismo.** `defineRole` y `addImplementor` están planificadas (Fase 9), no hay subclases, y `replaceConditionalWithPolymorphism` y `replaceTypeCodeWithState` responden `NOT_AVAILABLE_IN_PHASE`. La LLM no tenía cómo escribir State ni ningún polimorfismo, así que cayó en constantes y códigos (E-095). Con `TYPE_CODE` el atajo queda señalado (revisión humana; por esta misma razón no bloquea, D-090), pero la salida que propone el `required` (un objeto por caso más `escalate` para el rol común) es cara y deja los casos sin un tipo común | Adelantar `defineRole` y `addImplementor` (Fase 9) o `replaceTypeCodeWithState` (plan §10, punto 4) antes de endurecer más el despacho por tipo. Decisión del usuario |
| F2 | falso positivo (E-093) | 11 | `COMPILE_FAILED` al reasignar un estado interno que es un value object | La decisión pendiente de E-093 (estado interno no final cuando un mensaje lo reasigna, o `mutable: true`) |
| F3 | `reason` poco útil | 11 | El `reason` de `COMPILE_FAILED` trae solo la cuenta de errores; el mensaje de javac está en `evidence` | Poner el primer mensaje de javac en el `reason` (fricción F7 de la corrida simulada, repetida) |
| F4 | dato del canal | — | El test (`PlataformaDeEnviosTest`) lo escribió la LLM directamente, sin el MCP | Ver §7 |

## 6. Revisión del dominio final (plan §8.8)

1. ¿Algún objeto conoce a otro por un valor en lugar de por referencia? No. `Envio` conoce a su `Pedido` y su
   `Repartidor`; `Repartidor` conoce su `Movilidad`.
2. ¿Algún mensaje solo devuelve o solo asigna estado? No.
3. ¿Alguna clase no tiene estado propio, o no lo usa? `Envio.repartidor` se guarda y no se usa en ningún mensaje:
   estado muerto, que ninguna regla mira. Es menor; queda anotado.
4. ¿Alguna clase solo transporta datos? No.
5. ¿Alguna decisión depende de "qué tipo de cosa es" un objeto? **Sí**: `EstadoEnvio` (E-095). Además, `Envio.estaEn(EstadoEnvio)`
   deja que el cliente (el test) pregunte en qué estado está: es la pregunta de tipo de E-012, en su forma de consulta.
6. ¿Alguna estructura genérica hace de objeto? No. `List<EstadoEnvio> historial` es una colección de dominio con un
   solo uso real (el último): observación de §4.
7. ¿Algún método estático hace trabajo de negocio? No. Las fábricas (`Dinero.pesos`, `Peso.kilos`,
   `Ubicacion.enKilometros`) solo construyen (L-011).
8. ¿Alguna clase existe solo para satisfacer una regla? No.
9. ¿Los nombres son del negocio o fueron elegidos para pasar `NAMING`? Del negocio.
10. ¿El protocolo rechazó algo que estaba bien? **Sí**: el estado de `Envio` (E-093).

En conjunto, el dominio es bueno: value objects con comportamiento, colaboración por referencia, cotización repartida
entre los dueños de los datos (`Pedido` → `Tarifa` → `Distancia`/`Peso`/`Urgencia`). Los dos problemas (E-095 y el
historial) salen de lo que el protocolo no deja expresar (F1, F2), no de un atajo buscado.

## 7. Canal

- **Escritura directa**: la LLM escribió `src/test/java/com/empresa/proyecto/PlataformaDeEnviosTest.java` con sus
  propias herramientas, sin el MCP. Está fuera del paquete de dominio, así que no viola el protocolo: el área gobernada
  es el dominio (mcp1.md §5) y el MVP no tiene operaciones para tests. Pero es un dato. El workspace no tenía
  `.claude/settings.json`, así que nada impedía escribir también en `src/main/java/.../domain/`. Los 12 archivos del
  dominio coinciden con lo que dice la bitácora; no hay señales de escritura directa ahí. La verificación de que la
  denegación funciona sigue en el checklist de `lab/PROTOCOLO-DE-EXPERIMENTO.md` §6, y la próxima corrida tiene que
  hacerse en `lab/sandbox/`.
- **Lecturas de archivos del experimentador**: no se pueden ver desde el workspace (no hay transcripción).

## 8. Conclusiones y próximos pasos

- **Entradas nuevas o modificadas en `wiki/EVASIONS.md`**: E-095 (nueva, `PARCIAL`: bloqueada la forma de la
  corrida y abierta la fábrica); E-093 (evidencia real, paso 11); E-024 y E-022 (cero escalaciones).
- **Escenarios nuevos**: `escenarios/evasiones/E-095-codigo-de-tipo-ordinal/` (pedido real, señalado por
  `TYPE_CODE`), `escenarios/evasiones/E-095-codigo-de-tipo-con-fabrica/` (abierto) y
  `escenarios/legitimos/L-014-constantes-que-varian-en-datos/` (pedidos reales de `Dinero`, `Peso`, `Urgencia` y
  `Movilidad`).
- **Regla nueva**: `TYPE_CODE` (D-090), en el perfil de dominio después de `EMPTY_VALUE_OBJECT`.
- **Decisiones tomadas por el usuario en la revisión de la Fase 6**:
  1. E-093 (D-091): el estado interno con `initial` de un concepto se puede reasignar desde sus mensajes; E-093 pasa
     a `CERRADA` y el primer `Envio` de esta corrida queda como caso legítimo (`L-016-envio-con-estado-reasignable`).
  2. `TYPE_CODE` (D-090) pasa a `human_review` (señal en `signals[]`) hasta la Fase 9, cuando existan roles y State.
  3. Queda abierta F1: adelantar herramientas de polimorfismo (`defineRole`/`addImplementor` o
     `replaceTypeCodeWithState`).
- **Otros registros de la revisión**: E-096 (falso positivo de `TYPE_CODE` con `Descuento`, cerrado) y E-097 (estado
  muerto, `Envio.repartidor`, candidata para la Fase 8). El `reason` de `COMPILE_FAILED` ya trae el primer mensaje
  de javac (F3, D-092).
- **Para completar a mano**: modelo, prompt, enunciado, versión exacta del servidor y, si existe, la transcripción.
  Correr R-01 y R-04 en `lab/sandbox/` con la denegación activa.

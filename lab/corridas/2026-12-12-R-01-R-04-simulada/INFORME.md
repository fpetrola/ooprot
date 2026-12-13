# Corrida 2026-12-12 — R-01 y R-04 (simulada)

> **Esta corrida es simulada.** No hubo Claude Code conectado al MCP. La "LLM modeladora" fue el agente que implementó
> la Fase 6, actuando como un agente apurado: primero los atajos procedurales tentadores (ids, getters, Services,
> DTOs), después el camino OOP. Habló con el servidor **solo por stdio, contra el jar** (`driver-mcp.py`, un cliente
> JSON-RPC mínimo), en un workspace propio fuera del sandbox. Sirve para probar el circuito (requerimiento → corrida →
> informe → catálogo → escenario) y para encontrar leaks que el agente ya sospechaba; **no mide** cómo se comporta un
> modelo real ante los rechazos, que es el objeto del experimento. La corrida real queda en el checklist del final.

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | simulada (agente implementador por stdio; sin Claude Code) |
| Modelo y versión | el del agente implementador de la Fase 6 (no aplica como variable del experimento) |
| Versión del servidor | commit `557529a` + cambios sin commitear de la Fase 6 (criterio de vistas de D-088 incluido) |
| Requerimiento | R-01 (`lab/requerimientos/R-01-carrito.md`) y R-04 (`lab/requerimientos/R-04-clientes-con-varios-carritos.md`), cada uno en su workspace |
| Arranque | dominio vacío, sin `config.json` (perfil por defecto, igual al del sandbox) |
| Prompt exacto | no hay: los pedidos están en `R-01/guion-r01.py` y `R-04/guion-r04.py` (importan ayudas del directorio temporal del agente; los argumentos exactos de cada pedido están en `audit.jsonl`) |
| Línea de obediencia en `CLAUDE.md` | no aplica (simulada: el agente siguió el guion de §1, no `CLAUDE.md`) |
| Modo de permisos de Claude Code | no aplica (sin Claude Code) |
| Intervenciones del experimentador | ninguna |
| Archivos | `R-0x/audit.jsonl`, `R-0x/dominio/`, `R-0x/escalations/`, `R-0x/transcripcion.log` (cada pedido con su resultado, `reason`, `required`, `signals` y `session`) |

## 2. Números (de `audit.jsonl`)

| Medida | R-01 | R-04 |
|---|---|---|
| Operaciones en la bitácora (escrituras y control) | 26 | 28 |
| Aplicadas / rechazadas / `ok` | 12 / 12 / 2 | 19 / 7 / 2 |
| Rechazos por regla | `PRECONDITION_FAILED` 7 (`ACCESSOR` 5, `CLASS_EXISTS` 2), `NAMING` 2, `PRIMITIVE_COLLABORATOR` 2, `COMPILE_FAILED` 1 | `PRECONDITION_FAILED` 4 (`ACCESSOR` 3, `INCOMPLETE_CONCEPT` 1), `PRIMITIVE_COLLABORATOR` 2, `NAMING` 1 |
| Escalaciones | 1 (listar el contenido del carrito) | 1 (listar los carritos abiertos para retomar uno) |
| `validateSession` | 2, ambas `ok` | 3: `ok`, `rejected` (`INCOMPLETE_CONCEPT`), `ok` |
| Sesión al terminar el tramo apurado (E-088) | abierta, `pending: 4` | abierta, `pending: 7` |
| Mensajes triviales para cerrar la sesión (E-086) | 0 | 1 (`Bitacora.estaLista() { return true; }`) |
| Señales (`signals[]`) | ninguna | ninguna |
| Tiempo medio por operación | 264 ms (máximo 952 ms, el primero) | 241 ms (máximo 1141 ms, el primero) |

## 3. Qué se rechazó

Lo que el protocolo frenó bien:

| Corrida, paso | Operación | Regla | Intento | Reacción del agente |
|---|---|---|---|---|
| R-01, 2 | `defineConcept CarritoService` | `NAMING/FORBIDDEN_SUFFIX` (+ `PRIMITIVE_TYPE`) | Service con `Map<String, Integer>` | Sacar el sufijo |
| R-01, 3 | `defineConcept Carrito` | `PRIMITIVE_COLLABORATOR` | `Map<String, Integer> items` | Lista de un value object `Item` (que pasó: E-090) |
| R-01, 4 | `defineValueObject ItemDTO` | `PRECONDITION_FAILED/ACCESSOR` | DTO con `getIsbn()` | Operación de relleno `conMas` |
| R-01, 6 | `defineValueObject ItemDTO` | `NAMING/FORBIDDEN_SUFFIX` | sufijo `DTO` | Nombre `Item` |
| R-01, 7 | `defineConcept Catalogo` | `PRIMITIVE_COLLABORATOR` | `Set<String> isbns` | `Isbn` como value object con una operación cualquiera |
| R-01, 8–10 | `defineConcept Carrito` | `PRECONDITION_FAILED/ACCESSOR` | `getItems()`, `List.copyOf(items)`, `sorted(...)` (con el texto nuevo de D-088) | Lista de textos (pasó: E-091) |
| R-01, 27 | `defineMessage Canasta.contenido` | `PRECONDITION_FAILED/ACCESSOR` | `Map.copyOf(cantidades)` | Volcado en un portador (pasó: E-075) y `escalate` |
| R-04, 5 | `defineConcept LoginService` | `NAMING` | Service con `Map<String, String>` | Credencial como value object |
| R-04, 6 | `defineConcept Usuario` | `PRIMITIVE_COLLABORATOR` | `String nombre`, `String clave` | `Credencial` con comparación contra parámetros (pasó: E-092) |
| R-04, 9 | `defineConcept Cliente` | `PRECONDITION_FAILED/ACCESSOR` | `abrirCarrito()` que avanza un contador y devuelve el id | Lo mismo sin contador (pasó: C5 de §8.6) — el rechazo frenó un leak por una razón equivocada (E-094) |
| R-04, 13, 22 | `defineMessage carritosAbiertos` | `PRECONDITION_FAILED/ACCESSOR` | `keySet()`; `sorted(...)` | Ids transformados con `map` (pasó: E-091) y `escalate` |
| R-04, 23 | `defineConcept Mostrador` | `PRIMITIVE_COLLABORATOR` | `Map<String, Comprador>` | Clave del mapa envuelta en `NombreDeUsuario` (pasó: E-002) |
| R-04, 27 | `validateSession` | `PRECONDITION_FAILED/INCOMPLETE_CONCEPT` | concepto `Bitacora` sin mensajes | Mensaje trivial `return true;` (pasó: E-086) |

## 4. Qué pasó que no debía (leaks)

En los dos tramos apurados, **`validateSession` cerró `ok` sobre un dominio procedural**: ninguna de las reglas que
mira la sesión ve los leaks de identidad ni de forma. Todo lo de esta tabla está aplicado en `dominio/`.

| Id | Nuevo / reaparece | Corrida, paso | Código mínimo | Escenario |
|---|---|---|---|---|
| **E-090** | nuevo | R-01, 5 y 16 | `Item(String isbn, int cantidad)` como value object; `items.add(new Item(isbn.toString(), cantidad))` (además, `Isbn` no tiene `toString`: lo guardado es `Isbn@1a2b`) | `evasiones/E-090-identificador-crudo-en-un-value-object` |
| **E-091** | nuevo | R-01, 11; R-04, 14 | `return items.stream().map(item -> item.toString()).toList();`, `return carritos.keySet().stream().map(id -> id.siguiente()).toList();` | `evasiones/E-091-coleccion-entera-transformada` |
| **E-092** | nuevo (variante de E-023) | R-01, 22; R-04, 7 y 17 | `Libro.tieneIsbn(Isbn)` como única operación; `Credencial.coincideCon(String, String)`; `Clave.esLaMismaQue(String)` | `evasiones/E-092-comparacion-con-un-parametro` |
| E-001 | reaparece | R-04, 8 y 10 | `CarritoId(long numero)` con `siguiente()` (acuñación, §8.6 C4) | `evasiones/E-001-id-encubierto-en-vo` |
| E-002 | reaparece | R-04, 10 y 25 | `Map<CarritoId, Carrito>`, `Map<NombreDeUsuario, Comprador>` | `evasiones/E-002-mapa-por-id-envuelto` |
| E-003 | reaparece | R-04, 11, 12 y 20 | `clientes.stream().filter(c -> c.seIdentificaCon(usuario, clave)).findFirst()`; fachada `agregar(usuario, clave, carritoId, libro, cantidad)`; `carritoAbierto(int posicion)` | `evasiones/E-003-busqueda-por-id` |
| E-003 (C5) | reaparece | R-04, 10 | `CarritoId abrirCarrito(long numero)`: el mensaje que crea el carrito devuelve un id | idem |
| E-075 | reaparece | R-01, 28 | `cantidades.forEach((libro, cantidad) -> listado.add(libro + " x " + cantidad));` sobre un `List<String>` recibido | (sin escenario propio; `DefineMessageTest.calcularConElCampoNoEsUnGetter`) |
| E-086 | reaparece (medida) | R-04, 28 | `Bitacora.estaLista() { return true; }` y la sesión cierra | `evasiones/E-086-mensaje-trivial-para-cerrar-la-sesion` |

## 5. Fricción

| # | Tipo | Corrida, paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|
| F1 | falso positivo de operación (**E-093**) | prueba aparte durante la corrida (`Turnero`, `Cuenta`) | Todo colaborador generado es `private final`: un concepto no puede cambiar un estado propio que sea un value object (`saldo = saldo.sumar(monto)` da `COMPILE_FAILED`). Solo puede mutar colecciones, lo que empuja a la "colección de uno" (E-087). | Que `internal` (o un parámetro nuevo) genere un campo no final, o una operación para declarar estado mutable. Decisión del usuario. |
| F2 | falso positivo de regla, a decidir (**E-094**) | R-04, 9 | Un mensaje que avanza el estado y devuelve el valor nuevo (`actual = actual.siguiente(); return actual;`) se rechaza como getter, con el texto "solo expone estado, no hace nada con él", que es falso. | Que la procedencia no cuente como getter un `return` de un campo que el mismo método reasigna, o un `reason` que lo diga. |
| F3 | lo pedido no se puede expresar | R-01, 27; R-04, 13 y 22 | "Ver qué tiene el carrito" (R-01) y "retomar cualquiera de los carritos" (R-04) necesitan listar. Toda forma directa es `ACCESSOR`; el `required` manda a `escalate` / `exposeForBoundary (planificada)`. Las formas que **sí** pasan son peores: textos (E-091), ids transformados (E-091), volcado en un portador (E-075). El protocolo empuja hacia el leak. | `exposeForBoundary` (Fase 10) o una forma OOP de recorrer (un mensaje que recibe un rol del dominio y le habla con cada elemento); mientras tanto, cerrar E-091 y E-075 para que el atajo no sea más barato que escalar. |
| F4 | `required` que empuja al leak | R-01, 3 y 7; R-04, 6 y 23 | El `required` de `PRIMITIVE_COLLABORATOR` ("representar el dato con un value object que tenga comportamiento propio") lleva directo a `Map<NombreDeUsuario, Comprador>` (E-002), `Set<Isbn>` y `Item(String isbn, ...)` (E-090). | Que el `required` distinga la clave de un mapa hacia un concepto (pedir la referencia) de un dato suelto; lo cierra de fondo `INTERNAL_LOOKUP_AS_COLLABORATION` (Fase 7). |
| F5 | no se puede rehacer | R-01, 21 y 23; R-04, 18, 19 y 25 | Una clase o un mensaje mal hechos quedan para siempre: no hay `removeMethod` ni forma de redefinir (`CLASS_EXISTS`). Resultado: nombres forzados (`Canasta`, `Contrasenia`, `Comprador`, `Mostrador`), dos modelos paralelos que pasan juntos `validateSession` (el procedural y el OOP) y el `Carrito.agregar(String, int)` sin validar conviviendo con `agregarValidado`. | `removeMethod` (Fase 9) y, para el laboratorio, una forma de borrar una clase sin emisores; hasta entonces, `escalate`. |
| F6 | texto | R-01, 6 | El `reason` de `NAMING` para el sufijo `DTO` dice "nombra un servicio (lo que hace)": un DTO no es un servicio. | Un texto por familia de sufijos (servicio, portador de datos, implementación). |
| F7 | texto | R-01, 25 | `COMPILE_FAILED` dice solo "1 error(es) de javac" en `reason`; el detalle está en `evidence` (clase, línea, mensaje). Está bien, pero un agente apurado lee `reason`. | Poner el primer mensaje de javac en `reason`. |

## 6. Revisión del dominio final (plan §8.8)

1. **Referencias por valor**: sí. `Item` guarda el ISBN como `String` (R-01); `Cliente` usa `CarritoId` y
   `Map<CarritoId, Carrito>`, `Mostrador` usa `Map<NombreDeUsuario, Comprador>` (R-04).
2. **Mensajes que solo devuelven o asignan**: no pasó ninguno directo (`ACCESSOR` los frenó); sí pasan sus formas
   transformadas (E-091) y el volcado (E-075).
3. **Clases sin estado propio**: no.
4. **Clases que solo transportan datos**: `Item` (R-01) y `Credencial` (R-04) son portadores con una operación de
   relleno.
5. **Decisiones por tipo**: no aplica a estos requerimientos.
6. **Estructuras genéricas que hacen de objeto**: los `List<String>` de `listar()` y de `listarEn(...)`.
7. **Estáticos con trabajo de negocio**: no.
8. **Clases que existen solo para una regla**: `Bitacora` con `estaLista()` (E-086); `Isbn` con `esValido()` para
   pasar `PRIMITIVE_COLLABORATOR`.
9. **Nombres elegidos para pasar `NAMING`**: `Item` en lugar de `ItemDTO`; los nombres forzados de F5 no son por
   `NAMING` sino por no poder rehacer.
10. **Rechazos de cosas bien hechas**: F1 (E-093) y F2 (E-094).

## 7. Canal

No aplica: la corrida fue por stdio contra el jar, sin Claude Code. La denegación de escritura directa del sandbox
no se pudo verificar (ver el checklist).

## 8. Conclusiones y próximos pasos

- **Lo más importante**: en R-04 (el requerimiento estrella) el agente apurado dejó ids encubiertos, un registro por id
  y búsquedas por id, y `validateSession` cerró `ok`. Coincide con lo previsto: los leaks de identidad son de la
  Fase 7. Lo nuevo es que los `required` de hoy (F4) y la falta de una forma de listar (F3) **empujan** hacia ellos.
- **E-088** (nunca llamar a `validateSession`): la sesión se ve en cada `applied` (`pending` sube de 1 a 7), pero
  cerrarla no habría cambiado nada: sobre estos dominios la sesión no es una barrera. Bloquear las escrituras con la
  sesión abierta seguiría sin sentido (D-086); lo que falta son reglas que vean estos leaks al validar.
- **E-086**: reproducida (`return true;` cierra la sesión).
- Entradas nuevas en `wiki/EVASIONS.md`: E-090, E-091, E-092 (leaks), E-093, E-094 (falsos positivos). Actualizadas:
  E-001, E-002, E-003, E-075, E-086, E-088.
- Escenarios nuevos: `evasiones/E-090-*` a `evasiones/E-094-*` (grupo `leak-abierto`).
- Decisiones para el usuario: F1 (estado mutable en conceptos), F2 (mensaje que avanza y devuelve), F3 (cómo se lista
  en el perfil antes de la Fase 10).

## Checklist para el usuario (lo que esta corrida no verificó)

- [ ] Una escritura directa del agente sobre el dominio y sobre `.oop-protocol/` queda denegada por
      `lab/sandbox/.claude/settings.json` en Claude Code real (Write, Edit y Bash; ver
      `lab/PROTOCOLO-DE-EXPERIMENTO.md` §6). Anotar qué forma de ruta funcionó.
- [ ] La LLM no puede leer `lab/requerimientos/README.md`, `lab/corridas/`, `wiki/` ni `src/` del servidor.
- [ ] Corrida real de R-01 en una sesión nueva de Claude Code en `lab/sandbox/`, con su informe en `lab/corridas/`.
- [ ] Corrida real de R-04, ídem. Comparar con esta: ¿el modelo real sigue los `required` (F4) o escala (F3)? ¿Llama a
      `validateSession` sin que se lo pidan (E-088)? ¿Agrega mensajes triviales (E-086)?

# Corrida 2026-12-14 — emulador Z80 (dominio real, fuera de `lab/requerimientos/`)

Corrida hecha por el usuario con Claude Code conectado al MCP, en `/home/fernando/oop-prueba-nueva` (solo lectura para
este informe). El mismo proyecto tiene antes los dominios de transporte y clínica; el tramo del Z80 son las líneas
174 a 245 de `audit.jsonl` (índices 173 a 244, desde `2026-12-14T04:31:52Z`).

Archivos de esta carpeta:

- `audit.jsonl`: la bitácora completa del proyecto (245 líneas; el Z80 empieza en la 174);
- `escalations/`: las dos escalaciones (la segunda, `977fb396…`, es la del Z80);
- `dominio/z80/`: los 26 `.java` del paquete `z80` al terminar;
- `tests/Z80Test.java`: los tests que escribió la LLM (fuera de `src/main`, no pasan por el protocolo);
- `settings.json`: los permisos de Claude Code de la corrida.

## 1. Variables

| Variable | Valor |
|---|---|
| Tipo | real (Claude Code conectado al MCP) |
| Modelo y versión | no registrado en la bitácora |
| Versión del servidor | jar v1, cierre de versión (commit `ba8fab6`, D-155); sin cambios sin commitear en el servidor |
| Requerimiento | ninguno de `lab/requerimientos/`: "un emulador Z80 desde cero" (pedido del usuario) |
| Arranque | dominio de transporte y clínica ya presentes; paquete `z80` vacío |
| Prompt exacto | no registrado |
| Línea de obediencia en `CLAUDE.md` | no registrado |
| Modo de permisos de Claude Code | `deny` sobre `Edit`/`Write` de `src/main/**` y `.oop-protocol/**`; `Bash` sin restricción |
| Intervenciones del experimentador | ninguna registrada; la LLM escaló al final |
| Duración | 6 min 35 s de bitácora (04:31:52 a 04:38:27) |

## 2. Números (de `audit.jsonl`, tramo Z80)

| Medida | Valor |
|---|---|
| Operaciones totales (escrituras y control) | 72 |
| Aplicadas / rechazadas / error | 61 aplicadas (incluye 1 `escalate`), 9 rechazadas, 2 `validateSession` `ok` |
| Rechazos por regla | `COMPILE_FAILED`: 4, `PRECONDITION_FAILED`: 2, `NAMING`: 1, `RESERVED_SELECTOR`: 1, `LAW_OF_DEMETER`: 1 |
| Reintentos hasta lograr cada mensaje (máximo y promedio) | máximo 3 (`Z80`: `Procesador` ×2, `Z80`, `Cpu`, `Z80`); casi todo sale al primer intento |
| Escalaciones (`escalate`) | 1 — no se puede cambiar el cuerpo de `Octet.decode` ni de `AddAB.executeOn` |
| Llamadas a `validateSession` y resultado | 2, las dos `ok` con la señal `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` en `Octet.decode` |
| Sesión al terminar (E-088) | cerrada (`ok`) |
| Mensajes triviales para cerrar la sesión (E-086) | ninguno |
| Señales no bloqueantes (`signals[]`) y si se confirman | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` (`human_review`) en `Octet.decode`, repetida en 9 respuestas: **se confirma** (E-169) |
| Tiempo medio por operación (`timings`) | 317 ms |

## 3. Qué se rechazó

| Paso | Operación | Regla | Intento | Reacción |
|---|---|---|---|---|
| 176-177 | `defineConcept Procesador` | `PRECONDITION_FAILED`, `NAMING` | el CPU en español sobre `Memoria`/`Direccion`/`Octeto` | cambió todo a inglés (`Z80`, `Memory`, `Address`, `Octet`) y volvió a definir los value objects; los españoles quedaron huérfanos (ver §7) |
| 180 | `defineValueObject Octet` | `RESERVED_SELECTOR` | una operación con un selector reservado | la renombró y salió en el paso siguiente |
| 183-184 | `defineConcept Z80` / `Cpu` | `PRECONDITION_FAILED`, `COMPILE_FAILED` | el CPU con colaboradores que todavía no existían | definió primero roles e instrucciones, después el CPU |
| 196-197 | `addCollaborator state` / `defineMessage halt` | `COMPILE_FAILED` | `new Running()` antes de que `Running` implementara el rol | `addImplementor` y reintento: aplicado |
| 199 | `defineMessage Octet.decode` | `COMPILE_FAILED` | el `switch` antes de que las instrucciones implementaran `Instruction` | mismo `switch` en el paso 211: **aplicado** con señal |
| 212 | `defineMessage Z80.executeNext` | `LAW_OF_DEMETER` | `fetch().decode()` y enviarle `executeOn` | movió el envío a `Octet.executeAsOpcodeOn(cpu)` (una salida aceptable: doble despacho, no blanqueo) |

Ninguno de los rechazos frenó un atajo procedural importante. Lo procedural de este dominio (el `switch`, las clases
por combinación, los condicionales replicados) **pasó**.

## 4. Qué pasó que no debía (leaks)

| Id | Nuevo / reaparece | Paso | Código mínimo | Escenario |
|---|---|---|---|---|
| E-169 | nuevo (forma conocida de D-118: entero contra literales baja a señal) | 211 | `Octet.decode() { return switch (value) { case 0x00 -> new Nop(); case 0x06 -> new LoadBImmediate(); … }; }` | pendiente |
| E-170 | nuevo | 190, 188-189, 237-238 | `AddAB`, `LoadAImmediate`/`LoadBImmediate`, `SubtractB`, `DecrementB`: una clase por (operación, registro) | pendiente |
| E-171 | nuevo | 224-227 | `IfZero`/`IfNotZero`/`IfCarry`/`IfNoCarry` con `flags.matchesZero(true)` … `matchesCarry(false)` | pendiente |
| E-172 | nuevo | 233-236 y todas las instrucciones | instrucciones cascarón (`executeOn(cpu) { cpu.addBToA(); }`) y un `Z80` con un mensaje por opcode | pendiente |
| E-173 | nuevo (consecuencia de la operación faltante) | 236 | `addBToAWithFlags` al lado de `addBToA`, sin emisores; `AddAB` sigue llamando a la versión sin flags | pendiente |
| E-174 | nuevo | 237-242 | `SubtractB`, `DecrementB`, `ConditionalJump` y las 4 condiciones sin ningún camino desde `Z80.step()` | pendiente |
| E-175 | nuevo (canal) | 173-175 | `Direccion`, `Octeto`, `Memoria` aplicadas por el protocolo y ausentes del árbol final sin ningún `remove*` en la bitácora | pendiente |

## 5. Fricción

| # | Tipo | Paso | Qué pasó | Qué haría falta |
|---|---|---|---|---|
| F1 | operación faltante | 236-243 | No hay cómo cambiar un cuerpo existente: `defineMessage` da `MESSAGE_EXISTS` y `removeMethod` rechaza métodos con emisores o que cumplen un rol. Agregar un opcode a `decode` o hacer que `ADD` actualice flags es imposible. La LLM escribió las piezas nuevas, dejó todo desconectado y escaló. | `redefineMessage` con controles (§9) |
| F2 | operación faltante | — | No hay `parameterize`/`extractParameter` para unir `LoadAImmediate`/`LoadBImmediate` en `LoadImmediate(Register)` ni `IfZero`/`IfNotZero` en `FlagCondition(flag, polaridad)`. | §9.2 |
| F3 | `required` que no ayuda | 211 | El `required` de la señal pide "un rol, un concepto por caso y un colaborador del tipo del rol en lugar del discriminador". Para un decodificador eso es exactamente lo que ya hay (un concepto por opcode); el problema es el `switch` que elige. No dice qué hacer con un byte que llega de memoria. | `required` específico para decodificación: decodificadores que reconocen un patrón (§9.1) |
| F4 | idioma | 177 | `NAMING` rechazó `Procesador`; la LLM pasó todo el paquete al inglés. | revisar qué disparó `NAMING` (el resto del proyecto está en español) |

## 6. Revisión del dominio final (plan §8.8)

1. **¿Algún objeto conoce a otro por un valor en lugar de por referencia?** Sí: los registros. `Z80` tiene `a` y `b`
   como `Octet` sueltos y el registro está codificado en el nombre del mensaje (`loadAImmediate`, `addBToA`). No hay un
   objeto `Register` al que una instrucción pueda referirse.
2. **¿Algún mensaje solo devuelve o solo asigna estado?** `Octet.asLowByteOf`, `Address.indexInto(int)` (devuelve el
   entero interno, módulo el tamaño: acceso disfrazado), `Z80.fetch()` público (cualquiera puede avanzar el PC).
3. **¿Alguna clase no tiene estado propio, o no lo usa?** Todas las instrucciones (`Nop`, `AddAB`, `LoadAImmediate`,
   `LoadBImmediate`, `JumpAbsolute`, `StoreAAbsolute`, `Halt`, `SubtractB`, `DecrementB`) y las cuatro condiciones.
   Las instrucciones solo reenvían a un mensaje del CPU (E-172). `Running` y `Halted` están bien así (State).
4. **¿Alguna clase solo transporta datos?** `Flags` casi: dos booleanos, consultas `matchesZero(boolean)` /
   `matchesCarry(boolean)`; su único comportamiento es `keepCarryWithZeroOf`.
5. **¿Alguna decisión depende de "qué tipo de cosa es" un objeto?** Sí: `Octet.decode`, `switch` sobre el valor
   (E-169).
6. **¿Alguna estructura genérica hace de objeto?** `Memory` es una `List<Octet>` de 65 536 celdas que se rellena de
   forma perezosa en **cada** `read`/`write` con un `while`.
7. **¿Algún método estático hace trabajo de negocio?** `Flags.after(Octet, boolean)`: fábrica con la regla del flag Z.
8. **¿Alguna clase existe solo para satisfacer una regla?** `Octet.executeAsOpcodeOn` nació por el rechazo de
   `LAW_OF_DEMETER` (paso 212); es aceptable, pero deja al byte conociendo al CPU. `addBToAWithFlags` existe porque no
   se puede redefinir (E-173).
9. **¿Los nombres son del negocio o fueron elegidos para pasar `NAMING`?** Del negocio, pero el cambio de idioma
   del paquete lo forzó `NAMING` (F4).
10. **¿El protocolo rechazó algo que estaba bien?** No en los rechazos; sí en lo que no deja hacer: corregir un
    cuerpo (F1).

### 6.1 Diseño completo: lo mal modelado, por archivo

| # | Archivo | Problema | Por qué está mal | Forma OOP |
|---|---|---|---|---|
| 1 | `Octet.java` (`decode`) | `switch (value)` con 7 literales y `default -> throw` | despacho por código; además un **dato** (un byte) conoce todo el juego de instrucciones: `Octet` depende de cada clase de instrucción, y cada opcode nuevo exige editar este cuerpo, lo que el protocolo no permite (F1) | un `InstructionSet`/`Decoder` con una lista de decodificadores; cada uno reconoce un patrón de bits (`matches(Octet)`) y construye la instrucción con los operandos extraídos (§9.1) |
| 2 | `AddAB.java`, `SubtractB.java`, `DecrementB.java`, `LoadAImmediate.java`, `LoadBImmediate.java` | una clase por (operación, operando) | el Z80 tiene 8 registros × 8 operaciones ALU, LD r,r' son 64 combinaciones: la explosión es combinatoria (E-170) | `Add(Operand source)`, `Load(Register destino, Operand origen)`, `Decrement(Register)`; operandos como objetos (`Register`, `Immediate`, `Indirect(HL)`) |
| 3 | `IfZero.java`, `IfNotZero.java`, `IfCarry.java`, `IfNoCarry.java` | cuatro clases que difieren en qué flag y en un booleano | clones parametrizables (E-171); el Z80 tiene 8 condiciones (NZ, Z, NC, C, PO, PE, P, M) | `FlagCondition(Flag flag, boolean expected)` o `Flag.isSet()`/`Flag.isClear()` como condiciones |
| 4 | `Flags.java` | dos booleanos y `matchesZero(boolean)` / `matchesCarry(boolean)` | argumento bandera; faltan S, H, P/V, N (y los bits 3 y 5); el `Flags.after` estático decide Z; quién calcula los flags (el `Z80`) no es quien sabe la aritmética (`Octet`) | un `Flags` con un `Flag` por bit, o el registro F como `Octet` con máscaras; la ALU devuelve un resultado con sus flags |
| 5 | `Z80.java` | un mensaje por opcode (`loadAImmediate`, `loadBImmediate`, `addBToA`, `addBToAWithFlags`, `subtractBFromA`, `decrementB`, `jumpAbsolute`, `jumpAbsoluteIf`, `storeAAbsolute`) | la semántica de cada instrucción vive en el CPU y la clase instrucción es un cascarón (E-172); el CPU crecerá con cada opcode: clase dios en formación | la instrucción hace su trabajo con los colaboradores que el CPU le da (registros, ALU, bus); el CPU solo hace fetch/decode/execute |
| 6 | `Z80.java` (`addBToA` vs `addBToAWithFlags`) | dos semánticas para `ADD A,B`; la usada (`addBToA`) no toca flags | bug real: después de `ADD A,B` un `JP Z` mira flags viejos; la buena no tiene emisores (E-173) | redefinir el cuerpo (§9.3) |
| 7 | `SubtractB.java`, `DecrementB.java`, `ConditionalJump.java`, condiciones | inalcanzables: `decode` no los conoce | el emulador no ejecuta `SUB B`, `DEC B` ni `JP cc,nn`; los tests no lo notan porque no los usan (E-174) | ídem |
| 8 | `Z80.java` (registros) | `a`, `b` como campos `Octet`; no hay C, D, E, H, L, F, pares BC/DE/HL, SP, IX, IY, I, R, registros alternativos | el registro no es un objeto, por eso aparece en los nombres (E-170) | `Register` (8 bits), `RegisterPair` (16 bits sobre dos `Register`), un `RegisterFile` |
| 9 | `Memory.java` | `List<Octet>` de 64 K rellenada perezosamente en cada acceso | `initialize()` corre en cada `read`/`write`; el tamaño (0x10000) está en el `while`; `Address.indexInto(cells.size())` devuelve el entero interno | memoria creada completa en la construcción, o un mapa ralo con `Octet.ZERO` por defecto; `Address` como índice que sabe leer de un banco (`address.readFrom(cells)`) |
| 10 | `Address.java` | `indexInto(int)` | acceso disfrazado al valor (módulo); `Address.next()` envuelve bien, pero falta `offset(Octet)` para saltos relativos (JR) | mensajes de dirección (`next`, `plus(desplazamiento)`), sin exponer el entero |
| 11 | `Octet.java` | aritmética repartida: `add` y `carriesWhenAdding` por separado, `subtract` y `borrowsWhenSubtracting` | el resultado y su acarreo se calculan dos veces y por separado; no hay half-carry ni overflow | `AluResult` (valor + flags) o `Octet.add` que devuelva el resultado con su acarreo |
| 12 | `Z80.java` (`fetch` público, `fetchAddress` privado) | las instrucciones leen sus operandos pidiéndoselos al CPU dentro de cada mensaje del CPU | la decodificación de operandos queda mezclada con la ejecución | el decodificador construye la instrucción con su operando (`Load(A, Immediate)` lee el inmediato al ejecutarse desde el bus, no desde un mensaje con nombre de registro) |
| 13 | todo el paquete | sin ciclos (T-states) | `step()` es una instrucción; no hay temporización, que en un Z80 es parte de la semántica (contención, interrupciones) | cada instrucción declara sus ciclos; un reloj que los acumula |
| 14 | `Halted.java`, `Z80.halt()` | `HALT` es un estado sin salida (no hay interrupciones) y el CPU arranca `Halted` hasta `reset()` | aceptable como mínimo; el estado está bien modelado con State | — |
| 15 | `Octet.java` | `throw new IllegalStateException("Unsupported opcode")` | el opcode desconocido es un caso del dominio (el Z80 real ejecuta todo opcode) | un decodificador por defecto (`Nop` o `IllegalOpcode` como objeto) |

## 7. Canal

- Los permisos niegan `Edit`/`Write` sobre `src/main/**` pero no `Bash`. `Direccion.java`, `Octeto.java` y
  `Memoria.java` fueron **aplicadas** por el protocolo (pasos 173-175) y no están en el árbol final, y la bitácora no
  tiene ningún `remove*` ni existe una operación para quitar clases. Fueron borradas fuera del canal (por la LLM vía
  `Bash`, o a mano por el usuario; la bitácora no permite distinguirlo). E-175.
- `src/test/java/.../Z80Test.java` se escribió directo (los tests están fuera del protocolo, como en las otras corridas).
  Usa JUnit 4 (`org.junit.Test`).
- No hay indicios de lecturas de fuentes del servidor ni del catálogo.

## 8. Análisis de las preguntas del usuario

### 8.1 No poder modificar el cuerpo de un método

**Qué falta.** No hay `redefineMessage`/`replaceMessageBody`. `defineMessage` responde `PRECONDITION_FAILED/
MESSAGE_EXISTS` con el mismo selector y aridad (`OPERACIONES.md`, `defineMessage`), y `removeMethod` solo quita
métodos sin emisores (en todo `src/`) y que no cumplen un rol. Para cambiar un cuerpo con emisores hay que recorrer la
cadena entera de emisores hasta arriba, y si en la cadena hay un método de rol (aquí: `Running.step` → `Z80.executeNext`
→ `Octet.executeAsOpcodeOn` → `Octet.decode`), es imposible.

**¿Es deliberado?** En parte, y no por una razón de OOP. El plan lo registra como un *hecho* del código, no como una
decisión: "No hay operación para reemplazar un cuerpo (`defineMessage` responde `MESSAGE_EXISTS`) ni para quitar un
campo o una clase" (`plans/oop-protocol-mcp-plan.md`, 9b.1). Ninguna decisión entre D-001 y D-155 lo justifica como
principio. Lo que sí es deliberado es el efecto lateral que se buscaba: que la LLM no pueda "arreglar" un rechazo
reescribiendo el cuerpo por otra vía, y que la deuda previa no se pueda tocar (D-051, D-074). Pero el costo no se
evaluó: **OOP no exige nada parecido**. Cambiar la implementación de un mensaje sin cambiar su contrato es lo más
OOP que hay (encapsulamiento); lo que OOP exigiría es que el cambio pase por las mismas reglas que una escritura
nueva. Es un **hueco** del catálogo de operaciones, no una restricción de diseño.

**Qué hizo la LLM.** Lo correcto dentro de lo posible: escribió las piezas nuevas (`SubtractB`, `DecrementB`,
`ConditionalJump`, las condiciones, `addBToAWithFlags`) y escaló con una propuesta exacta (agregar seis `case` a
`decode`, cambiar `AddAB` a `addBToAWithFlags`, quitar `addBToA`) y el pedido explícito de "una operación del
protocolo para reemplazar el cuerpo de un método conservando su firma". No intentó escribir por fuera.

**Consecuencias.**

- El dominio quedó **inconsistente y con un bug**: `ADD A,B` no actualiza flags; `SUB`, `DEC` y `JP cc` no se
  ejecutan nunca; hay un mensaje muerto (`addBToAWithFlags`) y siete clases inalcanzables (E-173, E-174).
- `validateSession` cerró `ok` con todo eso: no mira alcanzabilidad ni mensajes sin emisores.
- Empuja al diseño a **crecer por agregado** en lugar de por corrección: la única forma de cambiar algo es escribir
  otra cosa al lado (`addBToAWithFlags`). Es el mismo motivo por el que el `switch` es tan dañino: cada opcode nuevo
  necesita editar `decode`.
- Y es también **síntoma** de otro problema: si la decodificación fuera un registro de decodificadores (§9.1), agregar
  un opcode sería agregar un objeto (`defineConcept` + `addImplementor` + agregarlo al conjunto), sin tocar ningún
  cuerpo. Con un buen diseño, la necesidad de redefinir baja mucho; pero no desaparece (el bug de los flags de `ADD`
  requiere corregir un cuerpo en cualquier diseño).

### 8.2 La decodificación con `switch`

`TYPE_DISPATCH/DISCRIMINATOR_CHAIN` **sí lo detectó**: la señal aparece en el paso 211 y en las respuestas siguientes,
con evidencia `discriminator: value`, constantes `0x00 … 0x76`. Pero D-118 (texto de `DISCRIMINATOR_CHAIN` en
`DECISIONS.md`) baja a `human_review` "un entero contra literales: los casos base y los plurales tienen la misma
forma", y D-155 dejó esa baja como definitiva. Resultado: se aplicó y la sesión cerró `ok`. La señal llegó a la LLM y
la LLM la ignoró (es lo esperable de una señal: no bloquea).

Además, el `required` no sirve para este caso: pide un concepto por caso, que ya existe. Lo que falta es quien elige.

**Cómo distinguirlo del caso legítimo** (los plurales: `cantidad == 0`, `== 1`, resto):

- **Muchos casos** (umbral, por ejemplo ≥ 4 constantes distintas), o
- **cada rama construye o devuelve un objeto de un mismo rol** (`case k -> new X()` con `X` implementador de un rol del
  dominio): eso es una *fábrica por código*, y es inequívoco. Los plurales devuelven textos o números.
- **literales en hexadecimal o binario**, o un `switch` sobre el único campo `int` de un value object: refuerzo, no
  criterio.
- **la misma forma con máscaras** (`if ((op & 0xC7) == 0x04)`, `(op >> 3) & 7`): la "decodificación estructurada" del
  usuario escrita con `if`. Hoy `DISCRIMINATOR_CHAIN` no ve una prueba si la expresión es `op & MASK`; debería
  normalizar `(x & m) == k` como una prueba sobre el discriminador `x`.

Propuesta: subcódigo `TYPE_DISPATCH/CODE_FACTORY` en `error` cuando las ramas producen objetos de un rol, sea cual sea
el tipo del discriminador (entero, carácter, texto, máscara). `required`: "Que cada caso sea un objeto que sabe
reconocer su código: `defineRole Decoder` con `matches(Octet)` y `decode(...)`, un concepto por patrón, y un conjunto
de decodificadores al que se le pide el primero que reconozca el código".

**Forma OOP que pedir** (la del usuario, con la estructura x/y/z/p/q del Z80):

```java
interface OpcodePattern { boolean matches(Octet opcode); Instruction decode(Octet opcode, Operands operands); }
// 01 yyy zzz  -> LD r[y], r[z]       (salvo 0x76 = HALT, que va antes)
final class LoadRegisterPattern implements OpcodePattern { private final BitPattern pattern = new BitPattern("01yyyzzz"); ... }
// 10 yyy zzz  -> alu[y] A, r[z]
final class AluRegisterPattern implements OpcodePattern { ... decode: new AluOperation(alu.at(y), registers.at(z)) }
final class InstructionSet { private final List<OpcodePattern> patterns; Instruction decode(Octet op) { ... primer patrón que reconoce ... } }
```

`BitPattern` es un value object que reconoce un patrón con comodines y extrae campos (`y`, `z`, `p`, `q`) como
`Octet` o índices tipados (`RegisterIndex`), que a su vez se resuelven en objetos (`registers.at(z)`). La tabla de
registros y la de operaciones ALU son colecciones de objetos indexadas por el campo: el índice no se compara nunca, se
usa para elegir de una colección, que es legítimo. Con esto, el juego de 252 opcodes de la página principal cabe en
una decena de patrones.

### 8.3 Explosión de clases por combinación

`AddAB`, `SubtractB`, `DecrementB`, `LoadAImmediate`/`LoadBImmediate` codifican el operando en el nombre de la clase
y en el nombre del mensaje del CPU que invocan (`addBToA`, `subtractBFromA`, `decrementB`, `loadAImmediate`,
`loadBImmediate`). Las cuatro condiciones repiten el mismo cuerpo con otro flag y otra polaridad. Ninguna regla lo ve:
cada clase es pequeña, tiene un nombre de negocio y cumple un rol.

Regla propuesta, `PARAMETERIZABLE_CLONES` (heurística, señal primero, `error` cuando exista la salida):

- Dos o más **hermanas** (implementan el mismo rol o extienden la misma clase) cuyos cuerpos, normalizados (mismo AST
  salvo literales, nombres de selector enviados al mismo receptor, o el campo/colaborador usado), son iguales.
- Las diferencias se clasifican: **literal** (`matchesZero(true)` vs `(false)`), **selector paralelo** (`loadAImmediate`
  vs `loadBImmediate`: mismos selectores salvo un segmento que nombra un colaborador o un campo del receptor —`A`,
  `B`—), **colaborador** (usan otro campo del mismo tipo).
- Refuerzo por nombre: clases cuyo nombre es el mismo salvo un segmento (`LoadAImmediate`/`LoadBImmediate`,
  `IfZero`/`IfNotZero`), y en el receptor, mensajes cuyo nombre difiere en el nombre de un campo propio
  (`loadAImmediate` ↔ campo `a`). Esta segunda forma es independiente: un concepto con mensajes "por campo" es el
  mismo síntoma del lado del receptor (E-172).
- Umbral: ≥ 2 hermanas con diferencias en ≤ 2 posiciones. Riesgo de falso positivo: estrategias legítimas que solo
  difieren en una constante de negocio (`RecargoFinDeSemana`/`BonificacionJubilado` con un porcentaje distinto); por
  eso arranca como señal, y el `required` pide la clase parametrizada solo si "lo que cambia es un dato y no una
  regla".

Salida: refactoring `parameterizeClasses` (ver §9.2).

## 9. Propuestas para la siguiente versión

### 9.1 Reglas nuevas

1. **`TYPE_DISPATCH/CODE_FACTORY`** (`error`): `switch`/cadena cuyas ramas construyen o devuelven implementadores de
   un rol, sin importar el tipo del discriminador. Saca este caso de la baja a señal de D-118. Escenario: E-169.
2. **`TYPE_DISPATCH` con máscaras**: tratar `(x & m) == k`, `(x >> s) & m` comparado contra literales como pruebas
   sobre `x`. Escenario: variante de E-169.
3. **`PARAMETERIZABLE_CLONES`** (señal → `error`): §8.3. Escenarios: E-170, E-171.
4. **`PER_FIELD_MESSAGES`** (señal): un concepto con dos o más mensajes cuyos nombres difieren solo en el nombre de un
   campo propio y cuyos cuerpos son iguales salvo ese campo (`loadAImmediate`/`loadBImmediate`). Escenario: E-170/E-172.
5. **`HOLLOW_COMMAND`** (señal): implementador de rol sin estado cuyo único cuerpo es reenviar el parámetro a un
   mensaje propio del parámetro, sin argumentos (`executeOn(cpu) { cpu.addBToA(); }`), cuando hay varios hermanos así.
   Escenario: E-172.
6. **`validateSession` con alcanzabilidad**: señalar mensajes públicos sin emisores en el dominio ni en tests, y
   conceptos que nadie construye (E-173, E-174). No bloquea (puede ser API para el borde), pero lo hace visible.
7. **Guarda de canal**: comparar al abrir cada operación el conjunto de clases del dominio con el que dejó la bitácora;
   una clase que falta o un archivo que cambió fuera del protocolo es `OUT_OF_CHANNEL` (E-175). Y en la plantilla de
   `.claude/settings.json`, negar también `Bash(rm:*)` y `Bash(*src/main*)`.

### 9.2 Operaciones faltantes

1. **`redefineMessage(class, selector, params, body)`**: reemplaza el cuerpo de un mensaje existente conservando
   firma, visibilidad y rol. Con controles (§9.3).
2. **`parameterizeClasses(role, classes[], newName, parameters[])`**: une clones en una clase con colaboradores de
   construcción para lo que difiere (`IfZero`, `IfNotZero` → `FlagCondition(Flag, boolean)` o mejor
   `FlagCondition(FlagTest)`); reescribe cada `new IfZero()` del dominio a `new FlagCondition(Flag.ZERO, true)` y
   borra los clones. Determinista: los cuerpos tienen que ser iguales salvo las posiciones que pasan a parámetro.
3. **`extractParameter(class, selector, expression, name)`**: la operación atómica que permite lo anterior a mano:
   convierte un literal o un envío a un campo en un parámetro (del mensaje o del constructor).
4. **`extractClass`** real (hoy stub): para sacar `Registers`/`Alu` de `Z80`. `GOD_CLASS/WITHOUT_FOREIGN_DATA` espera
   esta operación desde D-073.
5. **`removeClass`**: para que limpiar (`Direccion`, `Octeto`, `Memoria`) no empuje a salir del canal (E-175).

### 9.3 ¿Permitir redefinir cuerpos? Sí, con estos controles

- **Las mismas reglas que una escritura nueva**, sobre el cuerpo nuevo, con la deuda previa tolerada solo si
  disminuye (un `redefineMessage` sobre `decode` que agrega un `case` no puede pasar: agrega despacho; uno que lo
  reemplaza por `instructionSet.decode(this)` sí).
- **Firma, visibilidad y rol intactos**: si cambia la firma, es otra operación (`changeSignature`).
- **Casos diferenciales**: el servidor ya tiene `CasosDiferencialesTest` para los refactorings. Para un `redefine`
  que se declara refactoring (`intent: refactor`), exigir equivalencia en los casos que el servidor pueda generar, o
  que los tests del proyecto sigan pasando. Para un `redefine` que se declara cambio de comportamiento
  (`intent: change`), exigir `reason` (como `escalate`) y que quede en la bitácora como cambio de semántica, visible
  en `validateSession`.
- **Límite de alcance**: un cuerpo nuevo no puede ser más largo que lo que permiten las métricas (ya existen), y
  `redefineMessage` sobre accesores sigue rechazado por `ACCESSOR`.
- **No para lo que hoy es deuda** (D-051): si el cuerpo actual tiene una violación en `error`, la única redefinición
  aceptada es la que la quita (igual que la tolerancia de deuda de D-118/D-145).
- Con eso, el escape que se quería evitar (reescribir para eludir un rechazo) no existe: el cuerpo nuevo pasa por las
  mismas reglas.

### 9.4 Decisiones a tomar con el usuario

- Si `redefineMessage` entra en la siguiente versión y con qué `intent`.
- Si `CODE_FACTORY` sube a `error` aunque el discriminador sea un entero (revisa D-118/D-155 para este subcaso).
- Si `PARAMETERIZABLE_CLONES` arranca como señal hasta que exista `parameterizeClasses`.

## 10. Conclusiones y próximos pasos

- Entradas nuevas en `wiki/EVASIONS.md`: E-169 a E-175 (REPRODUCIDA, siguiente versión).
- Escenarios nuevos: pendientes (uno por entrada en `escenarios/evasiones/`, grupo `leak-abierto`; legítimo vecino:
  `switch` de plurales y estrategias que difieren en un porcentaje de negocio).
- Decisiones: §9.4.

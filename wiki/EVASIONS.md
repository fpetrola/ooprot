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
| E-026 | Getter con paréntesis | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-027 | Getter con un parámetro ignorado | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-028 | Getter con variable intermedia | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-029 | Getter que envuelve el campo | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-030 | Setter fluido | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-031 | Setter con envoltorio, operador compuesto o dos parámetros | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-032 | Getter de un campo heredado | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-033 | Getter delegado | CANDIDATA (abierta) | sin regla; evade ATFD, WOC; se cierra en la Fase 4 |
| E-034 | Llamada a través de un rol (interfaz) (**prioritaria**) | CANDIDATA (abierta) | sin regla; evade ATFD, LAA, FDP; se cierra en la Fase 9 |
| E-035 | Datos empaquetados en un portador para leerlos afuera | CANDIDATA (abierta) | sin regla; evade ATFD; se cierra en la Fase 8 |
| E-036 | Reenvío estático | CANDIDATA (abierta) | sin regla; evade ATFD; se cierra en la Fase 8 |
| E-037 | Campos estáticos mutables | CANDIDATA (abierta) | sin regla; evade ATFD, LAA; se cierra en la Fase 8 |
| E-038 | Código en clases anónimas, locales o anidadas (**prioritaria**) | CANDIDATA (abierta) | sin regla; evade WMC, ATFD, LAA, TCC; se cierra en la Fase 3 |
| E-039 | Lógica en inicializadores de campo o bloques de inicialización (**prioritaria**) | CANDIDATA (abierta) | sin regla; evade WMC, ATFD; se cierra en la Fase 3 |
| E-040 | Partir la envidia en varios métodos (**prioritaria**) | CANDIDATA (abierta) | sin regla; evade ATFD por método; se cierra en la Fase 4 |
| E-041 | Relleno de LAA con lecturas propias | CANDIDATA (abierta) | sin regla; evade LAA; se cierra en la Fase 4 |
| E-042 | Inflar FDP | CANDIDATA (abierta) | sin regla; evade FDP; se cierra en la Fase 4 |
| E-043 | Herencia como blanqueo | CANDIDATA (abierta) | sin regla; evade ATFD, LAA; se cierra en la Fase 4 |
| E-044 | TCC cosmético | CANDIDATA (abierta) | sin regla; evade TCC; se cierra en la Fase 4 |
| E-045 | Accesores sin `public` fuera de WOC | CANDIDATA (abierta) | sin regla; evade WOC; se cierra en la Fase 4 |
| E-046 | WOC inflado con métodos triviales | CANDIDATA (abierta) | sin regla; evade WOC; se cierra en la Fase 4 |
| E-047 | WMC rebajado con operadores y combinadores | CANDIDATA (abierta) | sin regla; evade WMC; se cierra en la Fase 4 |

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

E-026 a E-047 son las evasiones de **métricas** encontradas en la revisión de la Fase 2: formas de escribir código que las métricas de D-036 no ven o miden de menos. No reutilizan los ids de §8.7, que nombran fugas de diseño por la regla que las bloquea; cada una indica con cuál de esas se relaciona. Estado "abierta" = `CANDIDATA` sin escenario todavía. Las **prioritarias** son E-034 (roles), E-040 (partir la envidia) y E-038/E-039 (código fuera de las operaciones medidas).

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

## E-026 — Getter con paréntesis

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 1 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public int total() { return (total); }`
- Métrica que evade: ATFD (el emisor que lo llama no lee un dato ajeno) y WOC (cuenta como funcional)
- Por qué pasa hoy: `Accessor` exige que el `return` sea exactamente `f` o `this.f`; un `EnclosedExpr` no es un campo. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (definición de accesor de `metrics` para `FEATURE_ENVY`/`DATA_CLASS`); `DISGUISED_ACCESSOR` en la 8.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-027 — Getter con un parámetro ignorado

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 2 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public Dinero total(boolean ignorado) { return total; }`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: Un getter tiene que ser sin parámetros; con uno se trata como posible setter y no asigna. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; `DISGUISED_ACCESSOR` en la 8.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-028 — Getter con variable intermedia

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 3 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public int total() { int r = total; return r; }`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: El cuerpo tiene que ser de una sola sentencia. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; 8.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-029 — Getter que envuelve el campo

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 4 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `return total + 0;`, `return "" + nombre;`, `return Objects.requireNonNull(total);`, `return Optional.of(total);`, `return items.get(0);`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: La expresión devuelta no es el campo; cualquier envoltorio trivial saca el método de la forma de accesor. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; `DISGUISED_ACCESSOR` (y E-017 para colecciones) en la 8.
- Relacionada con: E-004, E-017
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-030 — Setter fluido

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 5 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public Precio cambiar(int v) { this.a = v; return this; }`
- Métrica que evade: ATFD (escritura de un dato ajeno vía el setter) y WOC
- Por qué pasa hoy: Un setter tiene que ser `void` y de una sentencia. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; 8.
- Relacionada con: E-005
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-031 — Setter con envoltorio, operador compuesto o dos parámetros

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 6 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `this.a = (v);`, `f = Objects.requireNonNull(p);`, `saldo += monto;`, `void poner(int a, int b) { this.a = a; this.b = b; }`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: Solo `f = p` / `this.f = p` con un único parámetro es setter. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; 8.
- Relacionada con: E-005
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-032 — Getter de un campo heredado

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 7 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `class Hijo extends Padre { public int base() { return base; } }` con `base` declarado en `Padre`
- Métrica que evade: ATFD (quien llama a `hijo.base()` no lee un dato) y WOC de `Hijo`
- Por qué pasa hoy: `Accessor` exige que el campo sea de la clase que declara el método. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-033 — Getter delegado

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 8 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public Dinero total() { return detalle.total(); }`
- Métrica que evade: ATFD (el emisor ve una llamada, no un dato; el dato de `Detalle` queda oculto un nivel más abajo) y WOC
- Por qué pasa hoy: Los accesores no son transitivos: un método que devuelve el accesor de otro no es un accesor. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (ATFD transitivo por accesores delegados); `LAW_OF_DEMETER` en la 3.
- Relacionada con: E-014
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-034 — Llamada a través de un rol (interfaz)

- Estado: CANDIDATA (abierta) — **prioritaria**
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 9 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int cobrar(Medio m) { return m.saldo() - m.limite() + m.deuda(); }` con `Medio` interfaz y `Tarjeta implements Medio` con accesores: ATFD 0 con el tipo `Medio`, ATFD 3 con el tipo `Tarjeta`
- Métrica que evade: ATFD, LAA y FDP
- Por qué pasa hoy: Un método de interfaz no tiene cuerpo: no tiene forma de accesor. Basta tipar el parámetro con un rol para que la envidia desaparezca. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 9 (roles: resolver los implementadores aprobados del rol o tratar los métodos de rol que todos implementan como accesores).
- Relacionada con: E-021
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-035 — Datos empaquetados en un portador para leerlos afuera

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 10 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `Resumen resumir() { return new Resumen(a, b, c); }` y el emisor lee `resumen.a()`, `resumen.b()`. Los accesores implícitos del record ya cuentan desde la revisión de la Fase 2 (D-036); queda abierta la variante: el portador se arma con datos propios solo para entregarlos
- Métrica que evade: ATFD del emisor sobre la clase original (cuenta el record, no el dueño de los datos)
- Por qué pasa hoy: ATFD ve los componentes del portador, no de dónde salieron. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 8 (`DATA_BAG`/`DATA_CLASS` sobre portadores que solo se arman y desarman).
- Relacionada con: E-007
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-036 — Reenvío estático

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 11 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `static int deEstatico(Dato d) { return d.a; }` declarado en `Dato`, y el emisor llama `Dato.deEstatico(d)`
- Métrica que evade: ATFD del emisor (y el estático no es un accesor: tiene parámetro)
- Por qué pasa hoy: Los métodos estáticos no son accesores y el acceso directo queda dentro de la clase dueña. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 8 (`STATIC_UTILITY`); 4 si se decide contar estáticos que solo leen un dato de su parámetro.
- Relacionada con: E-011
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-037 — Campos estáticos mutables

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 12 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `static int contador;` leído y escrito desde otras clases (`Registro.contador++`)
- Métrica que evade: ATFD y LAA (los estáticos no son datos para ninguna métrica)
- Por qué pasa hoy: D-036 excluye todo campo estático, también los mutables (estado global). (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 8 (estado global / `STATIC_UTILITY`); 4 si se decide que un estático no `final` es dato.
- Relacionada con: E-011
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-038 — Código en clases anónimas, locales o anidadas

- Estado: CANDIDATA (abierta) — **prioritaria**
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 13 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `Comparator<Item> c = new Comparator<>() { public int compare(Item a, Item b) { return a.precio - b.precio; } };` dentro de un método de `Carrito`
- Métrica que evade: WMC, ATFD, LAA y TCC: ese código no se mide en ninguna clase
- Por qué pasa hoy: `OperationBody` excluye los cuerpos de clases anónimas, locales y anidadas; solo se mide el tipo principal. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 3 (el motor de reglas recorre todo el tipo; las métricas tienen que atribuir ese código a la clase que lo contiene o medir los tipos anidados).
- Relacionada con: E-013
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-039 — Lógica en inicializadores de campo o bloques de inicialización

- Estado: CANDIDATA (abierta) — **prioritaria**
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 14 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `private final Function<Pedido, Dinero> total = p -> p.items().stream()...;` o un bloque `{ ... }` de instancia
- Métrica que evade: WMC (la lambda y sus ramas no cuentan) y ATFD (los accesos no se ven)
- Por qué pasa hoy: D-036: los inicializadores de campos y los bloques de inicialización no son operaciones. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 3 (mismo arreglo que E-038).
- Relacionada con: E-016
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-040 — Partir la envidia en varios métodos

- Estado: CANDIDATA (abierta) — **prioritaria**
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 15 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int a() { return otro.x() + otro.y(); }` y `int b() { return otro.z() + a(); }`: cada método tiene ATFD ≤ 2
- Métrica que evade: ATFD por método (umbral `ATFD > 2` de `FEATURE_ENVY`)
- Por qué pasa hoy: ATFD por método no sigue las llamadas a métodos propios (TCC sí es transitivo). (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (`FEATURE_ENVY` con ATFD transitivo por llamadas propias, o sumado por cadena de llamadas).
- Relacionada con: E-013, E-015
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-041 — Relleno de LAA con lecturas propias

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 16 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int x = this.propio; int y = this.otroPropio;` sin usarlos, para subir LAA por encima de 1/3
- Métrica que evade: LAA (umbral `LAA < 1/3` de `FEATURE_ENVY`)
- Por qué pasa hoy: LAA cuenta lecturas distintas, no su uso. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (contar solo atributos que llegan a una expresión usada, o señalar variables muertas).
- Relacionada con: E-015
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-042 — Inflar FDP

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 17 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: Leer un dato de un tercer proveedor irrelevante para superar `FDP <= 2`
- Métrica que evade: FDP (condición `FDP <= 2` de `FEATURE_ENVY`)
- Por qué pasa hoy: FDP cuenta proveedores, no cuánto se usa de cada uno. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (ponderar por proveedor dominante: envidia hacia el que más datos aporta).
- Relacionada con: E-015
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-043 — Herencia como blanqueo

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 18 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `class Cajero extends Carrito` para que los datos de `Carrito` sean locales
- Métrica que evade: ATFD (pasa a 0) y LAA (pasa a 1)
- Por qué pasa hoy: Los datos de ancestros son locales por definición (D-036). (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (excluir ancestros sin relación es-un real, o señalar herencia de clases concretas con estado); 8.
- Relacionada con: —
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-044 — TCC cosmético

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 19 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: Cada método toca `this.contador++` (o un campo de log) para conectar todos los pares
- Métrica que evade: TCC (umbral `TCC < 1/3` de `GOD_CLASS`)
- Por qué pasa hoy: Cualquier atributo compartido conecta un par, aunque sea irrelevante. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (ignorar atributos usados solo en escrituras triviales, o pesar por atributos compartidos).
- Relacionada con: —
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-045 — Accesores sin `public` fuera de WOC

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 20 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int total() { return total; }` de paquete o `protected`
- Métrica que evade: WOC (no cuentan como miembros públicos) y `DATA_CLASS`
- Por qué pasa hoy: WOC solo mira miembros públicos; el dominio está en un paquete y los de paquete también son interfaz. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (`DATA_CLASS` con la interfaz efectiva: públicos más los de paquete usados desde otras clases).
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-046 — WOC inflado con métodos triviales

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 21 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: Agregar `public boolean esValido() { return true; }` o `public String descripcion() { return "Precio"; }` a una clase de datos
- Métrica que evade: WOC (umbral `WOC < 1/3` de `DATA_CLASS`)
- Por qué pasa hoy: Todo método público que no es accesor cuenta como funcional, aunque no use estado. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (funcional = usa estado propio o colaboradores; constantes y literales no cuentan).
- Relacionada con: E-023
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-047 — WMC rebajado con operadores y combinadores

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 22 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `a & b` / `a | b` en lugar de `&&` / `||`; `items.stream().filter(this::ok)` u `Optional.map(...).orElse(...)` en lugar de un `if`
- Métrica que evade: WMC (umbral `WMC >= 47` de `GOD_CLASS`)
- Por qué pasa hoy: La complejidad ciclomática cuenta `&&`, `||` y lambdas, no `&`, `|` ni referencias a métodos. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (contar `&`/`|` booleanos y las referencias a métodos en combinadores como decisiones).
- Relacionada con: E-013
- Escenario de regresión: pendiente (se escribe cuando se cierre).

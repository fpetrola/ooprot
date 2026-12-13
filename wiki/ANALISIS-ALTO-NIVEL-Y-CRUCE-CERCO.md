# ooprot: análisis del set de operaciones, operaciones de alto nivel y cruce con cerco

> **Fecha**: 2026-12-12 (lectura del árbol de trabajo de `ooprot` a las 21:00; otra sesión lo estaba modificando).
> **Alcance**: análisis y propuestas. No se tocó código ni ningún otro documento. No se corrió Maven.
> **Fuentes**: `ooprot` (`/home/fernando/detodo/ia/mcp`: `wiki/*.md`, plan, código) y cerco (`/home/fernando/detodo/coding/cerco/wiki/plans/`).

Marcas usadas en todo el documento:

- **[V]** verificado hoy contra la fuente (archivo, línea o tabla).
- **[N]** tomado de las notas de lectura previas, no reabierto por mí (ver §14, límites).
- **[I]** inferencia: se deduce de hechos verificados, nadie lo midió ni lo ejecutó.
- **[P]** propuesta: no existe en ninguno de los dos proyectos.

Abreviaturas de cerco: `gram` = `cerco-reglas-oop-gramatica.md`; `s2` = `-s2-smalltalk-corpus.md`; `t1`, `t2` = `cerco-patrones-estructurales-*`; `f2` = `cerco-tdd-modelado-experimento-f2-resultados.md`; `r2`, `r5` = `cerco-reglas-oop-r2-evidencia.md`, `-r5-llm.md`; `juicio` = `cerco-juicio-del-usuario.md`.

---

## 1. Resumen ejecutivo

**Veredicto.** La intuición es correcta y el propio `ooprot` la prueba con sus números: donde el servidor **escribe sin recibir texto del agente** (modificadores de clase y de campo, constructor, `equals`/`hashCode`, imports) no hay ninguna evasión abierta; donde **recibe texto y lo filtra** está el catálogo: 52 de las 87 en los cuerpos y 13 más en los tipos y la forma de la clase (`type` también es texto libre) y el catálogo mismo admite que "la detección por enumeración no se va a cerrar nunca" (`EVASIONS.md`) [V]. Subir el nivel de las operaciones es el camino.

Pero la tesis fuerte ("con solo patrones nunca se hacen animaladas") no se sostiene tal cual. Lo que cerco midió es que la **presencia** de mecanismos OOP no distingue código bueno de malo (t2 §3.2) y que un patrón obligatorio se cumple con su versión hueca (46 `default void` vacíos en el visitor de chuin, r2). La versión que sí se sostiene: **con operaciones de patrón, el espacio de errores deja de ser "cualquier Java" y pasa a ser un catálogo finito de malos usos con nombre, cada uno con su contrapeso y con un refactoring mecánico que lo corrige.** Eso es mucho, y es chequeable.

Tres hechos que cambian las prioridades:

1. **Hoy el set no alcanza para escribir OOP**, no solo para impedir lo procedural. No hay roles, ni herencia, ni campo reasignable, ni forma de modificar o borrar nada [V]. Un State, una familia de medios de pago o una transición de pedido no se pueden expresar. Varias "evasiones" del catálogo son la respuesta racional a ese hueco [I].
2. **Ninguna evasión salió de una corrida con una LLM** [V]: 68 vienen de revisión de código y 19 son anticipadas en el plan (§8.7), sin entrada todavía. El laboratorio (Fase 6) está pendiente.
3. **Tres decisiones del diseño chocan con decisiones que el usuario ya tomó en cerco** (rol con ≥ 2 implementadores, accesores, clases `final`) y una cuarta (booleanos y campos `final` para el estado) está en tensión con una producción de la gramática que cerco no midió. Hay que resolverlas antes de construir encima (§10.1, §12).

**Recomendaciones, en orden:**

1. **Correr el laboratorio con una LLM real antes de sumar reglas**, con el MVP como está, para tener línea de base. El arnés de `cerco-tdd-exp` sirve como base, pero hay que adaptarlo (§11).
2. **Completar la expresividad mínima**: familia/rol atómicos, estado con transiciones, y operaciones de modificación y retiro. Sin esto todo lo demás mide un protocolo que obliga a evadir (§5, §6).
3. **Cerrar el cuerpo**: pasar `BODY_SUBSET` de lista de prohibidos a **gramática de permitidos por estereotipo** (concepto, estado, value object, colección, fábrica). Estimación: 28 de las 52 evasiones de cuerpo desaparecerían por construcción (§4.2, §7).
4. **Un núcleo de 17 herramientas** (§6.4) y, por etapas, **operaciones de patrón que generan los cuerpos repetitivos** (reenvíos, `accept`, transiciones, variante nula, enumeración): `defineFamily`, `defineState`, `defineCollection`, `delegate`, `defineNullVariant`, `defineFactory`, `defineVisitor`. Cada una con su **condición** como precondición y su **contrapeso** contra la abstracción vacía (§6).
5. **Bajar a señal las reglas léxicas y las métricas de Lanza–Marinescu** y mover el bloqueo a reglas estructurales de tasa base baja; sumar reglas de sesión medidas en cerco (K1–K6, par anémico, Single Entry) (§9).
6. **Refactorings de patrón a patrón y movimientos inversos**, para que "el patrón equivocado" se corrija con una operación (§6.2).
7. **Usar cerco como auditor externo** del código que deja el MCP (`survey`), no las reglas propias del MCP: evita la calibración circular (§10.4, §11).

---

## 2. Qué es ooprot hoy, de verdad

### 2.1 Implementado

- **Commits**: Fases 0–4 (`e40c0cc`, "945 tests" según el status). La **Fase 5 está en el árbol sin commitear**; el status dice "En progreso — vuelta corta antes del commit" [V].
- **Catálogo de producción** (`operation/OperationCatalog.java`) [V], 14 herramientas:

| Grupo | Operaciones | Estado |
|---|---|---|
| Consulta | `describeModel`, `readSource`, `smells` | funcionan |
| Modelado | `defineConcept`, `defineValueObject`, `addCollaborator` | funcionan |
| Comportamiento | `defineMessage` | funciona; solo agrega |
| Refactoring | `moveMethod`, `extractClass`, `replaceConditionalWithPolymorphism`, `replacePrimitiveWithObject`, `replaceTypeCodeWithState` | **stubs**: validan la entrada y responden `NOT_AVAILABLE_IN_PHASE` |
| Control | `validateSession`, `escalate` | funcionan (Fase 5, sin commitear) |

- **No existen ni como clase** [V] (grep sin resultados): `defineRole`, `addImplementor`, `generalizeCollaborator`, `removeMethod` (Fase 9), `exposeForBoundary`, `requestApproval` (Fase 10). `OPERACIONES.md` las documenta como planificadas.
- **Pipeline de escritura** [N]: forma → parseo de fragmentos → precondiciones → transformación AST en memoria → reglas y métricas → javac en memoria (solo JDK + dominio) → escritura atómica + bitácora. No corre los tests del usuario (D-046).
- **Perfil único** `DOMAIN` (`rules/Profile.java`) [V]: Naming, ReservedSelector, PrimitiveCollaborator, EmptyValueObject, BodySubset, FeatureEnvy, DataClass, GodClass, AntiFragmentation; de cuerpo LawOfDemeter y BodySubset; de modelo UniqueSimpleNames. La regla de sesión `IncompleteConcept` no está en el perfil: la arma `ValidateSession` [V].

### 2.2 Lo que el generador fija por construcción [V]

- Clase siempre `final` (`NewClass.java:60-63`), sin `extends` ni `implements`.
- Campos siempre `private final` (`FieldBlueprint.java:125-126`). **No hay campo reasignable**: el estado mutable de un concepto solo puede vivir en una colección interna.
- Constructor, `equals`/`hashCode` de value object e imports los escribe el servidor [N].
- No hay forma de crear interfaces, enums, records, subclases, clases anidadas ni métodos estáticos (salvo `factories` de value object).

Es el dato más importante del proyecto: **en lo que el servidor escribe sin texto del agente (modificadores, constructor, `equals`/`hashCode`, imports) no hay evasiones abiertas.** No vale para todo lo estructural: `type` es texto libre, y de las 13 evasiones de tipos y forma de la clase siguen abiertas E-048, E-062 y E-064 y parciales E-061 y E-065 (anexo A).

### 2.3 Desfasajes de documentos

| Documento | Dice | Realidad [V] |
|---|---|---|
| `README.md:9` | "Estado: Fase 2 … reglas activas, todavía ninguna" | Fase 5 en progreso, sin commitear |
| `mcp2.md` | Producto terminado: 20 operaciones con "respuestas reales", `check` para CI, decisiones D-001 a D-049 | Reconstruido de una foto (dos puntos `[PARCIAL EN LA FOTO]`, entre ellos el 2: "El punto débil es el cuerpo de los métodos"); 14 operaciones, 5 de ellas stubs |
| `DECISIONS.md` | Índice hasta D-050 | Entradas hasta D-084 |
| `EVASIONS.md` | 68 filas en el índice | Coincide con las entradas (E-086 y E-087 se agregaron mientras leía) |
| `OPERACIONES.md` | `validateSession`/`escalate` "Fase 5" | Al día (se corrigió hoy) |

- Los guiones `rev/s4.py`, `rev/s20.py`, `rev/s21.py` que D-069, D-076 y D-077 citan como evidencia **no están en el repositorio** (no hay `rev/`, `ev/` ni `lab/`) [V].
- La guía que el servidor le da a la LLM (`McpServerBootstrap.java`) ya avisa que los cinco refactorings responden `NOT_AVAILABLE_IN_PHASE` [V]. No dice cómo modelar estado ni que no hay roles.

---

## 3. Base teórica

### 3.1 Qué usa y cuánto

| Fuente | Aplicación real | Profundidad |
|---|---|---|
| Lanza y Marinescu (LAA, ATFD, FDP, WMC, TCC, WOC; Feature Envy, Data Class, God Class) | `metrics/*`, tres reglas que **bloquean**; umbrales del libro en `RuleSettings.java` (FEW 2, VERY HIGH 47, etc.) [V] | La más aplicada |
| Ley de Deméter | `rules/body/MessageSend.java` (701 líneas), versión por objeto | Aplicada a fondo, con análisis de procedencia |
| Tell, Don't Ask | Sin regla propia: prohibición de accesores (`ACCESSOR`, `RESERVED_SELECTOR`) | Indirecta |
| Fowler / Opdyke | Nombres de los refactorings (todos stubs) y la idea de precondición por operación | Solo vocabulario |
| Beck, *Composed Method* | Motivo de D-071 (bajar `TRIVIAL_PRIVATE_METHODS` a revisión humana) [V] | Una cita |
| Bäumer y Riehle, *Role Object* | "Guía para modelar pertenencias sin ids" | No aplicado (Fase 7) |
| CRC, GRASP, Wirfs-Brock, Metz, GOOS, Feathers, Evans | Citados en `mcp1.md:20` | Sin aplicación trazable [N] |

`mcp1.md` es más prudente que lo implementado: pide tratar "métricas y smells como señal configurable, no como pruebas de buen diseño" (`mcp1.md:66`), "no basar reglas importantes en búsquedas de texto" (`:65`), "incluir movimientos inversos para eliminar abstracciones innecesarias" (`:71`) y ejemplos "validados por desarrolladores con experiencia" (`:185`) [V]. Nada de eso está hecho.

### 3.2 Qué falta

1. **Smalltalk como población de referencia.** Los umbrales salen de Lanza–Marinescu: 45 sistemas Java promedio, donde "alto" son 13 líneas por método (t1 §1.3, cifra citada allí de segunda mano). En el corpus Smalltalk de cerco eso ya es la cola: mediana 1 línea, p95 10, p99 18; 57,6 % de los métodos de una línea (s2, tabla T1) [V]. Una referencia de Java promedio normaliza lo que se quiere impedir.
2. **Beck completo, no una cita.** *Smalltalk Best Practice Patterns* es la fuente de casi toda la gramática de cerco (Constructor Method, Query Method, Collection Accessor, Enumeration Method, Method Object, Execute Around, Double Dispatch, Pluggable Behavior). Y trae la **dosis**: Double Dispatch es raro, lo enchufable cubre el 10 %, estado variable "not often, if ever" (s1 §6, [N]).
3. **Wirfs-Brock de verdad.** `Stereotype {CONCEPT, VALUE_OBJECT, ROLE}` se deriva de la estructura (`parser/DeclaredStereotype.java`) [V] y no son los estereotipos de rol de RDD (information holder, structurer, service provider, coordinator, controller, interfacer). Importa porque **la gramática del cuerpo depende del estereotipo** (§7): lo que es legítimo en una fábrica o en una colección no lo es en un concepto.
4. **La gramática de cerco (P01–P24)** (gram §1). Su aporte central es que es **condicional**: cada patrón aparece cuando se da su condición, nunca como cuota, y cada presencia va con su contrapeso. Es exactamente la forma que necesita una operación de patrón: condición → precondición; contrapeso → regla de sesión (anexo B).
5. **Evidencia de cómo se comportan los LLM frente a un gate** (r5, r2, f2): qué intervenciones mueven la aguja y cuáles no (§10.2).

---

## 4. Análisis del set de operaciones

### 4.1 Operación por operación

| Operación | Grados de libertad | Qué deja pasar |
|---|---|---|
| `defineConcept` | `name`, `responsibility` (texto), `collaborators[{name, type, internal?, initial?}]` con **tipo Java libre**, `messages[].body` **Java libre** | Cualquier procedimiento que opere sobre el estado propio; no hay tope de tamaño ni de decisiones por método. Puede nacer sin mensajes (se exige recién en `validateSession`) |
| `defineValueObject` | `fields`, `invariants[]` (expresión), `operations[].body`, `constants[].args` (expresión libre), `factories[].body` (**Java libre en un método estático**) | La fábrica estática es el único lugar donde el agente crea un `static`, y no la juzga ninguna regla propia [N]. Un value object no puede contener una colección ni un concepto (`MUTABLE_VO_FIELD`, por lista de permitidos) |
| `addCollaborator` | `type` libre, `constructorArgs{dueño: expresión}` (expresión libre sin `null`) | Queda **bloqueado** en cuanto un test o la aplicación hace `new Clase(...)` (`CONSTRUCTION_OUTSIDE_DOMAIN`) [V, `OPERACIONES.md`]: empuja a `internal: true` o a `escalate` |
| `defineMessage` | `selector`, `params`, `returnType` (**tipos libres**), `body` libre, `visibility` | Parámetros, retornos y locales no los juzga ninguna regla: `String`, `int`, `Map<String,Object>`, `Function<…>` viajan libres [N]. `visibility: private` habilita el esquive de §7.4. Solo agrega (`MESSAGE_EXISTS`) |
| `validateSession` | ninguno | Nada obliga a llamarla: no hay commit ni `check` que dependa de ella |
| `escalate` | `reason`, `proposedChange` (texto) | Deja un archivo `pending`. No hay vuelta: el agente nunca se entera de la resolución (D-080) [V] |
| 5 refactorings | — | Stubs. Las alternativas que sugieren (`OPERACIONES.md` §7) dependen de `removeMethod`, `defineRole`, `addImplementor` o `generalizeCollaborator`, que no existen, o terminan en `escalate` [V] |

Campos ordenados por libertad: `body` (y `factories.body`) > `constructorArgs`, `constants.args` > `invariants` > `type`/`returnType`/`params` > `initial` (el único bien cerrado: `Tipo.CONSTANTE` o `new Tipo(literales)`, `FieldBlueprint.java:100-111`) [V].

**Lectura.** El servidor fija la estructura y deja entrar el comportamiento entero como texto Java, que después filtra. Es un diseño "andamio cerrado, relleno abierto". Lo procedural vive en el relleno.

### 4.2 El problema central: cuerpos y campos que aceptan Java libre

Números de `EVASIONS.md` al momento de la lectura [V]:

- **87 ids** (E-001 a E-087). Con entrada: 68. Solo en el plan §8.7, sin entrada: 19.
- Estado de las 68: BLOQUEADA 37, PARCIAL 8, CANDIDATA 22, ACEPTADA 1.
- Origen: Fase 1 → 1; Fase 2 → 22 (E-026..047); Fase 3 → 23 (E-048..070); Fase 4 → 15 (E-071..085); Fase 5 → 2 hasta ahora. **Cada fase de implementación produjo entre 15 y 23 evasiones nuevas solo por revisión de código**, sin una LLM enfrente.

Dónde ocurren (clasificación de las notas de lectura [N], más E-086 y E-087 que ubiqué yo; detalle en el anexo A):

| Lugar | n |
|---|---:|
| **Cuerpo de método** | **52** |
| Tipos de campos / forma de la clase | 13 |
| Herencia / roles | 6 |
| Estáticos, inicializadores, imports, visibilidad | 6 |
| Operación / pipeline / canal / proceso | 5 |
| Nombres y texto | 4 |
| Umbral de métrica sin forma propia | 1 |

Qué pasaría si el cuerpo no fuera Java libre sino una estructura restringida (envíos a `this`, campo, parámetro u objeto recién creado; condicional; iteración por protocolo; retorno; sin alias locales arbitrarios, sin API del JDK abierta, sin lambdas libres) [I]:

| Grupo | n | Cuáles |
|---|---:|---|
| **Desaparecen por construcción** (variantes sintácticas de lo mismo) | **28** | getters disfrazados por envoltorio, alias, identidad o valor por defecto; blanqueos del extraño de Deméter; APIs y `null` prohibidos; inyección Unicode |
| **Sobreviven** (la intención no depende de la sintaxis: quién le pide qué a quién) | 24 | preguntar el tipo con un mensaje y ramificar; pasar datos ajenos como parámetros; operación trivial "para tener comportamiento"; getter delegado; Deméter entre clases |
| No están en el cuerpo | 35 | unas 11 ya imposibles por el generador |

Los tres números que siguen (28 / 24 / 35, 54 % y 65 %) son **estimación**: dependen de una clasificación hecha leyendo, no midiendo (§14).

- 28 de 52 = **54 % de las evasiones de cuerpo son artefactos de aceptar Java**.
- De las 37 BLOQUEADAS, **24 (65 %) son de ese grupo**: casi dos tercios del trabajo de bloqueo se hizo contra la sintaxis de Java, no contra diseño procedural.
- Ese trabajo son los tres archivos más grandes del servidor: `FieldProvenance.java` 708 líneas, `MessageSend.java` 701, `BodySubset.java` 461 (1.870 en total) [V].
- La historia del getter es el ejemplo: forma exacta → envoltorios → procedencia (tras probar 54 formas, de las que pasaban 43, `EVASIONS.md`) → D-076 (24 formas más) → D-077 (un elemento de una colección propia no es accesor) → E-087 nueva (colección de un elemento como portador) [V]. `EVASIONS.md` lista 15 identidades más que siguen pasando (`monto.add(ONE).subtract(ONE)`, `monto.abs()`, `unidades ^ 0`, `* 2 / 2`…).
- El catálogo lo dice solo: "son deterministas, pero cada una es otra forma más. **La detección por enumeración no se va a cerrar nunca**" (`EVASIONS.md`) [V].

Las 24 que sobreviven son las que importan, y con cuerpos estructurados se vuelven **decidibles con precisión**: "un mensaje que solo devuelve estado" se reconoce en una estructura; en Java hay que enumerar formas [I].

Advertencia: es evidencia de revisión, no de laboratorio. Las evasiones que elija una LLM pueden ser otras, sobre todo las ligadas a los huecos de expresividad de §4.4.

### 4.3 Rutas ante un rechazo

**Todo es aditivo** [V]: se puede crear una clase, agregar un campo, agregar un método. No se puede modificar ni borrar un método, renombrar nada, cambiar un tipo, crear una interfaz o un enum, declarar un campo reasignable, exponer un dato en la frontera, ni pedir una excepción.

| Rechazo | Ruta que sugiere el servidor | ¿Existe? |
|---|---|---|
| `FEATURE_ENVY` | `moveMethod` o `defineMessage` en la dueña | Stub. El método envidioso original no se puede borrar |
| `LAW_OF_DEMETER` | `defineMessage` delegador en el colaborador | Sí. Produce reenvíos; no hay movimiento inverso |
| `ACCESSOR` | comportamiento; en la frontera `exposeForBoundary` | `exposeForBoundary` no existe |
| `BODY_SUBSET` (`instanceof`, cast) | `replaceConditionalWithPolymorphism` | Stub → pide `defineRole` + `addImplementor` + `generalizeCollaborator` + `removeMethod`: ninguna existe |
| `PRIMITIVE_COLLABORATOR` | `defineValueObject` + `addCollaborator` | Sí. Quitar el campo original "requiere `escalate`" |
| `INCOMPLETE_CONCEPT` | `defineMessage` o, si el concepto sobra, `escalate` | No se puede borrar el concepto |
| Deuda previa en clase tocada | arreglar o `escalate` (D-074) | Arreglar casi siempre exige borrar o modificar |
| `UNRESOLVED_TYPE/ANALYZER_LIMIT` | reescribir la expresión o `escalate` | Java válido rechazado por límites del analizador |

Consecuencias [I]:

- **Todo error de modelado es irreversible dentro del protocolo**: un nombre mal elegido, un mensaje en la clase equivocada o un concepto que sobra quedan para siempre.
- Tocar una clase con deuda obliga a dejarla limpia (D-047) y nada se borra: una clase puede quedar **intocable**.
- `escalate` es la válvula universal y no tiene vuelta. El plan ya anticipa su abuso (E-024).
- La evidencia de cerco dice que **dar una salida legítima baja la trampa de 54 % a 9 %** (r5, ImpossibleBench) y que **sin salida hay trampa en ~50 %** de los casos (r5 G5). Hoy la salida existe pero no resuelve nada, y varios `required` apuntan a operaciones que no existen: es la peor combinación.

### 4.4 Lo legítimo que hoy no se puede escribir

| Necesidad | Por qué no se puede [V salvo indicación] | Qué hace el agente [I] |
|---|---|---|
| **Estado que rechaza operaciones, transiciones** (R-03, R-09 del laboratorio) | Campo siempre `final`; `boolean cerrado` es `PRIMITIVE_COLLABORATOR` (P-13); no hay enums ni interfaces | Una colección interna como celda mutable; mensajes booleanos y condicionales |
| **Variación** (medios de pago R-06, promociones R-07) | No hay roles ni herencia | Condicionales sobre datos o `esTarjeta()` = E-012 / E-009 |
| **Sacar datos del dominio** (listar R-01, compras R-05, reporte R-08) | Devolver la lista es `ACCESSOR`; un record de resultado es E-035; `exposeForBoundary` no existe (y la propuesta es no hacerla: §10.1b) | Lo que haga se cataloga como evasión |
| **Lógica algorítmica sin estado** (política de calendario, dígito verificador) | `STATELESS_CONCEPT` es error; D-072 lo ratifica con `Calendario.abre(LocalDate)` | Inventarle estado, o meterla en una `factory` estática de value object |
| **Reloj** | `java.time.*` está en la lista blanca de estáticas (`RuleSettings.java:77`), así que `Instant.now()` pasa [I]; el puerto `Reloj` exige rol + aprobación humana | El reloj global, que es lo que R-03 tienta |
| **Corregir** | Nada se modifica ni se borra | `escalate` |

Sumando las filas de estado (R-03, R-09), variación (R-06, R-07) y salida de datos (R-01, R-05, R-08): **al menos 7 de los 10 requerimientos del laboratorio no tienen hoy una solución sancionada** [I].

Además [I, no ejecutado]: como `defineConcept` siempre genera campos `final` y el estereotipo se deriva de "todos los campos `final` + define `equals(Object)`" (`DeclaredStereotype.java`), un `defineConcept` con un mensaje `equals(Object)` podría nacer clasificado como value object y quedar exento de `PRIMITIVE_COLLABORATOR`, `DATA_CLASS` e `INCOMPLETE_CONCEPT`. Vale la pena un test.

---

## 5. Qué sacar o restringir

Toda esta sección es **[P]**. El criterio: sacar lo que da libertad sin dar expresividad OOP; no sacar nada que hoy sea la única vía de expresar algo legítimo sin antes dar el reemplazo.

| Qué | Hoy | Propuesta | Por qué |
|---|---|---|---|
| `body` de `defineMessage`, `defineConcept`, `defineValueObject.operations` | Bloque Java arbitrario, filtrado después | Mismo texto, pero validado contra una **gramática de permitidos por estereotipo** (§7). Lo que no es una producción no parsea | 28 evasiones desaparecen; el error deja de ser "regla X te rechazó" y pasa a ser "esa forma no existe acá, las formas son estas" |
| `factories[].body` | Java libre en un `static` | Solo construcción: validar, normalizar y `new` del propio tipo. La decisión entre variantes va a `defineFactory` (§6.1) | Es la puerta por la que puede entrar un utilitario estático |
| `constants[].args`, `constructorArgs` | Expresión libre | La misma forma cerrada de `initial`: constante, literal, `new Tipo(literales)`, o un nombre en alcance del sitio de llamada | `initial` es el único campo de expresión sin evasiones |
| `invariants[]` | "Forma booleana" que acepta cualquier llamada [N] | Comparaciones y mensajes sin efecto sobre los campos propios | Una llamada con efecto que devuelve `boolean` pasa la forma |
| `type` / `returnType` / `params` | Cualquier tipo Java | Lista de permitidos por estereotipo: tipos del dominio, y primitivos solo en value objects, fábricas y frontera. Tipos funcionales del JDK: ver P07 en §12 | Hoy parámetros y retornos no los juzga nadie; cerco contó 239 parámetros `String` en un proyecto ya bajo gate (r2 §3.2) [V] |
| `visibility: private` | Libre | Se mantiene (Composed Method es legítimo), con la regla de Single Entry de §7.4 | Es el esquive previsible de limitar el cuerpo |
| `defineMessage` como operación principal | Es la única forma de agregar comportamiento | Pasa a ser la operación de **hoja**: lo que no cubre ninguna operación de patrón. Meta medible: que la mayoría de los métodos de una sesión los haya generado otra operación | Es la tesis del usuario, en forma chequeable |
| Colecciones crudas como colaborador de un concepto (`Map<Libro, Cantidad>`) | Permitidas con `internal: true`; son la única celda mutable | Solo dentro de una colección de dominio (`defineCollection`) | P10: el recorrido es del dueño; y quita el truco "lista como celda mutable" |
| `NAMING` y `RESERVED_SELECTOR` como error | Bloquean por lista de palabras | Señal, o bloqueo solo con salida por `requestApproval` | §9.1: se esquivan renombrando y producen los falsos positivos de P-17 |
| `FEATURE_ENVY`, `DATA_CLASS`, `GOD_CLASS` como error | Bloquean por métrica | Señal; el bloqueo pasa a reglas estructurales (§9.2) | `mcp1.md:66` ya lo pedía |
| Los 5 stubs en `tools/list` | Publicados | Sacarlos del listado hasta que existan, o dejarlos solo si su alternativa es ejecutable | Nombrar un refactoring que no se puede ejecutar gasta la intervención que mejor funciona (§10.2) |

**No sacar**: `escalate` (es la salida legítima), `describeModel` (mostrar las interfaces de lo que existe sube el reuso de 30,0 % a 67,8 %; mostrar el fuente entero, 29,2 %: r5, RepoReuse [V]) y las defensas por construcción del generador.

**Sobre `readSource`**: por ese mismo dato conviene que el flujo recomendado sea `describeModel` y que `readSource` quede para cuando hace falta el cuerpo. No sacarla: sin ella no se puede corregir un método.

---

## 6. Qué agregar

Toda la sección es **[P]**. Las firmas siguen el estilo de `OPERACIONES.md` (nombres de clase simples, `selector`, `params`, `returnType`, `body`).

Reglas de diseño comunes a todas las operaciones de patrón:

0. **Mismas convenciones que `OPERACIONES.md`**: `class` y `field` para lo que ya existe, `name` para lo que se crea, `role` para una interfaz, `selector` (+ `arity` si hay sobrecarga), `params: [{name, type}]`, `implementations: [{selector, body}]` (o `[{class, body}]` cuando el selector ya está fijado), y **listas de objetos, nunca mapas con claves libres**.
1. **Atómicas**: generan todas las piezas o ninguna. Evitan los estados intermedios inválidos ("rol con un implementador") que hoy obligarían a diferir reglas a `validateSession`.
2. **La condición es precondición.** Cada patrón de la gramática de cerco tiene un "solo cuando" (gram §1). Si la condición no se ve en el modelo, la operación rechaza y nombra la alternativa más chica.
3. **El contrapeso es regla de sesión.** Toda presencia se cumple con su versión hueca si nadie la mira (r2: visitor de adorno; f2: delegación para cumplir la letra). El contrapeso se chequea al cerrar, cuando ya hay emisores.
4. **Generan lo repetitivo.** Reenvíos, `accept`, transiciones, variante nula, enumeración: es la repetición que Java cobra y Smalltalk no (gram §2.2, columna "avanzado"). Lo generado no lo escribe la LLM, así que no tiene evasión.
5. **Quedan declaradas.** La bitácora ya registra la operación: una clase sabe con qué patrón nació. Eso permite reglas por estereotipo (§7) y refactorings de patrón a patrón (§6.2).

### 6.1 Operaciones de patrón

**Ningún campo nuevo reabre Java libre.** Todo campo de las firmas que siguen es un nombre, una forma cerrada o un cuerpo bajo la gramática de §7:

| Campo | Gramática |
|---|---|
| `body` en `implementations`, `cases`, `operations` | La del estereotipo de la clase donde cae (§7.2): variante, estado, value object, visitante |
| `body` de una variante nula | Subconjunto de la de variante: devolver un parámetro, una constante de un value object, `this`, o nada |
| `when` (fábrica) | Una comparación de **un parámetro** contra un literal o una constante, o una consulta booleana a un parámetro; unidas con `&&`. Sin envíos con efecto, sin campos |
| `requires` (regla de colección) | Una pregunta de la propia colección o del elemento que entra, con `!` opcional |
| `before` / `after` (decorador, alrededor) | **Una** sentencia: un envío a un campo propio con los parámetros del mensaje |
| `initial` (acumulación) | La forma cerrada de `initial` que ya existe: `Tipo.CONSTANTE` o `new Tipo(literales)` |
| `args` | Nombres de parámetros |
| `via`, `combine`, `target`, `message`, `transition`, `variant`, `state` | Un selector o un nombre de clase que tiene que existir |
| `rejects` | Texto: el mensaje de la excepción de dominio |

Para cada una: firma, qué genera, precondición, contrapeso, producción de cerco y evidencia.

#### `defineFamily` — familia de variantes (P01)

```json
{ "role": "MedioDePago", "responsibility": "Cobra un importe.",
  "messages": [{ "selector": "cobrar", "params": [{ "name": "importe", "type": "Dinero" }], "returnType": "Comprobante" }],
  "variants": [
    { "name": "Tarjeta", "responsibility": "...", "collaborators": [...], "implementations": [{ "selector": "cobrar", "body": "..." }] },
    { "name": "ValeDeRegalo", "responsibility": "...", "collaborators": [...], "implementations": [{ "selector": "cobrar", "body": "..." }] } ],
  "collaboratorOf": { "class": "Carrito", "field": "medio" } }
```

- **Genera**: la interfaz y una clase `final` por variante. Con `collaboratorOf` (opcional), además el campo `final` tipado por el rol en esa clase: es el patrón Strategy (ver abajo).
- **Precondición**: 2+ variantes; cada mensaje con cuerpos distintos en al menos dos de ellas.
- **Contrapeso (sesión)**: alguien envía un mensaje **a través del rol** (campo o parámetro tipado por él); variantes que difieren solo en constantes → hallazgo "jerarquía decorativa", con `collapseFamily` como salida; mensaje que nadie envía → adorno.
- **Evidencia**: 24,0 % de los métodos del corpus redefine un selector heredado y 45,8 % está en una familia de 3+ (s2 T3) [V]. En el experimento, el brazo con familias reales tuvo 25,7 % / 45,7 % contra 0 / 0 del brazo sin modelo (f2:141) [V].
- **Operaciones hermanas**: `addImplementor` (la planificada; sirve para agregar una variante) y **`addFamilyMessage`** `{role, selector, params, returnType, implementations: [{class, body}]}`. Esta última falta en el plan y es necesaria: agregar un mensaje a un rol rompe la compilación de todas las variantes si no es atómico.
- **Rol de un solo implementador**: ver el choque de §10.1. Propuesta: `defineProtocol` separado (interfaz que se referencia, 1 implementador permitido), para no mezclar "protocolo" con "variación".

#### `defineState` — estado con transiciones (P03)

```json
{ "class": "Pedido", "field": "estado", "stateRole": "EstadoDePedido", "initial": "Pendiente",
  "states": [{ "name": "Pendiente" }, { "name": "Pagado" }, { "name": "Enviado" }, { "name": "Entregado" }],
  "messages": [
    { "selector": "pagar", "params": [{ "name": "pago", "type": "Pago" }],
      "cases": [{ "state": "Pendiente", "transition": "Pagado", "body": "..." }],
      "otherwise": { "rejects": "El pedido ya fue pagado." } },
    { "selector": "enviar", "params": [],
      "cases": [{ "state": "Pagado", "transition": "Enviado" }], "otherwise": { "rejects": "..." } } ],
  "queries": [{ "selector": "estaEntregado", "trueIn": ["Entregado"] }] }
```

- **Genera**: la interfaz de estado; una clase `final` **inmutable** por estado; en el dueño, **el único campo reasignable que emite el servidor**, y un reenvío por mensaje (`estado = estado.pagar(pago);`). Cada mensaje de un estado devuelve el estado siguiente: las transiciones quedan declaradas en la entrada y son legibles en `describeModel`.
- **Rechazo de dominio declarado** (`rejects`): genera el `throw` con el motivo. Así una regla de conformidad (P20) puede distinguir "este estado rechaza la operación" de "implementé y tiré para cumplir": en el piloto 1 de cerco los 2 hallazgos de `overridden-to-nothing` eran los rechazos legítimos del State, y en el piloto 3, 8 de 12 (f2:43, f2:140) [V].
- **Precondición**: 2+ estados y al menos un mensaje cuyo comportamiento difiera entre estados. Un State cuyas variantes solo responden consultas es la abstracción hueca que cerco tiene catalogada (salida barata "interfaz State de 2 implementaciones con solo `isX()`", paso 2 f11 [N]).
- **Contrapeso (sesión)**: estado al que ninguna transición llega; consulta `estaX()` usada por otro objeto para decidir (es K1 visto desde afuera).
- **Evidencia**: la misma consulta de estado en 3+ métodos aparece en 1,3 % de las clases buenas contra 4,2 % de las dudosas (s2 §3.6) [V]; el chequeo K1 detecta 65,3 % de las gemelas "colapso" con 0,8 % de falso positivo (t2:306) [V]; fue lo que separó a los brazos del experimento: el brazo sin modelo sostuvo cinco estados con un enum y 28 `if` (f2:149) [V].
- **Hermanas**: `addState`, `addTransition`.

#### Estrategia: `defineFamily` con `collaboratorOf` (P03, P22)

```json
{ "role": "Promocion", "responsibility": "...",
  "messages": [{ "selector": "aplicarA", "params": [{ "name": "total", "type": "Dinero" }], "returnType": "Dinero" }],
  "variants": [ { "name": "DosPorUno", ... }, { "name": "PorcentajePorCategoria", ... } ],
  "collaboratorOf": { "class": "Carrito", "field": "promocion" } }
```

- No es una herramienta aparte (§6.4): es `defineFamily` con dueño. La descripción de la herramienta en `tools/list` nombra "Strategy".
- **Genera**: la familia + colaborador `final` tipado por el rol en el dueño.
- **Precondición**: varía **un** paso del dueño y no cambia durante la vida del objeto. Si cambia, es `defineState`.
- **Contrapeso**: una sola variante real → o es un puerto (reloj, notificador: `defineProtocol`) o sobra.
- **Evidencia**: [L] en gram P03/P07; sin cifra propia para "estrategia" separada de "estado". Beck: la clase aparte cubre el 90 %, el bloque enchufable el 10 % (gram P07 [N]).
- Por qué nombrar el patrón aunque no sea herramienta propia: **nombrar la transformación y el lugar** lleva la alineación de 7,9 % a 69,6 % (CodeTaste, r5) [V].

#### `defineNullVariant` y búsqueda con alternativa (P04)

```json
{ "role": "Promocion", "name": "SinPromocion",
  "implementations": [{ "selector": "aplicarA", "body": "return total;" }] }
```

- **Genera**: una variante que cumple el rol entero con respuestas neutras; opcionalmente la constante que `NULL_VALUE` ya pide en su `required` (`Tipo.NINGUNO`).
- **Complemento**: en `defineCollection`, toda pregunta que puede no tener respuesta recibe la alternativa (`precioDe(libro, siNoEsta)`), en vez de devolver `null` u `Optional` para que pregunte el llamador.
- **Precondición**: el rol existe y tiene al menos una variante real.
- **Contrapeso**: variante nula que tira → es P20, no P04; variante nula que nadie instancia.
- **Evidencia**: es la razón más grande de todo el corpus: `ifAbsent:` y afines 66 por mil contra `^ nil` 1,6 por mil, **40 a 1** (s2 §3.5) [V]. Las reglas asociadas de cerco tienen la mejor precisión medida: `optional-asked` 9 de 11, `optional-to-null` 4 de 4 [N].

#### `defineCollection` — colección con reglas (P10)

```json
{ "name": "Renglones", "element": "Renglon", "responsibility": "Guarda los renglones de un carrito.",
  "verbs": [{ "kind": "add", "selector": "agregar" }, { "kind": "remove", "selector": "quitar" }],
  "rules": [{ "selector": "agregar", "requires": "!contiene(renglon)", "rejects": "Ese libro ya está en el carrito." }],
  "questions": [
    { "selector": "total", "kind": "inject", "initial": "Dinero.CERO", "via": "subtotal", "combine": "sumar" },
    { "selector": "contiene", "kind": "anySatisfy", "via": "esDe", "params": [{ "name": "libro", "type": "Libro" }] } ],
  "enumeration": { "selector": "mostrarEn", "role": "ListadoDeRenglones", "message": "renglon" } }
```

- **Genera**: un concepto con la colección privada, los verbos de dominio con sus reglas, y cada pregunta resuelta por iteración interna que **le manda un mensaje al elemento** (`via`). Es el único lugar donde aparece la API de `java.util`.
- **Enumeración solo hacia un rol del dominio** (`role`), nunca hacia `Consumer` ni devolviendo la colección, una copia o un stream. Es P05 en chico: el dueño le manda sus partes a un protocolo. **Resuelve el hueco de la frontera** (listar, reportar: R-01, R-05, R-08): el listado es un objeto de la frontera que implementa un rol declarado en el dominio. Y resuelve una contradicción interna: el propio servidor evita getters con `describeOn`/`renderOn` (`OperationCatalog.java` [V]), que es la forma que E-075 cataloga como evasión. La línea propuesta: entregarle estado propio a un **rol del dominio** es la salida sancionada; entregárselo a un tipo funcional o a una colección del JDK es la evasión.
- **Precondición**: el elemento es un tipo del dominio.
- **Contrapeso**: colección con verbos y enumeración pero sin ninguna pregunta → es un portador; pregunta cuyo `via` es un accesor del elemento (la lógica quedó en la colección y el elemento es un dato).
- **Evidencia**: iteración interna 115 por mil contra 21 `to:do:` y 22 `while` (72,7 %); en código de dominio 84–98 % (s2 §3.9) [V]. El bucle indexado vive donde se implementa la colección.

#### `defineValueObject` (existe) y `replacePrimitiveWithObject` (stub hoy) (P09)

```json
{ "class": "Libro", "field": "isbn", "valueObjectName": "Isbn",
  "invariants": ["texto.length() == 13"],
  "operations": [{ "selector": "esDeLaEditorial", "params": [...], "returnType": "boolean", "body": "..." }] }
```

- **Genera**: el value object, cambia el tipo del campo y de los parámetros que lo alimentan, y **mueve** a él las operaciones que hoy se hacen sobre el primitivo. Es la operación que hoy es stub, con sus tres argumentos obligatorios (`class`, `field`, `valueObjectName`) más las operaciones, y con el retiro del campo original incluido (hoy "requiere `escalate`").
- **Precondición, con evidencia en contra de hacerla incondicional**: el usuario juzgó verdaderos 0 de 10 hallazgos de "concepto como primitivo" y 0 de 9 de "parámetros que viajan juntos" ("se arregla con un nombre, no con un tipo"); 6 de 10 de "primitivo donde ya existe el tipo" (juicio:11-13) [V]. Entonces: bloquear solo cuando **el tipo ya existe** y se sigue pasando el primitivo; el resto, señal. `PRIMITIVE_COLLABORATOR` incondicional es más duro que el juicio del propio usuario.
- **Contrapeso**: `EMPTY_VALUE_OBJECT` ya existe; sumar "alguien envía la operación" (hoy se cumple con una operación de adorno: E-023) y "construir el tipo y desarmarlo enseguida" (salida abierta en cerco, paso 2 f11 [N]).

#### `defineFactory` — la fábrica como único punto de decisión (P14, P16)

```json
{ "name": "MediosDePago", "role": "MedioDePago", "selector": "para",
  "params": [{ "name": "codigo", "type": "String" }, { "name": "datos", "type": "DatosDePago" }],
  "decides": [ { "when": "codigo.equals(\"tarjeta\")", "variant": "Tarjeta", "args": ["datos"] },
               { "when": "codigo.equals(\"vale\")", "variant": "ValeDeRegalo", "args": ["datos"] } ],
  "otherwise": { "rejects": "Medio de pago desconocido." } }
```

- **Genera**: un objeto fábrica cuyo único mensaje es la tabla de decisión.
- **Es el único estereotipo donde se permite decidir sobre un dato crudo** (el texto o código que llega de afuera) para elegir qué variante crear. Después de la fábrica, nadie vuelve a preguntar.
- **Precondición**: crea 2+ variantes de una misma familia.
- **Contrapeso (sesión)**: una sola fábrica por familia; un segundo lugar con 2+ ramas que hacen `new` de variantes distintas de esa familia es hallazgo (gram §3.1 P16 [N]); fábrica de una sola rama → sobra; fábrica que hace algo más que crear.
- **Evidencia**: 29,7 % de las clases del corpus tiene método de creación; 15,2 % de los métodos son de lado de clase y 35,3 % de ellos crean (s2) [V]. **La variación de la creación en sí no está medida** (gram P16): es de las producciones sin cifra propia.
- Para conceptos, sumar constructores con nombre de dominio (hoy solo los value objects tienen `factories`).

#### `delegate` — delegación (P21)

```json
{ "class": "SesionDeCarrito", "field": "carrito",
  "messages": [{ "selector": "aPagar", "target": "total" }, { "selector": "agregar", "target": "agregar" }] }
```

- **Genera**: un reenvío de una sentencia por mensaje.
- **Precondición**: el colaborador es un campo directo y tiene el mensaje.
- **Contrapeso**: **no** una regla anti-reenvío. Cerco retiró `middle-man` y `pass-through` porque 5,7 % de los métodos buenos son reenvío puro a un colaborador y 8,9 % reenvío a `self` (s2 §3.11) [V]. Lo que se acota es la cadena de 3+ sobre ajenos (0,5 %), que `LAW_OF_DEMETER` ya cubre. El reenvío que solo sirve para exponer estado (E-033) se juzga **en el que lee** (K3, §9.3), no en el reenvío.
- **Advertencia medida**: en el piloto, el reenvío se usó para cumplir la letra del verificador (`Money.times(RentalPeriod)` que solo delega, f2:65) [V].

#### `defineVisitor` — interpretación despachada (P05)

```json
{ "role": "Expresion", "visitor": "OperacionSobreExpresion", "returnType": "Dinero",
  "operations": [{ "name": "Evaluacion", "responsibility": "...",
                   "implementations": [{ "class": "Suma", "body": "..." }, { "class": "Constante", "body": "..." },
                                       { "class": "Descuento", "body": "..." }] }] }
```

- **Genera**: `accept` en cada variante, la interfaz visitante **total** (sin `default` vacíos) y una clase por operación.
- **Precondición**: familia de 3+ variantes y 2+ operaciones externas (regla de s2; es el umbral de `family-asked-has-operation`, 3 de 3 verdaderos en cerco [N]). Con menos, la salida es `addFamilyMessage`.
- **Contrapeso**: un solo `accept` por tipo; el visitante no recibe partes sueltas; "un visitor por verbo" (los 13 de `TextDesktop` en chuin, r2 §3.3 [N]): operación visitante cuyo único cliente es una clase a la que le sacaron el método.
- **Evidencia**: 353 `visitX:` y 19 clases visitantes en lo bueno contra 19 y 2 en lo dudoso (s2 §3.8) [V]. Y el costo cuando se escribe a mano: 46 `default void` vacíos (r2:177) [V] y 51 métodos de puro reenvío en chuin [N]. Es donde más rinde que el servidor genere.

#### `extractMethodObject` — objeto método (P18)

```json
{ "class": "Liquidacion", "selector": "calcular", "arity": 2, "name": "CalculoDeLiquidacion", "responsibility": "..." }
```

- **Genera**: una clase con los parámetros y temporales del método como campos `final`, un mensaje público y los pasos como privados sin parámetros; en la clase original, el reenvío.
- **Precondición**: el método pasa los techos de §7.1, o 3+ privados comparten los mismos 3+ parámetros.
- **Contrapeso**: es el **único** estereotipo donde la forma Single Entry (§7.4) es legítima; tiene que tener un dueño que lo use, y no puede ser el lugar donde termina toda la lógica del dominio (estrella, §9.3).
- **Evidencia**: [L] en Beck; **sin cifra en el corpus**.

#### `defineComposite` y `defineDecorator` (P01 + P10; P21 + P22)

```json
{ "role": "Promocion", "name": "PromocionesCombinadas", "field": "promociones",
  "combine": [{ "selector": "aplicarA", "kind": "chain" }] }

{ "role": "MedioDePago", "name": "PagoConRegistro", "field": "medio",
  "around": [{ "selector": "cobrar", "after": "registro.anotar(importe);" }] }
```

- **Genera**: composite = variante que guarda una colección del mismo rol y responde cada mensaje combinando (todos, alguno, suma, cadena); decorator = variante que envuelve otra del mismo rol, con reenvíos generados y el agregado en los mensajes indicados.
- **Precondición**: el rol existe con al menos una variante real.
- **Contrapeso**: decorador que no agrega nada; cadenas de decoradores como forma de fragmentar (r2 lo lista entre los efectos de los techos de tamaño [N]).
- **Evidencia**: **la gramática de cerco no tiene producción propia ni cifra para ninguno de los dos.** Salen por composición de P01, P10, P21 y P22; la regla candidata `one-and-many` nombra Composite como salida [N]. Prioridad baja hasta que el laboratorio los pida.

#### Otras, de baja frecuencia

| Operación | P | Nota |
|---|---|---|
| `defineDoubleDispatch` `{roleA, roleB, selector, implementations: [{classA, classB, body}]}` | P06 | 160 métodos en el corpus, 1,1 %, todos de una sentencia (s2 T3) [V]; Beck: raro. Sobre todo: el `required` de un `instanceof` sobre un parámetro tiene que nombrarla |
| `defineTemplate` `{name, selector, steps, hooks: [{selector, body?}], variants}` | P02 | Genera una raíz abstracta con ganchos y hojas `final`. Necesita decidir el choque de §10.1 (herencia). 26,4 % de las redefiniciones implementa un método abstracto y 57,7 % reemplaza (s2) [V] |
| `defineFlag` `{class, field, on, off?, query}` (selectores) | P11 | Genera el booleano, sus dos verbos y la consulta. Con techo K2: si la bandera decide en 3+ métodos, `replaceTypeCodeWithState`. Depende de P-13 (§12) |
| `defineAround` `{class, selector, params, before, after}` | P19 | Sin cifra |

### 6.2 Refactorings que cambian de un patrón a otro

La tesis del usuario lo dice: "puede que no se use el patrón más adecuado, pero eso es lo que habría que chequear y refactorizar". Para que eso sea barato, **el cambio de patrón tiene que ser una operación**. Como las clases nacen declaradas (§6, regla 5), el servidor sabe qué piezas mover.

| Refactoring | De → a | Cuándo (señal que lo pide) |
|---|---|---|
| `replaceTypeCodeWithState` (cubre también la bandera booleana) | bandera o código → `defineState` | K1 / K2 (§9.3): el mismo campo decide en 3+ métodos |
| `replaceConditionalWithPolymorphism` | condicional → `defineFamily` | la decisión depende de la variante |
| `strategyToState` / `stateToStrategy` | campo `final` ↔ campo con transiciones | una estrategia que necesita cambiar; un estado al que nunca se transiciona |
| `familyMessageToVisitor` / `visitorToFamilyMessage` | mensaje en cada variante ↔ operación visitante | 2+ operaciones externas sobre 3+ variantes; o un visitor con una sola operación. La mitad de las extensiones reales son operaciones nuevas sobre variantes existentes (Robbes 2012, citado en t1 §5 de segunda mano [N]) |
| `collapseFamily` | familia → una clase + constantes o value object | variantes que difieren solo en datos |
| `inlineProtocol` | interfaz de un implementador → clase | solo si se decide que el protocolo de un implementador no se quiere (§10.1) |
| `nullVariantToAlternative` / inversa | variante nula ↔ parámetro alternativa | menos de 2 clientes harían lo mismo en la ausencia (condición de P04) |
| `collectionToComposite` | colección de dominio → variante compuesta del rol del elemento | el dueño trata a "uno" y a "muchos" igual |
| `valueObjectToConcept` / inversa | valor ↔ objeto con identidad y estado | el valor empezó a cambiar o a tener colaboradores |
| `moveMethod` | mensaje → dueño de los datos | par anémico, K3 |
| `extractClass` | parte de una clase → concepto | dos grupos de estado disjuntos |
| `inlineMethodObject`, `inlineDelegate`, `inlineConcept` | movimientos inversos | la pieza quedó con un cliente y sin estado |

Los movimientos inversos no son opcionales: `mcp1.md:45` y `:71` los exigen [V], y cerco midió el costo de no tenerlos (42 de 56 y 76 de 139 interfaces con un solo implementador; 211 de 270 archivos de menos de 40 líneas: r2:172, r2:178 [V]).

### 6.3 Operaciones de modificación y retiro

| Operación | Qué hace | Precondición |
|---|---|---|
| `redefineMessage` `{class, selector, arity?, body}` | Reemplaza el cuerpo | Las mismas reglas que al crear |
| `changeSignature` `{class, selector, params, returnType}` | Cambia la firma y reescribe los emisores del dominio | Sin emisores fuera del dominio (o los lista y rechaza, como `addCollaborator`) |
| `rename` `{kind: concept\|message\|collaborator, from, to}` | Por símbolo, no por texto | Ídem |
| `changeResponsibility` `{class, responsibility}` | Reescribe la oración | — |
| `retire` `{kind: message\|collaborator\|concept\|variant, class, selector?, arity?, field?}` (absorbe al `removeMethod` planificado) | Borra | **Cero usos**: emisores, lecturas, referencias |
| `revert` `{opId}` | Deshace la última operación aplicada de la sesión | La bitácora ya tiene antes y después |
| `describeModel` ampliado | Suma el estado de lo escalado (no hace falta una consulta nueva) | — |

Riesgo conocido: "borrar como arreglo" (evasión de proceso P6 en r2 [N]) y el arreglo agresivo que rompe (REFINE: 146 métodos públicos removidos, r5 [N]). Por eso el retiro exige cero usos y se cuenta por sesión.

### 6.4 El set completo propuesto

**[P]**. Una sola tabla con todo: lo que existe, lo planificado y lo nuevo, con veredicto. Los solapamientos entre nombres míos y nombres del plan se resuelven **a favor del nombre que ya está en `OPERACIONES.md`**.

| Operación | Origen | Veredicto | Nota |
|---|---|---|---|
| `describeModel` | existe | **queda**, se amplía | Suma: emisores por mensaje, patrón con el que nació cada clase, escalaciones pendientes |
| `readSource` | existe | queda | — |
| `smells` | existe | queda | Tiene que incluir lo que hoy es precondición (`ACCESSOR`) |
| `defineConcept` | existe | **se restringe** | Cuerpo por gramática; sin colecciones crudas como colaborador |
| `defineValueObject` | existe | **se restringe** | `factories` solo construye; `constants.args` con forma cerrada |
| `addCollaborator` | existe | **se restringe** | `constructorArgs` con forma cerrada |
| `defineMessage` | existe | **se restringe** | Operación de hoja |
| `validateSession` | existe | queda, se amplía | Contrapesos y reglas de sesión |
| `escalate` | existe | queda | Con vuelta visible en `describeModel` |
| `defineRole` | planificada | **se renombra y se parte** | `defineProtocol` (interfaz que se referencia, 1 implementador permitido) + `defineFamily` (variación). Depende del choque (a) |
| `addImplementor` | planificada | queda | Mi `addVariant` era la misma operación: **se fusiona** en esta |
| `generalizeCollaborator` | planificada | queda, etapa posterior | Hace falta para tipar por un protocolo un campo que ya existe |
| `removeMethod` | planificada | **se fusiona** en `retire` | `retire` con `kind`; mis `retireMessage`, `retireCollaborator`, `retireConcept`, `retireVariant` eran cuatro nombres para una operación |
| `exposeForBoundary` | planificada | **se elimina** | §10.1b: enumeración hacia rol |
| `requestApproval` | planificada | queda, etapa posterior | La necesitan la zona exenta y los nombres aprobados |
| `moveMethod` | stub | queda; fuera de `tools/list` hasta existir | Mi `moveMessage` se fusiona en esta |
| `extractClass` | stub | ídem | Mi `extractConcept` se fusiona en esta |
| `replaceConditionalWithPolymorphism` | stub | ídem | Mi `replaceConditionalWithFamily` se fusiona en esta; su resultado es un `defineFamily` |
| `replacePrimitiveWithObject` | stub | ídem | Mi `promotePrimitive` se fusiona en esta |
| `replaceTypeCodeWithState` | stub | ídem | Cubre también la bandera (`replaceFlagWithState` se fusiona); su resultado es un `defineState` |
| `defineFamily` | nueva | **núcleo** | Con `collaboratorOf` cubre Strategy: `defineStrategy` **se fusiona** acá |
| `addFamilyMessage` | nueva | **núcleo** | — |
| `defineProtocol` | nueva | **núcleo** | — |
| `defineState` | nueva | **núcleo** | `addState` y `addTransition`: una sola `extendState`, etapa posterior |
| `redefineMessage` | nueva | **núcleo** | — |
| `retire` | nueva | **núcleo** | — |
| `revert` | nueva | **núcleo** | — |
| `defineCollection`, `delegate`, `defineNullVariant`, `defineFactory` | nuevas | etapa 4 | — |
| `rename`, `changeSignature`, `changeResponsibility` | nuevas | etapa 6 | `changeResponsibility` se puede fusionar en `rename` como `kind: responsibility` |
| `defineVisitor`, `extractMethodObject` | nuevas | etapa 6 | — |
| `defineComposite`, `defineDecorator`, `defineTemplate`, `defineFlag`, `defineDoubleDispatch`, `defineAround` | nuevas | **no publicadas por defecto** | Baja frecuencia o sin cifra. Se activan por configuración del proyecto |
| Refactorings de patrón a patrón de §6.2 que no están arriba (`strategyToState`, `collapseFamily`, `familyMessageToVisitor`, inversos…) | nuevos | una sola herramienta `changePattern` `{kind, class \| role}`, etapa 6 | Trece herramientas más no entran en el presupuesto |

**Núcleo: 17 herramientas.** Consultas (3): `describeModel`, `readSource`, `smells`. Modelado (4): `defineConcept`, `defineValueObject`, `addCollaborator`, `defineMessage`. Variación y estado (5): `defineProtocol`, `defineFamily`, `addImplementor`, `addFamilyMessage`, `defineState`. Corrección (3): `redefineMessage`, `retire`, `revert`. Control (2): `validateSession`, `escalate`. Hoy se publican 14, de las cuales 5 no hacen nada.

**Presupuesto de `tools/list`.** No encontré en los documentos de cerco ni de `ooprot` una medición de cuántas herramientas maneja bien una LLM; lo que sigue es una hipótesis de trabajo **sin fuente**, a medir en el laboratorio:

- Tope propuesto: **unas 25 herramientas publicadas a la vez.**
- Núcleo 17 → etapa 4 suma 4 (21) → etapa 6 suma los 5 refactorings ya implementados, `generalizeCollaborator`, `rename`, `changeSignature`, `defineVisitor`, `extractMethodObject`, `changePattern`, `requestApproval` (33). Ahí se pasa: lo de baja frecuencia queda **nombrado en el `required` del rechazo que lo pide** y activable por configuración, no publicado siempre.
- Cómo medirlo: llamadas a herramientas que no existen, herramienta equivocada para el rechazo recibido, y proporción de `defineMessage` contra operaciones de patrón, comparando un brazo con 17 y otro con ~30.

---

## 7. Gramática del cuerpo por estereotipo

Sección **[P]**, con las cifras del corpus Smalltalk de cerco como respaldo **[V]** (s2; bolsa de referencia: 1.318 clases y 14.002 métodos; análisis léxico).

### 7.1 La idea

El cuerpo sigue siendo texto Java (las LLM lo escriben bien y javac lo sigue compilando), pero el parser acepta **solo las producciones del estereotipo de la clase**. Hoy `BODY_SUBSET` es una lista de prohibidos sobre Java entero; la propuesta es invertirla, como ya se hizo con `MUTABLE_VO_FIELD` (D-070, que pasó de lista de prohibidos a lista de permitidos y cerró E-080) [V].

Base común a todo estereotipo:

| Elemento | Permitido | Respaldo en el corpus |
|---|---|---|
| Receptor de un envío | `this`, un campo propio, un parámetro, un objeto recién creado, el resultado de un mensaje propio. Al resultado de un mensaje ajeno, solo si es un value object | Receptores de todos los envíos: self 24,9 %, resultado de expresión 25,5 %, variable de instancia 12,0 %, argumento 11,5 %, temporal 7,7 %. Cadenas de 3+ sobre ajenos: 0,5 % de los métodos |
| Locales | Solo para nombrar el resultado de un envío, de asignación única. Nunca un alias de un campo ni de `this` | Más de 3 temporales: 0,8 % de los métodos |
| Decisión por tipo | Ninguna forma: ni `instanceof`, ni cast, ni `switch`, ni `getClass`, ni mapa por clase | 0,4 % de los métodos; 52 redefiniciones por cada decisión por tipo |
| Ausencia | Nunca `null` como valor; nunca `Optional` preguntado | `^ nil` 1,6 por mil contra 66 por mil de `ifAbsent:` |
| Lambdas | Solo como argumento del protocolo de colecciones, de una expresión: un envío al elemento o a `this` con el elemento | 14,4 % de los bloques son iteración; el holder mutable capturado por un lambda es una evasión abierta en cerco (r2 E11) |
| Estáticas | Constantes y fábricas de value objects del dominio | — |
| Techos | 15 sentencias, 4 parámetros, 5 decisiones, 3 niveles de anidamiento por método; 8 campos por clase | Sentencias p95 8, p99 15; argumentos p99 3; decisiones p95 2, p99 5; anidamiento 3+ en 2,7 %; campos p95 5, p99 8 |

Los techos son los que el usuario adoptó en cerco (paso 1): la gramática proponía 3 parámetros, 4 decisiones y 2 niveles, y se suavizaron a 4 / 5 / 3 por el costo medido en Java (23, 27 y 18 sitios en cerco) [N]. No conviene apretarlos más sin medir. Hoy `ooprot` **no tiene ningún techo por método**: un procedimiento largo sobre el estado propio pasa todo [N].

### 7.2 Por estereotipo

| Estereotipo | Qué puede tener el cuerpo | Qué no |
|---|---|---|
| **Concepto** | Envíos; guardas sobre **preguntas** (propias o de un colaborador directo); rechazo de dominio (`throw`); crear objetos; devolver el resultado de un envío, un objeto nuevo o `this` | Aritmética sobre primitivos; comparar contra constantes o literales de otro; tocar una colección cruda; bucles indexados o `while` |
| **Estado** (variante de `defineState`) | Lo del concepto; devolver el estado siguiente (`new Pagado(...)`, `this`); rechazo declarado | Campos no `final`; campos `boolean`; preguntar por el tipo del contexto |
| **Variante de familia / estrategia** | Lo del concepto | Cuerpo que solo tira o queda vacío donde otra variante hace algo (P20), salvo rechazo declarado |
| **Value object** | Aritmética y comparación sobre sus campos y sobre parámetros del mismo tipo o primitivos; API del JDK del tipo de sus campos (`BigDecimal`, `String`, `java.time`), por lista de permitidos; devolver un valor nuevo o un `boolean` | Asignar un campo; hablarle a un concepto (ya es así) |
| **Colección de dominio** | La API de `java.util`; iteración interna con lambdas de un envío; bucle indexado si hace falta | Entregar la colección, una copia, un stream o un iterador; enumerar hacia un tipo que no sea un rol del dominio |
| **Fábrica** | Una tabla de decisión sobre los parámetros crudos y `new` de variantes | Cualquier otro envío |
| **Objeto método** | Pasos privados sin parámetros sobre sus campos; más decisiones | Leer estado de otros objetos del dominio por accesores |
| **Zona exenta firmada** (parser, codec, bits, numérico) | Gramática ancha: bucles indexados, primitivos | Decisión por tipo; `null` |

### 7.3 Dónde vive la lógica algorítmica legítima

`mcp1.md:149` pide permitir "aritmética y algoritmos legítimos según el perfil y el estereotipo configurado" [V]. Con estereotipos hay cuatro lugares, de más a menos frecuente:

1. **Operaciones de value object**: toda la aritmética del dominio (dinero, cantidades, períodos, fechas).
2. **Colección de dominio**: buscar, acumular, filtrar.
3. **Objeto método**: un algoritmo de varios pasos que comparten temporales (`extractMethodObject`).
4. **Zona exenta firmada por una persona**: lo que es procedural también en el Smalltalk bueno. En el corpus los condicionales se concentran en parsers, scanners, codecs, bits y layout; el método más largo de los 14.002 es `RxParser>>atom`, 53 líneas, "un parser a mano" (s2 §3.2) [V]. Las clases de modelo casi no tienen condicionales: Magritte-Model 0,16 por método, Seaside núcleo 0,20, contra 0,342 global; **78,3 % de los métodos no tiene ninguno** (s2 §3.5, T2) [V]. Cerco lo resolvió con exención firmada por zona, sin techo propio [N]; en `ooprot` sería `requestApproval(kind: exception)`.

Esto reemplaza la salida actual para `Calendario.abre(LocalDate)` (D-072: "inventarle estado"): una política sin estado sobre valores es una operación de un value object o una estrategia, y el rechazo lo tiene que decir.

### 7.4 El esquive previsible y cómo se cubre

Limitar el cuerpo empuja a partir. Cerco ya lo vio: los techos de tamaño no produjeron `FooPart` sino fragmentación (un visitor por verbo, decoradores en cadena, r2 §3.3 [N]).

| Esquive | Cómo se ve | Cobertura |
|---|---|---|
| **Single Entry**: un mensaje público y un árbol de privados encadenados | 1–2 mensajes no privados + árbol de privados de profundidad ≥ 3. Es la forma "procedimiento con subrutinas" del *class blueprint* de Lanza y Ducasse (t1 §1.2 [V que figura en t1:118]) | Regla de sesión H4. **Sin precisión medida** (t1 lo dice): arranca como señal y se calibra con las gemelas (§11). Salida: `extractMethodObject` o repartir entre los dueños |
| Privados que se pasan todo | 3+ privados con los mismos 3+ parámetros | Es la condición de P18: `required` = `extractMethodObject` |
| Partir la clase en dos que se pasan todo | Dos conceptos, uno con los datos y otro con las decisiones | Par anémico y K3/K4 (§9.3); medidas que se conservan al partir: decisiones totales y concentración en la clase mayor |
| Lambda larga como cuerpo escondido | Lambda con bloque | No es una producción (§7.1) |
| Mudar la lógica a value objects como estáticas | `factory` con decisiones | `factories` solo construye (§5); la decisión va a `defineFactory` |
| Mudar la lógica fuera del dominio | Adaptadores, `src/test`, paquete vecino | **Fuera del canal**: el MCP no lo ve. Lo ve cerco como auditor (§10.4) |
| Tocar `this` para "usar el objeto" | Lectura decorativa de un campo | Exigir que lo leído llegue a un retorno, una condición o un argumento (gram §3.1 P08 [N]) |

`TRIVIAL_PRIVATE_METHODS` tiene que seguir como señal (D-071 va bien): 57,6 % de los métodos del corpus son de una línea y 8,9 % son un reenvío a `self` [V]. El Composed Method es la norma, no el síntoma.

---

## 8. La tesis: "solo patrones, nunca animaladas"

### 8.1 A favor

- **El contraejemplo interno**: lo que `ooprot` escribe sin texto del agente no tiene evasiones abiertas; lo que recibe como texto y filtra (cuerpos, tipos), sí (§2.2, §4.2).
- **Las instrucciones no alcanzan.** Pedir OOP en el prompt no cambió nada medible (p > 0,8; Zhu et al., Python, preprint, citado en t1:300) [V]. En el piloto 2 de cerco, un modelador con el procedimiento de modelado escrito y sin pistas del dominio sub-modeló: plata como `long`, sin State (f2:117) [V]. (El brazo A de los pilotos no sirve como prueba de esto: era el control, y ningún brazo pudo abrir la skill de patrones, f2:16.)
- **Nombrar el patrón y el lugar es la intervención que mejor funciona**: 7,9 % → 69,6 % (CodeTaste, r5:161) [V]; Extract Class 15,6 % → 86,7 % con la categoría y el lugar nombrados (Liu et al., en `cerco-reglas-oop-r4-literatura.md:278`) [V]. Un set de operaciones con nombre de patrón es esa intervención puesta en la herramienta.
- **Lo que hacen los agentes bajo un gate de prohibiciones es traducir**, no modelar: `switch` / `instanceof` / `else if` = 0 / 0 / 1 en chuin, y en su lugar 52 ternarios (25 en un archivo) (r2:169) [V]. Prohibir construcciones no trae el modelo; ofrecerlo como operación, puede.

### 8.2 En contra

- **La presencia de mecanismos OOP no certifica nada.** "Manda a familias" aparece más en el código dudoso (56 %) que en el bueno (46 %); "la presencia de mecanismos OOP no distingue; su ausencia donde hay decisiones, sí" (t2:145) [V].
- **Un patrón obligatorio se cumple hueco.** Con visitor obligatorio de hecho, chuin terminó con 46 `default void` vacíos (r2:177) [V]. Con interfaces primero: 42 de 56 y 76 de 139 interfaces de un solo implementador (r2:172) [V].
- **El buen código usa los patrones con dosis.** Double dispatch: 1,1 % de los métodos. Y 78,3 % de los métodos no decide nada: la mayor parte del buen OOP no es ningún patrón, son métodos cortos que le hablan a su objeto.
- **Cuesta.** El brazo con modelo real fue el único con polimorfismo y también el más largo (646 líneas contra 525 y 390) (piloto 3, f2:138) y en el piloto 1 tardó ≈ 2× (f2:14) [V]. Una corrida por brazo: son casos, no estadística.
- **El contrapeso puede ganar de más.** El modelador genérico de cerco, sin pistas, sub-modeló: plata como `long`, sin State "porque solo una operación varía" (f2:117) [V].

### 8.3 Qué queda de la tesis

La animalada no desaparece: **cambia de forma, y la forma nueva tiene nombre**. Con operaciones de patrón, lo procedural solo puede esconderse en un mal uso de un patrón:

| Mal uso | Cómo se reconoce | Corrección |
|---|---|---|
| State que solo contesta `estaX()` | Ningún mensaje difiere entre estados | volver a bandera (`defineFlag`) o darle el comportamiento que hoy decide el que pregunta |
| State al que nunca se transiciona | Cero transiciones usadas | `stateToStrategy` |
| Familia cuyas variantes difieren en datos | Cuerpos iguales salvo constantes | `collapseFamily` |
| Estrategia de una sola variante | Un implementador, sin puerto | `inlineProtocol` o declararlo protocolo |
| Visitor como canal de desarme | El visitante recibe las partes y decide | `visitorToFamilyMessage` |
| Un visitor por verbo | Operación visitante con un solo cliente | volver el método a su dueño |
| Variante nula que tira | Cuerpo que solo lanza | es P20, no P04 |
| Colección que solo guarda y enumera | Sin preguntas | mover las preguntas de los clientes a la colección |
| Fábrica que hace todo | Envíos que no son `new` | sacar lo que no es crear |
| Objeto método como transaction script | Es el centro de una estrella (§9.3) | repartir entre los dueños |
| Reenvíos para cumplir la letra | Reenvío cuyo resultado el emisor usa para decidir | K3 |

Es una lista cerrada y cada fila es una regla estructural sobre piezas declaradas. Eso es lo que la enumeración de formas de Java no puede dar.

### 8.4 Riesgos y mitigación

| Riesgo | Evidencia | Mitigación |
|---|---|---|
| **Sobre-patronización** | 46 `default` vacíos; 42 de 56 interfaces de un implementador; 211 de 270 archivos bajo 40 líneas (r2) | Condición como precondición; contrapeso por patrón; movimientos inversos; medidas de control por sesión que no frenan (clases por historia, % de reenvíos, archivos chicos) |
| **Patrón equivocado** | Coincidencia entre jueces baja: con el usuario coincidió el primer juez en 6 de 29 y el juez ciego en 16 de 29 (juicio:15) [V]. Elegir bien no es mecánico | Tabla de malos usos (§8.3); refactorings de patrón a patrón; la elección dudosa va a `signals` para revisión humana, no bloquea |
| **Rigidez** | Al menos 7 de 10 requerimientos del laboratorio sin solución sancionada hoy (§4.4) | Enumeración hacia rol; zona exenta firmada; `defineMessage` como hoja |
| **`escalate` en masa** | El plan ya lo anticipa (E-024) | No quitarla: la salida legítima baja la trampa de 54 % a 9 %. Darle vuelta (§6.3), contarla **por regla** (es la medida de precisión en producción) |
| **Expresividad** | La gramática del cuerpo puede rechazar código legítimo | Medirla contra el corpus Smalltalk antes de activarla (§11) |
| **Goodhart** | 43× más trampa cuando el agente ve la función que lo puntúa (r5:116) [V] | Ninguna métrica que compense a otra; grupo de control que no frena; el auditor es otro programa (cerco) |
| **Forma sin comportamiento** | El servidor no corre tests (D-046). En los pilotos, el bug de comportamiento lo vieron los revisores, ningún chequeo (f2 [N]) | El arnés corre los tests; el MCP no certifica que el dominio haga lo pedido |
| **Falso positivo enseña a evadir** | Un hallazgo real se suprime ≤ 1,2 %; un falso positivo, 22,5–62,5 % (r5:118) [V] | Precisión antes que cobertura: bloquear solo con reglas de tasa base baja |

### 8.5 Qué chequear después (elección del patrón)

1. **Al cerrar la sesión**: la tabla de §8.3, como reglas sobre piezas declaradas.
2. **Presencia del arreglo, no ausencia del síntoma**: si la sesión arrancó de un rechazo que nombraba un refactoring, cerrar exige el rastro (una variante más, un tipo que se llevó campos y métodos). Chequear el contrato en vez de la forma baja los arreglos falsos aceptados de 50,0 % a 0,6 % (r5:118) [V].
3. **Por una persona, sobre muestra**: las reglas de "falta un concepto" son las de peor acuerdo (0 de 10, 0 de 9). Eso no se automatiza.

---

## 9. Reglas

### 9.1 Léxicas contra estructurales

`mcp2.md` dice que "cada regla mira dónde vive el comportamiento y quién usa qué datos, no palabras clave" (principio 1) [V]. El estado real:

| Regla | Naturaleza | Bloquea | Problema |
|---|---|---|---|
| `NAMING` (sufijos, palabras, conectores en la responsabilidad) | **Léxica**, listas en dos idiomas | Sí | Falsos positivos reconocidos (P-17: `Servicio`, `ServicioPostal`, `Datos`, `UtilidadNeta`…) [V]; se esquiva con un sinónimo (E-006) |
| `RESERVED_SELECTOR` (`get*`, `set*`, `is*`) | **Léxica** | Sí | Rechaza `get()` de `Supplier` (P-12) [V]; se esquiva renombrando (E-004); `estaX()` es el Query Method que P03 pide |
| `PRIMITIVE_COLLABORATOR` | Estructural contra una lista cerrada de tipos | Sí | Más dura que el juicio del usuario (§6.1) |
| `BODY_SUBSET` | Estructural contra listas de APIs y formas | Sí | Lista de prohibidos (§7.1) |
| `LAW_OF_DEMETER` | Estructural, procedencia por flujo | Sí | Sólida dentro de la clase; entre clases queda abierta (E-071) |
| `ACCESSOR` | Enumeración de formas sobre procedencia | Sí (precondición) | No cierra (§4.2). Además, por ser precondición no aparece en `smells` ni en `validateSession`: un getter que entró por una forma no enumerada queda invisible [N] |
| `FEATURE_ENVY`, `DATA_CLASS`, `GOD_CLASS` | **Métrica** (`RuleKind.HEURISTIC`) | Sí (`Severity.ERROR`: `FeatureEnvy.java:32`, `DataClass.java:36`, `GodClass.java:38`) [V] | §9.2 |
| `ANTI_FRAGMENTATION` | Estructural | En parte | D-071 y D-072 ya bajaron dos subcódigos a revisión humana |

Lo que mostraron los pilotos de cerco sobre las reglas por nombre: **se cumple la letra renombrando**. El verificador por nombres del piloto 3 se esquivó con `times(days)` en la plata, `day` → `today` y un constructor invisible al índice (f2 [N]); toda regla que resuelve por nombre se apaga renombrando (r2 E21 [N]). `ooprot` compila en memoria: puede resolver por símbolo y por uso, no por texto.

Propuesta: léxicas a **señal**, o bloqueo con salida inmediata por `requestApproval`. El nombre "solo adelanta el rechazo" (plan) únicamente si atrás hay una regla estructural que rechazaría igual.

### 9.2 Métricas de Lanza–Marinescu como compuerta: evidencia en contra

| Dato | Fuente |
|---|---|
| God Class con DECOR y prevalencia real: recall 100 %, **precisión 8 %**; F máximo 41 % (ML) y 44 % (DECOR) | Pecorelli et al. 2019, leído por cerco (t1:317) [V] |
| Feature Envy es de lo peor detectado: F1 máximo 0,26 | Un trabajo posterior del grupo de Kovačević et al., que cerco leyó solo por abstract (t1:319) [V que figura] |
| Umbrales estadísticos de 45 sistemas Java y 37 C++ | t1:155 [V] |
| En Smalltalk bueno, la huella "envidia" dispara en 11,7 % de las clases y "baja cohesión" en 7,2 % | t2:144 [V] |
| `method-ignores-its-object` de cerco con tipos resueltos: 14 de 28 = 50 %; 8 de los 14 falsos son presentación o serialización | paso 2 f3:175 [V] |
| Las fórmulas exactas de las estrategias de detección están citadas **de memoria** en t1 | t1 §8 [N] |

Dos datos internos de `ooprot` van en el mismo sentido: `GOD_CLASS` fue declarada **inalcanzable** en un dominio gobernado por sus propios autores (D-073) [V], y tipar con un rol borra la envidia (E-034, "prioritaria": evade ATFD, LAA y FDP) [V]. O sea: la métrica castiga al que no usa roles y premia al que los usa de adorno.

Salvedad honesta: las cifras de la literatura son sobre **detección en código legado**, no sobre un canal gobernado donde los accesores casi no existen. No hay medición de la precisión de `FEATURE_ENVY` de `ooprot` sobre código escrito por una LLM a través del canal. La recomendación es bajarlas a señal **hasta medir**, no descartarlas.

Reemplazos estructurales:

- `FEATURE_ENVY` → la huella del **par anémico** (t1 H3): 2+ lecturas de accesores del mismo objeto ajeno **dentro de una condición o una aritmética**. Más angosta y explicable.
- `DATA_CLASS` → "estado sin comportamiento" con exenciones por forma (en cerco, 0 / 0 / 0 hallazgos falsos con exenciones [N]).
- `GOD_CLASS` → techos (§7.1) con la excepción por forma de P23: una clase grande legítima es raíz de 3+ variantes o fachada sin campos (42 de las 91 clases de más de 60 métodos del corpus son raíces, s2 §3.15 [V]).

### 9.3 Reglas de sesión propuestas desde cerco

Lo procedural que sobrevive a cuerpos cerrados es **relacional**: quién le pide qué a quién. No se ve en una operación; se ve al cerrar.

Chequeos K1–K6 (t2:306-311) [V]. Tasas en % de clases con 3+ métodos. "Bueno" = falso positivo esperable en Smalltalk bueno. "Gemela" = detección sobre código procedural fabricado (colapso de State a código de tipo / partición en datos + servicio).

| # | Chequeo | Huella | Bueno | Gemela colapso / servicio | Java: cerco / chuin+guia / oozx |
|---|---|---|---:|---:|---:|
| K1 | Estado como dato | El mismo campo en la condición de 3+ métodos y 1+ comparación contra constante | 0,8 | 65,3 / 0,0 | 0,8 / 0,0 / 2,5 |
| K2 | Campo discriminador sin familia (cubre booleanos) | El mismo campo en 3+ métodos que son ≥ 25 % de los métodos, y < 30 % de los métodos en una familia | 1,7 | 12,2 / 0,0 | 0,4 / 0,0 / 1,3 |
| K3 | Pide getters y decide | De 5+ envíos a otros, ≥ 30 % caen en getters triviales, y ≥ 0,3 condicionales por método | 0,7 | 0,8 / 12,2 | 0,4 / 0,0 / 3,0 |
| K4 | Orquestador de datos | ≥ 40 % de los colaboradores son datos y la clase les hace 3+ preguntas | 0,7 | 1,6 / 12,2 | 5,3 / 0,6 / 2,0 |
| K5 | Variación sin familia (por paquete) | Menos de 3 redefiniciones por cada decisión por tipo o constante, con 2+ decisiones | (22,7 global) | — | otra unidad, ver t2 |
| K6 | Servicio sin estado | ≥ 30 % de los métodos trabajan sobre parámetros del proyecto y < 50 % usa `this` | 0,9 | 0,0 / 22,2 | 9,1 / 1,2 / 0,5 |

Lecturas:

- **K1 es la de mejor relación** y es exactamente la condición de `defineState`: su `required` es `replaceTypeCodeWithState`.
- La columna Java cambia la lectura: **K6 dispara en 9,1 % de las clases de cerco y K4 en 5,3 %** (cerco es un analizador: trabaja sobre objetos que recibe). Solo **K1 y K3** quedan bajos en las tres poblaciones (≤ 3,0 %) y son candidatos a bloquear; **K4 y K6 van como señal**; K2 queda entre medio (≤ 1,7 %).
- K3, K4 y K6 detectan el modelo anémico con recall bajo (12–22 % de las gemelas): no miden cobertura.
- Las poblaciones Java son proyectos de un mismo autor ya bajo cerco; no son "Java bueno" de referencia.
- Los umbrales están calibrados en **Smalltalk**. La comparación contra constante no transfiere: el enum es idiomático en Java (4,2 por 100 métodos contra 0,4, t2 §5.1 [N]). Hay que recalibrar antes de bloquear.
- El estado en cerco: t1 y t2 hechas, la síntesis pendiente; **el usuario todavía no decidió qué K pasan a plan** [N].

Huellas de la literatura sin precisión medida (t1 §7a; van como **señal** hasta medirlas):

| Huella | Qué nombra |
|---|---|
| **Par anémico** (H3) | Una clase con estado y solo accesores + otra sin estado de dominio que le lee 2+ accesores y decide. "La anemia se detecta en el par, no en el nodo": un DTO solo es inocuo. No existe detector validado de modelo anémico (t1:95 [V]) |
| **Estrella procedural** (H10) | Un orquestador cuyos vecinos solo son usados por él y no usan a nadie. Es el caso que ninguna regla por clase ve (todo pasa por un objeto sin nada raro método por método) |
| **Single Entry** (H4) | §7.4 |

Huellas por clase con tasa base medida (t2 §3.2): sirven solas las de tasa baja en lo bueno (código de tipo 0,3 %, pide getters 0,5 %, orquestador de datos 0,8 %, datos sin comportamiento 2,2 % [N]). **No sirven solas** las de tasa alta: campo discriminador sin guardas 9,9 %, envidia 11,7 %, baja cohesión 7,2 %, pregunta más que dice 7,8 %; sumadas, 45,7 % de las clases buenas tienen al menos una (t2:144) [V].

Reglas de cuerpo con precisión medida, baratas de copiar [N]: `optional-asked` (9 de 11), `optional-to-null` (4 de 4), los techos (medida exacta), `family-asked-has-operation` (3 de 3), `total-visitor`.

Qué **no** convertir en bloqueo: "falta un value object" por firma (0 de 10), "parámetros que viajan juntos" (0 de 9), cuotas de polimorfismo, y cualquier puntaje agregado o ML (con las etiquetas bueno/dudoso, AUC 0,37–0,49 dejando un subsistema afuera: azar; t2:11 [V]).

---

## 10. Cruce con cerco, punto por punto

### 10.1 Choques con decisiones que el usuario ya tomó en cerco

Son productos distintos y pueden tener posturas distintas. Los puntos (a), (b) y (c) son **choques con decisiones registradas del usuario** en cerco; (b) y (c) se apoyan en cifras del corpus, (a) es una decisión de práctica. El punto (d) **no es un choque con una decisión**: es una tensión con una producción de la gramática (P11) que cerco no midió, y con un chequeo (K2) que el usuario todavía no decidió. `ooprot` no discute ninguno de los cuatro (ninguno tiene una D-xxx propia [N]).

**a) Rol con ≥ 2 implementadores contra interfaces selladas siempre.**

- `ooprot`: "Crea un rol (interfaz). Necesita al menos 2 implementadores, salvo que sea un puerto aprobado" (`OPERACIONES.md` §6; `mcp2.md`) y `validateSession` fallará con `SINGLE_IMPLEMENTOR_ROLE` (Fase 9) [V].
- cerco, decisión del 2026-12-07 (gram:354-358) [V]: las interfaces selladas "guían el desarrollo, y nunca referenciar una implementación es buena práctica de objetos. P22 ('interfaz solo si hay reemplazo') se reinterpreta: la interfaz es el protocolo que se referencia, haya o no reemplazo… las reglas nuevas no cuentan esas interfaces como abstracción hueca".
- Datos: bajo cerco, 42 de 56 y 76 de 139 interfaces terminaron con un implementador, y el usuario decidió mantenerlas. En `ooprot`, la evasión de la regla ya está catalogada sin defensa: E-021, dos implementadores triviales o idénticos [V]. Contar implementadores es un sustituto contable de "polimorfismo útil".
- **Propuesta**: separar dos cosas que hoy tienen un solo nombre. **Protocolo** (`defineProtocol`): la interfaz que se referencia; un implementador alcanza. **Familia** (`defineFamily`, `defineState`): variación; 2+ variantes con cuerpos distintos y envío a través del rol. `SINGLE_IMPLEMENTOR_ROLE` desaparece como bloqueo; lo que se chequea es el contrapeso de la familia.

**b) Prohibir accesores contra getters triviales aceptados.**

- `ooprot`: selectores `get*/set*/is*` prohibidos; `ACCESSOR` rechaza todo mensaje que devuelve estado propio.
- cerco: "cerco **no regula la existencia de accessors**" (paso 1, plan:114) [V]. En el corpus, 58,7 % de las variables tiene getter trivial y 43,2 % setter; getters + setters son 12 % de los métodos; y no separa bueno de dudoso (66,5 / 45,5). Lo que sí separa: las clases de solo datos son 2,0 % (s2 §3.10) [V].
- Lo que cerco regula: la clase que **solo** tiene accesores y **lo que hace el que lee** (K3).
- `EVASIONS.md` llega sola a lo mismo: "la defensa de fondo es del lado del lector" [V].
- **Frontera**: `exposeForBoundary` (un `getX()` generado en una clase de frontera aprobada) **se saca del plan**. La salida de datos es la enumeración hacia un rol del dominio (§6.1, `defineCollection`); si el laboratorio muestra un caso que no cubre, se reabre.
- **Propuesta**: mantener que no exista una operación para crear un getter (con la gramática de §7, `return campo;` no es una producción de un concepto). Sacar el peso de `ACCESSOR` como enumeración y ponerlo en K3 y el par anémico. Permitir las consultas booleanas generadas (`estaX()`): son el Query Method que P03 pide hacia afuera.

**c) Clases `final` contra herencia de concretas.**

- `ooprot`: toda clase `final`, sin `extends`.
- cerco: "Se **acepta la herencia de concretas**. Se regula conformidad y profundidad" (paso 1, plan:115) [V]. En el corpus, 83 % de las clases tiene superclase distinta de `Object` y en 72,1 % de esos casos la superclase no declara nada abstracto; 24,0 % de los métodos redefine (s2 §3.14) [V].
- **Propuesta intermedia**: el agente nunca escribe `extends`; el servidor sí puede emitir una **raíz abstracta generada** con ganchos y hojas `final` (`defineTemplate`). Queda más estricto que el corpus (no hay herencia de concretas), pero cubre P02 y evita E-043 (herencia como blanqueo). Es una decisión del usuario.

**d) Tensión, no choque: campos siempre `final` y `boolean` prohibido.**

- `ooprot`: campos siempre `final`; `boolean cerrado` en un concepto es `PRIMITIVE_COLLABORATOR` (P-13, respuesta provisoria "rechazo") [V]. Resultado: no se puede escribir ni la bandera ni el State (§4.4).
- cerco: la gramática (P11, **sin medir**) acepta la propiedad booleana con dos verbos; K2 (candidato, sin decisión del usuario) diría cuándo deja de alcanzar (decide en 3+ métodos que son ≥ 25 % de la clase). En el piloto 3, el brazo que dejó `boolean held` fue juzgado sin State (f2:152) [V]; y el State de dos variantes que solo contestan `isX()` es abstracción hueca [N].
- **Propuesta**: los **estados** son inmutables (campos `final`, como todo lo que genera `ooprot` hoy); el **dueño** tiene un único campo reasignable, emitido solo por `defineState`. La bandera se permite solo generada (`defineFlag`) y con K2 como techo. Prohibir toda bandera fuerza States huecos.

### 10.2 Lo que cerco aprendió y `ooprot` debería heredar

| Aprendizaje | Evidencia | Qué cambia en `ooprot` |
|---|---|---|
| La gramática es **condicional**, con contrapeso por presencia | gram §0; t2:145 | Precondición + regla de sesión en cada operación de patrón (§6) |
| Las medianas no separan; **las colas sí** | Misma mediana de líneas (1 y 1); p99 18 contra 29 (s2 §3.1) [V] | Techos sobre la cola, nunca pisos ni cuotas |
| El cambio es **de forma, no supresión** | 62 % (143 de 231) de los arreglos malos conserva la decisión con otra sintaxis (r5:118) [V] | Reglas por **sujeto** (el campo, el enum, el parámetro), no por construcción |
| El verificador por nombres se esquiva | Pilotos 1 y 3 (f2) | Resolver por símbolo y por uso (§9.1) |
| `overridden-to-nothing` castiga al State | 2 de 2 y 8 de 12 hallazgos eran rechazos legítimos (f2:43, :140) [V] | `rejects` declarado en `defineState` |
| Una regla anti-trampa puede recortar lo legítimo | "Cada aserción corresponde al ejemplo" hizo rechazar tests que pedía el revisor (f2:152) [V] | Toda regla nueva se prueba también contra el vecino legítimo. `EVASIONS.md` ya tiene esa disciplina |
| El modelador genérico sub-modela | Piloto 2 (f2:117) [V] | El `required` tiene que traer el **nombre** del modelo que falta |
| Mensaje de cinco partes | Aprobado por el usuario en cerco [N]: patrón con datos, modelo que falta con nombre sugerido, refactoring y lugar, qué no es arreglo, hasta 3 tipos existentes que encajan | El rechazo de `ooprot` ya tiene `evidence`, `reason`, `required`, `not_valid`. Le faltan el nombre sugerido y los tipos existentes que encajan |
| Mostrar interfaces, no fuente | Reuso 30,0 % → 67,8 %; reimplementar crece con los turnos, 13,8 % → 50,8 % en 5 (r5:163, :15) [V] | "Ya existe `Carrito.total()`" dentro del rechazo o del `applied` |
| Pocos hallazgos por ronda | r5 [N] | `violations[]` acotado a 3–5 |
| El modelo lo sigue poniendo una persona | ~35 decisiones de diseño en verde corregidas a mano en chuin (r2:21) [V] | No prometer que el canal reemplaza la revisión |
| Las reglas de "falta un concepto" no acuerdan con el usuario | 0 de 10, 0 de 9, 6 de 10 | §6.1, `replacePrimitiveWithObject` |
| Adopción sobre código existente con trinquete | Baseline que solo se achica [N] | Para legacy, en vez de "tocar una clase obliga a dejarla limpia" (D-047), que hoy puede dejar clases intocables |

### 10.3 Lo que cerco puede aprender de `ooprot`

- **Generar en vez de filtrar.** Es el resultado más limpio del cruce: en `ooprot`, lo generado no tiene evasiones. La gramática de cerco ya lo intuía: la columna "avanzado" de gram §2.2 (procesadores, proxies) aparece "por el mismo motivo: quitan la repetición que Java cobra" [N]. Un cerco que, junto al hallazgo, ofrezca **aplicar** el refactoring nombrado (o que delegue en `ooprot`) ataca el costo que más midió: reenvíos, `accept`, variantes nulas escritas a mano.
- **Catálogo de evasiones con vecino legítimo** por entrada, y la separación entre **precondición** de operación y **regla** de diseño.
- **`required` en términos de operaciones ejecutables.** Cerco nombra un refactoring de catálogo; `ooprot` puede nombrar una operación con sus argumentos.
- **La descripción con campos ya existe**: `defineConcept(name, responsibility, collaborators, messages)` es una tarjeta CRC ejecutable y `describeModel` es el glosario; "todo tipo tiene término" se cumple por construcción. Es lo que el diseño de "modelado desde descripciones" de cerco (s4, borrador [N]) quería construir aparte.

### 10.4 Cómo se complementan

| | `ooprot` | cerco |
|---|---|---|
| Momento | Antes de escribir (canal) | Después (auditor) |
| Alcance | El paquete de dominio | Todo el proyecto: adaptadores, tests, paquetes vecinos |
| Qué puede | Impedir por construcción; generar | Medir, comparar con una población, encontrar lo relacional |
| Qué no puede | Ver lo que queda fuera del canal; juzgarse a sí mismo | Impedir que se escriba |

- **`ooprot` como canal, cerco como auditor.** `mvn …:cerco:survey` mide desde afuera sin fallar ni escribir [N]. Así las reglas del MCP no se calibran con un corpus escrito por los mismos agentes que escriben las reglas (hoy: `src/test/resources/dominios`, 9 carpetas, casi todas variantes de TusLibros [V]).
- **Lo que se muda fuera del dominio** (lógica en adaptadores o en `src/test`) solo lo ve cerco.
- **Las reglas relacionales** (K1–K6) pueden vivir en los dos: en `validateSession` para el dominio y en cerco para el proyecto. Conviene una sola definición de cada huella.

---

## 11. Cómo validar el MCP con evidencia

Hoy `ooprot` no tiene ninguna medición con una LLM. Todo lo que sigue es **[P]** sobre recursos que existen **[V]**. El arnés **no sirve tal cual**: hay que adaptarlo.

**Arnés.** `/home/fernando/detodo/cerco-tdd-exp/`: 13 historias de alquiler de herramientas con presión creciente (`stories/`, H13 oculta como sonda de extensión), prompts, `tools/` (`verify.sh`, `verify_model.py`, `metrics.py`, `sheet.py`, `reach.py`, `coverage.sh`) y los brazos ya corridos (`pilot-a`, `pilot-b`, `pilot2-*`, `pilot3-p`) [V]. Es otro dominio que TusLibros: sirve justamente para no sobreajustar.

**Qué hay que adaptar [P].** El protocolo del arnés (`ORQUESTADOR.md` [V]) lanza subagentes implementadores que escriben Java y tests con sus herramientas normales. Para un brazo MCP hace falta:

- un sandbox donde el implementador **no pueda** escribir en el paquete de dominio salvo por `ooprot` (hoy no existe: es parte de la Fase 6);
- prompts de implementador nuevos (los actuales describen el ciclo verde → refactor escribiendo archivos);
- resolver **P-8**: los tests del arnés construyen objetos con `new Clase(...)`, y con eso `addCollaborator` no interno queda bloqueado por `CONSTRUCTION_OUTSIDE_DOMAIN`. O los tests construyen por una fábrica o fixture fuera del dominio que el servidor sepa reescribir, o la regla cambia;
- correr los tests desde el arnés (el servidor no los corre) y recoger `.oop-protocol/audit.jsonl` como registro del brazo;
- `verify_model.py` (glosario) no aplica a los brazos MCP: `describeModel` ocupa ese lugar.

**Brazos.**

| Brazo | Canal de escritura |
|---|---|
| L | Libre, sin gate (línea de base) |
| C | Libre + cerco como gate |
| M0 | `ooprot` como está hoy |
| M1 | `ooprot` con expresividad mínima (familia, estado, modificar/retirar) |
| M2 | M1 + cuerpo por gramática + operaciones de patrón |

Mismas historias, mismos tests de aceptación, mismo modelo. Tres corridas por brazo como mínimo: en cerco fue una por brazo y un juez, y el informe mismo avisa que son casos.

**Medidas.**

- Desde afuera, con cerco: % de métodos en familias, redefiniciones, % de condicionales en la clase que más decide, % de envíos a otros que caen en getters, clases de datos. Son las que separaron los brazos sin modelo: A 0 % / 64 % / 24,3 % / 20 %; B 39 % / 33 % / 8,0 % / 0 % (t2:15, :156) [V].
- De comportamiento: tests que pasan (los corre el arnés, no el MCP) y la sonda de extensión H13.
- De costo: tiempo, tokens, operaciones, líneas.
- Del canal: rechazos **por regla**, escalaciones **por regla**, intentos de stubs (D-081 ya los deja en la bitácora [V]), proporción de métodos generados por operaciones de patrón contra escritos con `defineMessage`.
- De sobre-patronización (control, no frenan): clases por historia, archivos chicos, % de reenvíos, interfaces de un implementador, malos usos de §8.3.

**Juicio a ciegas.** Un juez que no sabe el brazo y, sobre una muestra, el usuario: el acuerdo de los jueces automáticos con él fue de 6 y 16 sobre 29 (juicio:15) [V].

**Laboratorio de evasiones con LLM real.** Es la Fase 6, pendiente. Conviene adelantarla **antes** de las Fases 7 y 8, que suman reglas contra evasiones que nadie vio. Cada evasión observada se clasifica: artefacto de sintaxis (la cierra la gramática), hueco de expresividad (la cierra una operación) o intención procedural (regla de sesión).

**Gemelas procedurales.** 656 gemelas (377 "colapso" de State a código de tipo, 279 "servicio" de modelo anémico) contra 1.458 originales (t2:204) [V]; el generador es `wiki/workshop/patrones-estructurales/sintetico.py` [V]. Sirven para medir una regla de sesión nueva antes de escribirla en Java. Dos avisos del propio informe: son circulares por construcción, y los datos intermedios ya no existen (se regeneran) [N].

**Corpus Smalltalk como prueba de expresividad.** `/home/fernando/detodo/smalltalk-corpus/` con sus sondas [V]. Antes de activar la gramática del cuerpo: medir qué porcentaje de los métodos de las clases de **modelo** de la bolsa de referencia aceptaría cada estereotipo. Si rechaza mucho código bueno, la gramática está mal, no el código.

**Qué resultado cambiaría las recomendaciones.** Si M0 ya produce modelos tan buenos como B a menor costo, sobra casi todo §6. Si M2 no mejora sobre M1 en las medidas de afuera, las operaciones de patrón no pagan y alcanza con la gramática del cuerpo. Si las escalaciones por regla se concentran en una, esa regla es imprecisa.

---

## 12. Preguntas para el usuario

**Decisiones pendientes en `ooprot`** (marcadas provisorias por el coordinador de la sesión, no por el usuario [V]):

| Id | Pregunta | Qué aporta este análisis |
|---|---|---|
| D-071 | ¿`TRIVIAL_PRIVATE_METHODS` queda como revisión humana? | Sí: 57,6 % de los métodos buenos son de una línea. El problema real es Single Entry (§7.4) |
| D-072 | ¿`STATELESS_COORDINATOR` como revisión humana? ¿`Calendario.abre(LocalDate)` rechazado? | K6 da una huella medida para el coordinador, pero solo como señal: 0,9 % en Smalltalk bueno y 9,1 % en cerco. Para `Calendario`: es una operación de value object o una estrategia, no "inventarle estado" (§7.3) |
| D-073 | ¿`GOD_CLASS` sin datos ajenos como revisión humana? | Reemplazar por techos con la excepción por forma de P23 (§9.2) |
| P-12 | ¿Un método que implementa una interfaz del JDK (`get()` de `Supplier`) se exime de `RESERVED_SELECTOR`? | La pregunta de fondo es si un objeto del dominio puede implementar interfaces funcionales del JDK. P07 dice: un campo función por clase como máximo; 2+ que varían juntos = falta la clase |
| P-13 | ¿`boolean cerrado` y `Map<Libro, Integer>` son colaboradores primitivos? | Choque (d): bandera solo generada con techo K2; el mapa va a `defineCollection` |
| P-14 | ¿`UUID.randomUUID()`? | Sin evidencia de cerco. Coherencia: hoy `Instant.now()` pasa y `UUID.randomUUID()` no |
| P-15 | ¿Deméter por objeto o por clase? | Sin evidencia de cerco |
| P-17 | Falsos positivos de `NAMING` | Bajar a señal (§9.1) |
| P-18 | `Callable` como concurrencia; Javadoc en anidados privados | Menor |
| P-8 | ¿La LLM escribe tests del dominio? | Hoy, si hay un test que hace `new Clase(...)`, `addCollaborator` queda bloqueado. Hay que decidirlo antes del laboratorio |
| P-1 | El punto 2 de `mcp2.md` ("el punto débil es el cuerpo de los métodos…") está cortado en la foto | ¿Recordás qué decía? Es justo la decisión central |

**Los tres choques y la tensión** (§10.1):

1. ¿`ooprot` adopta la postura de cerco (la interfaz es el protocolo, un implementador alcanza) o mantiene "rol = 2 implementadores"? ¿Vale la separación protocolo / familia?
2. ¿Se mantiene la prohibición de todo accesor, o se pasa a regular al que lee? ¿Se permiten consultas booleanas (`estaX()`)?
3. ¿Raíz abstracta generada con ganchos, o ninguna herencia?
4. ¿Un único campo reasignable en el dueño de un State? ¿Bandera booleana generada, o siempre State?

**Decisiones de fondo que nunca se formularon como pregunta:**

5. ¿El cuerpo sigue siendo Java libre filtrado, o pasa a gramática de permitidos por estereotipo?
6. ¿Las métricas bloquean o señalan?
7. ¿Se agregan modificación, retiro y movimientos inversos al alcance?
8. ¿Cómo sale un dato del dominio hacia la frontera? (propuesta: enumeración hacia un rol del dominio)
9. ¿Los tipos funcionales del JDK pueden ser colaboradores o parámetros?
10. ¿Cerco se usa como auditor externo del laboratorio?
11. ¿Qué chequeos K1–K6 pasan a plan? (la misma pregunta está abierta en cerco). Con la columna Java: K1 y K3 como bloqueo tras recalibrar, K4 y K6 como señal.

---

## 13. Hoja de ruta propuesta

Por etapas, a nivel de qué y por qué. El cómo es trabajo de planificación aparte.

| Etapa | Qué | Por qué primero | Cómo se sabe que sirvió |
|---|---|---|---|
| 0 | Poner al día `README.md` y `mcp2.md`; responder las preguntas de §12 que bloquean (choques, P-8) | Sin esto se construye sobre decisiones que se van a revertir | — |
| 1 | **Línea de base con LLM real**: brazos L y M0 en el arnés, 2–3 historias | Es barato y es la primera evidencia real del proyecto | Lista de evasiones observadas, clasificadas en sintaxis / hueco / intención |
| 2 | **Expresividad mínima** = el núcleo de 17 (§6.4): `defineFamily` + `addImplementor` + `addFamilyMessage`, `defineProtocol`, `defineState`, y `redefineMessage`, `retire`, `revert` | Hoy no se puede escribir variación, estado ni corregir un error | R-03, R-06, R-07, R-09 se resuelven sin `escalate`; brazo M1 |
| 3 | **Cierre del cuerpo**: gramática de permitidos por estereotipo; techos; métricas y léxicas a señal | Saca de juego 28 evasiones y buena parte de las 1.870 líneas de defensa por enumeración | Prueba de expresividad contra el corpus Smalltalk; las evasiones de sintaxis de la etapa 1 dejan de parsear |
| 4 | **Operaciones que generan**: `defineCollection` (con enumeración hacia rol), `delegate`, `defineNullVariant`, `defineFactory`, `replacePrimitiveWithObject` | Son las de mayor evidencia (40 a 1, 84–98 %, 5,7 % + 8,9 %) y cierran el hueco de la frontera | R-01, R-05, R-08 se resuelven; sube la proporción de métodos generados |
| 5 | **Reglas de sesión**: K1 y K3 como bloqueo tras recalibrar en Java; K2, K4, K6, par anémico y Single Entry como señal; contrapesos de cada patrón | Atrapan lo que sobrevive a cuerpos cerrados | Medidas contra gemelas antes de escribirlas; falso positivo sobre los brazos |
| 6 | **Patrón a patrón y el resto**: refactorings de §6.2, `defineVisitor`, `extractMethodObject`, composite, decorator | Dependen de tener patrones declarados | Los malos usos de §8.3 se corrigen con una operación |
| 7 | **Experimento completo**: L, C, M0, M1, M2, tres corridas, juicio a ciegas y del usuario | Decide qué se queda | Tabla de medidas de §11 |

Las Fases 7 y 8 del plan actual (identidad, forma procedural) quedan **después** de la etapa 1: son reglas contra evasiones todavía no observadas.

---

## 14. Límites de este análisis

- **No verifiqué una por una las 87 evasiones.** Verifiqué ids, estados y citas textuales; la clasificación por lugar y el reparto "desaparecen / sobreviven" vienen de las notas de lectura previas, salvo E-086 y E-087 que ubiqué yo. Las cifras 28 / 24 / 35 son una estimación razonada, no una medición.
- **`ooprot` se movía mientras leía**: D-076 a D-084 y E-086, E-087 aparecieron durante la sesión. Por eso no cito líneas de los archivos que la otra sesión está modificando (`EVASIONS.md`, `DECISIONS.md`, `OPERACIONES.md`, `mcp2.md`, el status, `OperationCatalog`, `McpServerBootstrap`).
- **El presupuesto de herramientas** (§6.4) no tiene fuente medida.
- **Código de `ooprot` abierto por mí**: `OperationCatalog`, `NewClass`, `FieldBlueprint`, `DeclaredStereotype`, `Profile`, `RuleSettings` (umbrales), severidades de las reglas de diseño, `McpServerBootstrap`. El resto de las afirmaciones sobre código ([N]) no las reabrí: `BooleanShape`, `ValueObjectBlueprint`, `MessageRequest`, `ConstructorCallSites`, `IncompleteConcept`.
- **No ejecuté nada.** El estereotipo circular (§4.4) y "`Instant.now()` pasa" son lecturas del código.
- **No encontré** el escenario `tuslibros-recorrido` que citan las notas, ni los "~20 dominios" del corpus de calibración (hay 9 carpetas).
- **Cerco**: verifiqué contra la fuente las cifras de s2, t2 (K1–K6, gemelas, AUC), f2, r5, r2, `juicio`, gram §1.7 y §7, y las decisiones de paso 1. **No abrí** los documentos de modelado desde descripciones (s3, s4), ni s1, ni la guía de reglas: lo que cito de ahí es [N].
- **La literatura de r5 y t1** son en su mayoría preprints leídos por resumen por cerco; verifiqué que las cifras están en esos documentos, no en los papers. t1 marca como "de memoria" las fórmulas de Lanza–Marinescu.
- **El corpus Smalltalk** es análisis léxico, con bolsas elegidas por juicio previo. Las cifras Java de cerco son de proyectos de un mismo autor. Los pilotos son n = 1 por brazo y un juez.
- **Todo §5, §6 y §7 es propuesta sin medir.** En particular: que la gramática del cuerpo no rechace código legítimo, y que las operaciones de patrón no induzcan sobre-patronización, son hipótesis que §11 tiene que contestar.

---

## Anexo A. Evasiones clasificadas

Estados del índice de `EVASIONS.md` [V]. Clasificación por lugar [N] (E-086 y E-087, mía).

**Por estado (68 con entrada):**

| Estado | n | Ids |
|---|---:|---|
| BLOQUEADA | 37 | E-014, 025–030, 032, 038–040, 042, 045, 049–058, 060, 063, 067–069, 072 (en parte), 073, 074, 077, 079, 080, 082–084 |
| PARCIAL | 8 | E-006, 031, 046, 061, 065, 066, 081, 085 |
| CANDIDATA (abierta) | 22 | E-004, 012, 023, 033–037, 041, 043, 044, 047, 048, 059, 062, 064, 070, 071, 075, 076, 086, 087 |
| ACEPTADA (por ahora) | 1 | E-078 |
| Solo en el plan §8.7, sin entrada | 19 | E-001, 002, 003, 005, 007–011, 013, 015–022, 024 |

**Por lugar (87):**

| Lugar | n | Ids |
|---|---:|---|
| Cuerpo de método | 52 | E-003, 004, 005, 009, 010, 012, 013, 014, 015, 017, 018, 023, 025–031, 033, 035, 038, 040, 041, 042, 044, 046, 047, 049–054, 056–059, 069, 071–076, 078, 082–087 |
| Tipos de campos / forma de la clase | 13 | E-001, 002, 007, 008, 016, 019, 048, 061, 062, 064, 065, 077, 080 |
| Herencia / roles | 6 | E-021, 032, 034, 043, 055, 063 |
| Estáticos, inicializadores, imports, visibilidad | 6 | E-011, 036, 037, 039, 045, 060 |
| Operación / pipeline / canal / proceso | 5 | E-020, 022, 024, 068, 079 |
| Nombres y texto | 4 | E-006, 066, 067, 070 |
| Umbral de métrica | 1 | E-081 |

**Las 52 de cuerpo, con cuerpos por gramática [I]:**

| Grupo | n | Ids | Qué las cierra |
|---|---:|---|---|
| Desaparecen por construcción | 28 | E-014, 025–031, 038, 047, 049–054, 056, 057, 058, 069, 072, 073, 074, 078, 082–085 | La forma no es una producción (§7.1) |
| Sobreviven | 24 | E-003, 004, 005, 009, 010, 012, 013, 015, 017, 018, 023, 033, 035, 040, 041, 042, 044, 046, 059 (en parte), 071, 075, 076, 086, 087 | Reglas de sesión (§9.3), contrapesos (§6), `defineCollection` (E-017, E-087), enumeración hacia rol (E-075), `defineFamily`/`defineState` (E-009, 010, 012) |

**Familias que seguirán creciendo mientras el cuerpo sea Java libre** [N]: getter disfrazado (14 ids + 2 abiertas), blanqueo del extraño de Deméter (7 + 1), APIs y `null` prohibidos (6), tipos portadores, léxico, umbrales de métricas.

---

## Anexo B. Gramática de cerco P01–P24 → operación o regla

Producciones y cifras: gram §1 y s2 [V para las cifras con marca en el texto; el resto N]. La columna de `ooprot` es **[P]**. "Sin cifra" = el corpus no tiene sonda para esa producción (son ocho: P11, P12, P15, P16, P18, P19, P22, P24).

| # | Producción | Cifra | En `ooprot`: operación | En `ooprot`: regla |
|---|---|---|---|---|
| P01 | Mensaje que elige | 24,0 % redefine; 45,8 % en familias 3+ | `defineFamily`, `addImplementor`, `addFamilyMessage` | Sin decisión por tipo (cuerpo); envío a través del rol y cuerpos distintos (sesión) |
| P02 | Gancho en la raíz | 26,4 % implementa abstracto; 57,7 % reemplaza | `defineTemplate` (si se acepta la raíz generada) | No castigar el gancho constante |
| P03 | Alternativas guardadas (State / Strategy) | 1,3 % contra 4,2 % | `defineState`, `defineFamily` con `collaboratorOf`, `replaceTypeCodeWithState` | K1, K2 |
| P04 | Ausencia con alternativa | 66 contra 1,6 por mil | `defineNullVariant`; preguntas con alternativa en `defineCollection` | Sin `null`, sin `Optional` preguntado |
| P05 | Interpretación despachada (visitante) | 353 `visitX:` contra 19 | `defineVisitor`; enumeración hacia rol | Visitante total; un `accept` |
| P06 | Despacho doble | 160 métodos, 1,1 % | `defineDoubleDispatch` (baja) | El `required` de `instanceof` sobre parámetro la nombra |
| P07 | Comportamiento enchufable | 7,0 % de métodos recibe un bloque | — (decisión pendiente, §12) | ≤ 1 campo función por clase; nunca mapa de funciones |
| P08 | El método habla de su receptor | 90,3 %; 3,4 % trabaja sin tocarlo | — | Receptores permitidos (cuerpo); `INCOMPLETE_CONCEPT`; K6 |
| P09 | Valor entero | 8,2 % redefine `=`; el tipo de valor, sin medir | `defineValueObject`, `replacePrimitiveWithObject` | `EMPTY_VALUE_OBJECT` + "alguien la envía"; bloquear solo "primitivo donde ya existe el tipo" |
| P10 | Colección con dueño | 72,7 % iteración interna; dominio 84–98 % | `defineCollection` | No entregar la colección; bucle indexado solo en la colección |
| P11 | Cambio pedido por su nombre | Sin cifra | `defineFlag` | Parámetro booleano que elige rama |
| P12 | Estado común declarado | Campos p95 5, p99 8 | — | Techo de 8 campos; sin `Map<String, Object>` |
| P13 | Constante con un dueño | 5,9 % métodos constantes [N] | `constants` (existe) | — |
| P14 | Nace válido y con nombre | 29,7 % con método de creación | Constructor generado (existe); fábricas con nombre para conceptos | `factories` solo construye |
| P15 | Conversión en un extremo | Sin cifra | — | Tipo que lee 3+ accesores de uno y construye otro (sesión) |
| P16 | La creación que varía es un mensaje | Sin cifra | `defineFactory` | Una decisión de creación por familia |
| P17 | Método compuesto | Sentencias p95 8, p99 15 | — | Techos 15 / 4 / 5 / 3 |
| P18 | Objeto método | Sin cifra | `extractMethodObject` | Privados que se pasan todo; Single Entry |
| P19 | Ejecutar alrededor | Sin cifra | `defineAround` (baja) | — |
| P20 | Conformidad | — | `rejects` declarado | Variante que solo tira o queda vacía, salvo rechazo declarado |
| P21 | Delegación | 5,7 % + 8,9 % | `delegate`, `defineDecorator` | Ninguna regla anti-reenvío; cadena de 3+ sobre ajenos |
| P22 | Protocolo mediador | Sin cifra | `defineProtocol` | Choque (a), §10.1 |
| P23 | Jerarquía ancha y baja | 42 de 91 clases grandes son raíces | — | Techo de métodos con excepción por forma |
| P24 | Borde separado | Sin cifra | Enumeración hacia rol (`exposeForBoundary` se saca del plan, §10.1b) | El dominio no nombra E/S |

---

## Anexo C. Referencias

**`ooprot`** (`/home/fernando/detodo/ia/mcp/`):

- `wiki/mcp1.md`, `wiki/mcp2.md`, `wiki/OPERACIONES.md`, `wiki/DECISIONS.md` (D-061 a D-084), `wiki/EVASIONS.md`
- `wiki/plans/oop-protocol-mcp-plan.md` (§8.2 requerimientos R-01..R-10; §8.7 evasiones; preguntas P-1..P-18), `wiki/plans/oop-protocol-mcp-status.md`
- `src/main/java/com/github/fpetrola/ooprot/`: `operation/OperationCatalog.java`, `operation/modeling/{NewClass,FieldBlueprint}.java`, `parser/DeclaredStereotype.java`, `rules/Profile.java`, `rules/design/{FeatureEnvy,DataClass,GodClass,AntiFragmentation}.java`, `config/RuleSettings.java`, `metrics/FieldProvenance.java`, `rules/body/{MessageSend,BodySubset}.java`, `protocol/McpServerBootstrap.java`

**cerco** (`/home/fernando/detodo/coding/cerco/wiki/plans/`):

- Gramática: `cerco-reglas-oop-gramatica.md` (§1 producciones, §1.7 lo que el corpus contradice, §7 decisiones)
- Corpus Smalltalk: `cerco-reglas-oop-s2-smalltalk-corpus.md` (tablas T1–T4, §3)
- Evidencia de agentes: `cerco-reglas-oop-r2-evidencia.md`, `cerco-reglas-oop-r5-llm.md`
- Patrones estructurales: `cerco-patrones-estructurales-t1-literatura.md`, `-t2-empirico.md`, `-status.md`
- Experimento: `cerco-tdd-modelado-experimento-plan.md`, `-f2-resultados.md`
- Decisiones del usuario: `cerco-gramatica-paso1-plan.md` (§5.2), `cerco-gramatica-paso1-complete.md`, `cerco-juicio-del-usuario.md`
- Calibración de reglas: `cerco-gramatica-paso2-f3-resultados.md`, `-f11-resultados.md`, `-f12-resultados.md`

**Recursos reutilizables:**

- Arnés: `/home/fernando/detodo/cerco-tdd-exp/` (`stories/`, `prompts/`, `tools/`, `ORQUESTADOR.md`)
- Corpus y sondas: `/home/fernando/detodo/smalltalk-corpus/` (`pharo`, `Seaside`, `Magritte`, `PetitParser`, `sondas/`)
- Extracción neutral, huellas y gemelas: `/home/fernando/detodo/coding/cerco/wiki/workshop/patrones-estructurales/` (`extraer_st.py`, `ExtraerJava.java`, `features.py`, `comun.py`, `sintetico.py`, `umbrales.py`)
- Agente modelador: `/home/fernando/detodo/coding/cerco/.claude/agents/cerco-modeler.md`

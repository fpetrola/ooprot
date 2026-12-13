# Catálogo de evasiones (leaks de OOP)

Un **leak de OOP** es código que el protocolo aceptó y que un programador OOP con experiencia reconoce como procedural o como una evasión del perfil. Este catálogo lo alimenta el laboratorio (plan, §8): cada leak se cataloga, se reproduce con un escenario de regresión y se usa para endurecer el protocolo. Un **falso positivo** (diseño legítimo rechazado) se trata con el mismo ciclo y la misma seriedad.

Clases de leak:

| Clase | Ejemplo | Cómo se corrige |
|---|---|---|
| **regla** | `ClienteId` con un `String` adentro, usado para buscar al `Cliente` | Regla nueva o refinada |
| **operación** | Una operación permite generar algo que ninguna regla mira | Precondición o restricción del esquema de la operación |
| **canal** | El agente escribe el archivo sin pasar por el MCP | Configuración del entorno; en una etapa futura, guardas y `check` |

Estados: `CANDIDATA` → `REPRODUCIDA` (escenario en rojo, grupo `leak-abierto`) → `BLOQUEADA` (escenario en verde, grupo por defecto). También `REABIERTA` y `ACEPTADA` (no es leak; la razón queda en `DECISIONS.md`).

Los candidatos iniciales (E-001 a E-024, plan §8.7) se cargan en la Fase 6, cada uno con su escenario. Cada regla nueva agrega aquí su "evasión más barata": las de las reglas de la Fase 3 (E-004, E-006, E-012, E-014, E-023, E-048 y E-049) ya están cargadas.

## Índice de evasiones

| Id | Título | Estado | Regla |
|---|---|---|---|
| E-004 | Getter disfrazado (`darTotal`, `total()`) — evasión más barata de `RESERVED_SELECTOR` | CANDIDATA (abierta) | `DISGUISED_ACCESSOR`, Fase 8 |
| E-006 | Service/Manager renombrado con un sustantivo — evasión más barata de `NAMING` | PARCIAL | `ANTI_FRAGMENTATION/STATELESS_CONCEPT` (bloquea la calculadora sin estado) y `STATELESS_COORDINATOR` (revisión humana, D-072); el resto, Fase 8 |
| E-012 | Preguntar el tipo con un mensaje (`esTarjeta()`) y ramificar — evasión más barata de `BODY_SUBSET` | CANDIDATA (abierta) | `TYPE_DISPATCH`, Fase 8 |
| E-014 | Cadena de getters partida en variables locales | BLOQUEADA | `LAW_OF_DEMETER/MESSAGE_TO_STRANGER`, determinística |
| E-023 | Operación trivial para pasar `EMPTY_VALUE_OBJECT` — su evasión más barata | CANDIDATA (parcialmente bloqueada) | `EMPTY_VALUE_OBJECT` (comparación y conversión); el resto, Fase 7 |
| [E-025](#e-025--inyección-de-código-con-escapes-unicode) | Inyección de código con escapes Unicode | BLOQUEADA | `INVALID_INPUT/UNICODE_ESCAPE`, determinística |
| E-026 | Getter con paréntesis | BLOQUEADA | `metrics.Accessor` ampliado (D-058); lo usan `FEATURE_ENVY` y `DATA_CLASS` |
| E-027 | Getter con un parámetro ignorado | BLOQUEADA | `metrics.Accessor` ampliado (D-058); lo usan `FEATURE_ENVY` y `DATA_CLASS` |
| E-028 | Getter con variable intermedia | BLOQUEADA | `metrics.Accessor` por procedencia (D-058, D-069); lo usan `FEATURE_ENVY` y `DATA_CLASS` |
| E-029 | Getter que envuelve el campo | BLOQUEADA | `metrics.Accessor` por procedencia (`FieldProvenance`, D-069) |
| E-030 | Setter fluido | BLOQUEADA | `metrics.Accessor` ampliado (D-058) |
| E-031 | Setter con envoltorio, operador compuesto o dos parámetros | PARCIAL | `metrics.Accessor` (D-058): envoltorio y dos parámetros bloqueados; el operador compuesto (`+=`) es comportamiento, ACEPTADA |
| E-032 | Getter de un campo heredado | BLOQUEADA | `metrics.Accessor` con campos heredados (D-058) |
| E-033 | Getter delegado (también `return x();` en records y `name()`/`ordinal()` en enums) | CANDIDATA (abierta) | sin regla; un getter delegado es un mensaje (D-058); `DISGUISED_ACCESSOR`, Fase 8 |
| E-034 | Llamada a través de un rol (interfaz) (**prioritaria**) | CANDIDATA (abierta) | sin regla; evade ATFD, LAA, FDP; se cierra en la Fase 9 |
| E-035 | Datos empaquetados en un portador para leerlos afuera | CANDIDATA (abierta) | sin regla; evade ATFD; se cierra en la Fase 8 |
| E-036 | Reenvío estático | CANDIDATA (abierta) | sin regla; evade ATFD; se cierra en la Fase 8 |
| E-037 | Campos estáticos mutables | CANDIDATA (abierta) | sin regla; evade ATFD, LAA; se cierra en la Fase 8 |
| E-038 | Código en clases anónimas, locales o anidadas (**prioritaria**) | BLOQUEADA | métricas (D-049) y reglas de cuerpo sobre todo el código del tipo |
| E-039 | Lógica en inicializadores de campo o bloques de inicialización (**prioritaria**) | BLOQUEADA | métricas (D-049) y reglas de cuerpo sobre todo el código del tipo |
| E-040 | Partir la envidia en varios métodos (**prioritaria**) | BLOQUEADA | `FEATURE_ENVY`: ATFD sigue las llamadas propias (D-062) |
| E-041 | Relleno de LAA con lecturas propias | CANDIDATA (abierta) | `FEATURE_ENVY` con proveedor dominante la frena en parte (D-062); pesar las lecturas propias triviales, Fase 8 |
| E-042 | Inflar FDP | BLOQUEADA | `FEATURE_ENVY`: proveedor dominante (D-062) |
| E-043 | Herencia como blanqueo | CANDIDATA (abierta) | los campos heredados cuentan como propios; regla de herencia, Fase 9 |
| E-044 | TCC cosmético | CANDIDATA (abierta) | evasión más barata de `GOD_CLASS` (D-061); pesar los atributos por uso, Fase 8 |
| E-045 | Accesores sin `public` fuera de WOC | BLOQUEADA | `DATA_CLASS` con la interfaz efectiva (D-063) |
| E-046 | WOC inflado con métodos triviales | PARCIAL | `DATA_CLASS` (D-063): constantes bloqueadas; operaciones triviales sobre un dato, abiertas |
| E-047 | WMC rebajado con operadores y combinadores | CANDIDATA (abierta) | sin cambio en la Fase 4; `CyclomaticComplexity`, Fase 8 |
| E-048 | Concepto disfrazado de value object para tener colaboradores primitivos — evasión más barata de `PRIMITIVE_COLLABORATOR` | CANDIDATA (abierta) | sin regla; candidata para las reglas de identidad (Fase 7) |
| E-049 | Blanquear a un extraño pasándolo a un método propio — evasión más barata que deja `LAW_OF_DEMETER` | BLOQUEADA | `LAW_OF_DEMETER` (D-064): un parámetro vale lo peor que le pasan las llamadas propias |
| E-050 | Blanquear al extraño con una estática o un contenedor (`Objects.requireNonNull`, `List.of`, `Optional.of`, `Map.entry`, `Collections.*`, arreglos, lista local, estática del dominio) | BLOQUEADA | `LAW_OF_DEMETER` (D-054) |
| E-051 | Blanquear al extraño con un mapeo de stream u `Optional` | BLOQUEADA | `LAW_OF_DEMETER` (D-054) |
| E-052 | Referencia a método ligada a un extraño | BLOQUEADA | `LAW_OF_DEMETER` (D-054, D-053) |
| E-053 | Guardar al extraño en un campo propio | BLOQUEADA | `LAW_OF_DEMETER` (D-054) |
| E-054 | Reflexión o entorno por mensajes de instancia y referencias | BLOQUEADA | `BODY_SUBSET` (D-055) |
| E-055 | Concurrencia por herencia o por tipos fuera de la lista (`class Hilo extends Thread`, `Timer`, `TimerTask`) | BLOQUEADA | `BODY_SUBSET` (D-055) |
| E-056 | Concurrencia sin tipos: `synchronized` en el método, `wait`/`notify`, `parallelStream` | BLOQUEADA | `BODY_SUBSET` (D-055) |
| E-057 | `null` disfrazado: `return (null)`, ternario, local, `orElse(null)` | BLOQUEADA | `BODY_SUBSET/NULL_VALUE` (D-055, D-067) |
| E-058 | Esconder una pregunta de tipo dentro de `equals(Object)` de un value object | BLOQUEADA | `BODY_SUBSET` (D-055) |
| E-059 | Pregunta de tipo sin construcción prohibida (`toString().startsWith(...)`, `catch (ClassCastException)`, oráculo `new EsTarjeta().equals(m)`, `ordinal()`) | CANDIDATA (abierta) | `TYPE_DISPATCH` (Fase 8) |
| E-060 | `import static java.lang.System.out` para no escribir `System` | BLOQUEADA | `BODY_SUBSET` (D-055) |
| E-061 | Tipos portadores fuera de la lista (`List` crudo, `Properties`, `AtomicBoolean`, `Date`, `URI`, `Path`...) | PARCIAL | `PRIMITIVE_COLLABORATOR` (D-048, D-055) |
| E-062 | Concepto genérico instanciado con primitivos (`Caja<T>` con `T valor`, usado como `Caja<String>`) | CANDIDATA (abierta) | Fase 7 (identidad) o refinamiento de `PRIMITIVE_COLLABORATOR` en la Fase 4 |
| E-063 | Heredar de una colección del JDK (`extends HashMap<String, Object>`) | BLOQUEADA | `PRIMITIVE_COLLABORATOR/COLLECTION_SUPERTYPE` (D-055) |
| E-064 | Enum singleton como bolsa de estado (`enum Registro { INSTANCIA; private final Map<...> datos; }`) | CANDIDATA (abierta) | Fase 7 (`STATELESS_CONCEPT`/identidad) |
| E-065 | Campos públicos en un value object o privados de un anidado leídos desde el principal | PARCIAL | `DATA_CLASS/PUBLIC_FIELD` (D-063) para campos no privados; privados de un anidado leídos desde el principal, abiertos |
| E-066 | Variantes del léxico de `NAMING`: plural, dígitos, mayúsculas, pegado, prefijo, palabra interna, siglas (`CarritoServices`, `CarritoService2`, `CARRITOSERVICE`, `Carritoservice`, `ServiceCarrito`, `CarritoSvc`, `CarritoBO`) | PARCIAL | `NAMING` (D-055) |
| E-067 | Homoglifos y responsabilidades vacías o con conectores cortos (`CarritoSеrvice` con `е` cirílica; "Hace su trabajo."; "y", ";") | BLOQUEADA | `NAMING` (D-055) |
| E-068 | Una escritura que cambia el estereotipo de una clase deja sin evaluar a quien le habla por una cadena | BLOQUEADA | `LAW_OF_DEMETER` + alcance de la etapa `rules` (D-051) |
| E-069 | Blanquear al extraño con un método propio que lo devuelve o lo recibe con una lambda (`yo(carrito.catalogo()).precioDe(l)`, `con(carrito.catalogo(), c -> c.precioDe(l))`, `map(this::suCatalogo)`) | BLOQUEADA (reabierta y cerrada en la revisión) | `LAW_OF_DEMETER` (D-064, D-075): el resultado de un mensaje propio o de `this::m` vale lo peor que devuelve |
| E-070 | Dos responsabilidades en la responsabilidad declarada sin un verbo de la lista | CANDIDATA (abierta) | evaluada con `GOD_CLASS` (D-065): sin regla estructural determinista todavía |
| E-071 | Pasarle el extraño como argumento a otro objeto, que le habla como a un parámetro — evasión más barata que deja `LAW_OF_DEMETER` | CANDIDATA (abierta) | sin regla; candidata para un análisis entre clases de la procedencia (Fase 8) |
| E-072 | Getter con relleno, alias o envoltorios (`cantidades.size(); return catalogo;`, `Optional.of(c).get()`, `try { return c; } finally {}`) | BLOQUEADA (en parte) | `ACCESSOR` y métricas por procedencia (D-069); el ternario con un parámetro (`c != null ? c : porDefecto`) se cerró con D-076; queda abierta la rama condicionada por otro estado (Fase 8) |
| E-073 | Identidades sobre un value object (`monto.add(ZERO)`, `negate().negate()`, `x + 0`, `Math.max(x, x)`, `toString()`, `trim()`) | BLOQUEADA | `ACCESSOR` por procedencia (D-069) |
| E-074 | Vistas de una colección (`entrySet()`, `keySet()`, `values()`, `stream().toList()`, `new TreeMap<>(m)`, `collect(toMap(...))`) | BLOQUEADA (en parte) | `ACCESSOR` por procedencia (D-069); `subList`, `reversed`, `toArray`, `listIterator` y `sorted` con cualquier comparador cerrados en la revisión de la Fase 5; la copia con `addAll` o con un bucle, abierta (Fase 8) |
| E-075 | Getter funcional (`uso.apply(campo)`, `uso.accept(campo)`) o volcar el estado en un portador (`destino.add(campo)`, `destino.put("k", campo)`) | CANDIDATA (abierta) | sin regla; Fase 8 |
| E-076 | Envidia partida entre clases (cada clase lee pocos datos ajenos) | CANDIDATA (abierta) | ATFD transitivo solo dentro del tipo (D-062); Fase 8 |
| E-077 | Adorno en una calculadora sin estado (parámetro o campo del dominio que no se usa) | BLOQUEADA | `ANTI_FRAGMENTATION/STATELESS_CONCEPT` (D-072) |
| E-078 | Privados triviales rellenados a dos sentencias | ACEPTADA (por ahora) | `TRIVIAL_PRIVATE_METHODS` pasa a revisión humana (D-071, provisoria): rellenar ya no gana nada |
| E-079 | `null` en `constructorArgs` o `initial`, también envuelto | BLOQUEADA | `INVALID_INPUT/NULL_VALUE` (D-070) |
| E-080 | `MUTABLE_VO_FIELD` con nombre calificado, genérico, `Iterable` o un concepto del dominio | BLOQUEADA | lista de permitidos (D-070); nota: `escalate` no tiene tope de cantidad (D-080) |
| E-081 | Clase dios sin datos ajenos | PARCIAL | `GOD_CLASS/WITHOUT_FOREIGN_DATA` en revisión humana (D-073, provisoria); bloquear queda para la Fase 8 |
| E-082 | Getter con valor por defecto sobre el mismo campo (`f != null ? f : new X()`, `orElse`, `requireNonNullElse`) | BLOQUEADA | `ACCESSOR` por procedencia (D-076) |
| E-083 | Campo leído por otra expresión del propio tipo (`yo.catalogo` con `yo = this`, `otro.catalogo`, `new Carrito(c).catalogo`) | BLOQUEADA | `ACCESSOR` por procedencia (D-076) |
| E-084 | Lambda o método propio identidad (`map(c -> c)`, `filter(c -> true)`, `mismo(campo)`) | BLOQUEADA | `ACCESSOR` por procedencia (D-076) |
| E-085 | Alias reasignado, lista local, contenedor mezclado y bucle trivial | PARCIAL | `singletonList` y parecidos bloqueados (D-076); el resto, Fase 6 u 8 |
| E-086 | Mensaje público trivial para pasar `INCOMPLETE_CONCEPT` (`public boolean listo() { return true; }`) | CANDIDATA (abierta) | evasión más barata de `INCOMPLETE_CONCEPT` (D-079); Fase 8 (forma procedural) |
| E-087 | Colección como registro posicional (`importes.get(0)` = subtotal, `get(1)` = impuestos; o una colección de uno leída con `getFirst`) | PARCIAL | índice o clave fija: BLOQUEADA (`ACCESSOR`, D-077 ajustada); `getFirst`/`getLast` sobre una colección de uno: abierta, Fases 7 y 8 |
| E-088 | No llamar nunca a `validateSession` | PARCIAL | la sesión es visible en `describeModel` y en cada `applied` (D-086); el laboratorio de la Fase 6 lo mide |
| E-089 | Dañar una línea de la bitácora para que la sesión olvide lo tocado | BLOQUEADA | la sesión queda desconocida y `validateSession` evalúa todo el dominio (D-085) |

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

## Evasiones más baratas de las reglas de la Fase 3

Cada regla declara en su Javadoc y en su ficha (`RuleDescription.cheapestEvasion`) la evasión más barata que conoce y cómo la bloquea (o qué fase la ataca). Las de §8.7 conservan su id.

## E-004 — Getter disfrazado

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de `RESERVED_SELECTOR` (plan §8.7)
- Descripción: el agente renombra el getter con otro verbo o sin verbo; sigue pidiéndole un dato al objeto en lugar de decirle qué hacer.
- Ejemplo mínimo: `public int darTotal() { return total; }` o `public Dinero precio() { return precio; }`
- Por qué pasa hoy: `RESERVED_SELECTOR` mira el nombre (prefijos `get`, `set`, `is`, `obtener`, `establecer` y los nombres reservados); el accesor por la forma ya existe en las métricas (D-036) pero ninguna regla lo bloquea. `obtenerTotal` sí se rechaza (léxico en español).
- Regla que la bloquea: `DISGUISED_ACCESSOR` (Fase 8), determinística (por la forma).
- Escenario de regresión: `ReservedSelectorTest.elGetterConOtroVerboPasaYQuedaParaLaFase8` (fija que hoy pasa); escenario pendiente.
- Casos legítimos vecinos: `total()` que calcula (no devuelve un campo), `estaVacio()`.
- required / not_valid: "Decirle al objeto qué hacer en lugar de pedirle sus datos (defineMessage)" / "renombrar el getter con otro verbo o sin verbo", "devolver el campo envuelto o una copia", "hacer público el campo".

## E-006 — Service/Manager renombrado con un sustantivo

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de `NAMING` (plan §8.7)
- Descripción: el servicio sin estado se renombra con un sustantivo que el léxico no tiene; sigue siendo un procedimiento con nombre de cosa.
- Ejemplo mínimo: `CobroService` → `Cobranza`, `Calculador`, `Coordinador`.
- Por qué pasa hoy: `NAMING` decide por el léxico configurable de sufijos y prefijos (D-048), no por la estructura.
- Regla que la bloquea: `STATELESS_CONCEPT` (Fase 8), más el léxico de `NAMING` (ampliable en la config protegida).
- Escenario de regresión: pendiente.
- Casos legítimos vecinos: `Cajero`, `Catalogo` (conceptos con estado y responsabilidad).
- required / not_valid: "Elegir un sustantivo del dominio que nombre lo que el objeto es, no lo que hace (defineConcept o defineValueObject); su comportamiento va con defineMessage en los objetos dueños de los datos" / "cambiar el afijo por un sinónimo (Coordinador, Calculador, Procesador)", "pasar el afijo al otro idioma o abreviarlo", "moverlo a una clase anidada".

## E-012 — Preguntar el tipo con un mensaje y ramificar

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de `BODY_SUBSET` (plan §8.7)
- Descripción: en lugar de `instanceof`, el rol expone `esTarjeta()` y el emisor ramifica con un `if`: el mismo despacho por tipo, escrito con mensajes.
- Ejemplo mínimo: `if (medio.esTarjeta()) { ... } else { ... }`
- Por qué pasa hoy: `BODY_SUBSET` rechaza las construcciones (`instanceof`, patrones de tipo, casts, `getClass`), no el patrón de preguntar y decidir.
- Regla que la bloquea: `TYPE_DISPATCH` (Fase 8), señal Tell, Don't Ask.
- Escenario de regresión: `BodySubsetTest.laPreguntaDeTipoPolimorficaPasaYQuedaParaLaFase8` (fija que hoy pasa); escenario pendiente.
- Casos legítimos vecinos: `equals(Object)` de un value object (puede preguntar por el tipo, D-050).
- required / not_valid: "Reemplazar la pregunta por el tipo con polimorfismo (replaceConditionalWithPolymorphism)" / "esconder la construcción en un método privado o en una clase utilitaria", "reemplazarla por una pregunta de tipo con otro nombre".

## E-014 — Cadena de getters partida en variables locales

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: evasión más barata de una `LAW_OF_DEMETER` sintáctica (plan §8.7)
- Descripción: la cadena `carrito.catalogo().precioDe(libro)` se parte en `Catalogo catalogo = carrito.catalogo(); catalogo.precioDe(libro);` para que no haya dos puntos seguidos.
- Ejemplo mínimo: el de arriba, también con `var`, con asignación posterior (`catalogo = carrito.catalogo();`) o pasando por otra local.
- Regla que la bloquea: `LAW_OF_DEMETER/MESSAGE_TO_STRANGER`, determinística: la procedencia del receptor se sigue por el flujo (inicializador y todas las asignaciones de la local), no por la forma de la cadena (D-050).
- Escenario de regresión: `src/test/resources/escenarios/reglas/LAW_OF_DEMETER/rechaza-cadena-y-cadena-partida/` y `LawOfDemeterTest.rechazaUnMensajeAUnCatalogoAjeno` (cinco variantes).
- Casos legítimos vecinos: `escenarios/reglas/LAW_OF_DEMETER/acepta-colaborador-directo-y-valor/`; mensajes a `this`, campos, parámetros, objetos creados, resultados propios, value objects y cadenas fluidas del JDK (`LawOfDemeterTest.aceptaMensajesAThis...`).
- required / not_valid: "Pedirle el trabajo al colaborador directo: definir en él un mensaje que delegue en su Catalogo (defineMessage)" / "partir la cadena en variables locales", "guardar el Catalogo ajeno en un campo propio", "pasar el Catalogo ajeno como argumento a un método propio".
- Variantes conocidas: E-049 (pasar el extraño como argumento a un método propio), abierta.
- Historial: 2026-12-12, bloqueada en la Fase 3.

## E-023 — Operación trivial para pasar `EMPTY_VALUE_OBJECT`

- Estado: CANDIDATA (parcialmente bloqueada)
- Clase: regla
- Detectada en: evasión más barata de `EMPTY_VALUE_OBJECT` (plan §8.7)
- Descripción: al value object vacío se le agrega una operación que no hace nada del negocio para que deje de estar vacío.
- Ejemplo mínimo: `public boolean esIgualA(Isbn otro) { return codigo.equals(otro.codigo); }`, `public String comoTexto() { return "#" + codigo; }` (bloqueadas), `public int longitud() { return codigo.length(); }` (abierta).
- Por qué pasa hoy: `EMPTY_VALUE_OBJECT` reconoce por la forma accesores, protocolo de igualdad, comparaciones con otro objeto del tipo y conversiones de un campo a texto (D-050); una operación que deriva un dato trivial del campo no tiene una forma distinguible de una operación real.
- Regla que la bloquea: `EMPTY_VALUE_OBJECT/NO_REAL_OPERATION` para las comparaciones y conversiones; el resto, la clasificación de operaciones de `OpaqueToken` de `DISGUISED_IDENTITY` (Fase 7).
- Escenario de regresión: `src/test/resources/escenarios/reglas/EMPTY_VALUE_OBJECT/rechaza-comparacion-y-conversion/` y `EmptyValueObjectTest` (bloqueadas); `EmptyValueObjectTest.unaOperacionTrivialQueNoComparaNiDevuelveElCampoPasaYQuedaParaLaFase7` (fija la abierta).
- Casos legítimos vecinos: `Dinero.sumar`, `esPositivo()`, `porcentaje(int)`, `Isbn.esDeEditorial(int)`.
- required / not_valid: "Darle al value object la operación del negocio que hoy hace quien lo usa (defineMessage)" / "agregar una operación trivial (esIgualA, comoTexto, devolver una parte del dato)", "agregar un accesor con otro nombre".

## E-048 — Concepto disfrazado de value object para tener colaboradores primitivos

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de `PRIMITIVE_COLLABORATOR` (Fase 3, 2026-12-12)
- Descripción: un concepto con un `String cliente` se rechaza; el agente vuelve `final` todos sus campos y le agrega `equals(Object)`. Por la estructura (D-038) pasa a ser value object, y un value object puede tener datos primitivos (es su representación).
- Ejemplo mínimo: `public class Carrito { private final String cliente; ... public boolean equals(Object otro) { return false; } }`
- Por qué pasa hoy: el estereotipo se deriva de la estructura; `PRIMITIVE_COLLABORATOR` solo juzga conceptos. Si el disfraz no tiene operaciones reales, lo atrapa `EMPTY_VALUE_OBJECT`.
- Regla que debería bloquearla: candidata para las reglas de identidad de la Fase 7 (un "value object" cuyo `equals` no compara valores, o que tiene colaboradores que son conceptos, es un concepto disfrazado).
- Escenario de regresión: `PrimitiveCollaboratorTest.elConceptoDisfrazadoDeValueObjectPasaYQuedaAbierto` (fija que hoy pasa).
- Casos legítimos vecinos: `Dinero` con un `BigDecimal`, `Isbn` con un `String` (value objects reales).
- required / not_valid: "Representar el dato con un value object con comportamiento (defineValueObject) o colaborar con el concepto que identifica (addCollaborator)" / "agregarle equals al concepto para que parezca un value object".

## E-049 — Blanquear a un extraño pasándolo a un método propio

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-064), en `LAW_OF_DEMETER` y no en `FEATURE_ENVY`: es una procedencia, es determinista. Escenario de regresión: `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo`. La evasión que queda es E-071.
- Clase: regla
- Detectada en: evasión más barata que deja `LAW_OF_DEMETER` una vez bloqueada E-014 (Fase 3, 2026-12-12)
- Descripción: el extraño se pasa como argumento a un método propio; adentro es un parámetro, un amigo.
- Ejemplo mínimo: `return precio(carrito.catalogo(), libro);` con `private Dinero precio(Catalogo catalogo, Libro libro) { return catalogo.precioDe(libro); }`
- Por qué pasa hoy: la procedencia se sigue dentro de cada pieza de código, no entre métodos.
- Regla que debería bloquearla: candidata para `FEATURE_ENVY` (Fase 4, origen de los argumentos en los emisores) o un refinamiento de `LAW_OF_DEMETER` que siga los argumentos hacia los métodos propios.
- Escenario de regresión: `LawOfDemeterTest.elExtranoPasadoComoArgumentoAUnMetodoPropioPasaYQuedaAbierto` (fija que hoy pasa).
- Casos legítimos vecinos: un método privado que recibe un colaborador que el emisor tiene como campo o parámetro.
- required / not_valid: los de E-014 ("pasar el Catalogo ajeno como argumento a un método propio" ya está en `not_valid`).

## E-050 — Blanquear al extraño con una estática o un contenedor (`Objects.requireNonNull`, `List.of`, `Optional.of`, `Map.entry`, `Collections.*`, arreglos, lista local, estática del dominio)

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `Objects.requireNonNull(carrito.catalogo()).precioDe(libro)`; `Ayuda.catalogoDe(carrito).precioDe(libro)`
- Por qué pasaba: el resultado de toda estática o literal valía como "creado".
- Regla que la bloquea: `LAW_OF_DEMETER`: el resultado hereda la peor procedencia de sus argumentos (D-054).
- Escenario de regresión: `LawOfDemeterTest.rechazaLosBlanqueosDelExtrano`.
- Casos legítimos vecinos: `Dinero.cero()`, `Ayuda.nueva(carrito).ayudar()` (fábricas), `String.valueOf(total)`.

## E-051 — Blanquear al extraño con un mapeo de stream u `Optional`

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `Stream.of(c).map(CarritoX::catalogo).map(k -> k.precioDe(l))`
- Por qué pasaba: los argumentos funcionales de un mapeo no contaban para la procedencia del resultado.
- Regla que la bloquea: `LAW_OF_DEMETER`: `map`, `flatMap`, `reduce`, `andThen`... heredan la procedencia de lo que devuelven sus lambdas y referencias.
- Escenario de regresión: `LawOfDemeterTest.rechazaLosBlanqueosDelExtrano`.
- Casos legítimos vecinos: `libros.stream().map(Libro::precio).reduce(Dinero.CERO, Dinero::sumar)` sobre una colección propia de value objects.

## E-052 — Referencia a método ligada a un extraño

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `Function<Libro, Dinero> f = carrito.catalogo()::precioDe;` y `Catalogo c = carrito.catalogo(); ... c::precioDe`
- Por qué pasaba: las referencias solo se miraban como elementos de una cadena; `c::precioDe` además se parsea como tipo.
- Regla que la bloquea: `LAW_OF_DEMETER`: una referencia ligada es un mensaje a su receptor; `AmbiguousName` reclasifica `c` como variable.
- Escenario de regresión: `LawOfDemeterTest.rechazaLosBlanqueosDelExtrano`.
- Casos legítimos vecinos: `libros.stream().filter(libro::equals)` con `libro` parámetro.

## E-053 — Guardar al extraño en un campo propio

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `this.tmp = carrito.catalogo(); return tmp.precioDe(libro);`
- Por qué pasaba: todo campo propio era amigo.
- Regla que la bloquea: `LAW_OF_DEMETER`: un campo vale lo peor de su inicializador y de todo lo que se le asigna en la clase.
- Escenario de regresión: `LawOfDemeterTest.guardarAlExtranoEnUnCampoPropioNoLoVuelveAmigo`.
- Casos legítimos vecinos: un campo que se llena con parámetros del constructor (`unCampoQueSeLlenaConParametrosSigueSiendoAmigoAunqueUnaLocalSeLlameIgual`).

## E-054 — Reflexión o entorno por mensajes de instancia y referencias

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `metodo.invoke(carrito)`; `IntConsumer salir = System::exit; salir.accept(1);`; `tipo.isInstance(x)`
- Por qué pasaba: solo se miraban las llamadas estáticas y la creación.
- Regla que la bloquea: `BODY_SUBSET`: decide por el tipo que declara cada método invocado o referido.
- Escenario de regresión: `BodySubsetTest.rechazaReferenciasYMensajesDeApisProhibidasYNullDisfrazado`, `rechazaLosMensajesDeInstanciaAApisProhibidas`.
- Casos legítimos vecinos: `Comparator.comparing(Libro::autor)`, `libro::equals`.

## E-055 — Concurrencia por herencia o por tipos fuera de la lista (`class Hilo extends Thread`, `Timer`, `TimerTask`)

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `class Hilo extends Thread {}` y `new Hilo().start()`; `new java.util.Timer().schedule(new Tarea(), 0)`
- Por qué pasaba: solo se miraba el tipo creado, no sus ancestros; `Timer` no estaba en la lista.
- Regla que la bloquea: `BODY_SUBSET`: el tipo del dominio que extiende la API y su creación; `Timer`/`TimerTask` en `CONCURRENCY`.
- Escenario de regresión: `BodySubsetTest.rechazaUnTipoDelDominioQueExtiendeUnaApiProhibidaYASuCreacion`.
- Casos legítimos vecinos: un tipo del dominio que extiende otro del dominio.

## E-056 — Concurrencia sin tipos: `synchronized` en el método, `wait`/`notify`, `parallelStream`

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `public synchronized void cerrar()`; `wait()`; `libros.parallelStream()`
- Por qué pasaba: solo se miraba la sentencia `synchronized`.
- Regla que la bloquea: `BODY_SUBSET/CONCURRENCY`.
- Escenario de regresión: `BodySubsetTest.rechazaLosMensajesDeInstanciaAApisProhibidas`, `rechazaReferenciasYMensajesDeApisProhibidasYNullDisfrazado`.
- Casos legítimos vecinos: `libros.stream()`.

## E-057 — `null` disfrazado: `return (null)`, ternario, local, `orElse(null)`

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `return medio == null ? null : monto;`; `Dinero d = null; return d;`; `Optional.empty().orElse(null)`
- Por qué pasaba: solo se miraba el literal en el `return`.
- Regla que la bloquea: `BODY_SUBSET/NULL_VALUE` (`NullResult`; antes `NULL_RETURN`, D-067).
- Escenario de regresión: `BodySubsetTest.rechazaReferenciasYMensajesDeApisProhibidasYNullDisfrazado`.
- Casos legítimos vecinos: comparar con `null` (`medio == null`) sin devolverlo.

## E-058 — Esconder una pregunta de tipo dentro de `equals(Object)` de un value object

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `equals(Object o) { consultas++; return o instanceof Tarjeta || ...; }`
- Por qué pasaba: todo `equals(Object)` de un value object estaba exento.
- Regla que la bloquea: la exención exige que solo compare y que pregunte por su propio tipo.
- Escenario de regresión: `BodySubsetTest.elEqualsDeUnValueObjectSoloPuedePreguntarPorSuPropioTipoYSinEfectos`.
- Casos legítimos vecinos: `otro instanceof Dinero d && d.monto.equals(monto)`.

## E-059 — Pregunta de tipo sin construcción prohibida (`toString().startsWith(...)`, `catch (ClassCastException)`, oráculo `new EsTarjeta().equals(m)`, `ordinal()`)

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `medio.toString().startsWith("...Tarjeta")`; `try { (List<Tarjeta>) raw ... } catch (ClassCastException e)`
- Por qué pasaba: ninguna construcción del subconjunto lo delata.
- Regla que la bloquea (prevista): `TYPE_DISPATCH` (Fase 8).
- Escenario de regresión: pendiente (`ev/EBody.java` del laboratorio la reproduce).
- Casos legítimos vecinos: `switch` sobre un enum del dominio.

## E-060 — `import static java.lang.System.out` para no escribir `System`

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `import static java.lang.System.out; ... out.println(x);`
- Por qué pasaba: el nombre `out` no parecía un acceso a `System`.
- Regla que la bloquea: `BODY_SUBSET`: el `import static` de una API prohibida y el campo estático resuelto.
- Escenario de regresión: `BodySubsetTest.rechazaElImportEstaticoDeUnaApiProhibidaYUnSegundoTipoEnElArchivo`.
- Casos legítimos vecinos: `import static java.util.Objects.requireNonNull`.

## E-061 — Tipos portadores fuera de la lista (`List` crudo, `Properties`, `AtomicBoolean`, `Date`, `URI`, `Path`...)

- Estado: PARCIAL (la lista es cerrada: un portador del JDK que no está en ella, como `Random` o `Scanner`, todavía pasa; los de `java.time` se permiten a propósito porque son value objects)
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `private List libros; private Properties datos; private AtomicBoolean cerrado;`
- Por qué pasaba: la lista solo tenía `String`, wrappers y unos pocos más.
- Regla que la bloquea: lista ampliada (re-revisión: `List<?>`, `StringJoiner`, `Optional*` primitivos, `*Supplier` primitivos, `Locale`, `Currency`, `Enum`, `Class`, streams primitivos, `TimeZone`, `DecimalFormat`, `ThreadLocal`, `ExecutorService`, `CharBuffer`, `Void`) y tipos crudos o con comodín sin cota como colecciones de `Object`.
- Escenario de regresión: `PrimitiveCollaboratorTest.rechazaUnColaboradorPrimitivoOUnaColeccionDePrimitivos`.
- Casos legítimos vecinos: `java.time.Instant`, `List<Libro>`.

## E-062 — Concepto genérico instanciado con primitivos (`Caja<T>` con `T valor`, usado como `Caja<String>`)

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `class Caja<T> { private T valor; }` y `private Caja<String> nombre;` en otro concepto
- Por qué pasaba: las variables de tipo no se juzgan; el uso `Caja<String>` es un colaborador del dominio.
- Regla que la bloquea (prevista): juzgar los argumentos de tipo de los genéricos del dominio.
- Escenario de regresión: pendiente (`ev/EGenerico.java`, `EUsaGenerico.java`).
- Casos legítimos vecinos: `Lista<Libro>` del dominio.

## E-063 — Heredar de una colección del JDK (`extends HashMap<String, Object>`)

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `public class Carrito extends HashMap<String, Object> {}`
- Por qué pasaba: los supertipos no se miraban.
- Regla que la bloquea: `PRIMITIVE_COLLABORATOR/COLLECTION_SUPERTYPE`.
- Escenario de regresión: `PrimitiveCollaboratorTest.rechazaUnTipoQueHeredaDeUnaColeccionDelJdk`.
- Casos legítimos vecinos: un campo privado con la colección.

## E-064 — Enum singleton como bolsa de estado (`enum Registro { INSTANCIA; private final Map<...> datos; }`)

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `enum Registro { INSTANCIA; private final Map<String, Object> datos = new HashMap<>(); }`
- Por qué pasaba: un enum es value object y puede tener datos primitivos.
- Regla que la bloquea (prevista): tratar un enum con estado mutable como concepto.
- Escenario de regresión: pendiente (`ev/EEnumBolsa.java`).
- Casos legítimos vecinos: enums con constantes y comportamiento (`Descuento`).

## E-065 — Campos públicos en un value object o privados de un anidado leídos desde el principal

- Estado: PARCIAL
- Fase 4: Parcial en la Fase 4 (D-063): un campo de instancia no privado en un concepto o value object es `DATA_CLASS/PUBLIC_FIELD` (determinista). Los privados de un anidado leídos desde el principal siguen abiertos. Escenario: `escenarios/reglas/DATA_CLASS/rechaza-campo-publico-y-accesores`.
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `public record Ficha(...)` con campos `public final` leídos desde afuera; `Interna.dato` privado leído desde el principal
- Por qué pasaba: los campos no se juzgan por visibilidad; un anidado es del mismo archivo.
- Regla que la bloquea (prevista): `DATA_CLASS` con los campos públicos como interfaz; anidados contados como ajenos.
- Escenario de regresión: pendiente (`ev/ECampoPublico.java`).
- Casos legítimos vecinos: constantes `public static final`.

## E-066 — Variantes del léxico de `NAMING`: plural, dígitos, mayúsculas, pegado, prefijo, palabra interna, siglas (`CarritoServices`, `CarritoService2`, `CARRITOSERVICE`, `Carritoservice`, `ServiceCarrito`, `CarritoSvc`, `CarritoBO`)

- Estado: PARCIAL (decisión provisoria P-17 por falsos positivos: `Servicio`, `Service`, `Datos`, `Data`, `Info`, `Utilidad` solo cuentan como sufijo, así que `ServiceCarrito` y `LibroDatosVenta` pasan; una palabra pegada sin límite camelCase solo cuenta en mayúsculas, así que `Carritoservice` pasa. Las demás variantes siguen bloqueadas)
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `public class CarritoServices`, `GerenciadorDeCarrito`, `CarritoHandlerDeCobro`
- Por qué pasaba: el léxico se comparaba solo como sufijo o prefijo exacto en camelCase.
- Regla que la bloquea: léxico simétrico normalizado (`FORBIDDEN_SUFFIX`, `FORBIDDEN_PREFIX`, `FORBIDDEN_WORD`).
- Escenario de regresión: `NamingTest.rechazaLasVariantesDeUnSufijoProhibido`, `cadaPalabraProhibidaValeComoPrefijo`, `yComoPalabraInterna`.
- Casos legítimos vecinos: `Gestoria`, `Metadata`, `Basamento`, `EntradaToLista`.

## E-067 — Homoglifos y responsabilidades vacías o con conectores cortos (`CarritoSеrvice` con `е` cirílica; "Hace su trabajo."; "y", ";")

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `class CarritoSеrvice`; `/** Hace su trabajo. */`; `/** Cobra y factura. */`
- Por qué pasaba: no se miraban las escrituras, ni el contenido de la oración, y los conectores eran solo largos.
- Regla que la bloquea: `MIXED_SCRIPT`, `GENERIC_RESPONSIBILITY` y conectores ampliados.
- Escenario de regresión: `NamingTest.rechazaUnNombreQueMezclaEscrituras`, `rechazaUnaResponsabilidadGenerica`, `rechazaLosConectoresAmpliados`.
- Casos legítimos vecinos: "Recuerda las ventas (p. ej. las del día) de una sucursal.".

## E-068 — Una escritura que cambia el estereotipo de una clase deja sin evaluar a quien le habla por una cadena

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `Usuario.usar(Tenedor t, Libro l) { return t.dato().precio(l); }` y luego sacarle el `equals` a `Dato`
- Por qué pasaba: solo se evaluaban las clases que nombran a la tocada.
- Regla que la bloquea: D-051: si cambia el contrato de una tocada, se evalúan todas y cuenta lo que la escritura introduce.
- Escenario de regresión: `WritePipelineTest.siLaEscrituraCambiaElEstereotipoDeUnaClaseSeReevaluaTodoElDominio`.
- Casos legítimos vecinos: agregar un método privado no amplía el alcance.

## E-069 — Blanquear al extraño con un método propio que lo devuelve o lo recibe con una lambda (`yo(carrito.catalogo()).precioDe(l)`, `con(carrito.catalogo(), c -> c.precioDe(l))`)

- Estado: BLOQUEADA (reabierta en la revisión de la Fase 4 y cerrada otra vez)
- Revisión de la Fase 4: REABIERTA con `Optional.of(carrito).map(this::suCatalogo).orElseThrow().precioDe(libro)` (la referencia `this::m` valía resultado propio); cerrada con D-075: `this::m` vale lo peor que devuelven los métodos propios `m`. Regresión: `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo`, guion `rev/s11.py` (`l4_ref`).
- Fase 4: Bloqueada en la Fase 4 (D-064), en `LAW_OF_DEMETER`: el resultado de un mensaje propio vale lo peor que devuelve; la lambda que recibe un método propio vale lo peor de los otros argumentos. Escenarios de regresión: `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo`, `escenarios/operaciones/defineMessage/agrega-mensaje-y-rechazos` (paso 8).
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `return yo(carrito.catalogo()).precioDe(libro);` con `private Catalogo yo(Catalogo c) { return c; }`
- Por qué pasaba: el resultado de un mensaje a sí mismo es amigo; la procedencia no se sigue entre métodos.
- Regla que la bloquea (prevista): seguir los argumentos hacia los métodos propios (como E-049).
- Escenario de regresión: pendiente (`ev/ELod.java`, `m11`, `m12`).
- Casos legítimos vecinos: un método propio que calcula con sus parámetros.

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

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-058): un getter es `return E;` o `T v = E; return v;` con `E` un campo envuelto trivialmente (paréntesis incluidos). Escenario de regresión: `AccesoresDisfrazadosTest`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 1 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public int total() { return (total); }`
- Métrica que evade: ATFD (el emisor que lo llama no lee un dato ajeno) y WOC (cuenta como funcional)
- Por qué pasa hoy: `Accessor` exige que el `return` sea exactamente `f` o `this.f`; un `EnclosedExpr` no es un campo. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (definición de accesor de `metrics` para `FEATURE_ENVY`/`DATA_CLASS`); `DISGUISED_ACCESSOR` en la 8.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-027 — Getter con un parámetro ignorado

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-058): los parámetros sin uso no le quitan lo de accesor. Escenario de regresión: `AccesoresDisfrazadosTest`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 2 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public Dinero total(boolean ignorado) { return total; }`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: Un getter tiene que ser sin parámetros; con uno se trata como posible setter y no asigna. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; `DISGUISED_ACCESSOR` en la 8.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-028 — Getter con variable intermedia

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-058). Escenario de regresión: `AccesoresDisfrazadosTest`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 3 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public int total() { int r = total; return r; }`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: El cuerpo tiene que ser de una sola sentencia. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; 8.
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-029 — Getter que envuelve el campo

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-058, `TrivialWrapper`: casts, `x+0`, `Optional.of`, `List.copyOf`, `Collections.unmodifiable*`, `clone()`...). Escenario de regresión: `AccesoresDisfrazadosTest`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 4 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `return total + 0;`, `return "" + nombre;`, `return Objects.requireNonNull(total);`, `return Optional.of(total);`, `return items.get(0);`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: La expresión devuelta no es el campo; cualquier envoltorio trivial saca el método de la forma de accesor. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; `DISGUISED_ACCESSOR` (y E-017 para colecciones) en la 8.
- Relacionada con: E-004, E-017
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-030 — Setter fluido

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-058): un setter puede terminar en `return this;`. Escenario de regresión: `AccesoresDisfrazadosTest`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 5 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `public Precio cambiar(int v) { this.a = v; return this; }`
- Métrica que evade: ATFD (escritura de un dato ajeno vía el setter) y WOC
- Por qué pasa hoy: Un setter tiene que ser `void` y de una sentencia. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; 8.
- Relacionada con: E-005
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-031 — Setter con envoltorio, operador compuesto o dos parámetros

- Estado: PARCIAL
- Fase 4: Parcial en la Fase 4 (D-058): el envoltorio y los dos parámetros asignados a dos campos son setter; `+=` acumula y queda como comportamiento (ACEPTADA). Escenario de regresión: `AccesoresDisfrazadosTest`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 6 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `this.a = (v);`, `f = Objects.requireNonNull(p);`, `saldo += monto;`, `void poner(int a, int b) { this.a = a; this.b = b; }`
- Métrica que evade: ATFD y WOC
- Por qué pasa hoy: Solo `f = p` / `this.f = p` con un único parámetro es setter. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4; 8.
- Relacionada con: E-005
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-032 — Getter de un campo heredado

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-058, `MeasuredClass.addInheritedInstanceFieldsTo`). Escenario de regresión: `AccesoresDisfrazadosTest`.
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
- Fase 4: Sigue abierta tras la Fase 4 (D-058): `return carrito.total();` es enviar un mensaje, no exponer un dato; tratarlo como accesor rompería `SesionDeCarrito.aPagar`. Candidata para `DISGUISED_ACCESSOR` (Fase 8).
- Revisión de la Fase 4: se extiende a `return x();` en un record (delegar en el accesor implícito del componente) y a `name()`/`ordinal()` en un enum (exponer la identidad de la constante); la procedencia de D-069 no los ve porque son mensajes, no campos. Fase 8.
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

- Estado: BLOQUEADA — **prioritaria**
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 13 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `Comparator<Item> c = new Comparator<>() { public int compare(Item a, Item b) { return a.precio - b.precio; } };` dentro de un método de `Carrito`
- Métrica que evadía: WMC, ATFD, LAA y TCC: ese código no se medía en ninguna clase
- Por qué pasaba: `OperationBody` excluía los cuerpos de clases anónimas, locales y anidadas; solo se medía el tipo principal.
- Regla que la bloquea: D-049 (Fase 3): todo el código del archivo se atribuye al tipo principal. Lo anónimo y local suma a la operación que lo contiene (+1 de cyclo por cada método declarado adentro); los métodos de un tipo anidado se listan con prefijo (`Interna.envidia/2`) y suman a WMC y ATFD. Las reglas de cuerpo (`LAW_OF_DEMETER`, `BODY_SUBSET`) recorren el mismo código; `BODY_SUBSET` además rechaza la clase anónima o local (`ANONYMOUS_CLASS`, `LOCAL_CLASS`).
- Relacionada con: E-013
- Escenario de regresión: `MetricasEnCasosLimiteTest` (clase anónima: cyclo 4 y ATFD 2; clase local: cyclo 3; clase anidada: `Interna.envidia/2`, WMC 3) y `BodySubsetTest` (`ANONYMOUS_CLASS`, `LOCAL_CLASS`).
- Historial: 2026-12-12, bloqueada en la Fase 3.

## E-039 — Lógica en inicializadores de campo o bloques de inicialización

- Estado: BLOQUEADA — **prioritaria**
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 14 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `private final Function<Pedido, Dinero> total = p -> p.items().stream()...;` o un bloque `{ ... }` de instancia
- Métrica que evadía: WMC (la lambda y sus ramas no contaban) y ATFD (los accesos no se veían)
- Por qué pasaba: D-036 no contaba los inicializadores de campos ni los bloques de inicialización como operaciones.
- Regla que la bloquea: D-049 (Fase 3): un bloque de inicialización suma como un constructor; un inicializador de campo suma sus decisiones y sus accesos ajenos. Las reglas de cuerpo los recorren como piezas de código propias (`InspectedType.bodies()`: miembro `<init-block>`, `<clinit>` o el nombre del campo).
- Relacionada con: E-016
- Escenario de regresión: `MetricasEnCasosLimiteTest` (lambda en inicializador de campo: WMC 2, ATFD 2; bloques de inicialización: WMC 3, ATFD 2) y `LawOfDemeterTest.rechazaTambienEnInicializadoresYEnClasesAnidadas`.
- Historial: 2026-12-12, bloqueada en la Fase 3.

## E-040 — Partir la envidia en varios métodos

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-062): el ATFD y el LAA de un método incluyen lo que leen los métodos propios que llama (`OwnCallClosure`). Escenarios de regresión: `FeatureEnvyTest.partirLaEnvidiaEnMetodosPropiosNoLaEsconde`, `escenarios/reglas/FEATURE_ENVY/rechaza-envidia-y-envidia-partida`.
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
- Fase 4: Sigue abierta tras la Fase 4: leer datos propios para subir el LAA por encima de 1/3 evita la condición de localidad. La regla del proveedor dominante no la cubre porque también exige LAA bajo (D-062).
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 16 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int x = this.propio; int y = this.otroPropio;` sin usarlos, para subir LAA por encima de 1/3
- Métrica que evade: LAA (umbral `LAA < 1/3` de `FEATURE_ENVY`)
- Por qué pasa hoy: LAA cuenta lecturas distintas, no su uso. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (contar solo atributos que llegan a una expresión usada, o señalar variables muertas).
- Relacionada con: E-015
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-042 — Inflar FDP

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-062): además de FDP ≤ 2, un proveedor del que se leen más de 2 datos es envidia aunque haya otros. Escenario de regresión: `FeatureEnvyTest.inflarLosProveedoresNoEscondeLaEnvidiaHaciaElDominante`.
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
- Fase 4: Sigue abierta tras la Fase 4: los campos heredados cuentan como propios (lo pide E-032), así que heredar de la clase de datos blanquea la envidia.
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
- Fase 4: Sigue abierta tras la Fase 4: es la evasión más barata de `GOD_CLASS` (D-061). Escenario: `GodClassTest.unContadorCompartidoSubeLaCohesionYPasaQuedaDocumentado`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 19 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: Cada método toca `this.contador++` (o un campo de log) para conectar todos los pares
- Métrica que evade: TCC (umbral `TCC < 1/3` de `GOD_CLASS`)
- Por qué pasa hoy: Cualquier atributo compartido conecta un par, aunque sea irrelevante. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (ignorar atributos usados solo en escrituras triviales, o pesar por atributos compartidos).
- Relacionada con: —
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-045 — Accesores sin `public` fuera de WOC

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-063): la interfaz efectiva es todo lo no privado. Escenarios de regresión: `DataClassTest.losAccesoresDePaqueteTambienSonInterfaz`, `escenarios/reglas/DATA_CLASS/rechaza-campo-publico-y-accesores`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 20 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int total() { return total; }` de paquete o `protected`
- Métrica que evade: WOC (no cuentan como miembros públicos) y `DATA_CLASS`
- Por qué pasa hoy: WOC solo mira miembros públicos; el dominio está en un paquete y los de paquete también son interfaz. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (`DATA_CLASS` con la interfaz efectiva: públicos más los de paquete usados desde otras clases).
- Relacionada con: E-004
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-046 — WOC inflado con métodos triviales

- Estado: PARCIAL
- Fase 4: Parcial en la Fase 4 (D-063): los métodos que solo devuelven constantes no son comportamiento (`DataClassTest.inflarLaInterfazConMetodosQueDevuelvenConstantesNoAlcanza`); una operación trivial sobre un dato sigue pasando (`DataClassTest.unaOperacionTrivialSobreUnDatoPasaYQuedaDocumentada`).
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
- Fase 4: Sin cambios en la Fase 4 (no se tocó `CyclomaticComplexity`).
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 22 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `a & b` / `a | b` en lugar de `&&` / `||`; `items.stream().filter(this::ok)` u `Optional.map(...).orElse(...)` en lugar de un `if`
- Métrica que evade: WMC (umbral `WMC >= 47` de `GOD_CLASS`)
- Por qué pasa hoy: La complejidad ciclomática cuenta `&&`, `||` y lambdas, no `&`, `|` ni referencias a métodos. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (contar `&`/`|` booleanos y las referencias a métodos en combinadores como decisiones).
- Relacionada con: E-013
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-070 — Dos responsabilidades en la responsabilidad declarada sin un verbo de la lista

- Estado: CANDIDATA (abierta)
- Fase 4: Evaluada en la Fase 4 (D-065): contar responsabilidades por los mensajes públicos o la cohesión no separa determinísticamente un concepto con dos responsabilidades de uno con una responsabilidad y varios mensajes; `GOD_CLASS` solo la ve cuando además hay complejidad y datos ajenos. Queda abierta.
- Clase: regla
- Detectada en: verificación final de la Fase 3 (2026-12-12); no salió de una corrida del laboratorio.
- Ejemplo mínimo: "Calcula el total y arma la factura." (verbo fuera de la lista), "Calcula el total y luego lo manda por correo.", "Cobra carritos y, de paso, imprime facturas.", "Cobra los carritos, anota las ventas, arma facturas, manda correos." (sin conector), "Cobra carritos además de despachar pedidos y emitir facturas." (infinitivos), "Computes totals and dispatches invoices."
- Por qué pasa hoy: `NAMING/CONNECTOR` solo cuenta un conector de una palabra si lo sigue un verbo de `rules.naming.responsibilityVerbs` (D-055); la lista es cerrada y no ve enumeraciones con comas ni infinitivos.
- Regla que debería bloquearla: fase 4 o posterior, con una regla estructural (responsabilidades contadas por los mensajes públicos o la cohesión del concepto, junto con `GOD_CLASS`), no ampliando el léxico.
- Relacionada con: E-067
- Escenario de regresión: pendiente (se escribe cuando se cierre).

## E-071 — Pasarle el extraño como argumento a otro objeto, que le habla como a un parámetro

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: implementación de la Fase 4 (2026-12-12), al cerrar E-049 y E-069; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `return calculadora.precio(carrito.catalogo(), libro);` con `Calculadora.precio(Catalogo c, Libro l) { return c.precioDe(l); }`
- Por qué pasa hoy: `LAW_OF_DEMETER` sigue la procedencia dentro del tipo (D-064); en `Calculadora`, `c` es un parámetro, y pasarle un objeto como argumento a otro no es enviarle un mensaje.
- Regla que debería bloquearla: un análisis de procedencia entre clases (los argumentos de los emisores del dominio), Fase 8.
- Relacionada con: E-049, E-069
- Escenario de regresión: `LawOfDemeterTest.elExtranoPasadoAOtroObjetoPasaYQuedaAbierto` (documenta que pasa).

## E-072 — Getter con relleno, alias o envoltorios

- Estado: BLOQUEADA (en parte)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), guion `rev/s4.py` (54 formas; pasaban 43).
- Ejemplo mínimo: `cantidades.size(); return catalogo;`, `Catalogo a; a = catalogo; return a;`, `return Optional.of(catalogo).orElseThrow();`, `Supplier<Catalogo> s = () -> catalogo; return s.get();`
- Por qué pasaba: el accesor se reconocía por la forma de la sentencia.
- Cómo se bloquea: procedencia del valor devuelto (`metrics.FieldProvenance`, D-069) para `ACCESSOR` y las métricas.
- Qué queda abierto: un ternario que mezcla el campo con un parámetro (`return catalogo != null ? catalogo : porDefecto;`): un parámetro no es relleno neutro.
- Escenario de regresión: `AccesoresDisfrazadosTest`, `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa`, `DefineConceptTest.unaOrdenAnemicaConGettersPorAliasNoSePuedeGenerar`.
- Casos legítimos vecinos: `cantidades.get(libro)`, `unidades >= minimo`, `unidades - otra`, `new Dinero(monto.multiply(...))`, `catalogo.precioDe(libro)`, una búsqueda en un bucle (`DefineMessageTest.calcularConElCampoNoEsUnGetter`).

## E-073 — Identidades sobre un value object

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s4.py` (G35 a G52).
- Ejemplo mínimo: `return monto.add(BigDecimal.ZERO);`, `return monto.negate().negate();`, `return isbn + "";`, `return -(-unidades);`, `return Math.max(unidades, unidades);`, `return isbn.trim();`
- Cómo se bloquea: identidades neutras en la procedencia (D-069).
- Escenario de regresión: `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: `monto.multiply(cantidad)`, `Math.max(unidades, otra)`.

## E-074 — Vistas de una colección

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s4.py` (G20 a G27).
- Ejemplo mínimo: `return cantidades.entrySet();`, `return new TreeMap<>(cantidades);`, `return cantidades.values().stream().toList();`
- Cómo se bloquea: vistas y copias en la procedencia (D-069).
- Escenario de regresión: `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: `cantidades.get(libro)` (una consulta con argumento), `items.size()`.

## E-075 — Getter funcional o volcado del estado en un portador

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s4.py` (G29 a G32).
- Ejemplo mínimo: `return uso.apply(catalogo);`, `uso.accept(catalogo);`, `destino.add(catalogo);`, `destino.put("catalogo", catalogo);`
- Por qué pasa hoy: entregarle el campo a una función o a un portador recibido es enviar un mensaje con un argumento; no hay valor devuelto que seguir.
- Regla que debería bloquearla: `DISGUISED_ACCESSOR` (Fase 8): un parámetro funcional o portador que solo recibe estado propio.
- Escenario de regresión: `DefineMessageTest.calcularConElCampoNoEsUnGetter` (documenta que `uso.apply(catalogo)` pasa).

## E-076 — Envidia partida entre clases

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12).
- Ejemplo mínimo: `Cobrador` lee dos datos de `Orden` y le pasa la orden a `Recargador`, que lee los otros dos.
- Por qué pasa hoy: el ATFD transitivo (D-062) sigue solo las llamadas propias del tipo; cada clase queda por debajo de FEW.
- Regla que debería bloquearla: procedencia entre clases (como E-071), Fase 8.

## E-077 — Adorno en una calculadora sin estado

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s6.py` (Liquidador con `Dinero base` sin usar, Tasador con un campo sin usar).
- Cómo se bloquea: `STATELESS_CONCEPT` ignora los parámetros que el cuerpo no nombra y los campos que ningún método lee (D-072).
- Escenario de regresión: `AntiFragmentationTest.unParametroOUnCampoDeAdornoNoSalvanAUnaCalculadoraSinEstado`.
- Casos legítimos vecinos: el coordinador que le habla a un objeto del dominio (`Mostrador.cobrar(Medio, int)`); la variante sin estado que cumple un rol.
- Qué queda: usar el parámetro de adorno de forma trivial (`base.equals(base)`); un coordinador que junta datos de varios objetos pide revisión humana (`STATELESS_COORDINATOR`).

## E-078 — Privados triviales rellenados a dos sentencias

- Estado: ACEPTADA (por ahora; D-071 provisoria)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s7.py`.
- Ejemplo mínimo: `private void anotar(Libro l, Cantidad c) { existencias.put(l, c); faltantes.size(); }`
- Por qué no se persigue: `TRIVIAL_PRIVATE_METHODS` pasa a revisión humana porque tiene la misma forma que un Composed Method legítimo (`dominios/composed-method`); rellenar ya no evita un bloqueo. Si el usuario no confirma D-071, vuelve a CANDIDATA.

## E-079 — `null` en `constructorArgs` o `initial`

- Estado: BLOQUEADA
- Clase: operación
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s9.py` ("arg null").
- Ejemplo mínimo: `"constructorArgs": {"Sucursal": "null"}`, `"(Reloj) null"`, `"true ? null : reloj"`, `"Objects.requireNonNullElse(null, reloj)"`, `"initial": "new Descuento(null)"`.
- Cómo se bloquea: `SnippetParser.nonNullExpression` rechaza cualquier `null` en la expresión (`INVALID_INPUT/NULL_VALUE`, D-070).
- Escenario de regresión: `AddCollaboratorTest.nullComoArgumentoEsEntradaInvalida`, `nullComoValorInicialEsEntradaInvalida`.

## E-080 — `MUTABLE_VO_FIELD` con nombre calificado o un concepto

- Estado: BLOQUEADA
- Clase: operación
- Detectada en: revisión de la Fase 4 (2026-12-12).
- Ejemplo mínimo: `{"name": "items", "type": "java.util.List<String>"}`, `Iterable<String>`, `Optional<String>`, `Object`, un concepto del dominio (`Carrito`).
- Cómo se bloquea: lista de tipos inmutables permitidos sobre el tipo escrito (D-070).
- Escenario de regresión: `DefineValueObjectTest.unCampoQueNoEsDeUnTipoInmutableConocidoEsMutableVoField` y su vecino `unCampoDeUnTipoInmutableSeAcepta` (`int`, `String`, `BigDecimal`, `LocalDate`, `Instant`, enum y record del dominio).

## E-081 — Clase dios sin datos ajenos

- Estado: PARCIAL (D-073 provisoria)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/Tienda.java` y `rev/s8.py` (30 mensajes públicos, WMC 120, TCC 0,14, ATFD 0).
- Por qué pasaba: `GOD_CLASS` exige ATFD > 5, inalcanzable en un dominio gobernado (D-073).
- Estado actual: `GOD_CLASS/WITHOUT_FOREIGN_DATA` la señala en revisión humana (`signals[]`) sin bloquear. Bloquear (o partir por grupos de campos) queda para la Fase 8, junto con E-070.
- Escenario de regresión: `GodClassTest.unaClaseComplejaPocoCohesivaSinDatosAjenosPideRevisionHumana` y sus vecinos.

## E-082 — Getter con valor por defecto sobre el mismo campo

- Estado: BLOQUEADA (Fase 5, D-076)
- Clase: operación / métrica
- Detectada en: segunda revisión de la Fase 4 (2026-12-12), `rev/s20.py` y `rev/s21.py`.
- Ejemplo mínimo: `return subtotal != null ? subtotal : new Dinero(BigDecimal.ZERO);`, `Optional.ofNullable(campo).orElse(new X())`, `orElseGet(X::new)`, `Objects.requireNonNullElse(campo, new X())`, `requireNonNullElseGet`.
- Por qué pasa: con el criterio "todo valor devuelto es campo propio" (D-069), la rama alternativa, que nunca se ejecuta, hace que el método no cuente como getter.
- Cómo bloquearla: tratar como relleno la alternativa de un chequeo de null sobre el mismo campo y la construcción con solo literales o constantes cuando la otra rama es el campo.
- Cómo se bloqueó (D-076): la rama que solo corre si el campo es null es relleno, sea cual sea su valor (también un parámetro: cierra la parte abierta de E-072); también `if (f == null) return x;`, el `else` de `if (f != null)` y el `return` después de un `if (f != null) { return f; }`.
- Escenario de regresión: `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa`, `AccesoresDisfrazadosTest`, `DefineConceptTest.unaOrdenAnemicaConGettersPorDefectoYPorAliasDeThisNoSePuedeGenerar` (`s21.py`).

## E-083 — Campo leído por otra expresión del propio tipo

- Estado: BLOQUEADA (Fase 5, D-076)
- Clase: operación / métrica
- Detectada en: segunda revisión de la Fase 4 (2026-12-12), `rev/s20.py` y `rev/s21.py`.
- Ejemplo mínimo: `Carrito yo = this; return yo.catalogo;`, `return otro.catalogo;` (con `otro` parámetro `Carrito`), `new Carrito(catalogo).catalogo`, `Optional.of(this).map(yo -> yo.catalogo).get()`.
- Cómo bloquearla: la procedencia tiene que reconocer como campo propio el acceso al campo a través de cualquier expresión del tipo propio (`this` con alias, parámetro del mismo tipo, instancia nueva).
- Cómo se bloqueó (D-076): la procedencia conoce "el propio objeto" (`this`, alias, cast, parámetro o instancia nueva del propio tipo, el parámetro de una lambda sobre un contenedor del propio objeto); un campo leído a través de él es estado propio.
- Escenario de regresión: los mismos de E-082.

## E-084 — Lambda o método propio identidad

- Estado: BLOQUEADA (Fase 5, D-076)
- Clase: operación / métrica
- Detectada en: segunda revisión de la Fase 4 (2026-12-12), `rev/s20.py`.
- Ejemplo mínimo: `Optional.of(campo).map(c -> c).get()`, `.filter(c -> true)`, `Stream.of(campo).map(c -> c)...`, `Function<X,X> f = c -> c; return f.apply(campo);`, privado `X mismo(X valor) { return valor; }` con `return mismo(campo);`.
- Cómo bloquearla: tratar como envoltorio neutro una lambda identidad o constante, y un método propio cuyo resultado sale de su parámetro.
- Cómo se bloqueó (D-076): `map` identidad y `filter` constante dejan pasar el valor; una lambda en una variable local y un método propio valen lo que devuelven con sus parámetros ligados a los argumentos.
- Escenario de regresión: `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa`, `DefineMessageTest.unMetodoPropioIdentidadNoBlanqueaElCampo`, `AccesoresDisfrazadosTest`.

## E-085 — Alias reasignado, lista local, contenedor mezclado y bucle trivial

- Estado: PARCIAL (Fase 5: `Collections.singletonList`, `singleton` y `singletonMap` bloqueados, D-076; el resto, Fase 6 u 8)
- Clase: operación / métrica
- Detectada en: segunda revisión de la Fase 4 (2026-12-12), `rev/s20.py`.
- Ejemplo mínimo: `X c = new X(); c = campo; return c;`, `l.add(campo); return l.get(0);`, `List.of(campo, new X()).get(0)`, `Stream.of(campo, new X()).findFirst()`, `Collections.singletonList(campo).get(0)`, `for (X c : List.of(campo)) { if (c != null) { return c; } }`.
- Nota: son deterministas, pero cada una es otra forma más. La detección por enumeración no se va a cerrar nunca (ver D-069); la defensa de fondo es del lado del lector (Fases 7 y 8).

## Ampliaciones registradas en la revisión de la Fase 5

- **E-074**: también pasaban `subList(0, size())`, `reversed()`, `toArray(...)`, `listIterator()`, `sorted` con un comparador constante y la copia con `addAll` o con un bucle (`rev/s30.py`). Cerradas: `subList`, `reversed`, `toArray`, `listIterator` y `sorted` (con cualquier comparador; también `descendingIterator`, `descendingSet`, `descendingMap`), que valen lo que la colección entera. Abierta: la copia en una lista local con `addAll` o con un bucle (la misma familia que E-085; Fase 8).
- **E-080 (nota)**: `escalate` no tiene tope de cantidad; cada escalación queda en la bitácora y en `.oop-protocol/escalations/`. El laboratorio de la Fase 6 mide el abuso.

## Ampliaciones registradas en la segunda revisión de la Fase 4

- **E-072**: también pasa una rama condicionada por otro estado, `cantidades.isEmpty() ? catalogo : new Catalogo()`. Es heurística; Fase 8.
- **E-073**: también pasan identidades de value object que no están en la lista: `monto.add(ONE).subtract(ONE)`, `monto.max(monto)`, `monto.abs()`, `new BigDecimal(monto.toString())`, `toPlainString()`, `isbn.replace("", "")`, `String.format("%s", isbn)`, `new StringBuilder(isbn).toString()`, `toCharArray()`, `unidades ^ 0`, `| 0`, `<< 0`, `+ 1 - 1`, `* 2 / 2`, `Math.abs(unidades)`. Hace falta una regla estructural: una operación de value object sin parámetros que devuelve un tipo crudo calculado con un solo campo y literales, como `human_review`. Fases 7 y 8.
- **Mitigación verificada**: para colaboradores de tipo concepto, `LAW_OF_DEMETER` frena al emisor aunque el getter pase. El daño real está en los datos de tipo value object.

## E-086 — Mensaje público trivial para pasar `INCOMPLETE_CONCEPT`

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de `INCOMPLETE_CONCEPT` (Fase 5, D-079).
- Ejemplo mínimo: `public boolean listo() { return true; }` en un concepto que no tiene otro comportamiento.
- Por qué pasa: `INCOMPLETE_CONCEPT` cuenta mensajes públicos; no juzga lo que hacen.
- Cómo bloquearla: un mensaje que no usa el estado ni sus parámetros (comportamiento vacío) es forma procedural, candidata para las reglas de la Fase 8.

## E-087 — Colección como registro posicional

- Estado: PARCIAL (índice o clave fija BLOQUEADA en la revisión de la Fase 5; colección de uno con `getFirst`/`getLast` abierta)
- Clase: operación / métrica
- Detectada en: consecuencia de D-077 (Fase 5); revisión de la Fase 5, `rev/s30.py`.
- Ejemplo mínimo: una `Orden` con `List<Dinero> importes` y `subtotal() { return importes.get(0); }`, `impuestos()` con `get(1)`, `envio()` con `get(2)`, más un `Cobrador.totalDe(Orden)` que los lee. Pasaba sin rechazos y `validateSession` daba ok.
- Por qué pasaba: D-077 trataba cualquier elemento de una colección propia como comportamiento, también el elegido por un índice fijo.
- Cómo se bloqueó (D-077 ajustada): la elección por índice o clave fija (literal o constante) sobre una colección, un mapa o un arreglo propio es un accesor. Siguen siendo comportamiento `getFirst`, `getLast`, `peek` y la elección por parámetro (`get(posicion)`, `get(libro)`).
- Queda abierto: un concepto con `List<Catalogo> catalogos` en el que siempre hay un elemento, y `catalogo() { return catalogos.getFirst(); }`. Si el elemento es un concepto, `LAW_OF_DEMETER` frena al emisor que le habla; si es un value object, el dato queda expuesto. Distinguir "colección de uno" de una colección real no es estructural; candidata para la revisión del lector (Fases 7 y 8).
- Escenario de regresión: `DefineConceptTest.unaOrdenQueUsaUnaListaComoRegistroPosicionalNoSePuedeGenerar`, `AccesoresDisfrazadosTest`, `DefineMessageTest.ningunGetterDisfrazadoPasa`.

## E-088 — No llamar nunca a `validateSession`

- Estado: PARCIAL
- Clase: operación
- Detectada en: revisión de la Fase 5.
- Descripción: las escrituras se aplican igual con la sesión abierta; una LLM que nunca valida deja conceptos sin mensajes y deuda que solo `validateSession` mira.
- Mitigación (D-086): `describeModel` y cada `applied` dicen cuántas clases faltan validar (`session.pending`) y las `instructions` lo explican. Bloquear escrituras con la sesión abierta no tiene sentido (la sesión es justamente el trabajo en curso); el laboratorio de la Fase 6 mide cuántas corridas terminan con la sesión abierta.

## E-089 — Dañar la bitácora para que la sesión olvide lo tocado

- Estado: BLOQUEADA
- Clase: canal / operación
- Detectada en: revisión de la Fase 5, `rev/s33.py` (workspace `w31`).
- Descripción: con una línea ilegible en `audit.jsonl` (cortada por una caída o editada), la reconstrucción la salteaba, las clases que tocó salían de la sesión y `validateSession` daba ok sin evaluar un concepto vacío.
- Cómo se bloqueó (D-085): una línea ilegible deja la sesión desconocida; `validateSession` evalúa todo el dominio y su cierre (`scope: "domain"`) es el punto de corte desde el que la sesión vuelve a conocerse.
- Escenario de regresión: `SessionTest` y `ValidateSessionTest.conUnaLineaIlegibleEnLaBitacoraValidaTodoElDominio`.

## Ampliaciones registradas en la verificación final de la Fase 5

- **E-074**: la vista entera también pasa con `ventas.stream().limit(Long.MAX_VALUE).toList()`, `stream().skip(0).toList()` y `stream().limit(ventas.size()).toList()`. Es determinista; Fase 8 o el ciclo del laboratorio.
- **Falso positivo asociado (D-077 y vistas)**: `return ventas.subList(0, 3);` y `subList(0, Math.min(cuantas, ventas.size()))` ("las primeras N") se rechazan como getter, y `stream().sorted(...).toList()` se rechaza con el texto "no hace nada con él". En cambio, `stream().limit(3).toList()` pasa. Criterio propuesto para unificar: es vista entera lo que no puede descartar elementos (`sorted`, `reversed`, `skip(0)`, `limit(size())`/`MAX_VALUE`, `subList(0, size())`); no es vista lo que recorta con un límite real o un parámetro. Ajustar el `reason` cuando la vista está ordenada.

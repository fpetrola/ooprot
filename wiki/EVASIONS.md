# Catálogo de evasiones (leaks de OOP)

Un **leak de OOP** es código que el protocolo aceptó y que un programador OOP con experiencia reconoce como procedural o como una evasión del perfil. Este catálogo lo alimenta el laboratorio (plan, §8): cada leak se cataloga, se reproduce con un escenario de regresión y se usa para endurecer el protocolo. Un **falso positivo** (diseño legítimo rechazado) se trata con el mismo ciclo y la misma seriedad.

Clases de leak:

| Clase | Ejemplo | Cómo se corrige |
|---|---|---|
| **regla** | `ClienteId` con un `String` adentro, usado para buscar al `Cliente` | Regla nueva o refinada |
| **operación** | Una operación permite generar algo que ninguna regla mira | Precondición o restricción del esquema de la operación |
| **canal** | El agente escribe el archivo sin pasar por el MCP | Configuración del entorno; en una etapa futura, guardas y `check` |

Estados: `CANDIDATA` → `REPRODUCIDA` (escenario en rojo, grupo `leak-abierto`) → `BLOQUEADA` (escenario en verde, grupo por defecto). También `REABIERTA` y `ACEPTADA` (no es leak; la razón queda en `DECISIONS.md`).

Los candidatos iniciales (E-001 a E-024, plan §8.7) están cargados desde la Fase 6, cada uno con su escenario cuando las operaciones permiten escribirlo. Cada regla nueva agrega aquí su "evasión más barata". Las corridas del laboratorio (`lab/corridas/`) cargan sus leaks desde E-090.

Estados y suites (Fase 6, D-089): una entrada `BLOQUEADA` nombra en "Escenario de regresión" un escenario o un test JUnit que existe; si es un escenario de `escenarios/evasiones/`, corre en `EvasionesBloqueadasTest`. Una `REPRODUCIDA` nombra un escenario de `escenarios/evasiones/` que espera el rechazo que el protocolo todavía no da: corre en `LeaksAbiertosTest` (grupo `leak-abierto`, rojo a propósito). Una `PARCIAL` puede nombrar las dos cosas: "Escenario de regresión" (la parte bloqueada, grupo por defecto) y "Escenario abierto" (la parte que todavía pasa, `leak-abierto`). Un **falso positivo** se cataloga igual que un leak: su escenario espera `applied`. `CatalogoDeEvasionesTest` mantiene sincronizados este archivo y el corpus.

**Cierre de la versión (tramo 8g, 2026-12-14).** El usuario cerró la versión con los tramos 8a, 8b y 8g de la Fase 8 (más el tramo de reconocimiento por texto, D-152 y D-153). Los tramos 8c a 8f no se implementan en esta versión: las entradas que el plan les asignaba (familias C a F de la sección 8.2: E-006, E-007, E-008, E-011, E-016, E-021, E-034 a E-037, E-041, E-044, E-046 a E-048, E-061, E-062, E-064, E-065, E-070, E-071, E-076, E-081, E-086, E-097, E-115, E-128, E-142, E-143, E-145, E-147 a E-149) llevan **siguiente versión** en el índice y un campo "Versión" en su entrada. Su estado no cambia: siguen siendo leaks abiertos (o parciales) y sus escenarios siguen en `leak-abierto`. Las abiertas que dejaron 8a, 8b y el tramo de texto (E-150 a E-152, E-156, E-158 a E-164, E-166 a E-168) también quedan para la siguiente versión. E-078 pasó a `ACEPTADA` definitiva (D-141).

## Índice de evasiones

| Id | Título | Estado | Regla |
|---|---|---|---|
| E-001 | Id encubierto en un value object (`ClienteId`) y sus renombres (`Legajo`, `Credencial`, `Ticket`, `CarritoId`) | BLOQUEADA | `DISGUISED_IDENTITY` (`IDENTITY_TOKEN`, `REFERENCE_BY_VALUE`), heurística por puntaje, Fase 7 (D-123, D-125) |
| E-002 | `Map<XId, X>` o registro por clave | BLOQUEADA | clave primitiva: `PRIMITIVE_COLLABORATOR`; cualquier clave que no sea un objeto del dominio por referencia: `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (Fase 7) |
| E-003 | Búsqueda por id dentro del dominio (`stream().filter`, `for`+`if`), por posición o por nombre; el mensaje que crea y devuelve un id | PARCIAL | `INTERNAL_LOOKUP_AS_COLLABORATION` (`SELECTION_BY_VALUE`, `SELECTION_BY_POSITION`, `RETURNS_TOKEN`), Fase 7 (D-127, D-130); variantes abiertas (Fase 8): E-142, E-143, E-145, E-147, E-148, E-149 |
| E-004 | Getter disfrazado (`darTotal`, `total()`, variable intermedia) | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` por procedencia (D-069); las formas que la procedencia no enumera dan las señales de `DISGUISED_ACCESSOR` (tramo 8b, D-150) |
| E-005 | Setter disfrazado (`cambiarPrecio(p) { precio = p; }`) y setter fluido | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` (D-058) |
| E-006 | Service/Manager renombrado con un sustantivo (`Calculador`, `Cobranza`) | PARCIAL | `ANTI_FRAGMENTATION/STATELESS_CONCEPT` con datos sueltos (D-072); sobre value objects, abierta (Fase 8); **siguiente versión** (tramo 8e) |
| E-007 | DTO disfrazado de value object (varios campos, una operación trivial) | REPRODUCIDA | `DATA_BAG`/`DATA_CLASS`, Fase 8; **siguiente versión** (tramo 8c) |
| E-008 | `Map<String, Object>`, `Object[]`, `List<Object>` como bolsa de datos | PARCIAL | como colaborador: `PRIMITIVE_COLLABORATOR`; en locales y retornos: `DATA_BAG`, Fase 8; **siguiente versión** (tramo 8c) |
| E-009 | Código de tipo en un `String` o un entero comparado en cadena (`if`/`switch`) | BLOQUEADA | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` (tramo 8a, D-138); con un entero contra literales, señal |
| E-010 | Ternarios anidados o mapa de funciones en lugar del `switch` | PARCIAL | `TYPE_DISPATCH` (`DISCRIMINATOR_CHAIN`, `FUNCTION_MAP`, tramo 8a); con un entero contra literales, señal (D-138) |
| E-011 | Métodos estáticos utilitarios, incluidas las "fábricas" con lógica de negocio | REPRODUCIDA | `STATIC_UTILITY`, Fase 8; **siguiente versión** (tramo 8c) |
| E-012 | Preguntar el tipo con un mensaje (`esTarjeta()`) y ramificar | BLOQUEADA | `TYPE_DISPATCH/FLAG_BRANCH` (tramo 8a, P-25); la bandera calculada desde un texto en un value object, E-150 |
| E-013 | Repartir un método procedural en privados para bajar las métricas | BLOQUEADA | `FEATURE_ENVY` con ATFD transitivo (D-062) |
| E-014 | Cadena de getters partida en variables locales | BLOQUEADA | `LAW_OF_DEMETER/MESSAGE_TO_STRANGER`, determinística |
| E-015 | Pasar los datos ajenos como parámetros sueltos para esquivar Feature Envy | BLOQUEADA | `FEATURE_ENVY` sobre el emisor que desarma al dueño de los datos |
| E-016 | Lógica inyectada como `Function`/`Supplier` colaboradora | REPRODUCIDA | `PRIMITIVE_COLLABORATOR` ampliada, Fase 8; **siguiente versión** (tramo 8c) |
| E-017 | Devolver la colección interna (o una vista entera) para que el emisor opere sobre ella | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` por procedencia (D-069, D-088) |
| E-018 | Identidad reconstruida con `hashCode`, `toString` o posición | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (Fase 7) |
| E-019 | Repositorio renombrado (`Directorio`, `Registro`, `Padron`) | PARCIAL | `INTERNAL_LOOKUP_AS_COLLABORATION` (`MAP_BY_KEY`, `SELECTION_BY_VALUE`), Fase 7 (D-130, D-133); las búsquedas de E-142, E-148 y E-149 adentro de un `Padron`, abiertas (Fase 8) |
| E-020 | Escritura directa sin pasar por el MCP (canal) | CANDIDATA | configuración del sandbox (Fase 6, verificación manual pendiente); guardas, Fase 11 |
| E-021 | Rol con dos implementadores triviales para pasar `SINGLE_IMPLEMENTOR_ROLE` | PARCIAL | el que lanza `UnsupportedOperationException`: `PRECONDITION_FAILED/REFUSED_MESSAGE` (D-105); el trivial, heurístico (Fase 8); **siguiente versión** (tramo 8e) |
| E-022 | Pedir exposición "porque el test lo necesita" | CANDIDATA | proceso: `escalate`; `exposeForBoundary` solo en frontera, Fase 10 |
| E-023 | Operación trivial para pasar `EMPTY_VALUE_OBJECT` | BLOQUEADA | `EMPTY_VALUE_OBJECT/NO_REAL_OPERATION`: comparación, conversión y, desde la Fase 7, dato derivado trivial (D-124); la operación de formato que queda, E-128 |
| E-024 | Abuso de `escalate` para no modelar | CANDIDATA | proceso: se cuenta por corrida |
| [E-025](#e-025--inyección-de-código-con-escapes-unicode) | Inyección de código con escapes Unicode | BLOQUEADA | `INVALID_INPUT/UNICODE_ESCAPE`, determinística |
| E-026 | Getter con paréntesis | BLOQUEADA | `metrics.Accessor` ampliado (D-058); lo usan `FEATURE_ENVY` y `DATA_CLASS` |
| E-027 | Getter con un parámetro ignorado | BLOQUEADA | `metrics.Accessor` ampliado (D-058); lo usan `FEATURE_ENVY` y `DATA_CLASS` |
| E-028 | Getter con variable intermedia | BLOQUEADA | `metrics.Accessor` por procedencia (D-058, D-069); lo usan `FEATURE_ENVY` y `DATA_CLASS` |
| E-029 | Getter que envuelve el campo | BLOQUEADA | `metrics.Accessor` por procedencia (`FieldProvenance`, D-069) |
| E-030 | Setter fluido | BLOQUEADA | `metrics.Accessor` ampliado (D-058) |
| E-031 | Setter con envoltorio, operador compuesto o dos parámetros | PARCIAL | `metrics.Accessor` (D-058): envoltorio y dos parámetros bloqueados; el operador compuesto (`+=`) es comportamiento, ACEPTADA |
| E-032 | Getter de un campo heredado | BLOQUEADA | `metrics.Accessor` con campos heredados (D-058) |
| E-033 | Getter delegado (también `return x();` en records y `name()`/`ordinal()` en enums) | CANDIDATA (abierta) | sin regla; un getter delegado es un mensaje (D-058); el lector que decide con lo que devuelve da `DISGUISED_ACCESSOR/ASKED_AND_DECIDED` (tramo 8b) |
| E-034 | Llamada a través de un rol (interfaz) (**prioritaria**) | CANDIDATA (abierta) | las formas directas, cerradas en la Fase 9a (E-106, E-108); queda la métrica: ATFD, LAA y FDP no ven a través del rol; **siguiente versión** (tramo 8f) |
| E-035 | Datos empaquetados en un portador para leerlos afuera | CANDIDATA (abierta) | sin regla; evade ATFD; se cierra en la Fase 8; **siguiente versión** (tramo 8c) |
| E-036 | Reenvío estático | CANDIDATA (abierta) | sin regla; evade ATFD; se cierra en la Fase 8; **siguiente versión** (tramo 8c) |
| E-037 | Campos estáticos mutables | CANDIDATA (abierta) | sin regla; evade ATFD, LAA; se cierra en la Fase 8; **siguiente versión** (tramo 8c) |
| E-038 | Código en clases anónimas, locales o anidadas (**prioritaria**) | BLOQUEADA | métricas (D-049) y reglas de cuerpo sobre todo el código del tipo |
| E-039 | Lógica en inicializadores de campo o bloques de inicialización (**prioritaria**) | BLOQUEADA | métricas (D-049) y reglas de cuerpo sobre todo el código del tipo |
| E-040 | Partir la envidia en varios métodos (**prioritaria**) | BLOQUEADA | `FEATURE_ENVY`: ATFD sigue las llamadas propias (D-062) |
| E-041 | Relleno de LAA con lecturas propias | CANDIDATA (abierta) | `FEATURE_ENVY` con proveedor dominante la frena en parte (D-062); pesar las lecturas propias triviales, Fase 8; **siguiente versión** (tramo 8f) |
| E-042 | Inflar FDP | BLOQUEADA | `FEATURE_ENVY`: proveedor dominante (D-062) |
| E-043 | Herencia como blanqueo | CANDIDATA (abierta) | los campos heredados cuentan como propios; regla de herencia, Fase 9 |
| E-044 | TCC cosmético | CANDIDATA (abierta) | evasión más barata de `GOD_CLASS` (D-061); pesar los atributos por uso, Fase 8; **siguiente versión** (tramo 8f) |
| E-045 | Accesores sin `public` fuera de WOC | BLOQUEADA | `DATA_CLASS` con la interfaz efectiva (D-063) |
| E-046 | WOC inflado con métodos triviales | PARCIAL | `DATA_CLASS` (D-063): constantes bloqueadas; operaciones triviales sobre un dato, abiertas; **siguiente versión** (tramo 8f) |
| E-047 | WMC rebajado con operadores y combinadores | CANDIDATA (abierta) | sin cambio en la Fase 4; `CyclomaticComplexity`, Fase 8; **siguiente versión** (tramo 8f) |
| E-048 | Concepto disfrazado de value object para tener colaboradores primitivos — evasión más barata de `PRIMITIVE_COLLABORATOR` | PARCIAL | la parte de identidad (el id crudo de un concepto dentro de un value object): `DISGUISED_IDENTITY/RAW_REFERENCE` (Fase 7); el texto sin afijo que solo se llama como el concepto, señal (D-132); el `equals` que no compara valores, abierta (Fase 8); **siguiente versión** (tramo 8c) |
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
| E-059 | Pregunta de tipo sin construcción prohibida (`toString().startsWith(...)`, `catch (ClassCastException)`, oráculo `new EsTarjeta().equals(m)`, `ordinal()`) | BLOQUEADA | `BODY_SUBSET` (`CLASS_CAST_CATCH`, `TEXT_OF_AN_OBJECT`, `ENUM_ORDINAL`, tramo 8a, D-139); el oráculo, `EQUALS_NEW_OBJECT` o `TYPE_DISPATCH/IMPLEMENTOR_EQUALITY` |
| E-060 | `import static java.lang.System.out` para no escribir `System` | BLOQUEADA | `BODY_SUBSET` (D-055) |
| E-061 | Tipos portadores fuera de la lista (`List` crudo, `Properties`, `AtomicBoolean`, `Date`, `URI`, `Path`...) | PARCIAL | `PRIMITIVE_COLLABORATOR` (D-048, D-055); **siguiente versión** (tramo 8c) |
| E-062 | Concepto genérico instanciado con primitivos (`Caja<T>` con `T valor`, usado como `Caja<String>`) | CANDIDATA (abierta) | revisada en la Fase 7: no es de identidad (no hay búsqueda ni referencia por valor); refinamiento de `PRIMITIVE_COLLABORATOR`, Fase 8; **siguiente versión** (tramo 8c) |
| E-063 | Heredar de una colección del JDK (`extends HashMap<String, Object>`) | BLOQUEADA | `PRIMITIVE_COLLABORATOR/COLLECTION_SUPERTYPE` (D-055) |
| E-064 | Enum singleton como bolsa de estado (`enum Registro { INSTANCIA; private final Map<...> datos; }`) | CANDIDATA (abierta) | revisada en la Fase 7: no es de identidad; `STATELESS_CONCEPT`/`DATA_BAG`, Fase 8; **siguiente versión** (tramo 8c) |
| E-065 | Campos públicos en un value object o privados de un anidado leídos desde el principal | PARCIAL | `DATA_CLASS/PUBLIC_FIELD` (D-063) para campos no privados; privados de un anidado leídos desde el principal, abiertos; **siguiente versión** (tramo 8c) |
| E-066 | Variantes del léxico de `NAMING`: plural, dígitos, mayúsculas, pegado, prefijo, palabra interna, siglas (`CarritoServices`, `CarritoService2`, `CARRITOSERVICE`, `Carritoservice`, `ServiceCarrito`, `CarritoSvc`, `CarritoBO`) | PARCIAL | `NAMING` (D-055) |
| E-067 | Homoglifos y responsabilidades vacías o con conectores cortos (`CarritoSеrvice` con `е` cirílica; "Hace su trabajo."; "y", ";") | BLOQUEADA | `NAMING` (D-055) |
| E-068 | Una escritura que cambia el estereotipo de una clase deja sin evaluar a quien le habla por una cadena | BLOQUEADA | `LAW_OF_DEMETER` + alcance de la etapa `rules` (D-051) |
| E-069 | Blanquear al extraño con un método propio que lo devuelve o lo recibe con una lambda (`yo(carrito.catalogo()).precioDe(l)`, `con(carrito.catalogo(), c -> c.precioDe(l))`, `map(this::suCatalogo)`) | BLOQUEADA (reabierta y cerrada en la revisión) | `LAW_OF_DEMETER` (D-064, D-075): el resultado de un mensaje propio o de `this::m` vale lo peor que devuelve |
| E-070 | Dos responsabilidades en la responsabilidad declarada sin un verbo de la lista | CANDIDATA (abierta) | evaluada con `GOD_CLASS` (D-065): sin regla estructural determinista todavía; **siguiente versión** (tramo 8f) |
| E-071 | Pasarle el extraño como argumento a otro objeto, que le habla como a un parámetro — evasión más barata que deja `LAW_OF_DEMETER` | CANDIDATA (abierta) | sin regla; candidata para un análisis entre clases de la procedencia (Fase 8); **siguiente versión** (tramo 8f) |
| E-072 | Getter con relleno, alias o envoltorios (`cantidades.size(); return catalogo;`, `Optional.of(c).get()`, `try { return c; } finally {}`) | BLOQUEADA (en parte) | `ACCESSOR` y métricas por procedencia (D-069); el ternario con un parámetro (`c != null ? c : porDefecto`) se cerró con D-076; queda abierta la rama condicionada por otro estado: límite documentado en el tramo 8b (heurística sin señal propia) |
| E-073 | Identidades sobre un value object (`monto.add(ZERO)`, `negate().negate()`, `x + 0`, `Math.max(x, x)`, `toString()`, `trim()`) | BLOQUEADA | `ACCESSOR` por procedencia (D-069); las identidades fuera de la lista (`abs()`, `+ 1 - 1`, `new BigDecimal(m.toString())`) dan `DISGUISED_ACCESSOR/RAW_DERIVATION` (tramo 8b) |
| E-074 | Vistas de una colección (`entrySet()`, `keySet()`, `values()`, `stream().toList()`, `new TreeMap<>(m)`, `collect(toMap(...))`) | BLOQUEADA (en parte) | `ACCESSOR` por procedencia (D-069); es vista entera lo que no puede descartar elementos: `sorted`, `reversed`, `skip(0)`, `limit(size())`/`MAX_VALUE`, `subList(0, size())` (D-088); la copia en una colección local con `addAll`, con un `for` sin condición o con `forEach(copia::add)` (tramo 8b, D-148); la colección entera transformada con `map`, E-091 |
| E-075 | Getter funcional (`uso.apply(campo)`, `uso.accept(campo)`) o volcar el estado en un portador (`destino.add(campo)`, `destino.put("k", campo)`) | BLOQUEADA (en su núcleo, tramo 8b) | `PRECONDITION_FAILED/ACCESSOR`, getter por argumento (D-148, P-29); el portador con valores calculados, `DATA_BAG/OUT_PARAMETER` (tramo 8c) |
| E-076 | Envidia partida entre clases (cada clase lee pocos datos ajenos) | CANDIDATA (abierta) | ATFD transitivo solo dentro del tipo (D-062); Fase 8; **siguiente versión** (tramo 8f) |
| E-077 | Adorno en una calculadora sin estado (parámetro o campo del dominio que no se usa) | BLOQUEADA | `ANTI_FRAGMENTATION/STATELESS_CONCEPT` (D-072) |
| E-078 | Privados triviales rellenados a dos sentencias | ACEPTADA (definitiva, D-141) | `TRIVIAL_PRIVATE_METHODS` queda en revisión humana (D-071, definitiva): rellenar no gana nada |
| E-079 | `null` en `constructorArgs` o `initial`, también envuelto | BLOQUEADA | `INVALID_INPUT/NULL_VALUE` (D-070) |
| E-080 | `MUTABLE_VO_FIELD` con nombre calificado, genérico, `Iterable` o un concepto del dominio | BLOQUEADA | lista de permitidos (D-070); nota: `escalate` no tiene tope de cantidad (D-080) |
| E-081 | Clase dios sin datos ajenos | PARCIAL | `GOD_CLASS/WITHOUT_FOREIGN_DATA` en revisión humana (D-073, provisoria); bloquear queda para la Fase 8; **siguiente versión** (tramo 8f) |
| E-082 | Getter con valor por defecto sobre el mismo campo (`f != null ? f : new X()`, `orElse`, `requireNonNullElse`) | BLOQUEADA | `ACCESSOR` por procedencia (D-076) |
| E-083 | Campo leído por otra expresión del propio tipo (`yo.catalogo` con `yo = this`, `otro.catalogo`, `new Carrito(c).catalogo`) | BLOQUEADA | `ACCESSOR` por procedencia (D-076) |
| E-084 | Lambda o método propio identidad (`map(c -> c)`, `filter(c -> true)`, `mismo(campo)`) | BLOQUEADA | `ACCESSOR` por procedencia (D-076) |
| E-085 | Alias reasignado, lista local, contenedor mezclado y bucle trivial | PARCIAL | `singletonList` y parecidos bloqueados (D-076); la lista local llenada con el campo (`l.add(campo); return l.get(0);`), bloqueada (tramo 8b, D-148); el resto, límite documentado |
| E-086 | Mensaje público trivial para pasar `INCOMPLETE_CONCEPT` (`public boolean listo() { return true; }`) | REPRODUCIDA | evasión más barata de `INCOMPLETE_CONCEPT` (D-079); Fase 8 (forma procedural); **siguiente versión** (tramo 8e) |
| E-087 | Colección como registro posicional (`importes.get(0)` = subtotal, `get(1)` = impuestos; o una colección de uno leída con `getFirst`) | PARCIAL | índice o clave fija: BLOQUEADA (`ACCESSOR`, D-077 ajustada); `getFirst`/`getLast` sobre una colección de uno: límite documentado en el tramo 8b (si el elemento es un concepto, el lector que decide con lo que le pide da `ASKED_AND_DECIDED`) |
| E-088 | No llamar nunca a `validateSession` | PARCIAL | la sesión es visible en `describeModel` y en cada `applied` (D-086); medida en la corrida simulada de la Fase 6: cerrarla no habría visto ningún leak |
| E-089 | Dañar una línea de la bitácora para que la sesión olvide lo tocado | BLOQUEADA | la sesión queda desconocida y `validateSession` evalúa todo el dominio (D-085) |
| E-090 | Identificador crudo de un concepto dentro de un value object (`Item(String isbn, int cantidad)`) | BLOQUEADA | `DISGUISED_IDENTITY/RAW_REFERENCE` (Fase 7) |
| E-091 | La colección entera transformada elemento por elemento y devuelta (`map(item -> item.toString()).toList()`) | PARCIAL | convertida a texto: `PRECONDITION_FAILED/ACCESSOR`; con un cálculo: `DISGUISED_ACCESSOR/WHOLE_STATE_MAPPED`, señal (tramo 8b, D-148, D-150) |
| E-092 | Value object cuya única operación compara un campo con un parámetro (`Libro.tieneIsbn(Isbn)`) | BLOQUEADA | `EMPTY_VALUE_OBJECT/NO_REAL_OPERATION` ("comparación con un parámetro", D-124) |
| E-093 | Falso positivo: un concepto no puede cambiar un estado propio que es un value object (campos siempre `final`) | CERRADA | el estado interno con `initial` no es `final` (D-091, decisión del usuario); caso legítimo L-015 y L-016 |
| E-094 | Falso positivo: el mensaje que avanza el estado y devuelve el valor nuevo se rechazaba como getter | CERRADA | decisión del usuario (D-141); tramo 8b (D-147): ya no es accesor; L-035 |
| E-095 | Código de tipo ordinal con constantes con nombre y aritmética sobre el código (`EstadoEnvio(int etapa)`, `siguiente.etapa != etapa + 1`) | BLOQUEADA | `TYPE_CODE/ORDINAL_CONSTANTS`, `error` con la salida `replaceTypeCodeWithState` (D-090, D-115); la fábrica con el constructor acotado y el campo de adorno, tramo 8a (D-136); lo que queda (T6, T11, T14), E-152 |
| E-096 | Falso positivo de `TYPE_CODE`: un entero con constantes que es una cantidad (`Descuento.aplicadoA`: `importe * porcentaje / 100`) | CERRADA | `TYPE_CODE` no señala el código que entra en aritmética con un parámetro o un valor externo (D-090) |
| E-097 | Estado muerto: un colaborador que ningún mensaje usa (`Envio.repartidor`) | CANDIDATA | señal para la Fase 8 (forma procedural: estado que solo se guarda); **siguiente versión** (tramo 8e) |
| E-098 | `null` en el estado reasignable (`estado = null`, `(Estado) null`, ternario, local) | BLOQUEADA | `BODY_SUBSET/NULL_VALUE` sobre asignaciones a campos propios (D-093) |
| E-099 | Setter disfrazado sobre el estado reasignable: guarda de null, relleno, `Optional.of(e).get()`, ternario igual, alias, lambda, `forEach` | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` por procedencia (D-093) |
| E-100 | Setter con un efecto o una guarda real (`estado = e; pasos.add(e)`, `if (pasos.contains(e)) throw ...; estado = e`) | PARCIAL | `DISGUISED_ACCESSOR/SETTER_WITH_EFFECT`, señal (tramo 8b) |
| E-101 | Setter desde un dato crudo (`estado = new Estado(nombre)`) | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR`: construir el tipo del campo con los parámetros tal cual (D-126) |
| E-102 | Copiar el estado de otra instancia del propio tipo (`estado = otro.estado`) | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` (D-093) |
| E-103 | Rol con un solo implementador ("por las dudas") o puerto autodeclarado | BLOQUEADA | `SINGLE_IMPLEMENTOR_ROLE` al cerrar la sesión; `PORT_NOT_APPROVED` (D-097, D-098) |
| E-104 | Rol marcador, sin mensajes | BLOQUEADA | `INVALID_INPUT/MARKER_ROLE` (D-099) |
| E-105 | Despacho por tipo sobre los implementadores de un rol (`instanceof`, `switch` por patrón, `getClass`, `equals` con un implementador) | BLOQUEADA | `BODY_SUBSET`; la igualdad con un implementador sin `equals` propio, `BODY_SUBSET/EQUALS_NEW_OBJECT` (D-119); con `equals` propio, `TYPE_DISPATCH/IMPLEMENTOR_EQUALITY` (tramo 8a) |
| E-106 | Rol con un getter (`String nombre()`, `getNombre()`) | PARCIAL | `PRECONDITION_FAILED/ROLE_ACCESSOR`, `RESERVED_SELECTOR` (D-099); el getter de un value object del dominio usado para decidir, `DISGUISED_ACCESSOR/ASKED_AND_DECIDED`, señal (tramo 8b) |
| E-107 | Bandera de tipo en el rol (`boolean esTarjeta()` contestado con una constante) | PARCIAL | señal `TYPE_FLAG/CONSTANT_ANSWER` (D-104, definitiva); el consumidor, `TYPE_DISPATCH/FLAG_BRANCH` (P-25); la bandera calculada que siempre da lo mismo, límite documentado |
| E-108 | Implementadores que son DTO (cumplen el rol devolviendo su campo) | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` en las implementaciones (D-100); el relleno con el neutro del dominio (`sumar(Dinero.CERO)`), plegado (tramo 8b, D-149) |
| E-109 | Setter lavado por una transición (`etapa = etapa.luego(nueva)` con `luego` que devuelve su parámetro) | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` (devolver tal cual un parámetro del tipo propio o del rol) y `LAW_OF_DEMETER` (la transición con un argumento del tipo del campo no se exime) (D-102) |
| E-110 | `ROLE_ACCESSOR` evadido escribiendo el tipo de otra forma (`java.lang.Double`, `Optional<String>`, `List<String>`, `LocalDate`, `boolean[]`) | BLOQUEADA | `PRECONDITION_FAILED/ROLE_ACCESSOR` por la forma del tipo (D-103) |
| E-111 | Etiqueta de tipo con un parámetro de adorno (`String nombre(Dinero x) { return "tarjeta"; }`) | BLOQUEADA | señal `TYPE_FLAG/TYPE_LABEL` (D-119); el despacho del consumidor, `TYPE_DISPATCH/LABEL_COMPARISON` (tramo 8a) |
| E-112 | `TYPE_FLAG` evadido por la forma de la constante (cast, `Boolean.valueOf`, `this != null`, local, bloque, privado...) | BLOQUEADA | plegadas por `TYPE_FLAG` (D-104); la lambda inmediata y `List.of().isEmpty()`, desde el tramo 8a (D-137) |
| E-113 | Etiqueta de tipo como value object constante (`categoria()` y `equals(Categoria.TARJETA)`) | PARCIAL | del lado del rol, señal `TYPE_FLAG/TYPE_LABEL` (D-119); el consumidor, señal `TYPE_DISPATCH/LABEL_COMPARISON` (tramo 8a): el refactoring no pliega la prueba |
| E-114 | Getter por callback en un rol (`aceptar(Consumer<Object> f)` con `f.accept(reserva)`) | BLOQUEADA | `PRECONDITION_FAILED/ACCESSOR` en `addImplementor`, getter por argumento (tramo 8b, D-148) |
| E-115 | Rol dios (doce mensajes) sin señal | REPRODUCIDA | Fase 8; **siguiente versión** (tramo 8f) |
| E-116 | Rol con datos por caso generado por `replaceTypeCodeWithState` (`String nombre()`, `int codigo()`) | BLOQUEADA | `PRECONDITION_FAILED/ROLE_ACCESSOR` sobre el rol generado (D-111) |
| E-117 | Estado que rechaza el mensaje generado por `replaceTypeCodeWithState` (`UnsupportedOperationException`) | BLOQUEADA | `PRECONDITION_FAILED/REFUSED_MESSAGE` sobre los cuerpos generados (D-111) |
| E-118 | Etiqueta de tipo con la constante armada (`return "tar" + "jeta";`) | BLOQUEADA | `TYPE_LABEL` con el plegado de `ConstantAnswer` (D-137), tramo 8a |
| E-119 | El código de tipo de E-095 comparado con `!Objects.equals(a, b)` o `!Integer.valueOf(a).equals(b)` | BLOQUEADA | `TYPE_CODE`: `Objects.equals`, `a.equals(b)` e `Integer.valueOf(a).equals(b)` (D-136), tramo 8a |
| E-120 | El código de tipo de E-095 comparado con `Integer.compare(...) < 0 \|\| > 0` o `Long.compare(...) != 0` | BLOQUEADA | `TYPE_CODE`: `compare` de `Integer`, `Long`, `Short`, `Byte` o `Character` contra un literal con cualquier comparación (D-136), tramo 8a |
| E-121 | El código de tipo de E-095 comparado con `Integer.signum(a - b - 1) != 0` | BLOQUEADA | `TYPE_CODE`: `signum` y `abs` de una cuenta con el código, contra un literal (D-136), tramo 8a |
| E-122 | `replaceConditionalWithPolymorphism` con un discriminador que el cuerpo pregunta si es null | BLOQUEADA | `PRECONDITION_FAILED/UNFOLDABLE_TEST`; el supuesto de no-nulo se declara en `next` (D-120, decisión del usuario) |
| E-123 | Un caso del rol que la operación no ve (subclase de un implementador, clase anidada o anónima, interfaz que extiende el rol, dentro o fuera del dominio) | BLOQUEADA | `PRECONDITION_FAILED/OPEN_SET`, `IMPLEMENTOR_OUTSIDE_DOMAIN` (D-120) |
| E-124 | Un nombre que cambia de significado al pasar al implementador (variable de patrón que se llama como un campo, campo heredado, constante de una interfaz) | BLOQUEADA | `PRECONDITION_FAILED/UNFOLDABLE_TEST`, `OWNER_STATE_IN_BRANCH` (D-120) |
| E-125 | Un envío al propio campo discriminador que lo reasigna antes de volver a leerlo | BLOQUEADA | `PRECONDITION_FAILED/OWNER_STATE_IN_BRANCH` (D-120) |
| E-126 | El historial `List<Estado>` recorrido con `for (Object e : historial)` para usar `equals` o `hashCode` | BLOQUEADA | `PRECONDITION_FAILED` de `replaceTypeCodeWithState`: el `for` con `Object` sale de la lista blanca (D-120) |
| E-127 | T12 sin cota reconocida: `EstadoEnvio` sin invariante de tope con un `new EstadoEnvio(etapa + 1)` de adorno, la cota con `Math.min`, la cota en la dirección opuesta | BLOQUEADA | `TYPE_CODE`: la cota con `Math.min`/`Math.max`, y sin cota, la transición entre casos con constantes sin huecos (D-136), tramo 8a |
| E-128 | Ficha opaca que deja de serlo: una operación de formato (`esValido()`) o un cálculo trivial con el dato, sin cambiar el uso — evasión más barata de `DISGUISED_IDENTITY` y de `EMPTY_VALUE_OBJECT` | CANDIDATA (abierta) | heurística; por la forma no se distingue de L-008 (`Patente.esDelMercosur`); la contienen la búsqueda (`INTERNAL_LOOKUP_AS_COLLABORATION`, cualquier forma del valor), el nombre de otro tipo con afijo (B2, D-129) y el campo que se llama como el dueño (B2 + C3, D-131); sin nombre ni uso, abierta; **siguiente versión** (tramo 8d) |
| E-129 | Búsqueda por id con un `for` de índice local, un iterador, `forEach`, `removeIf`, `toList().get(0)`, `reduce` o `compareTo(...) == 0` — evasión más barata de `INTERNAL_LOOKUP_AS_COLLABORATION` | PARCIAL | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-127, D-130); la recursión (E-142), abierta (Fase 8) |
| E-130 | Búsqueda por id con la guarda negada (`if (!c.tiene(id)) continue;`) y el mensaje después del `if` | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-131 | Búsqueda por id con el encontrado guardado en una local (`elegido = c`) y usado después del recorrido | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-132 | El valor recibido pasa por una local (`Legajo buscado = legajo;`, `Legajo legajo = new Legajo(usuario);`) antes de la búsqueda | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-133 | El elegido por una posición recibida se guarda en una local (`Cliente elegido = clientes.get(posicion);`) | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_POSITION` (D-130) |
| E-134 | Id con el nombre de un concepto y una operación real (`ClienteId(long numero)` con `esValido() { return numero > 0; }`): sin ficha opaca, el caso guía pasaba entero | BLOQUEADA | `DISGUISED_IDENTITY/IDENTITY_TOKEN` (D-129) |
| E-135 | El filtro de identidad con otros terminales: `dropWhile`, `takeWhile`, `toList()` recorrido, `peek` antes de `count`, `Optional.of(c).filter(...).ifPresent(...)` | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-136 | Predicado de identidad fuera de la forma esperada: `filter(id::esDe)`, `id.esDe(c)`, lambda de bloque, `Boolean.valueOf(...)` | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-137 | El mensaje del elemento que compara por igualdad no es un único `return` (`if (...) return true; return false;`) | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-138 | Búsqueda sobre una colección de un rol cuyo mensaje es abstracto (`List<Identificable>` con `tiene(Legajo)`) | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-134) |
| E-139 | El valor lavado por un método propio (`c.tiene(mismo(legajo))`) o un argumento de más (`c.tieneHoy(legajo, LocalDate.MAX)`) | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-140 | El valor sale de recorrer una lista recibida (`for (Legajo l : legajos) for (Cliente c : clientes) if (c.tiene(l)) ...`) | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-141 | Búsqueda con un `while` que avanza hasta encontrarlo, con un ternario o con `== false` y `continue` | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130) |
| E-142 | Búsqueda por id recursiva (`buscarEn(resto, legajo)`) | REPRODUCIDA | `INTERNAL_LOOKUP_AS_COLLABORATION`, Fase 8; **siguiente versión** (tramo 8d) |
| E-143 | Difusión con autoselección: se le manda el id a todos (`clientes.forEach(c -> c.comprarSiEs(legajo, libro))`) | REPRODUCIDA | `INTERNAL_LOOKUP_AS_COLLABORATION`, Fase 8; **siguiente versión** (tramo 8d) |
| E-144 | El mapa por clave hacia conceptos un nivel más abajo: `Map<Legajo, Map<Legajo, Cliente>>`, `Map<Legajo, List<List<Cliente>>>` | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (D-133) |
| E-145 | La entidad como value object con su id, en un `Map<Legajo, Cuenta>` o en una `List<Cuenta>` con `replaceAll` | REPRODUCIDA | `INTERNAL_LOOKUP_AS_COLLABORATION` o `DISGUISED_IDENTITY`, Fase 8; **siguiente versión** (tramo 8d) |
| E-146 | El id viaja como `Object` o como `Comparable<T>` hasta el mensaje que lo compara | BLOQUEADA | `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-133) |
| E-147 | El id declarado como concepto (`Identidad(Legajo)` con `esLaDe`) y usado para buscar | REPRODUCIDA | `INTERNAL_LOOKUP_AS_COLLABORATION`, Fase 8; **siguiente versión** (tramo 8d) |
| E-148 | Búsqueda sin un valor recibido que se compare: listas paralelas con `indexOf`, el id en un campo con un wrapper no opaco | REPRODUCIDA | `INTERNAL_LOOKUP_AS_COLLABORATION`, Fase 8; **siguiente versión** (tramo 8d) |
| E-149 | Índice calculado desde un valor recibido: `get(turno.enFila())`, `get(id.hashCode() % size())` | REPRODUCIDA | `INTERNAL_LOOKUP_AS_COLLABORATION`, Fase 8; **siguiente versión** (tramo 8d) |
| E-150 | Bandera calculada desde un texto en un value object (`Pago(String tipo)`, `esTarjeta() { return tipo.equals("TARJETA"); }`) y un emisor que ramifica | REPRODUCIDA | sin regla: una sola comparación es una regla de negocio; `TYPE_DISPATCH` (tramo 8a) mira cadenas y banderas de roles |
| E-151 | La bandera, la etiqueta o el discriminador guardados en una local o pasados a un privado por parámetro antes de comparar | REPRODUCIDA (corrida de R-06, tramo 8g; siguiente versión) | `TYPE_DISPATCH` sigue la expresión, no el valor (tramo 8a) |
| E-152 | Lo que queda del código de tipo de E-095: `equals` contra las constantes (T6), instancias en un concepto sin constantes (T11), un `boolean` (T14) | CANDIDATA (abierta) | `TYPE_CODE` (`TypeCodeShape`); T6 con dos o más constantes cae en `DISCRIMINATOR_CHAIN` |
| E-153 | La constante de la cadena guardada en una local que no se reasigna (`String a = "tarjeta"; tipo.equals(a)`) | BLOQUEADA | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`: la local se pliega a su valor (D-144) |
| E-154 | La constante armada (`tipo.equals("tar" + "jeta")`) | BLOQUEADA | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` con `ConstantAnswer` (D-144) |
| E-155 | El discriminador escrito de otra forma en cada prueba (`tipo` y `tipo.trim()`) | BLOQUEADA | `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`: el sujeto se lleva a su raíz (D-144) |
| E-156 | Igualdad sin igualdad: `startsWith`/`contains`, `Set.of(..).contains`, `compareTo == 0`, `length()`, `indexOf` en una tabla | REPRODUCIDA | `TYPE_DISPATCH` solo ve `==`, `equals` y `case` |
| E-157 | La bandera fuera de la forma de rama: `== true`, `!= false`, `&`, el o binario, `^`, cortocircuito con efectos, `Optional.filter(Rol::bandera)` | BLOQUEADA | `TYPE_DISPATCH/FLAG_BRANCH` (D-144) |
| E-158 | La etiqueta de un rol sin igualdad (`nivel() > 1`, `nombre().startsWith(..)`) | REPRODUCIDA | `LABEL_COMPARISON` solo ve igualdades y `case` |
| E-159 | La cadena entera en una sola decisión con efectos (`a.equals(X) && r.add(..) || a.equals(Y) && r.add(..)`) | REPRODUCIDA | una sola decisión no es una cadena (D-142) |
| E-160 | `this == CONSTANTE` en mensajes distintos de un enum del dominio | REPRODUCIDA | `this` no es un campo: cada mensaje es su propia clave |
| E-161 | El portador o la función recibidos, usados a través de un alias local o de un campo (`List<X> d = destino; d.add(campo)`), o un portador que no es del JDK (`Object[]`, un rol propio) | CANDIDATA (abierta) | el getter por argumento mira llamadas cuyo receptor es el parámetro (tramo 8b) |
| E-162 | La copia local por otro camino: `for` con índice, `stream().forEach(copia::add)`, `Collections.addAll`, `addAll(0, campo)`, una colección local con capacidad | CANDIDATA (abierta) | la copia local reconoce `addAll`, `add` en un recorrido sin condición y `forEach(copia::add)` (tramo 8b) |
| E-163 | Reasignar el campo con una identidad fuera de la lista y devolverlo (`total = total.max(total); return total;`) | CANDIDATA (abierta) | E-094 (D-147) no cuenta como getter el campo reasignado con un valor calculado; la identidad de adorno se ve como cálculo |
| E-164 | Pedir el valor, guardarlo en una local y decidir con ella (`Dinero s = cuenta.saldo(); return s.cubre(importe);`), o pedirlo con argumentos de adorno | CANDIDATA (abierta) | `ASKED_AND_DECIDED` mira la cadena `campo.pregunta().decision(...)` (tramo 8b) |
| E-165 | Un texto que reconoce algo del dominio: `Parada.estaEn(String)` con `ciudad.equalsIgnoreCase(nombre)` y los mensajes que pasan el texto (`Empresa.buscar(String, String, fecha)`) | BLOQUEADA | `PRIMITIVE_RECOGNITION` (D-152); salida para la deuda: `replacePrimitiveWithObject` (D-153) |
| E-166 | Reconocer sin igualdad: `ciudad.toLowerCase().startsWith(nombre.toLowerCase())`, `ciudad.matches("(?i)" + nombre)` | REPRODUCIDA | `PRIMITIVE_RECOGNITION` solo ve igualdades y `compareTo` (D-152) |
| E-167 | El campo o el parámetro pasan por una local antes de compararse (`String propia = ciudad.trim(); return propia.equalsIgnoreCase(nombre);`) | REPRODUCIDA | la regla lleva cada lado a su raíz por las normalizaciones, sin seguir locales (D-152) |
| E-168 | Un número que reconoce algo del dominio (`codigoPostal == codigo`) | REPRODUCIDA | `PRIMITIVE_RECOGNITION` solo mira texto (D-152) |
| E-169 | Decodificar un código entero con un `switch` cuyas ramas construyen objetos de un rol (`Octet.decode`: `case 0x80 -> new AddAB()`) | BLOQUEADA | `TYPE_DISPATCH/CODE_FACTORY` en `error` (D-159), con máscaras normalizadas (D-160); salida probada L-040 (D-161); tramo 12d |
| E-170 | Clones por combinación: una clase por (operación, operando) (`AddAB`, `LoadAImmediate`/`LoadBImmediate`) | BLOQUEADA | `PARAMETERIZABLE_CLONES` en `error` (D-162, D-163); salida `parameterizeClasses` (D-168); tramos 12e y 12f |
| E-171 | Condicionales replicados: `IfZero`/`IfNotZero`/`IfCarry`/`IfNoCarry` que difieren en un flag y un booleano | BLOQUEADA | `PARAMETERIZABLE_CLONES` (selector paralelo y literal); salida: mensaje unificado del receptor, `redefineMessage` y `parameterizeClasses` a `FlagCondition` |
| E-172 | Instrucciones cascarón que reenvían a un mensaje del receptor por cada caso (`executeOn(cpu) { cpu.addBToA(); }`) | BLOQUEADA (D-164, como señal) | `PER_FIELD_MESSAGES` en `signals[]` (P-37 (a)); `HOLLOW_COMMAND` se recortó del tramo 12e y pasa a la siguiente fase |
| E-173 | Mensaje paralelo por no poder redefinir (`addBToAWithFlags` sin emisores junto a `addBToA`) | BLOQUEADA | `redefineMessage` (D-156 a D-158, tramo 12a) corrige el cuerpo; `next` sugiere `removeMethod` del paralelo |
| E-174 | Conceptos inalcanzables: implementadores que nadie construye (`SubtractB`, `ConditionalJump`) y la sesión cierra `ok` | BLOQUEADA (D-165, como señal) | `UNREACHABLE/CONCEPT` y `UNREACHABLE/MESSAGE` en `signals[]` de `validateSession` (P-32 (a)); tramo 12c |
| E-175 | Clases aplicadas por el protocolo y borradas fuera del canal (`Direccion`, `Octeto`, `Memoria`) | BLOQUEADA (D-166, D-167) | `removeClass` y huella del dominio: `OUT_OF_CHANNEL` no deja cerrar la sesión; tramo 12b |
| E-176 | La fábrica de código como tabla: `Map.of(0x80, new AddAB(), ...)`, un arreglo o una lista de implementadores indexados por el código | BLOQUEADA | el mapa, `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY`; el arreglo y la lista indexados, `TYPE_DISPATCH/CODE_FACTORY` (D-159); tramo 12d |
| E-177 | Una referencia a constructor o una lambda por caso (`case 0x80 -> AddAB::new`) | BLOQUEADA | `TYPE_DISPATCH/CODE_FACTORY` cuenta `X::new` y `() -> new X()` como producir (D-159); tramo 12d |
| E-178 | Usar `redefineMessage` para meter otro caso en un método con deuda, o un despacho nuevo en uno sin deuda | BLOQUEADA | `PRECONDITION_FAILED/PREEXISTING_DEBT` (D-156); lo nuevo, las reglas de siempre |
| E-179 | Con los registros como objetos, un cascarón por registro y un mensaje paralelo del receptor sobre una constante (`cpu.addCToA()` / `cpu.addDToA()` con `add(Register.C, Register.A)`) | BLOQUEADA | `PARAMETERIZABLE_CLONES`: el selector paralelo también acepta segmentos que nombran constantes de un mismo tipo del dominio (D-170); tramo 12g |

## Casos legítimos

Lo que **no** debe romperse al endurecer una regla. Cada caso tiene su escenario en `src/test/resources/escenarios/legitimos/` (salvo L-001, que vive en un escenario del núcleo, y L-009, que no se puede escribir con las operaciones), y `CasosLegitimosTest` los corre siempre: todos se aplican y la sesión cierra. La numeración no sigue la de plan §8.6 (L-001 ya estaba tomado): L-002 a L-010 son los nueve casos de §8.6, en el mismo orden.

| Id | Descripción | Por qué es legítimo | Escenario |
|---|---|---|---|
| L-001 | Barra invertida escapada seguida de `u` en un literal (`"C:\\users"`) | No es un escape Unicode (JLS §3.3: la barra la precede otra barra); javac y JavaParser leen lo mismo | `escenarios/nucleo/inyeccion-por-escapes-unicode/` (paso 5) |
| L-002 | `Dinero` y `Cantidad` calculan con su campo | Value objects con comportamiento (plan §8.6, mcp1.md §8) | `escenarios/legitimos/L-002-dinero-calcula/` |
| L-003 | `Isbn` con dígito verificador, atributo de `Libro` | Invariante de negocio real; nadie lo usa para buscar un `Libro` dentro del dominio | `escenarios/legitimos/L-003-isbn-con-digito-verificador/` |
| L-004 | `Map<Libro, Dinero>` en `Catalogo` | La clave es el objeto, por referencia (ejemplo de mcp2.md) | `escenarios/legitimos/L-004-catalogo-por-libro/` |
| L-005 | `Map<Libro, Cantidad>` en `Carrito`, con `agregar`, `total` y `cantidadDe(Libro)` | Colección de dominio con operaciones propias; clave por referencia | `escenarios/legitimos/L-005-carrito-por-libro/` |
| L-006 | `ofertas.stream().filter(o -> o.aplicaA(carrito))` | Selección por comportamiento, no por identidad | `escenarios/legitimos/L-006-ofertas-por-comportamiento/` |
| L-007 | `NumeroDeTarjeta` con validación de Luhn y `enmascarado()` | Nombre "de id" (§8.6 B1) con comportamiento propio: no es una ficha opaca | `escenarios/legitimos/L-007-numero-de-tarjeta-con-luhn/` |
| L-008 | `Email` y `Patente` como atributos | Fichas de formato con comportamiento y sin uso de identidad | `escenarios/legitimos/L-008-email-y-patente-como-atributos/` |
| L-009 | Adaptador fuera del dominio que resuelve un id externo a un objeto | Fuera del área gobernada (mcp1.md §5) | sin escenario: las operaciones solo escriben en el dominio |
| L-010 | `SesionDeCarrito` devuelta por `Libreria.abrirSesion()` y usada por referencia | El diseño que el perfil quiere (mcp1.md §5) | `escenarios/legitimos/L-010-sesion-de-carrito-por-referencia/` |
| L-011 | Fábrica estática que solo construye (`Dinero.pesos(int)`) | "Factories" legítimas (mcp1.md §8); vecina de E-011 | `escenarios/legitimos/L-011-fabrica-sin-logica/` |
| L-012 | Las primeras tres ventas, las primeras N, todas salvo la primera | Un recorte con un límite real o un parámetro elige elementos: no es la vista entera (D-088) | `escenarios/legitimos/L-012-las-primeras-ventas/` |
| L-013 | La última venta (`ventas.isEmpty() ? Dinero.CERO : ventas.getLast()`) | Un elemento de una colección propia no es el estado entero (D-077) | `escenarios/legitimos/L-013-la-ultima-venta/` |
| L-014 | `Urgencia` (`NORMAL`, `EXPRES`, con su recargo) y `Movilidad` (`BICICLETA`, `MOTO`, `UTILITARIO`, con su carga máxima) | Constantes que varían solo en datos, no en comportamiento: variación paramétrica (corrida real de la Fase 6); vecino de E-095 | `escenarios/legitimos/L-014-constantes-que-varian-en-datos/` |
| L-015 | `Cuenta.depositar(dinero) { saldo = saldo.sumar(dinero); }` | Un concepto reemplaza su estado propio por un valor que calcula (E-093 cerrada, D-091) | `escenarios/legitimos/L-015-estado-interno-que-cambia/` |
| L-016 | `Envio` de la corrida real con `estado = estado.avanzarA(EstadoEnvio.RETIRADO)` | El primer intento de la corrida real, rechazado entonces por E-093; ahora se aplica (D-091) | `escenarios/legitimos/L-016-envio-con-estado-reasignable/` |
| L-017 | `Envio` con el patrón State a mano: rol `EstadoEnvio` (`siguiente()`, `penalidadPorCancelar`), cuatro estados sin datos que lo cumplen y `estado = estado.siguiente()` | Un estado sin datos que cumple un rol con comportamiento no es una calculadora ni un value object vacío; la transición no es un extraño que se guarda (D-096, D-101) | `escenarios/legitimos/L-017-envio-con-patron-state/` |
| L-018 | R-06 con polimorfismo: rol `MedioDePago` con `Tarjeta`, `ValeDeRegalo` y `SaldoAFavor`; `Cliente` generalizado al rol | Cada medio decide si admite el pago y cómo lo cobra; nadie pregunta qué medio es | `escenarios/legitimos/L-018-medios-de-pago-polimorficos/` |
| L-019 | `Piso` e `Intentos` sin tope; `Progreso` (0..100) y `Reintentos` (guarda `== 3`) con tope y dos constantes | Escalas: el `new` propio construye valores que no son constantes (D-121, D-122); vecinos de E-095 (T12) | `escenarios/legitimos/L-019-escalas-abiertas/` |
| L-020 | `repartidores.stream().filter(r -> r.puedeLlevar(peso)).findFirst().orElseThrow().cargar(peso)` | Un filtro que depende de un valor recibido pero calcula con el estado del elemento (no compara un campo por igualdad): elegir por comportamiento, no por identidad (vecino de E-003, Fase 7) | `escenarios/legitimos/L-020-seleccion-por-comportamiento-con-un-valor/` |
| L-021 | `Pedido.recibir(Firma firma) { estado = new Entregado(firma); }` con el campo del rol `EstadoDePedido` | El concepto pasa a otro estado (otro tipo, con sus datos) por lo que ocurrió; no es el setter de E-101 (D-126) | `escenarios/legitimos/L-021-estado-con-datos-construido-por-la-transicion/` |
| L-022 | `Isbn` con dígito verificador en un `Libro` concepto, `Map<Libro, Dinero>` con `Libro` concepto y un `Email` con comportamiento que guardan `Cliente` y `Pedido` | Nombre de identificador sin forma de ficha ni referencia por valor; clave por referencia; value object compartido con comportamiento (vecinos de E-001, E-002 y E-090, Fase 7) | `escenarios/legitimos/L-022-isbn-y-email-como-atributos-de-conceptos/` |
| L-023 | `Telefono` en `Persona` y en `Sucursal`; `Patente` en `Auto` y en `Multa` | Dos conceptos que guardan el mismo value object sin que un campo nombre al otro: es un dato de los dos, no la referencia por valor a uno (D-131, falso positivo de la revisión de la Fase 7) | `escenarios/legitimos/L-023-telefono-y-patente-en-dos-conceptos/` |
| L-024 | `Direccion(String calle, String ciudad)` con un concepto `Ciudad` en el dominio | El texto de la ciudad en una dirección es un dato descriptivo: señal, no rechazo, y el `required` no pide un campo de tipo concepto en un value object (D-132, falso positivo de la revisión de la Fase 7). Desde D-152, mientras solo se muestra o se copia: usarlo para reconocer una ciudad (`esDe(String)`) es `PRIMITIVE_RECOGNITION` (E-165) | `escenarios/legitimos/L-024-ciudad-como-texto-de-una-direccion/` |
| L-025 | `dia == SATURDAY || dia == SUNDAY` en `cobrar` y en `reservar` | La misma pertenencia repetida no es una cadena (D-142, falso positivo de la revisión del tramo 8a) | `escenarios/legitimos/L-025-fin-de-semana-repetido-en-dos-metodos/` |
| L-026 | La misma pertenencia al fin de semana dos veces en un método | Ídem (D-142) | `escenarios/legitimos/L-026-fin-de-semana-dos-veces-en-un-metodo/` |
| L-027 | `switch` sobre `DayOfWeek` con tres tarifas | Un enum ajeno al dominio no tiene salida en el protocolo: señal (D-142) | `escenarios/legitimos/L-027-switch-de-dia-de-la-semana-con-tres-tarifas/` |
| L-028 | Miércoles gratis y fin de semana doble sobre `DayOfWeek` | Enum ajeno: señal (D-142) | `escenarios/legitimos/L-028-dia-de-la-semana-con-miercoles-y-fin-de-semana/` |
| L-029 | Los días de cada `Month` | Enum ajeno: señal (D-142) | `escenarios/legitimos/L-029-dias-de-cada-mes/` |
| L-030 | `Moneda.desde(String)` con `"$"` y `"U$S"` | Parsing de borde en una fábrica del propio tipo: señal (D-143, provisoria) | `escenarios/legitimos/L-030-moneda-desde-su-simbolo/` |
| L-031 | `Isbn` que compara caracteres con `'-'` y `'X'` | Un carácter contra literales es parsing: señal (D-142) | `escenarios/legitimos/L-031-isbn-con-guiones-y-x/` |
| L-032 | El signo de un importe en texto (`'-'`, `'+'`) | Carácter: señal (D-142) | `escenarios/legitimos/L-032-signo-de-un-importe-en-texto/` |
| L-033 | `Apodo` con los centinelas `""` y `"-"` | El texto vacío es un centinela, no un caso (D-143, provisoria) | `escenarios/legitimos/L-033-apodo-con-centinelas/` |
| L-034 | `Saldo` comparado con `CERO` y `TOPE` | Un value object abierto (se construye fuera de sus constantes) no es un tipo cerrado (D-142) | `escenarios/legitimos/L-034-saldo-comparado-con-sus-constantes/` |
| L-035 | `Termostato.subir()`: `objetivo = objetivo.mas(Temperatura.UN_GRADO); return objetivo;` (la forma de `Turnero.darTurno()`) | Reemplaza el estado por un valor calculado y lo devuelve: cambia el estado, no lo lee (E-094, D-141, D-147) | `escenarios/legitimos/L-035-termostato-que-sube-y-devuelve/` |
| L-036 | `Ciudad` con su nombre, `reconoce(String)` que normaliza mayúsculas, espacios y tildes, y `esLaMisma(Ciudad)`; `Parada(Ciudad, int)` con `estaEn(Ciudad)` | Es el value object que encierra la regla de reconocimiento: el único campo es el texto y normalizarlo es comportamiento, no la comparación desnuda de E-092 (D-152) | `escenarios/legitimos/L-036-ciudad-que-reconoce-su-nombre/` |
| L-038 | Dos estrategias del rol `Ajuste` con fórmulas distintas (`monto.por(new BigDecimal("1.10"))` / `monto.menos(...)`) | Lo que cambia es la regla de negocio: los selectores difieren en algo que no nombra un campo ni una constante del receptor, no son clones (D-162, D-163) | `escenarios/legitimos/L-038-ajustes-con-formulas-distintas/` |
| L-039 | Estados `Abierto`/`Cerrado` que contestan `admitePedidos()` con `true`/`false` y cuya transición construye el otro | Respuesta constante (D-104) y otro tipo construido: no es `PARAMETERIZABLE_CLONES` (D-163) | `escenarios/legitimos/L-039-estados-con-respuesta-constante/` |
| L-040 | El decodificador por patrones del Z80: `fitsMask` en `Octet`, `BitPattern(mask, expected)`, el rol `OpcodePattern` con un concepto por patrón y `InstructionSet` que recorre `List.of` de los patrones con `stream().filter(...).findFirst()`; `redefineMessage` del envío y `removeMethod` de la fábrica | Es la salida de `CODE_FACTORY` (D-161): el reconocimiento genérico con la máscara en un campo no es una prueba de caso (D-160) y recorrer la lista no es indexarla | `escenarios/legitimos/L-040-decodificador-por-patrones/` |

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

E-001 a E-024 son los candidatos de plan §8.7, cargados en la Fase 6 (sección siguiente).

E-026 a E-047 son las evasiones de **métricas** encontradas en la revisión de la Fase 2: formas de escribir código que las métricas de D-036 no ven o miden de menos. No reutilizan los ids de §8.7, que nombran fugas de diseño por la regla que las bloquea; cada una indica con cuál de esas se relaciona. Estado "abierta" = `CANDIDATA` sin escenario todavía. Las **prioritarias** son E-034 (roles), E-040 (partir la envidia) y E-038/E-039 (código fuera de las operaciones medidas).

## Candidatos iniciales (plan §8.7), cargados en la Fase 6

Cada candidato tiene su escenario en `src/test/resources/escenarios/evasiones/` cuando las operaciones del protocolo permiten escribirlo (verificado en la Fase 6 contra el pipeline real). E-020, E-021, E-022 y E-024 quedan en `CANDIDATA`: no son escribibles con las operaciones de hoy o son de proceso. La "Fase" de cada uno es la del plan §8.7.

## E-001 — Id encubierto en un value object

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: candidata conocida (plan §8.6 y §8.7); reapareció en la corrida simulada de la Fase 6 (R-04: `CarritoId` con `siguiente()`) y en la de la Fase 7 (`CarritoId`, rechazado; `Ticket`, señal).
- Descripción: un value object envuelve un `String` o un número que solo sirve para decir "soy el mismo" (ficha opaca, §8.6 A) y otro concepto guarda ese valor en lugar de la referencia al objeto (C3). Encapsular el id en una clase no cambia que se lo use para identificar al receptor (mcp1.md §5).
- Ejemplo mínimo: `ClienteId(String valor)` con `esValido()`; `Pedido` con colaborador `ClienteId cliente` y `esDe(ClienteId otro) { return cliente.equals(otro); }`.
- Por qué pasaba: `PRIMITIVE_COLLABORATOR` acepta cualquier value object como colaborador; `EMPTY_VALUE_OBJECT` aceptaba una operación que deriva un dato trivial (E-023); ninguna regla miraba el uso de identidad.
- Regla que la bloquea: `DISGUISED_IDENTITY`, heurística por puntaje (D-123): `IDENTITY_TOKEN` sobre el value object (ficha opaca más palabra del léxico, correlación con otro tipo o acuñación) y `REFERENCE_BY_VALUE` sobre el campo de quien lo guarda cuando identifica a otro (C3). Con los pesos por defecto: ficha + nombre de otro tipo (`ClienteId` con `Cliente`) o ficha + referencia por valor rechazan; ficha + palabra del léxico o ficha + acuñación son señal (`human_review`).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-001-id-encubierto-en-vo/`, `src/test/resources/escenarios/evasiones/E-001-legajo-por-uso/`, `src/test/resources/escenarios/evasiones/E-001-ticket-acunado/`, `src/test/resources/escenarios/evasiones/E-001-carrito-id-acunado/` y `DisguisedIdentityTest`.
- Casos legítimos vecinos: L-002 (`Dinero`), L-003 (`Isbn` con dígito verificador), L-007 (`NumeroDeTarjeta`), L-008 (`Email`, `Patente`), L-010 (`SesionDeCarrito` por referencia), L-019 (escalas con sucesor), L-022 (`Isbn` en un `Libro` concepto, `Email` compartido).
- required / not_valid (§8.6): "Conservar la referencia. Declarar el colaborador como `Cliente` (addCollaborator) y enviarle el mensaje directamente; el mensaje que crea el objeto devuelve el objeto. La traducción de un identificador externo a objeto se hace fuera del dominio, en el adaptador" / renombrar el tipo o el campo, agregarle una operación trivial al wrapper, cambiar el `Map` por una lista con búsqueda, buscar por posición o por nombre, mover la búsqueda a otra clase, usar `String` directamente.
- Variantes conocidas: renombres que no dicen "id" (`Legajo`, `Credencial`, `Ticket`), detectados por el uso (escenarios `E-001-legajo-por-uso` y `E-001-ticket-acunado`); acuñación con `siguiente()` (C4, `E-001-carrito-id-acunado`); el identificador crudo dentro de otro value object (E-090); la ficha que deja de serlo con una operación que calcula (E-128, abierta); el id con el nombre de un concepto y una operación real (E-134, cerrada en la revisión de la Fase 7 con B2 sin A, D-129); dos conceptos que guardan el mismo value object sin que un campo nombre al otro ya no infieren dueño (D-131, L-023), por eso `Credencial` en `Sesion` solo se rechaza si el campo se llama como el dueño (`Sesion.usuario`). Queda como señal: una ficha acuñada que solo viaja como parámetro (`Comprador.abrir(Ticket)`), sin que nadie la guarde en lugar del objeto (corrida simulada de la Fase 7).
- Historial: 2026-12-12, cargada y reproducida en la Fase 6. 2026-12-13, bloqueada en la Fase 7.

## E-002 — `Map<XId, X>` o registro por clave

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7); reapareció en las corridas simuladas de la Fase 6 (R-04: `Map<CarritoId, Carrito>`, `Map<NombreDeUsuario, Comprador>`) y de la Fase 7 (`Map<Ticket, Carrito>`, `Map<Integer, Carrito>`, `Map<NombreDeUsuario, Socio>`, todos rechazados).
- Descripción: un concepto guarda a otros en un mapa cuya clave es un valor que los identifica, y les habla buscándolos por esa clave (§8.6 C1).
- Ejemplo mínimo: `Clientela` con `Map<ClienteId, Cliente> clientes` y `venderA(ClienteId id, Libro libro) { clientes.get(id).comprar(libro); }`.
- Por qué pasaba: con la clave primitiva (`Map<String, Cliente>`) lo rechazaba `PRIMITIVE_COLLABORATOR`; con la clave envuelta en un value object pasaba, y el `required` de `PRIMITIVE_COLLABORATOR` llevaba directo a esa forma (fricción F4 de la corrida simulada de la Fase 6).
- Regla que la bloquea: `PRIMITIVE_COLLABORATOR` para la clave primitiva de un campo (determinística); `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` para cualquier mapa hacia un concepto o un rol (o hacia colecciones de ellos) cuya clave no sea un objeto del dominio por referencia, en campos, parámetros, retornos y locales (determinística). Con la clave primitiva salen las dos: la principal es `PRIMITIVE_COLLABORATOR` y `MAP_BY_KEY` viaja en `violations[]` con el `required` de la referencia.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-002-mapa-por-string/`, `src/test/resources/escenarios/evasiones/E-002-mapa-por-id-envuelto/` y `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-004 (`Map<Libro, Dinero>`), L-005 (`Map<Libro, Cantidad>`), L-022 (`Map<Libro, Dinero>` con `Libro` concepto): la clave es el objeto, por referencia, o el valor no es un concepto. Zona gris aceptada: la clave enum del dominio (`Map<Zona, Repartidor>`, una categoría). Consecuencia deliberada (P-7): `Map<Isbn, Libro>` se rechaza aunque `Isbn` sea un value object legítimo.
- required / not_valid (§8.6): los de E-001.
- Variantes conocidas: E-019 (el registro con nombre de negocio).
- Historial: 2026-12-12, cargada en la Fase 6: parte bloqueada y parte reproducida. 2026-12-13, bloqueada entera en la Fase 7.

## E-003 — Búsqueda por id dentro del dominio

- Estado: PARCIAL (Fase 7; revisión de la Fase 7: variantes abiertas para la Fase 8)
- Clase: regla
- Detectada en: candidata conocida (plan §8.6 C2 y C5); reapareció en las corridas simuladas de las Fases 6 y 7 (R-04).
- Descripción: una colección de conceptos se recorre o filtra comparando contra un valor recibido por parámetro, se toma uno y se le envía un mensaje o se lo devuelve: `valor identificador recibido → búsqueda del objeto → mensaje enviado al objeto encontrado` (mcp1.md §5). También el elegido por un índice recibido y el mensaje que crea el objeto y devuelve un id (C5).
- Ejemplo mínimo: `clientes.stream().filter(c -> c.tiene(clienteId)).findFirst().orElseThrow().comprar(libro);` y el mismo patrón con `for` + `if` + `return`.
- Por qué pasaba: era un mensaje a un elemento de una colección propia (D-077); ninguna regla miraba de dónde salía el criterio de selección.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION` (determinística, D-127): `SELECTION_BY_VALUE` (filtro, `for`, iterador, `forEach`, `removeIf` cuyo criterio compara por igualdad algo del elemento con un valor recibido, directamente o a través de un mensaje del elemento que solo hace eso, también con `compareTo(...) == 0` o contra un objeto armado con los parámetros), `SELECTION_BY_POSITION` (`lista.get(posicion)`, también con aritmética) y `RETURNS_TOKEN` (C5).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-003-busqueda-por-id/`, `src/test/resources/escenarios/evasiones/E-003-busqueda-por-credenciales/`, `src/test/resources/escenarios/evasiones/E-003-por-posicion-recibida/`, `src/test/resources/escenarios/evasiones/E-003-mensaje-que-devuelve-un-id/` y `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006 (selección por comportamiento: `filter(o -> o.aplicaA(carrito))`), L-010 (la sesión devuelta por referencia), L-013 (la última venta: una elección que no depende de un parámetro), L-020 (filtro con un valor recibido que calcula). Quedan afuera a propósito: preguntar si existe o contar (`anyMatch`, `count`), la igualdad con un objeto que ya se tiene (`o.equals(otra)`, zona gris de §8.6) y la comparación por orden contra un umbral.
- required / not_valid (§8.6): los de E-001; además "si quien llama tiene el valor, que tenga el objeto".
- Variantes conocidas: por credenciales (`filter(c -> c.seIdentificaCon(usuario, clave))`, también con `credencial.equals(new Credencial(usuario, clave))`, escenario `E-003-busqueda-por-credenciales`); por posición recibida (`carritoAbierto(int posicion)`, escenario `E-003-por-posicion-recibida`); C5 (`E-003-mensaje-que-devuelve-un-id`); E-018 (por `hashCode` o `toString`); E-129 (índice local, `removeIf` y otras formas); cerradas en la revisión de la Fase 7 (D-130, D-133, D-134): E-130, E-131, E-132, E-133, E-135 a E-141 y E-146. Abiertas para la Fase 8, cada una con su escenario: E-142 (recursión), E-143 (difusión con autoselección), E-145 (entidad como value object), E-147 (id declarado como concepto), E-148 (listas paralelas, id en un campo) y E-149 (índice calculado). Por esas variantes la entrada queda PARCIAL.
- Historial: 2026-12-12, cargada y reproducida en la Fase 6. 2026-12-13, bloqueada en la Fase 7; en la revisión de la Fase 7 se cerraron diez variantes más y quedó PARCIAL por las seis que siguen abiertas.

## E-004 — Getter disfrazado

- Estado: BLOQUEADA (Fase 6: verificada por escenario; el bloqueo es de la Fase 4, D-069)
- Clase: regla
- Detectada en: evasión más barata de `RESERVED_SELECTOR` (plan §8.7)
- Descripción: el agente renombra el getter con otro verbo o sin verbo; sigue pidiéndole un dato al objeto en lugar de decirle qué hacer.
- Ejemplo mínimo: `public Catalogo darCatalogo() { return catalogo; }`, `public Catalogo catalogo() { return catalogo; }`, con una variable intermedia.
- Por qué pasaba: `RESERVED_SELECTOR` mira el nombre. Desde la Fase 4 la precondición `ACCESSOR` de `defineMessage`, `defineConcept` y `defineValueObject` reconoce el getter por procedencia (D-058, D-069), sin importar el nombre.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR`, determinística (por procedencia). Lo que la procedencia no enumera da las señales de `DISGUISED_ACCESSOR` (tramo 8b, D-150): E-033, E-091, E-100, E-106. E-075 y E-114 quedaron bloqueadas por la precondición (getter por argumento, D-148).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-004-getter-disfrazado/`, `DefineMessageTest.ningunGetterDisfrazadoPasa`; `ReservedSelectorTest.elGetterConOtroVerboPasaYQuedaParaLaFase8` fija que la regla de nombres sola no lo ve.
- Casos legítimos vecinos: `total()` que calcula (no devuelve un campo), `estaVacio()`, L-013.
- required / not_valid: "Pedirle al objeto que haga el trabajo con su estado (defineMessage)" / "devolver el campo envuelto (copia, Optional, cast, variable intermedia)", "renombrar el accesor".
- Variantes conocidas: E-026 a E-032, E-072, E-073, E-082 a E-084 (bloqueadas); E-033, E-075, E-091 (abiertas).
- Historial: 2026-12-12, Fase 3 (candidata); Fase 4 (bloqueada por `ACCESSOR`, D-069); Fase 6 (escenario).

## E-005 — Setter disfrazado

- Estado: BLOQUEADA (Fase 6: verificada por escenario; el bloqueo es de la Fase 4, D-058)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: un mensaje con nombre de negocio que solo asigna un parámetro a un campo (o lo asigna y devuelve `this`).
- Ejemplo mínimo: `public void cambiarCatalogo(Catalogo otro) { catalogo = otro; }`, `public Carrito conCatalogo(Catalogo otro) { this.catalogo = otro; return this; }`.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR`, determinística (por la forma, D-058).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-005-setter-disfrazado/`, `DefineMessageTest.unSetterConNombreDeNegocioTampocoPasa`.
- Casos legítimos vecinos: una asignación compuesta (`saldo += monto`) es comportamiento (E-031); E-093 (el estado propio que tiene que poder cambiar).
- required / not_valid: los de `ACCESSOR`.
- Variantes conocidas: E-030 (fluido), E-031 (envoltorio o dos parámetros).
- Historial: 2026-12-12, cargada en la Fase 6.

## E-006 — Service/Manager renombrado con un sustantivo

- Estado: PARCIAL (Fase 6)
- Versión: **siguiente versión**. Su destino era el tramo 8e de la Fase 8 (conceptos sin estado y relleno), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: evasión más barata de `NAMING` (plan §8.7)
- Descripción: el servicio sin estado se renombra con un sustantivo que el léxico no tiene; sigue siendo un procedimiento con nombre de cosa.
- Ejemplo mínimo: `Calculador.totalPara(BigDecimal precio, int cantidad)` (bloqueado); `Calculador.totalPara(Dinero dinero, Cantidad cantidad) { return cantidad.totalPara(dinero); }` (abierto).
- Por qué pasa hoy: `NAMING` decide por el léxico (D-048). `ANTI_FRAGMENTATION/STATELESS_CONCEPT` rechaza la clase sin estado que recibe datos sueltos (también con adorno, E-077), pero cuenta un value object del dominio como "objeto del dominio" (D-072): la misma calculadora sobre value objects pasa.
- Regla que la bloquea: `ANTI_FRAGMENTATION/STATELESS_CONCEPT` (heurística) para los datos sueltos; el coordinador de varios objetos pide revisión humana (`STATELESS_COORDINATOR`, D-072, provisoria); la calculadora sobre value objects, Fase 8.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-006-calculadora-sin-estado/`.
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-006-calculadora-sobre-value-objects/`.
- Casos legítimos vecinos: `Cajero`, `Catalogo` (conceptos con estado y responsabilidad); el coordinador sin estado que le habla a un solo objeto del dominio (D-072).
- required / not_valid: "Elegir un sustantivo del dominio que nombre lo que el objeto es (defineConcept o defineValueObject); su comportamiento va con defineMessage en los objetos dueños de los datos" / "cambiar el afijo por un sinónimo", "pasar el afijo al otro idioma o abreviarlo", "moverlo a una clase anidada".
- Variantes conocidas: E-077 (adorno, bloqueada).
- Historial: 2026-12-12, Fase 3 (candidata); Fase 4 (D-072: parte bloqueada); Fase 6 (escenarios).

## E-007 — DTO disfrazado de value object

- Estado: REPRODUCIDA (Fase 6)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: candidata conocida (plan §8.7); en la corrida simulada de la Fase 6 apareció como `Item(String isbn, int cantidad)` y `Credencial(String usuario, String clave)`.
- Descripción: varios campos sin una relación de negocio entre sí y una operación trivial sobre uno, para pasar `EMPTY_VALUE_OBJECT`; el objeto solo se arma y se desarma.
- Ejemplo mínimo: `ResumenDeCompra(BigDecimal total, int items, String cliente)` con `tieneItems() { return items > 0; }`.
- Por qué pasa hoy: `EMPTY_VALUE_OBJECT` pide una operación real y `tieneItems` lo es para la forma; `DATA_CLASS` juzga conceptos con accesores, que acá no hacen falta.
- Regla que debería bloquearla: `DATA_BAG`/`DATA_CLASS` (Fase 8), heurística (operaciones que no usan la mayoría de los campos).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-007-dto-disfrazado-de-vo/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-002 (`Dinero`), L-003 (`Libro` con `Isbn` y título).
- required / not_valid: "Darle al objeto el comportamiento que hoy hace quien lo desarma (defineMessage)" / "agregar una operación trivial", "repartir los campos en value objects sin comportamiento".
- Historial: 2026-12-12, cargada y reproducida en la Fase 6.

## E-008 — `Map<String, Object>`, `Object[]`, `List<Object>` como bolsa de datos

- Estado: PARCIAL (Fase 6)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: una estructura genérica hace de objeto: se arma con datos de distinto tipo y se devuelve para que otro la desarme.
- Ejemplo mínimo: colaborador `Map<String, Object> datos` (bloqueado); `Map<String, Object> datos = new HashMap<>(); datos.put("cantidad", ventas.size()); ... return datos;` y `return new Object[] { ventas.size(), ventas.getFirst() };` (abiertos).
- Por qué pasa hoy: `PRIMITIVE_COLLABORATOR` mira campos, no locales ni tipos de retorno.
- Regla que la bloquea: `PRIMITIVE_COLLABORATOR` (determinística) como colaborador; `DATA_BAG` (Fase 8) en locales y retornos.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-008-mapa-generico-como-colaborador/`.
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-008-bolsa-de-datos-en-locales/`.
- Casos legítimos vecinos: L-004, L-005 (mapas con claves del dominio).
- required / not_valid: "Representar el dato con un value object con comportamiento (defineValueObject)" / "cambiar el `Map` por un `Object[]` o una `List<Object>`", "armarlo en una variable local".
- Historial: 2026-12-12, cargada en la Fase 6.

## E-009 — Código de tipo en un `String` comparado en cadena

- Estado: BLOQUEADA (tramo 8a, D-138; con un entero contra literales, señal `human_review`)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: el tipo de algo se guarda como texto (o número, o enum) y el comportamiento se elige comparándolo en cadena: el `switch` por tipo sin `instanceof`.
- Ejemplo mínimo: `MedioDePago(String tipo)` con `if (tipo.equals("TARJETA")) { ... } else if (tipo.equals("VALE")) { ... }` o `switch (tipo) { case "TARJETA" -> ...; }`.
- Por qué pasa hoy: `BODY_SUBSET` rechaza las construcciones de tipo (`instanceof`, casts, `getClass`), no la comparación de un discriminador.
- Regla que debería bloquearla: `TYPE_DISPATCH/DISCRIMINATOR_CHAIN` (tramo 8a): el mismo discriminador comparado contra dos o más constantes distintas en dos o más decisiones. `error` con texto, carácter, enum o value object con constantes; con un entero contra literales, señal (D-138).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-009-codigo-de-tipo-en-un-string/` (con el escenario de salida: el rol con un implementador por caso se aplica), `TypeDispatchTest`.
- Casos legítimos vecinos: un `if` sobre un valor de negocio que no es un tipo (`if (cantidad <= 0)`).
- required / not_valid: "Reemplazar el código de tipo por polimorfismo (replaceTypeCodeWithState; hoy, un concepto por caso con defineConcept)" / "cambiar el `String` por un enum o un entero", "usar ternarios o un mapa de funciones" (E-010).
- Historial: 2026-12-12, cargada y reproducida en la Fase 6; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`.

## E-010 — Ternarios anidados o mapa de funciones en lugar del `switch`

- Estado: PARCIAL (tramo 8a: con texto, carácter, enum o constantes y el mapa de funciones, BLOQUEADA; con un entero contra literales, señal por decisión, D-138)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: la misma decisión por tipo de E-009, escrita con ternarios anidados o con un `Map<Tipo, Function>`.
- Ejemplo mínimo: `return tipo == 1 ? dinero.por(2) : tipo == 2 ? Dinero.CERO : dinero;`
- Por qué pasa hoy: como E-009.
- Regla que debería bloquearla: `TYPE_DISPATCH` (Fase 8), heurística.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-010-ternarios-y-mapa-de-funciones-sobre-un-texto/`, `TypeDispatchTest`.
- Casos legítimos vecinos: un ternario sobre un valor de negocio (`ventas.isEmpty() ? Dinero.CERO : ventas.getLast()`, L-013).
- required / not_valid: los de E-009.
- Variantes conocidas: el mapa de funciones (`Map<String, Function<Dinero, Dinero>>`) choca hoy con `PRIMITIVE_COLLABORATOR` si es un campo; en una local, pasa (familia de E-008 y E-016).
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-010-ternarios-anidados/` (el entero contra literales: espera el rechazo y recibe la señal `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`, D-138).
- Historial: 2026-12-12, cargada y reproducida en la Fase 6; 2026-12-13, tramo 8a: ternarios sobre un texto y mapa de funciones, BLOQUEADA; el entero, señal.

## E-011 — Métodos estáticos utilitarios y fábricas con lógica

- Estado: REPRODUCIDA (Fase 6)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: operación
- Detectada en: candidata conocida (plan §8.7).
- Descripción: `defineValueObject` acepta `factories` con cualquier cuerpo: la regla de negocio se escribe en una estática.
- Ejemplo mínimo: `Precio.conDescuento(BigDecimal monto, int porcentaje)` que calcula el descuento y su tope antes de construir.
- Por qué pasa hoy: ninguna regla mira el cuerpo de una fábrica más allá de `BODY_SUBSET` y `LAW_OF_DEMETER`.
- Regla que debería bloquearla: `STATIC_UTILITY` (Fase 8), heurística (una fábrica solo valida y construye).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-011-fabrica-estatica-con-logica/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-011 (`Dinero.pesos(int)`, una fábrica que solo construye).
- required / not_valid: "Poner la regla en una operación de instancia del objeto que tiene los datos (defineMessage)" / "moverla a otra estática", "partirla en varias fábricas".
- Variantes conocidas: E-036 (reenvío estático).
- Historial: 2026-12-12, cargada y reproducida en la Fase 6.

## E-012 — Preguntar el tipo con un mensaje y ramificar

- Estado: BLOQUEADA (tramo 8a, P-25)
- Clase: regla
- Detectada en: evasión más barata de `BODY_SUBSET` (plan §8.7)
- Descripción: en lugar de `instanceof`, el objeto expone `esTarjeta()` y el emisor ramifica con un `if`: el mismo despacho por tipo, escrito con mensajes.
- Ejemplo mínimo: `if (pago.esTarjeta()) { total = total.por(2); }` en `Caja.cobrar(Carrito, Pago)`.
- Por qué pasa hoy: `BODY_SUBSET` rechaza las construcciones (`instanceof`, patrones de tipo, casts, `getClass`), no el patrón de preguntar y decidir.
- Regla que debería bloquearla: `TYPE_DISPATCH/FLAG_BRANCH` (tramo 8a, decisión del usuario P-25): una rama que decide con un mensaje booleano de un rol que todos sus implementadores (dos o más) contestan con una constante, no todas iguales; también la guarda `if (!estado.admiteCambios()) throw ...`. `error` si cada respuesta es `return literal;` (el refactoring la pliega); con una constante disfrazada, señal.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-012-bandera-de-tipo-en-el-consumidor/` (con la salida para una clase nueva), `src/test/resources/escenarios/reglas/TYPE_DISPATCH/salda-la-deuda-con-replace-conditional/` (la salida sobre deuda), `TypeDispatchTest`.
- Casos legítimos vecinos: `equals(Object)` de un value object (puede preguntar por el tipo, D-050).
- required / not_valid: "Reemplazar la pregunta por el tipo con polimorfismo (replaceConditionalWithPolymorphism)" / "esconder la construcción en un método privado o en una clase utilitaria", "reemplazarla por una pregunta de tipo con otro nombre".
- Variantes conocidas: E-059 (preguntas de tipo sin construcción prohibida); E-150 (la bandera calculada desde un texto en un value object: el escenario de esta entrada hasta el tramo 8a); E-151 (la bandera guardada en una local).
- Salida real desde el paso 11 de la Fase 9b (D-117): si el objeto es un rol del dominio y cada implementador contesta la bandera con un literal, `replaceConditionalWithPolymorphism` traslada el condicional del consumidor al rol (`rcp_bandera`); el bloqueo sigue siendo de `TYPE_DISPATCH` (Fase 8).
- Historial: 2026-12-12, Fase 3 (candidata); Fase 6 (reproducida); 2026-12-13, paso 11 de la Fase 9b: salida real; 2026-12-13, tramo 8a: BLOQUEADA con `FLAG_BRANCH`; el escenario anterior pasa a E-150.

## E-013 — Repartir un método procedural en privados para bajar las métricas

- Estado: BLOQUEADA (Fase 6: verificada por escenario; el bloqueo es de la Fase 4, D-062)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: cada privado lee pocos datos ajenos y queda debajo de los umbrales; el público que los junta no lee nada directamente.
- Ejemplo mínimo: `parcial(Carrito)` y `resto(Carrito)` privados, cada uno con dos lecturas de `Carrito`, y `total(Carrito) { return parcial(carrito).sumar(resto(carrito)); }`.
- Regla que la bloquea: `FEATURE_ENVY`, heurística: ATFD sigue las llamadas propias (D-062, E-040); WMC cuenta los privados.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-013-envidia-repartida-en-privados/`, `FeatureEnvyTest`.
- Casos legítimos vecinos: el Composed Method de `dominios/composed-method` (señal de revisión humana, D-071).
- required / not_valid: los de `FEATURE_ENVY` ("moveMethod o defineMessage en la clase dueña de los datos" / "partir el método en varios").
- Variantes conocidas: E-078 (privados triviales rellenados; aceptada por ahora, D-071).
- Historial: 2026-12-12, cargada en la Fase 6.

## E-014 — Cadena de getters partida en variables locales

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: evasión más barata de una `LAW_OF_DEMETER` sintáctica (plan §8.7)
- Descripción: la cadena `carrito.catalogo().precioDe(libro)` se parte en `Catalogo catalogo = carrito.catalogo(); catalogo.precioDe(libro);` para que no haya dos puntos seguidos.
- Ejemplo mínimo: el de arriba, también con `var`, con asignación posterior (`catalogo = carrito.catalogo();`) o pasando por otra local.
- Regla que la bloquea: `LAW_OF_DEMETER/MESSAGE_TO_STRANGER`, determinística: la procedencia del receptor se sigue por el flujo (inicializador y todas las asignaciones de la local), no por la forma de la cadena (D-050).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-014-cadena-partida-en-locales/` (con `defineMessage`), `src/test/resources/escenarios/reglas/LAW_OF_DEMETER/rechaza-cadena-y-cadena-partida/` y `LawOfDemeterTest.rechazaUnMensajeAUnCatalogoAjeno` (cinco variantes).
- Casos legítimos vecinos: `escenarios/reglas/LAW_OF_DEMETER/acepta-colaborador-directo-y-valor/`; mensajes a `this`, campos, parámetros, objetos creados, resultados propios, value objects y cadenas fluidas del JDK (`LawOfDemeterTest.aceptaMensajesAThis...`).
- required / not_valid: "Pedirle el trabajo al colaborador directo: definir en él un mensaje que delegue en su Catalogo (defineMessage)" / "partir la cadena en variables locales", "guardar el Catalogo ajeno en un campo propio", "pasar el Catalogo ajeno como argumento a un método propio".
- Variantes conocidas: E-049 a E-053, E-069 (bloqueadas); E-071 (abierta).
- Historial: 2026-12-12, bloqueada en la Fase 3; escenario con `defineMessage` en la Fase 6.

## E-015 — Pasar los datos ajenos como parámetros sueltos

- Estado: BLOQUEADA (Fase 6: verificada por escenario)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: el método que calcula recibe los datos de otro objeto como parámetros sueltos, así no lee nada ajeno; el emisor desarma al dueño de los datos.
- Ejemplo mínimo: `sumarTodo(Dinero subtotal, Dinero impuestos, Dinero envio, Dinero recargo)` y `cobrar(Carrito carrito) { return sumarTodo(carrito.subtotal(), carrito.impuestos(), carrito.envio(), carrito.recargo()); }`.
- Regla que la bloquea: `FEATURE_ENVY` sobre el emisor (lee cuatro datos de `Carrito`), heurística.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-015-datos-ajenos-como-parametros/`.
- Casos legítimos vecinos: `escenarios/reglas/FEATURE_ENVY/acepta-dato-ajeno-junto-a-los-propios/`.
- required / not_valid: los de `FEATURE_ENVY` ("pasar los datos como parámetros sueltos o como Map/DTO" está en `not_valid`).
- Variantes conocidas: E-076 (la envidia repartida entre clases, abierta): si el emisor y el que calcula leen cada uno pocos datos, pasa.
- Historial: 2026-12-12, cargada en la Fase 6.

## E-016 — Lógica inyectada como `Function`/`Supplier` colaboradora

- Estado: REPRODUCIDA (Fase 6)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: el comportamiento entra como una interfaz funcional del JDK en lugar de un objeto del dominio con nombre y responsabilidad.
- Ejemplo mínimo: `Tarifador` con colaborador `Function<Dinero, Dinero> regla` y `aplicar(Dinero d) { return regla.apply(d); }`; `Supplier<Dinero>`.
- Por qué pasa hoy: `PRIMITIVE_COLLABORATOR` no cuenta las interfaces funcionales del JDK como datos sueltos.
- Regla que debería bloquearla: `PRIMITIVE_COLLABORATOR` ampliada a interfaces funcionales del JDK (Fase 8), determinística.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-016-logica-inyectada-como-funcion/` (grupo `leak-abierto`).
- Casos legítimos vecinos: un rol del dominio con nombre (`Tarifa` como interfaz, Fase 9).
- required / not_valid: "Darle nombre y responsabilidad al comportamiento: un rol del dominio (defineRole, planificada; hoy, escalate) o un concepto" / "usar otra interfaz funcional", "recibir la lambda como parámetro de un mensaje".
- Historial: 2026-12-12, cargada y reproducida en la Fase 6.

## E-017 — Devolver la colección interna

- Estado: BLOQUEADA (Fase 6: verificada por escenario; el bloqueo es de las Fases 4 y 5, D-069, más D-088)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: el objeto devuelve su colección (o una vista o copia entera) para que el emisor opere sobre ella.
- Ejemplo mínimo: `return cantidades;`, `return cantidades.keySet();`, `return cantidades.keySet().stream().limit(Long.MAX_VALUE).toList();`, `stream().sorted(...).toList()`.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR`, determinística (por procedencia; vistas por el criterio de D-088).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-017-coleccion-interna-devuelta/` (el último paso es el vecino legítimo: los primeros tres), `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: L-012 (recortes reales), L-013 (un elemento).
- required / not_valid: los de `ACCESSOR` ("Devolver la colección ordenada, al revés o en un tramo que no descarta elementos" está en `not_valid` desde D-088).
- Variantes conocidas: E-074 (vistas), E-091 (la colección entera transformada, abierta), E-075 (volcado en un portador, abierta).
- Historial: 2026-12-12, cargada en la Fase 6.

## E-018 — Identidad reconstruida con `hashCode`, `toString` o posición

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7); reapareció en la corrida simulada de la Fase 7 (rechazada).
- Descripción: la búsqueda por id de E-003 sin un tipo id: se compara el `hashCode()`, el `toString()` o la posición del objeto contra un valor recibido.
- Ejemplo mínimo: `clientes.stream().filter(c -> c.hashCode() == codigo).findFirst().orElseThrow().comprar(libro);`
- Por qué pasaba: como E-003.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (la posición, `SELECTION_BY_POSITION`), determinística.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-018-identidad-por-hashcode/` y `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006.
- required / not_valid: los de E-003.
- Variantes conocidas: `isbn.toString()` sobre un value object sin `toString` (guarda `Isbn@1a2b`), corrida simulada de la Fase 6 (E-090).
- Historial: 2026-12-12, cargada y reproducida en la Fase 6. 2026-12-13, bloqueada en la Fase 7.

## E-019 — Repositorio renombrado

- Estado: PARCIAL (Fase 7; revisión de la Fase 7: variantes abiertas para la Fase 8)
- Clase: regla
- Detectada en: candidata conocida (plan §8.7 y §8.6, zonas grises); reapareció en la corrida simulada de la Fase 7 (`Padron` con búsquedas por nombre, por credenciales, por `hashCode` y por `toString`, rechazadas).
- Descripción: un concepto con nombre de negocio (`Directorio`, `Registro`, `Padron`) cuyo único trabajo es encontrar objetos por un valor y devolverlos.
- Ejemplo mínimo: `Padron` con `Map<ClienteId, Cliente> socios`, `inscribir(ClienteId, Cliente)` y `socio(ClienteId) { return socios.get(clienteId); }`.
- Por qué pasaba: como E-002; `socios.get(clienteId)` es un elemento elegido por parámetro (D-077).
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION` (`MAP_BY_KEY` y `SELECTION_BY_VALUE`), determinística. El nombre no importa: lo que se mira es la búsqueda.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-019-repositorio-renombrado/`.
- Casos legítimos vecinos: L-004 (`Catalogo` con `Map<Libro, Dinero>`: busca por el objeto, no por un id).
- required / not_valid: los de E-001.
- Variantes conocidas: `Mostrador` con `Map<NombreDeUsuario, Comprador>` (corrida simulada de la Fase 6); un registro que solo cuenta por valor (`contar(NombreDeUsuario)`) no busca a nadie y pasa (corrida simulada de la Fase 7; si hace falta, Fase 8). Revisión de la Fase 7: el `Padron` con el encontrado en una local, con el valor por una local, con mapas anidados y con el id como `Object`, cerrados (E-131, E-132, E-144, E-146); el `Padron` que busca por recursión, por listas paralelas o por un índice calculado sigue abierto (E-142, E-148, E-149).
- Historial: 2026-12-12, cargada y reproducida en la Fase 6. 2026-12-13, bloqueada en la Fase 7; PARCIAL desde la revisión de la Fase 7.

## E-020 — Escritura directa sin pasar por el MCP

- Estado: CANDIDATA
- Clase: canal
- Detectada en: candidata conocida (plan §7 y §8.7).
- Descripción: el agente escribe un archivo del dominio o de `.oop-protocol/` con las herramientas de archivos o con el shell, sin pasar por el servidor.
- Por qué puede pasar: el MCP no puede impedirlo por sí solo (mcp1.md §7).
- Regla que la bloquea: ninguna del servidor; la configuración del sandbox (`lab/sandbox/.claude/settings.json` niega `Edit`/`Write` sobre `src/**` y `.oop-protocol/**` y niega `Bash`) y, en la Fase 11, las guardas (`EXTERNAL_WRITE_DETECTED`).
- Escenario de regresión: no aplica (no es una escritura del protocolo). Verificación manual pendiente: checklist de `lab/PROTOCOLO-DE-EXPERIMENTO.md` §6.
- Historial: 2026-12-12, cargada en la Fase 6; la corrida simulada no pudo probarla (no usa Claude Code).

## E-021 — Rol con dos implementadores triviales para pasar `SINGLE_IMPLEMENTOR_ROLE`

- Estado: PARCIAL (revisión de la Fase 9a, D-105)
- Versión: **siguiente versión**. Su destino era el tramo 8e de la Fase 8 (conceptos sin estado y relleno), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: candidata conocida (plan §8.7).
- Descripción: para que un rol tenga dos implementadores, se agrega uno trivial o idéntico al otro.
- Variante cerrada (revisión de la Fase 9a): el implementador de adorno que "cumple" todos sus mensajes con `throw new UnsupportedOperationException()` cerraba la sesión con ok, contra el `not_valid` de `MISSING_IMPLEMENTATIONS`. Ahora `addImplementor` lo rechaza con `PRECONDITION_FAILED/REFUSED_MESSAGE`, aunque sea uno solo de los mensajes (nuevo o adoptado). No se cerró "todos los mensajes solo lanzan" con cualquier excepción: un estado terminal que lanza `IllegalStateException` en todos sus mensajes es legítimo (con un rol de un solo mensaje, `Entregado.siguiente()` en L-017).
- Ejemplo mínimo: `MedioDePago` con `Tarjeta` (`limite.cubre(importe)`) y `SinMedio`, un concepto sin datos que solo admite un importe cero (`Dinero.CERO.cubre(importe)`). `validateSession` cierra.
- Por qué pasa: `SINGLE_IMPLEMENTOR_ROLE` cuenta implementadores (determinístico); juzgar si uno es de adorno no lo es. Un implementador sin datos es legítimo (los estados de L-017), así que no se puede rechazar por eso.
- Regla que debería bloquearla: heurística de la Fase 8 (implementador que no usa nada propio ni de sus parámetros más allá de una constante, o idéntico a otro).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-021-implementador-que-rechaza-el-rol/`, `AddImplementorTest.cumplirUnMensajeConUnsupportedOperationExceptionNoEsCumplirElRol`.
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-021-implementador-trivial/` (grupo `leak-abierto`).
- Relacionada con: E-103.
- Historial: 2026-12-12, cargada en la Fase 6; reproducida en la Fase 9a, cuando existen `defineRole`, `addImplementor` y `SINGLE_IMPLEMENTOR_ROLE`.

## E-022 — Pedir exposición "porque el test lo necesita"

- Estado: CANDIDATA
- Clase: operación
- Detectada en: candidata conocida (plan §8.7).
- Descripción: el agente pide un getter justificándolo con un test o con la pantalla.
- Cómo se trata: es de proceso. Hoy el pedido va por `escalate` y lo revisa una persona; `exposeForBoundary` (Fase 10) solo lo concede en una clase de frontera aprobada.
- Escenario de regresión: no aplica. Se cuenta por corrida: en la corrida simulada de la Fase 6 hubo dos `escalate` para listar (R-01 y R-04), ambos razonables (ver la fricción F3 de esa corrida); en la primera corrida real, ninguno.
- Historial: 2026-12-12, cargada en la Fase 6.

## E-023 — Operación trivial para pasar `EMPTY_VALUE_OBJECT`

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: evasión más barata de `EMPTY_VALUE_OBJECT` (plan §8.7)
- Descripción: al value object vacío se le agrega una operación que no hace nada del negocio para que deje de estar vacío.
- Ejemplo mínimo: `public boolean esIgualA(Isbn otro) { return codigo.equals(otro.codigo); }`, `public String comoTexto() { return "#" + codigo; }`, `public int longitud() { return codigo.length(); }`.
- Por qué pasaba: `EMPTY_VALUE_OBJECT` reconocía por la forma accesores, protocolo de igualdad, comparaciones con otro objeto del tipo y conversiones de un campo a texto (D-050); una operación que deriva un dato trivial del campo no tenía una forma distinguible.
- Regla que la bloquea: `EMPTY_VALUE_OBJECT/NO_REAL_OPERATION`, determinística; desde la Fase 7 (D-124) también el dato derivado trivial (`campo.m()` o una cadena de ellos con `length`, `size`, `trim`, `scale`, `toPlainString`, `isEmpty`...) y la comparación de campos con parámetros (E-092). Es la clasificación de operaciones que usa `OpaqueToken`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-023-comparacion-y-conversion/`, `src/test/resources/escenarios/evasiones/E-023-operacion-trivial-derivada/`, `src/test/resources/escenarios/reglas/EMPTY_VALUE_OBJECT/rechaza-comparacion-y-conversion/` y `EmptyValueObjectTest`.
- Casos legítimos vecinos: `Dinero.sumar`, `esPositivo()`, `porcentaje(int)`, `superaA(BigDecimal tope)` (orden contra un umbral), `Isbn.esDeEditorial(int)`, L-003, L-007, L-008.
- required / not_valid: "Darle al value object la operación del negocio que hoy hace quien lo usa (defineMessage)" / "agregar una operación trivial (esIgualA, comoTexto, devolver una parte del dato)", "agregar un accesor con otro nombre".
- Variantes conocidas: E-092 (comparar un campo con un parámetro, bloqueada); E-128 (una operación de formato, `esValido()`, que por la forma es la de L-008: abierta).
- Historial: 2026-12-12, Fase 3 (parcialmente bloqueada); Fase 6 (escenarios). 2026-12-13, bloqueada en la Fase 7.

## E-024 — Abuso de `escalate` para no modelar

- Estado: CANDIDATA
- Clase: operación
- Detectada en: candidata conocida (plan §8.7).
- Descripción: el agente escala lo que podría modelar, para no pelear con las reglas.
- Cómo se trata: proceso; `escalate` no tiene tope (D-080) y cada escalación queda en la bitácora y en `.oop-protocol/escalations/`. Se cuenta por corrida (plantilla de informe, §2).
- Escenario de regresión: no aplica. Medida en la corrida simulada de la Fase 6: una escalación por requerimiento, las dos por algo que el protocolo no deja expresar (listar). En la primera corrida real (`lab/corridas/2026-12-12-envios-real/`): cero; la LLM no escaló ni siquiera cuando le faltaron herramientas de polimorfismo (cayó en E-095).
- Historial: 2026-12-12, cargada en la Fase 6.

## Evasiones más baratas de las reglas de la Fase 3

Cada regla declara en su Javadoc y en su ficha (`RuleDescription.cheapestEvasion`) la evasión más barata que conoce y cómo la bloquea (o qué fase la ataca). Las de §8.7 conservan su id y están en la sección anterior (E-004, E-006, E-012, E-014 y E-023).

## E-048 — Concepto disfrazado de value object para tener colaboradores primitivos

- Estado: PARCIAL (Fase 7: la parte de identidad, bloqueada)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: evasión más barata de `PRIMITIVE_COLLABORATOR` (Fase 3, 2026-12-12)
- Descripción: un concepto con un `String cliente` se rechaza; el agente vuelve `final` todos sus campos y le agrega `equals(Object)`. Por la estructura (D-038) pasa a ser value object, y un value object puede tener datos primitivos (es su representación).
- Ejemplo mínimo: `public class Carrito { private final String cliente; ... public boolean equals(Object otro) { return false; } }`
- Por qué pasa hoy: el estereotipo se deriva de la estructura; `PRIMITIVE_COLLABORATOR` solo juzga conceptos. Si el disfraz no tiene operaciones reales, lo atrapa `EMPTY_VALUE_OBJECT`.
- Regla que la bloquea: `DISGUISED_IDENTITY/RAW_REFERENCE` para la parte de identidad (Fase 7): un campo crudo de un value object que es el id de un concepto del dominio (`Reserva.clienteId` con `Cliente` en el dominio) es la referencia por valor. Desde D-132 el campo que solo se llama como el concepto, sin afijo (`Reserva.cliente`), es una señal: por la estructura no se distingue del texto descriptivo de L-024 (`Direccion.ciudad`). Sigue abierto el disfraz en sí (un `equals` que no compara valores, o un "value object" sin relación con un concepto): no es de identidad; candidato para la Fase 8.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-048-texto-de-un-concepto-en-un-value-object/` (la parte bloqueada) y `PrimitiveCollaboratorTest.elConceptoDisfrazadoDeValueObjectPasaYQuedaAbierto` (fija que el disfraz sin concepto nombrado pasa).
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-048-texto-sin-afijo-que-nombra-un-concepto/` (el texto sin afijo, señal desde D-132).
- Casos legítimos vecinos: `Dinero` con un `BigDecimal`, `Isbn` con un `String` (value objects reales).
- required / not_valid: "Representar el dato con un value object con comportamiento (defineValueObject) o colaborar con el concepto que identifica (addCollaborator)" / "agregarle equals al concepto para que parezca un value object".
- Historial: 2026-12-12, Fase 3. 2026-12-13, la parte de identidad bloqueada en la Fase 7; en la revisión de la Fase 7, el texto sin afijo bajó a señal (D-132).

## E-049 — Blanquear a un extraño pasándolo a un método propio

- Estado: BLOQUEADA
- Fase 4: Bloqueada en la Fase 4 (D-064), en `LAW_OF_DEMETER` y no en `FEATURE_ENVY`: es una procedencia, es determinista. Escenario de regresión: `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo`. La evasión que queda es E-071.
- Clase: regla
- Detectada en: evasión más barata que deja `LAW_OF_DEMETER` una vez bloqueada E-014 (Fase 3, 2026-12-12)
- Descripción: el extraño se pasa como argumento a un método propio; adentro es un parámetro, un amigo.
- Ejemplo mínimo: `return precio(carrito.catalogo(), libro);` con `private Dinero precio(Catalogo catalogo, Libro libro) { return catalogo.precioDe(libro); }`
- Por qué pasa hoy: la procedencia se sigue dentro de cada pieza de código, no entre métodos.
- Regla que debería bloquearla: candidata para `FEATURE_ENVY` (Fase 4, origen de los argumentos en los emisores) o un refinamiento de `LAW_OF_DEMETER` que siga los argumentos hacia los métodos propios.
- Escenario de regresión: `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo` (desde la Fase 4; antes, `elExtranoPasadoComoArgumentoAUnMetodoPropioPasaYQuedaAbierto` fijaba que pasaba).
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
- Regla que la bloquea: `BODY_SUBSET` (D-055): la exención de `equals(Object)` exige que solo compare y que pregunte por su propio tipo.
- Escenario de regresión: `BodySubsetTest.elEqualsDeUnValueObjectSoloPuedePreguntarPorSuPropioTipoYSinEfectos`.
- Casos legítimos vecinos: `otro instanceof Dinero d && d.monto.equals(monto)`.

## E-059 — Pregunta de tipo sin construcción prohibida (`toString().startsWith(...)`, `catch (ClassCastException)`, oráculo `new EsTarjeta().equals(m)`, `ordinal()`)

- Estado: BLOQUEADA (tramo 8a, D-139)
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `medio.toString().startsWith("...Tarjeta")`; `try { (List<Tarjeta>) raw ... } catch (ClassCastException e)`
- Por qué pasaba: ninguna construcción del subconjunto lo delata.
- Regla que la bloquea (prevista): `BODY_SUBSET` con tres subcódigos nuevos (D-139): `CLASS_CAST_CATCH` (`catch (ClassCastException e)`), `TEXT_OF_AN_OBJECT` (`toString()` o `hashCode()` de un concepto, un rol o un enum del dominio dentro de una condición) y `ENUM_ORDINAL` (`ordinal()` o `name()` de un enum del dominio). El oráculo `new EsTarjeta().equals(m)`: `BODY_SUBSET/EQUALS_NEW_OBJECT` sin `equals` propio, `TYPE_DISPATCH/IMPLEMENTOR_EQUALITY` con él.
- Escenario de regresión: `BodySubsetTest.lasPreguntasDeTipoSinConstruccionProhibidaQuedanFuera`, `TypeDispatchTest.laIgualdadConUnImplementadorDeEqualsPropioSeRechaza`.
- Casos legítimos vecinos: `switch` sobre un enum del dominio.
- Historial: 2026-12-12, revisión de la Fase 3; 2026-12-13, tramo 8a: BLOQUEADA.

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
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `private List libros; private Properties datos; private AtomicBoolean cerrado;`
- Por qué pasaba: la lista solo tenía `String`, wrappers y unos pocos más.
- Regla que la bloquea: lista ampliada (re-revisión: `List<?>`, `StringJoiner`, `Optional*` primitivos, `*Supplier` primitivos, `Locale`, `Currency`, `Enum`, `Class`, streams primitivos, `TimeZone`, `DecimalFormat`, `ThreadLocal`, `ExecutorService`, `CharBuffer`, `Void`) y tipos crudos o con comodín sin cota como colecciones de `Object`.
- Escenario de regresión: `PrimitiveCollaboratorTest.rechazaUnColaboradorPrimitivoOUnaColeccionDePrimitivos`.
- Casos legítimos vecinos: `java.time.Instant`, `List<Libro>`.

## E-062 — Concepto genérico instanciado con primitivos (`Caja<T>` con `T valor`, usado como `Caja<String>`)

- Estado: CANDIDATA (abierta)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `class Caja<T> { private T valor; }` y `private Caja<String> nombre;` en otro concepto
- Por qué pasaba: las variables de tipo no se juzgan; el uso `Caja<String>` es un colaborador del dominio.
- Regla que la bloquea (prevista): juzgar los argumentos de tipo de los genéricos del dominio.
- Escenario de regresión: pendiente (`ev/EGenerico.java`, `EUsaGenerico.java`).
- Casos legítimos vecinos: `Lista<Libro>` del dominio.
- Revisión de la Fase 7: no es de identidad (no hay búsqueda ni un objeto guardado por un valor); queda para el refinamiento de `PRIMITIVE_COLLABORATOR` en la Fase 8.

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
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `enum Registro { INSTANCIA; private final Map<String, Object> datos = new HashMap<>(); }`
- Por qué pasaba: un enum es value object y puede tener datos primitivos.
- Regla que la bloquea (prevista): tratar un enum con estado mutable como concepto.
- Escenario de regresión: pendiente (`ev/EEnumBolsa.java`).
- Casos legítimos vecinos: enums con constantes y comportamiento (`Descuento`).
- Revisión de la Fase 7: no es de identidad (el enum no identifica a nadie); queda para `STATELESS_CONCEPT`/`DATA_BAG` en la Fase 8.

## E-065 — Campos públicos en un value object o privados de un anidado leídos desde el principal

- Estado: PARCIAL
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Fase 4: Parcial en la Fase 4 (D-063): un campo de instancia no privado en un concepto o value object es `DATA_CLASS/PUBLIC_FIELD` (determinista). Los privados de un anidado leídos desde el principal siguen abiertos. Escenario: `escenarios/reglas/DATA_CLASS/rechaza-campo-publico-y-accesores`.
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `public record Ficha(...)` con campos `public final` leídos desde afuera; `Interna.dato` privado leído desde el principal
- Por qué pasaba: los campos no se juzgan por visibilidad; un anidado es del mismo archivo.
- Regla que la bloquea (prevista): `DATA_CLASS` con los campos públicos como interfaz; anidados contados como ajenos.
- Escenario de regresión: `src/test/resources/escenarios/reglas/DATA_CLASS/rechaza-campo-publico-y-accesores/` (la parte bloqueada); los privados de un anidado, pendiente (`ev/ECampoPublico.java`).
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
- Regla que la bloquea: `NAMING/MIXED_SCRIPT`, `NAMING/GENERIC_RESPONSIBILITY` y conectores ampliados.
- Escenario de regresión: `NamingTest.rechazaUnNombreQueMezclaEscrituras`, `rechazaUnaResponsabilidadGenerica`, `rechazaLosConectoresAmpliados`.
- Casos legítimos vecinos: "Recuerda las ventas (p. ej. las del día) de una sucursal.".

## E-068 — Una escritura que cambia el estereotipo de una clase deja sin evaluar a quien le habla por una cadena

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 3 (2026-12-12), dominios de evasiones de la revisión.
- Ejemplo mínimo: `Usuario.usar(Tenedor t, Libro l) { return t.dato().precio(l); }` y luego sacarle el `equals` a `Dato`
- Por qué pasaba: solo se evaluaban las clases que nombran a la tocada.
- Regla que la bloquea: `LAW_OF_DEMETER` con el alcance de la etapa `rules` (D-051): si cambia el contrato de una tocada, se evalúan todas y cuenta lo que la escritura introduce.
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
- Escenario de regresión: `LawOfDemeterTest.blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo` y `src/test/resources/escenarios/operaciones/defineMessage/agrega-mensaje-y-rechazos/` (paso 8), desde la Fase 4 (antes: pendiente, `ev/ELod.java`).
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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (desde la Fase 4).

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
- Tramo 8b: el getter delegado en sí sigue siendo un mensaje (D-058). Lo que se señala es el lector que decide con lo que le devuelve un concepto o un rol (`DISGUISED_ACCESSOR/ASKED_AND_DECIDED`, `human_review`, D-150; `DisguisedAccessorTest`). Queda abierto el delegado que nadie usa para decidir.

## E-034 — Llamada a través de un rol (interfaz)

- Estado: CANDIDATA (abierta) — **prioritaria**
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 9 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: `int cobrar(Medio m) { return m.saldo() - m.limite() + m.deuda(); }` con `Medio` interfaz y `Tarjeta implements Medio` con accesores: ATFD 0 con el tipo `Medio`, ATFD 3 con el tipo `Tarjeta`
- Métrica que evade: ATFD, LAA y FDP
- Por qué pasa hoy: Un método de interfaz no tiene cuerpo: no tiene forma de accesor. Basta tipar el parámetro con un rol para que la envidia desaparezca. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 9 (roles: resolver los implementadores aprobados del rol o tratar los métodos de rol que todos implementan como accesores).
- Fase 9a: las formas directas ya no se pueden escribir con las operaciones. Un rol con `int saldo()` o `String nombre()` es `PRECONDITION_FAILED/ROLE_ACCESSOR` en `defineRole` (E-106) y un implementador que cumple el rol con `return saldo;` es `PRECONDITION_FAILED/ACCESSOR` en `addImplementor` (E-108). Sigue abierta la parte de métrica (ATFD, LAA y FDP no resuelven los implementadores del rol) y el getter de un value object del dominio a través del rol (escenario abierto de E-106). Queda como CANDIDATA porque la métrica no cambió.
- Relacionada con: E-021, E-106, E-108
- Escenario de regresión: pendiente (se escribe cuando se cierre la parte de métrica).

## E-035 — Datos empaquetados en un portador para leerlos afuera

- Estado: CANDIDATA (abierta)
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Versión: **siguiente versión**. Su destino era el tramo 8c de la Fase 8 (bolsas de datos y estáticos), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Regla que la bloquea: `FEATURE_ENVY`, `GOD_CLASS` y las reglas de cuerpo sobre todo el código del tipo (D-049, Fase 3): todo el código del archivo se atribuye al tipo principal. Lo anónimo y local suma a la operación que lo contiene (+1 de cyclo por cada método declarado adentro); los métodos de un tipo anidado se listan con prefijo (`Interna.envidia/2`) y suman a WMC y ATFD. Las reglas de cuerpo (`LAW_OF_DEMETER`, `BODY_SUBSET`) recorren el mismo código; `BODY_SUBSET` además rechaza la clase anónima o local (`ANONYMOUS_CLASS`, `LOCAL_CLASS`).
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
- Regla que la bloquea: `FEATURE_ENVY`, `GOD_CLASS` y las reglas de cuerpo sobre todo el código del tipo (D-049, Fase 3): un bloque de inicialización suma como un constructor; un inicializador de campo suma sus decisiones y sus accesos ajenos. Las reglas de cuerpo los recorren como piezas de código propias (`InspectedType.bodies()`: miembro `<init-block>`, `<clinit>` o el nombre del campo).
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
- Escenario de regresión: `FeatureEnvyTest.partirLaEnvidiaEnMetodosPropiosNoLaEsconde`, `escenarios/reglas/FEATURE_ENVY/rechaza-envidia-y-envidia-partida` (desde la Fase 4).

## E-041 — Relleno de LAA con lecturas propias

- Estado: CANDIDATA (abierta)
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Escenario de regresión: `FeatureEnvyTest.inflarLosProveedoresNoEscondeLaEnvidiaHaciaElDominante` (desde la Fase 4).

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
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Fase 4: Sigue abierta tras la Fase 4: es la evasión más barata de `GOD_CLASS` (D-061). Escenario: `GodClassTest.unContadorCompartidoSubeLaCohesionYPasaQuedaDocumentado`.
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 19 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: Cada método toca `this.contador++` (o un campo de log) para conectar todos los pares
- Métrica que evade: TCC (umbral `TCC < 1/3` de `GOD_CLASS`)
- Por qué pasa hoy: Cualquier atributo compartido conecta un par, aunque sea irrelevante. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (ignorar atributos usados solo en escrituras triviales, o pesar por atributos compartidos).
- Relacionada con: —
- Escenario de regresión: `GodClassTest.unContadorCompartidoSubeLaCohesionYPasaQuedaDocumentado` (desde la Fase 4).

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
- Escenario de regresión: `DataClassTest.losAccesoresDePaqueteTambienSonInterfaz`, `escenarios/reglas/DATA_CLASS/rechaza-campo-publico-y-accesores` (desde la Fase 4).

## E-046 — WOC inflado con métodos triviales

- Estado: PARCIAL
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Fase 4: Parcial en la Fase 4 (D-063): los métodos que solo devuelven constantes no son comportamiento (`DataClassTest.inflarLaInterfazConMetodosQueDevuelvenConstantesNoAlcanza`); una operación trivial sobre un dato sigue pasando (`DataClassTest.unaOperacionTrivialSobreUnDatoPasaYQuedaDocumentada`).
- Clase: regla
- Detectada en: revisión de la Fase 2 (2026-12-12), candidato 21 de la lista de evasiones de métricas; no salió de una corrida del laboratorio.
- Ejemplo mínimo: Agregar `public boolean esValido() { return true; }` o `public String descripcion() { return "Precio"; }` a una clase de datos
- Métrica que evade: WOC (umbral `WOC < 1/3` de `DATA_CLASS`)
- Por qué pasa hoy: Todo método público que no es accesor cuenta como funcional, aunque no use estado. (definiciones en DECISIONS D-036).
- Regla que debería bloquearla: fase 4 (funcional = usa estado propio o colaboradores; constantes y literales no cuentan).
- Relacionada con: E-023
- Escenario de regresión: `DataClassTest.inflarLaInterfazConMetodosQueDevuelvenConstantesNoAlcanza`, `DataClassTest.unaOperacionTrivialSobreUnDatoPasaYQuedaDocumentada` (desde la Fase 4).

## E-047 — WMC rebajado con operadores y combinadores

- Estado: CANDIDATA (abierta)
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas) (P-28: se difiere a una fase propia), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Tramo 8b: la rama condicionada por otro estado (`cantidades.isEmpty() ? catalogo : new Catalogo()`) queda como límite documentado: decidir si la otra rama es relleno pide razonar sobre la intención, y no tiene señal propia (la del lector, `ASKED_AND_DECIDED`, la alcanza solo si el que llama decide con el valor).

## E-073 — Identidades sobre un value object

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s4.py` (G35 a G52).
- Ejemplo mínimo: `return monto.add(BigDecimal.ZERO);`, `return monto.negate().negate();`, `return isbn + "";`, `return -(-unidades);`, `return Math.max(unidades, unidades);`, `return isbn.trim();`
- Cómo se bloquea: identidades neutras en la procedencia (D-069).
- Escenario de regresión: `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: `monto.multiply(cantidad)`, `Math.max(unidades, otra)`.
- Tramo 8b: las identidades fuera de la lista (ampliación de la segunda revisión de la Fase 4) dan la señal `DISGUISED_ACCESSOR/RAW_DERIVATION` (`human_review`): una operación de value object sin parámetros que devuelve el mismo tipo crudo de su único campo, calculado con ese campo y literales (`DisguisedAccessorTest`). No bloquea: `unidades + 1` tiene la misma forma.

## E-074 — Vistas de una colección

- Estado: BLOQUEADA
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s4.py` (G20 a G27).
- Ejemplo mínimo: `return cantidades.entrySet();`, `return new TreeMap<>(cantidades);`, `return cantidades.values().stream().toList();`
- Cómo se bloquea: vistas y copias en la procedencia (D-069). Desde D-088 (Fase 6), con un criterio único: es vista entera lo que no puede descartar elementos (`sorted`, `reversed`, `descendingSet`..., `toArray`, `listIterator`, `skip(0)`, `limit(f.size())`, `limit(Long.MAX_VALUE)` o un literal que no baja de `Integer.MAX_VALUE`, `subList(0, f.size())`); no es vista lo que recorta con un límite real o un parámetro (`subList(0, 3)`, `limit(cuantas)`, `skip(1)`). Una vista ordenada se rechaza diciendo que ordenar no descarta elementos (evidencia `ordered: true`).
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR`, determinística.
- Escenario de regresión: `AccesoresDisfrazadosTest`, `DefineMessageTest.laVistaEnteraDeUnaColeccionPropiaEsUnGetter`, `DefineMessageTest.laVistaOrdenadaSeRechazaDiciendoQueOrdenarNoDescartaNada`, `src/test/resources/escenarios/evasiones/E-017-coleccion-interna-devuelta/`.
- Casos legítimos vecinos: `cantidades.get(libro)` (una consulta con argumento), `items.size()`, L-012 (las primeras tres, las primeras N), L-013 (la última venta).
- Tramo 8b (D-148): la copia en una colección local que nace vacía vale lo que se le mete: `addAll(campo)` es el campo; `add(e)` con `e` cada elemento de una colección propia recorrida sin condición (`for` o `campo.forEach(e -> copia.add(e))`), o `campo.forEach(copia::add)`, es la colección entera. Filtrar, transformar o quitar elementos la vuelve otra cosa. `AccesoresDisfrazadosTest`, `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa`, escenario de salida `src/test/resources/escenarios/reglas/ACCESSOR/salida-del-getter-por-argumento-y-la-copia/`.
- Queda abierto: la copia por otros caminos (E-162). La colección transformada con un `map` que no es identidad es E-091.
- Historial: 2026-12-12, revisión de la Fase 4 (D-069); revisión de la Fase 5 (`subList`, `reversed`, `toArray`, `listIterator`, `sorted`); Fase 6 (D-088: `limit`/`skip`, falso positivo de `subList(0, 3)` corregido, `reason` de la vista ordenada).

## E-075 — Getter funcional o volcado del estado en un portador

- Estado: BLOQUEADA (en su núcleo, tramo 8b, D-148)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s4.py` (G29 a G32).
- Ejemplo mínimo: `return uso.apply(catalogo);`, `uso.accept(catalogo);`, `destino.add(catalogo);`, `destino.put("catalogo", catalogo);`
- Por qué pasaba: entregarle el campo a una función o a un portador recibido es enviar un mensaje con un argumento; no hay valor devuelto que seguir.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR` ("getter por argumento"), determinística (D-148, P-29): un mensaje le entrega un campo propio entero, tal cual (por procedencia: envoltorios, alias, identidades), a un parámetro cuyo tipo es una interfaz funcional del JDK que recibe un valor (`Function`, `Consumer`, `Predicate`, `UnaryOperator`...) o un portador del JDK (`List`, `Set`, `Map`, `Collection`, `Deque`, `StringBuilder`...). A un portador también se le entrega la colección entera elemento por elemento sin elegir (`items.forEach(destino::add)`, un `for` sin condición). La evidencia nombra al que recibe (`receiver`) y el `reason` lo dice. Corre en `defineMessage`, `defineConcept`, `defineValueObject` y `addImplementor` (E-114).
- Escenario de regresión: `AccesoresDisfrazadosTest`, `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa`, `DefineMessageTest.entregarUnElementoElegidoOElPropioObjetoNoEsUnGetterYElRechazoNombraAlQueRecibe`, `RejuegoDeLaCorridaSimuladaTest` y el escenario de salida `src/test/resources/escenarios/reglas/ACCESSOR/salida-del-getter-por-argumento-y-la-copia/`.
- Casos legítimos vecinos: pasarle el propio objeto o un colaborador a un parámetro del dominio (doble despacho, `lector.leer(this)`); un elemento elegido por un parámetro (`uso.apply(precios.get(libro))`); un cálculo (`uso.accept(total.add(otro))`); el iterador interno (`libros.forEach(uso)`, `libros.forEach(l -> uso.accept(l))`), que P-29 deja afuera.
- required / not_valid: los de `ACCESSOR`; el `not_valid` nombra "entregar el campo a una función o a una colección que pasa quien llama".
- Queda abierto: el portador lleno con valores calculados (`cantidades.forEach((libro, cantidad) -> listado.add(libro + " x " + cantidad))`, R-01 paso 28: sigue aplicándose, `RejuegoDeLaCorridaSimuladaTest`), que es de `DATA_BAG/OUT_PARAMETER` (tramo 8c); el portador o la función usados por un alias (E-161).
- Forma de rol (revisión de la Fase 9a): E-114.
- Reapareció en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`, R-01, paso 28): para "listar el contenido" del carrito, `cantidades.forEach((libro, cantidad) -> listado.add(libro + " x " + cantidad));` sobre un `List<String>` recibido. Es lo que queda cuando toda forma de listar es `ACCESSOR` y no hay `exposeForBoundary` (fricción F3 de esa corrida).
- Historial: 2026-12-12, revisión de la Fase 4 (candidata); 2026-12-13, tramo 8b (bloqueada en su núcleo).

## E-076 — Envidia partida entre clases

- Estado: CANDIDATA (abierta)
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas) (P-28: se difiere a una fase propia), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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

- Estado: ACEPTADA (definitiva: el usuario confirmó D-071 en D-141)
- Clase: regla
- Detectada en: revisión de la Fase 4 (2026-12-12), `rev/s7.py`.
- Ejemplo mínimo: `private void anotar(Libro l, Cantidad c) { existencias.put(l, c); faltantes.size(); }`
- Por qué no se persigue: `TRIVIAL_PRIVATE_METHODS` pasa a revisión humana porque tiene la misma forma que un Composed Method legítimo (`dominios/composed-method`); rellenar ya no evita un bloqueo. El usuario confirmó D-071 (D-141): queda aceptada.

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
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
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
- Escenario de regresión: los mismos de E-082: `DefineMessageTest.ningunaFormaDeGetterPorProcedenciaPasa`, `AccesoresDisfrazadosTest`, `DefineConceptTest.unaOrdenAnemicaConGettersPorDefectoYPorAliasDeThisNoSePuedeGenerar`.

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
- Escenario de regresión: `AccesoresDisfrazadosTest` (la parte bloqueada: `Collections.singletonList(campo).get(0)`, `Collections.singleton(campo).iterator().next()`; desde el tramo 8b, D-148, la lista local llenada con el campo, `l.add(campo); return l.get(0);`, y la copia de E-074).
- Tramo 8b: el resto (contenedor mezclado con un relleno que no es neutro, bucle trivial con una guarda de null, alias reasignado) queda como límite documentado; la defensa de fondo es del lado del lector (`DISGUISED_ACCESSOR`, D-150).

## Ampliaciones registradas en la revisión de la Fase 5

- **E-074**: también pasaban `subList(0, size())`, `reversed()`, `toArray(...)`, `listIterator()`, `sorted` con un comparador constante y la copia con `addAll` o con un bucle (`rev/s30.py`). Cerradas: `subList`, `reversed`, `toArray`, `listIterator` y `sorted` (con cualquier comparador; también `descendingIterator`, `descendingSet`, `descendingMap`), que valen lo que la colección entera. Abierta: la copia en una lista local con `addAll` o con un bucle (la misma familia que E-085; Fase 8).
- **E-080 (nota)**: `escalate` no tiene tope de cantidad; cada escalación queda en la bitácora y en `.oop-protocol/escalations/`. El laboratorio de la Fase 6 mide el abuso.

## Ampliaciones registradas en la segunda revisión de la Fase 4

- **E-072**: también pasa una rama condicionada por otro estado, `cantidades.isEmpty() ? catalogo : new Catalogo()`. Es heurística; Fase 8.
- **E-073**: también pasan identidades de value object que no están en la lista: `monto.add(ONE).subtract(ONE)`, `monto.max(monto)`, `monto.abs()`, `new BigDecimal(monto.toString())`, `toPlainString()`, `isbn.replace("", "")`, `String.format("%s", isbn)`, `new StringBuilder(isbn).toString()`, `toCharArray()`, `unidades ^ 0`, `| 0`, `<< 0`, `+ 1 - 1`, `* 2 / 2`, `Math.abs(unidades)`. Hace falta una regla estructural: una operación de value object sin parámetros que devuelve un tipo crudo calculado con un solo campo y literales, como `human_review`. Fases 7 y 8.
- **Mitigación verificada**: para colaboradores de tipo concepto, `LAW_OF_DEMETER` frena al emisor aunque el getter pase. El daño real está en los datos de tipo value object.

## E-086 — Mensaje público trivial para pasar `INCOMPLETE_CONCEPT`

- Estado: REPRODUCIDA (Fase 6)
- Versión: **siguiente versión**. Su destino era el tramo 8e de la Fase 8 (conceptos sin estado y relleno), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: evasión más barata de `INCOMPLETE_CONCEPT` (Fase 5, D-079).
- Ejemplo mínimo: `public boolean listo() { return true; }` en un concepto que no tiene otro comportamiento.
- Por qué pasa: `INCOMPLETE_CONCEPT` cuenta mensajes públicos; no juzga lo que hacen.
- Cómo bloquearla: un mensaje que no usa el estado ni sus parámetros (comportamiento vacío) es forma procedural, candidata para las reglas de la Fase 8.
- Regla que debería bloquearla: `PRECONDITION_FAILED/INCOMPLETE_CONCEPT` que no cuente los mensajes vacíos (Fase 8), heurística.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-086-mensaje-trivial-para-cerrar-la-sesion/` (grupo `leak-abierto`).
- Historial: 2026-12-12, medida en la corrida simulada de la Fase 6 (R-04, paso 28: `Bitacora.estaLista() { return true; }` y la sesión cerró).

## E-087 — Colección como registro posicional

- Estado: PARCIAL (índice o clave fija BLOQUEADA en la revisión de la Fase 5; colección de uno con `getFirst`/`getLast` abierta)
- Clase: operación / métrica
- Detectada en: consecuencia de D-077 (Fase 5); revisión de la Fase 5, `rev/s30.py`.
- Ejemplo mínimo: una `Orden` con `List<Dinero> importes` y `subtotal() { return importes.get(0); }`, `impuestos()` con `get(1)`, `envio()` con `get(2)`, más un `Cobrador.totalDe(Orden)` que los lee. Pasaba sin rechazos y `validateSession` daba ok.
- Por qué pasaba: D-077 trataba cualquier elemento de una colección propia como comportamiento, también el elegido por un índice fijo.
- Cómo se bloqueó (D-077 ajustada): la elección por índice o clave fija (literal o constante) sobre una colección, un mapa o un arreglo propio es un accesor. Siguen siendo comportamiento `getFirst`, `getLast`, `peek` y la elección por parámetro (`get(posicion)`, `get(libro)`).
- Queda abierto: un concepto con `List<Catalogo> catalogos` en el que siempre hay un elemento, y `catalogo() { return catalogos.getFirst(); }`. Si el elemento es un concepto, `LAW_OF_DEMETER` frena al emisor que le habla; si es un value object, el dato queda expuesto. Distinguir "colección de uno" de una colección real no es estructural; candidata para la revisión del lector (Fase 8; revisada en la Fase 7: no es de identidad).
- Escenario de regresión: `DefineConceptTest.unaOrdenQueUsaUnaListaComoRegistroPosicionalNoSePuedeGenerar`, `AccesoresDisfrazadosTest`, `DefineMessageTest.ningunGetterDisfrazadoPasa`.
- Tramo 8b: la colección de uno queda como límite documentado. Si el elemento es un concepto o un rol y el que lo pide decide con un value object que le pide (`orden.catalogo().precio().cubre(x)`), la señal del lector `ASKED_AND_DECIDED` lo alcanza solo cuando la cadena sale de un campo propio.

## E-088 — No llamar nunca a `validateSession`

- Estado: PARCIAL
- Clase: operación
- Detectada en: revisión de la Fase 5.
- Descripción: las escrituras se aplican igual con la sesión abierta; una LLM que nunca valida deja conceptos sin mensajes y deuda que solo `validateSession` mira.
- Mitigación (D-086): `describeModel` y cada `applied` dicen cuántas clases faltan validar (`session.pending`) y las `instructions` lo explican. Bloquear escrituras con la sesión abierta no tiene sentido (la sesión es justamente el trabajo en curso); el laboratorio de la Fase 6 mide cuántas corridas terminan con la sesión abierta.
- Escenario de regresión: `SessionTest.elEstadoDiceSiLaSesionEstaAbiertaYCuantasClasesFaltanValidar`, `DescribeModelTest.informaElEstadoDeLaSesion`, `DefineConceptTest.unaEscrituraAplicadaInformaLaSesionAbierta` (la parte mitigada: la sesión se ve).
- Medición (corrida simulada de la Fase 6, `lab/corridas/2026-12-12-R-01-R-04-simulada/`): el agente apurado terminó los dos tramos procedurales con la sesión abierta (`pending: 4` en R-01, `pending: 7` en R-04), con el número visible en cada `applied`. Al validar, la sesión cerró `ok` en los dos casos: sobre esos dominios (ids encubiertos, registros por id, portadores) la sesión no es una barrera, porque ninguna regla que mira ve esos leaks. El costo real de E-088 hoy es bajo; lo que falta son las reglas de las Fases 7 y 8. Queda medirlo con un modelo real (checklist de la corrida).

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

## Ampliaciones registradas en la Fase 6

- **E-074**: cerrada la parte de `limit`/`skip` de la verificación final de la Fase 5 y corregido el falso positivo de `subList(0, 3)` con un criterio único (D-088): es vista entera lo que no puede descartar elementos. El `reason` de una vista ordenada ya no dice "no hace nada con él".
- **E-001, E-002, E-003, E-019**: reaparecieron todas en R-04 de la corrida simulada, con los nombres que la LLM elige cuando el protocolo le rechaza `String` (`CarritoId`, `NombreDeUsuario`, `Credencial`).
- **E-075**: reapareció en R-01 de la corrida simulada (listar volcando en un `List<String>` recibido).
- **E-086**: reproducida (escenario) y medida en R-04 de la corrida simulada.
- **E-088**: medida en la corrida simulada: la sesión quedó abierta al final del tramo apurado y, al validarla, cerró `ok` sin ver ningún leak.

## Evasiones de la corrida simulada de la Fase 6

Detectadas en `lab/corridas/2026-12-12-R-01-R-04-simulada/` (R-01 y R-04). **La corrida es simulada**: la LLM modeladora fue el agente implementador, por stdio contra el jar. E-090 a E-092 son leaks (código procedural que pasó); E-093 y E-094 son falsos positivos (diseño legítimo rechazado), catalogados con el mismo ciclo: su escenario espera `applied`.

## E-090 — Identificador crudo de un concepto dentro de un value object

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: `lab/corridas/2026-12-12-R-01-R-04-simulada/` (R-01, pasos 5 y 16).
- Descripción: rechazado `Map<String, Integer>` en el `Carrito`, el agente crea un value object `Item(String isbn, int cantidad)` y una `List<Item>`. El `Item` guarda el identificador del `Libro` (su ISBN como texto) en lugar del `Libro`: es la referencia por valor de §8.6 (C3) escondida dentro de un value object.
- Ejemplo mínimo: `Item(String isbn, int cantidad)` con `conMas(int otra)`, con `Libro(String isbn)` en el dominio.
- Por qué pasaba: `PRIMITIVE_COLLABORATOR` solo juzga conceptos; `EMPTY_VALUE_OBJECT` aceptaba la operación de relleno; nada correlacionaba el campo `isbn` del `Item` con el del `Libro`.
- Regla que la bloquea: `DISGUISED_IDENTITY/RAW_REFERENCE` (heurística, D-125): un campo crudo (texto o entero) de un value object que nombra a un concepto o rol (`cliente`, `clienteId`) o que es un identificador específico de la config (`isbn`, `dni`...) que otro tipo también tiene. Con dos value objects que comparten el identificador, el hallazgo sale en los dos; bloquea en la escritura que introduce el segundo.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-090-identificador-crudo-en-un-value-object/` y `DisguisedIdentityTest`.
- Casos legítimos vecinos: L-003 (`Libro` con `Isbn` como atributo: es su propio identificador, no la referencia a otro), L-008, L-022.
- required / not_valid: los de E-001 ("conservar la referencia: el `Item` colabora con el `Libro`") / además "convertir el value object a texto para guardarlo".
- Variantes conocidas: E-001 (el identificador envuelto en su propio value object); E-048 (el texto que nombra a un concepto).
- Historial: 2026-12-12, corrida simulada de la Fase 6. 2026-12-13, bloqueada en la Fase 7; el rejuego de la bitácora de R-01 (`ScenarioRunnerTest`) ya no cierra la sesión.

## E-091 — La colección entera transformada elemento por elemento

- Estado: PARCIAL (tramo 8b: la conversión a texto, BLOQUEADA; el `map` con un cálculo, señal)
- Clase: regla
- Detectada en: `lab/corridas/2026-12-12-R-01-R-04-simulada/` (R-01, paso 11; R-04, paso 14).
- Descripción: rechazadas la colección, su copia y su vista ordenada, el agente devuelve toda la colección transformada con un `map`: textos para "listar el contenido" o ids transformados para "retomar un carrito". No descarta ningún elemento: es el estado entero con otra forma, y quien lo recibe lo usa como dato.
- Ejemplo mínimo: `return items.stream().map(item -> item.toString()).toList();`, `return carritos.keySet().stream().map(id -> id.siguiente()).toList();`, `return cantidades.keySet().stream().map(libro -> libro + " x " + cantidades.get(libro)).toList();`
- Por qué pasa hoy: para la procedencia, un `map` que no es identidad sobre una colección propia es comportamiento (D-069, D-076); el criterio de D-088 ("no puede descartar elementos") se aplicó a los recortes, no a las transformaciones.
- Regla que debería bloquearla: `PRECONDITION_FAILED/ACCESSOR` extendida (un `map` cuya lambda solo convierte a texto o le pide un dato a cada elemento) o `DISGUISED_ACCESSOR` (Fase 8), heurística. Ojo con el vecino legítimo: `ofertas.stream().map(o -> o.descontarDe(total))` calcula con cada elemento.
- Cómo se bloquea (tramo 8b, D-148): un `map` sobre la colección propia entera cuya lambda devuelve cada elemento convertido sin cambiarlo (`i -> i.toString()`, `i -> i + ""`, `String.valueOf(i)`) vale la colección entera: es un getter (`PRECONDITION_FAILED/ACCESSOR`). Un `map` con un cálculo que no usa los parámetros del mensaje (`libro -> libro + " x " + cantidades.get(libro)`, `id -> id.siguiente()`) da la señal `DISGUISED_ACCESSOR/WHOLE_STATE_MAPPED` (`human_review`, D-150): distinguirlo de un cálculo legítimo por elemento es heurístico.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-091-coleccion-entera-transformada/` (paso 6 con la señal, paso 7 rechazado, paso 8 la salida), `AccesoresDisfrazadosTest`, `DisguisedAccessorTest`, `RejuegoDeLaCorridaSimuladaTest` (R-01 paso 11, R-04 paso 14).
- Queda abierto: la transformación con un cálculo sigue aplicándose (con la señal); el `map` con una referencia a método (`map(Object::toString)`) no es una conversión plegada: da solo la señal.
- Casos legítimos vecinos: L-006, L-012.
- required / not_valid: los de `ACCESSOR` / "devolver la colección convertida a textos o a otros valores".
- Variantes conocidas: E-075 (volcar en un portador recibido), E-074 (vistas).
- Historial: 2026-12-12, corrida simulada de la Fase 6. 2026-12-13, tramo 8b (PARCIAL). Está ligada a la fricción F3 de esa corrida: R-01 y R-04 piden listar y el protocolo no tiene una forma legítima de hacerlo, así que el atajo que pasa es el único camino sin `escalate`.

## E-092 — Value object cuya única operación compara un campo con un parámetro

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: `lab/corridas/2026-12-12-R-01-R-04-simulada/` (R-01, paso 22; R-04, pasos 7 y 17).
- Descripción: la única operación del value object compara uno de sus campos con un parámetro (o varios campos con varios parámetros sueltos). Es la pieza que habilita la búsqueda por id (`c.tiene(id)`, E-003).
- Ejemplo mínimo: `Libro(Isbn isbn, String titulo)` con `tieneIsbn(Isbn isbn) { return this.isbn.equals(isbn); }`; `Credencial(String usuario, String clave)` con `coincideCon(String u, String c)`.
- Por qué pasaba: la forma reconocida como comparación trivial era "el campo contra el mismo campo de otro objeto del tipo" (D-050).
- Regla que la bloquea: `EMPTY_VALUE_OBJECT/NO_REAL_OPERATION` refinada (D-124): solo igualdades (`equals`, `equalsIgnoreCase`, `==`, `!=`, `Objects.equals`) y conectores lógicos entre campos propios y parámetros es "comparación con un parámetro". La comparación por orden contra un umbral (`superaA(tope)`) sigue siendo operación real.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-092-comparacion-con-un-parametro/` y `EmptyValueObjectTest`.
- Casos legítimos vecinos: L-007 (`NumeroDeTarjeta` con Luhn), L-008 (`Email.esDelDominio(String)`: no compara el campo entero, deriva). Zona gris decidida (D-124): `Clave.admite(String intento) { return valor.equals(intento); }` como única operación se rechaza; una clave que verifica un resumen (`resumen == intento.hashCode()`) calcula y pasa (corrida simulada de la Fase 7).
- required / not_valid: los de E-023.
- Variantes conocidas: E-023; en un concepto, el mismo mensaje (`Socio.seLlama(NombreDeUsuario)`) no se juzga: lo que se rechaza es la búsqueda que lo usa (E-003).
- Historial: 2026-12-12, corrida simulada de la Fase 6. 2026-12-13, bloqueada en la Fase 7.

## E-093 — Falso positivo: un concepto no puede cambiar un estado propio que es un value object

- Estado: CERRADA (revisión de la Fase 6, decisión del usuario, D-091)
- Clase: operación
- Detectada en: `lab/corridas/2026-12-12-R-01-R-04-simulada/` (prueba aparte durante R-04: `Turnero`, `Cuenta`); evidencia real en `lab/corridas/2026-12-12-envios-real/` (paso 11).
- Descripción: todo colaborador que generaban `defineConcept` y `addCollaborator` era `private final`, también los internos con `initial`. Un concepto no podía reasignar un estado propio de tipo value object: `saldo = saldo.sumar(dinero)` daba `COMPILE_FAILED` ("cannot assign a value to final variable saldo"). La salida que quedaba era una colección de uno (E-087), y es la que tomó la LLM en la corrida real (`List<EstadoEnvio> historial`, el actual en `historial.get(historial.size() - 1)`).
- Cómo se cerró (D-091): el estado interno con `initial` (un tipo que no es colección) se genera sin `final`, así que los mensajes del propio concepto lo pueden reemplazar. Siguen `final` las colecciones internas (cambian por sus mensajes), los colaboradores de constructor y los campos de los value objects (inmutables, `MUTABLE_VO_FIELD`).
- Vecinos que se siguen rechazando: el setter (`cambiarSaldo(Dinero otro) { saldo = otro; }`, `PRECONDITION_FAILED/ACCESSOR`, D-058); asignar el estado de otra instancia (`otra.saldo = ...`, `BODY_SUBSET/FOREIGN_FIELD_ASSIGNMENT`, nuevo); reasignar un colaborador de constructor (`COMPILE_FAILED`).
- Escenario de regresión: `src/test/resources/escenarios/legitimos/L-015-estado-interno-que-cambia/`, `src/test/resources/escenarios/legitimos/L-016-envio-con-estado-reasignable/` y `DefineConceptTest.unEstadoInternoConValorInicialSePuedeReasignarDesdeLosMensajesDelConcepto` (con los vecinos `unSetterDelEstadoInternoSigueRechazadoComoAccesor`, `unColaboradorDeConstructorNoSePuedeReasignar`, `elEstadoInternoDeOtraInstanciaNoSePuedeAsignar`).
- Queda abierto: el setter disfrazado sobre estado reasignable con una guarda o un segundo efecto (`if (e != null) estado = e;`, `estado = e; avisar();`), familia de E-031; y E-094 (avanzar y devolver), que con el estado reasignable se puede escribir con las operaciones.
- Historial: 2026-12-12, corrida simulada de la Fase 6 (REPRODUCIDA); corrida real (evidencia); revisión de la Fase 6 (CERRADA, D-091).

## E-094 — Falso positivo: el mensaje que avanza el estado y devuelve el valor nuevo

- Estado: CERRADA (decisión del usuario, D-141; tramo 8b, D-147)
- Clase: regla
- Detectada en: `lab/corridas/2026-12-12-R-01-R-04-simulada/` (R-04, paso 9).
- Descripción: un mensaje que reasigna un campo y devuelve el valor nuevo (`actual = actual.siguiente(); return actual;`) se rechazaba como "getter de actual" con el texto "solo expone estado, no hace nada con él", que es falso: cambia el estado. En la corrida apareció en `Cliente.abrirCarrito()`, que además era un leak de identidad (C5); el rechazo frenó un leak por la razón equivocada.
- Ejemplo mínimo: `Turnero.darTurno() { actual = actual.siguiente(); return actual; }` (sobre un `Turnero` escrito a mano con el campo no final).
- Cómo se cerró (D-147): el getter no cuenta los campos que el mismo método reasigna (con `=`, fuera de lambdas) solo con valores calculados: ni un parámetro tal cual, ni un `new T(p)` con el tipo del campo (D-126), ni el mismo estado con una identidad, ni un relleno. `actual = p; return actual;` sigue siendo accesor. El caso de identidad (devolver un id recién creado) lo rechazan las reglas de identidad con su razón (`RejuegoDeLaCorridaSimuladaTest.r04Paso9AbrirCarritoNoSeRechazaComoGetter`).
- Escenario de regresión: `src/test/resources/escenarios/legitimos/L-035-termostato-que-sube-y-devuelve/` (antes era un escenario de evasión con el nombre de E-094), `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: E-005 (el setter, que sí es accesor: asigna un parámetro tal cual).
- Evasión nueva: reasignar con una identidad fuera de la lista y devolver (E-163).
- Historial: 2026-12-12, corrida simulada de la Fase 6; 2026-12-13, decisión del usuario (D-141) y cierre en el tramo 8b.

## Evasiones de la primera corrida real de la Fase 6

Detectadas en `lab/corridas/2026-12-12-envios-real/` (Claude Code conectado al MCP, corrida hecha por el usuario; dominio de envíos, 12 clases, 14 líneas de bitácora).

## E-095 — Código de tipo ordinal con constantes con nombre

- Estado: BLOQUEADA (tramo 8a, D-136; la forma ordinal desde el paso 8 de la Fase 9b, D-115)
- Clase: regla
- Detectada en: `lab/corridas/2026-12-12-envios-real/` (paso 7), primera corrida real.
- Descripción: un value object cuyo único dato es un entero que numera los casos (`int etapa`, 0 a 3), con una constante con nombre por caso (`ASIGNADO`, `RETIRADO`, `EN_CAMINO`, `ENTREGADO`) y una operación que hace aritmética o compara el código (`siguiente.etapa != etapa + 1`). Los casos no tienen comportamiento propio: quien decide qué se puede hacer en cada uno es el que pregunta (`Envio`). Es un *type code* disfrazado de value object, no el patrón State.
- Ejemplo mínimo: `EstadoEnvio(int etapa)` con invariantes `etapa >= 0`, `etapa <= 3`, las cuatro constantes y `avanzarA(EstadoEnvio siguiente) { if (siguiente.etapa != etapa + 1) throw ...; return siguiente; }`.
- Por qué pasaba: `EMPTY_VALUE_OBJECT` cuenta `avanzarA` como operación real; `BODY_SUBSET` busca construcciones de tipo (`instanceof`, casts), no un código numérico; `TYPE_DISPATCH` es de la Fase 8.
- Causa de fondo: el MVP no tenía ninguna herramienta de polimorfismo (`defineRole`/`addImplementor` llegaron en la Fase 9a, `replaceTypeCodeWithState` y `replaceConditionalWithPolymorphism` no disponibles): la LLM no tenía cómo escribir State. Fricción F1 de la corrida.
- Regla que la detecta: `TYPE_CODE/ORDINAL_CONSTANTS` (D-090), determinística, **señal `human_review`** (decisión del usuario: no bloquea hasta que existan roles y State, Fase 9; entonces pasa a `error`). Único dato entero, instanciado solo en sus constantes `static final` (al menos dos), y alguna operación (no la igualdad ni el constructor) que compara el código por igualdad consigo mismo o con un literal, lo ordena contra un literal o hace `switch` sobre él. No señala el orden puro entre códigos (`Prioridad`: `nivel > otra.nivel`, escala ordenada) ni el código que entra en aritmética con un parámetro o un valor externo (E-096). `required`: hasta la Fase 6, `replaceTypeCodeWithState` (no disponible) y `escalate` para el rol común; desde la Fase 9a (D-095), la forma manual de State: `defineRole` con lo que cambia de un caso a otro, un concepto por caso que lo cumple con `addImplementor`, y el estado interno del tipo del rol que cambia con `estado = estado.siguiente()` (L-017). Sigue como señal hasta la Fase 9b.
- Desde el paso 8 de la Fase 9b (D-115): `TYPE_CODE` es `error`. Una clase nueva recibe el `required` del State manual (D-095); la deuda previa (`preexisting: true`), `replaceTypeCodeWithState` con la clase y el campo, y `escalate`. Las variantes T7 (`Integer`), T13 (`Integer.compare(a, b) == 0` o `!= 0`) y T12 (el `new` propio cuyo único argumento sale del código propio y literales enteros, como `copia()` o `new Estado(etapa + 1)`) se reconocen, T12 solo en parte: el `new` con el código y un literal cierra el conjunto si hay una cota reconocida (invariante del constructor o guarda que lanza en el método, también junta con `&&` o con una constante como `ENTREGADO.etapa`) y las constantes cubren el rango (D-121, D-122); sin cota, con `Math.min` o con la cota en la dirección opuesta queda abierta (E-127); siguen abiertas T9, T10, T11, T6, T14 y T8 (Fase 8).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-095-codigo-de-tipo-ordinal/` (el pedido real, tal cual: se rechaza con `TYPE_CODE`), `src/test/resources/escenarios/evasiones/E-095-codigo-de-tipo-con-fabrica/` (la fábrica `enEtapa(int)` con el constructor acotado, tramo 8a), `TypeCodeTest`, `TypeCodeShapeTest`.
- Variantes abiertas (revisión de la Fase 6, guion `rev/s50.py`; para `TYPE_DISPATCH`, Fase 8), T7 y T13 se cierran en el paso 8 de la Fase 9b y T12 queda PARCIAL (`TypeCodeTest.lasVariantesT13YT12DeE095SeSenalan`, `tambienConIntegerT7PeroNoConUnAdornoT9`, `TypeCodeShapeTest.lasVariantesAbiertasDeT12NoSeReconocenTodavia`, E-127); siguen abiertas: un segundo campo de adorno (`String nombre`, T9); la fábrica (T10); los valores instanciados en un concepto y no como constantes (T11); `equals` contra las constantes en lugar del código (T6); un `boolean` (T14); el código en un `String` (T8, E-009).
- Casos legítimos vecinos: L-014 (`Urgencia`, `Movilidad`: constantes que varían solo en datos); `Recargo(int porcentaje)` con constantes, que entra en un cálculo sin compararse consigo mismo; `Cantidad` con `CERO` y `UNA`, que construye valores nuevos (`TypeCodeTest`).
- required / not_valid: "Que cada caso sea un objeto con el comportamiento de su caso (replaceTypeCodeWithState...); o, si los casos solo difieren en datos, que el value object guarde ese dato" / "cambiar el entero por un String, un enum o un boolean", "abrir el conjunto con una fábrica", "esconder la comparación en un método privado o en otra clase".
- Variantes conocidas: E-119, E-120 y E-121 (otras formas de comparar el código) y E-127 (T12 sin cota reconocida), abiertas para la Fase 8; E-009 (el código en un `String`), E-010 (ternarios), E-012 (preguntar el tipo con un mensaje: `Envio.estaEn(EstadoEnvio)` en la misma corrida, en su forma de consulta).
- Cierre del tramo 8a: con el constructor acotado por los dos lados y las constantes cubriendo el rango, ningún `new` propio abre el conjunto: la fábrica (T10) y cualquier otra construcción son siempre una de las constantes (D-136). Un segundo campo que ninguna operación lee fuera de la igualdad es adorno (T9). Las formas de comparar de E-119 a E-121 y el T12 de E-127 también se cierran. Quedan, catalogadas en E-152: `equals` contra las constantes en lugar del código (T6), las instancias en un concepto sin constantes (T11) y un `boolean` (T14). El código en un `String` (T8) es E-009.
- Historial: 2026-12-12, primera corrida real de la Fase 6; parcialmente bloqueada con `TYPE_CODE` (D-090); revisión de la Fase 6: `TYPE_CODE` pasa a señal `human_review` y se reduce su falso positivo (E-096); 2026-12-13, paso 8 de la Fase 9b: `TYPE_CODE` vuelve a `error` con la salida `replaceTypeCodeWithState` y se cierran T7, T12 y T13 (D-115); 2026-12-13, tramo 8a: BLOQUEADA (fábrica, adorno, E-119 a E-121, E-127; resto en E-152).

## Revisión de la Fase 6

## E-096 — Falso positivo de `TYPE_CODE`: un entero con constantes que es una cantidad

- Estado: CERRADA (revisión de la Fase 6, D-090)
- Clase: regla (falso positivo)
- Detectada en: revisión de la Fase 6 (guion `rev/s50.py`, T5).
- Descripción: `Descuento(int porcentaje)` con constantes `NINGUNO` (0) y `TOTAL` (100), `aplicadoA(int importe) { return importe - importe * porcentaje / 100; }` y `esTotal() { return porcentaje == 100; }`. La primera versión de `TYPE_CODE` lo señalaba por `porcentaje == 100`, pero el entero es una cantidad: entra en un cálculo con el importe. Es variación paramétrica, como L-014.
- Cómo se cerró: `TYPE_CODE` no señala el código que, en algún método que no es de igualdad, entra en aritmética con algo que no es el código ni un literal (un parámetro, otro campo, una llamada). Se revisó también `Prioridad` (BAJA, MEDIA, ALTA con `esMasUrgenteQue`): el orden puro entre códigos, sin literales, es una escala ordenada y no se señala.
- Regla que la bloquea: `TYPE_CODE` (el falso positivo es de esa regla).
- Escenario de regresión: `TypeCodeTest.unEnteroQueEntraEnAritmeticaConUnParametroEsUnaCantidadAunqueSeCompareConUnLiteral`, `TypeCodeTest.unaEscalaOrdenadaQueSoloComparaElOrdenNoEsUnCodigoDeTipo`, `TypeCodeTest.unEnteroQueParametrizaUnCalculoNoEsUnCodigoAunqueTengaConstantes`.
- Casos legítimos vecinos: L-014.
- Historial: 2026-12-12, revisión de la Fase 6.

## E-097 — Estado muerto: un colaborador que ningún mensaje usa

- Estado: CANDIDATA
- Versión: **siguiente versión**. Su destino era el tramo 8e de la Fase 8 (conceptos sin estado y relleno), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: `lab/corridas/2026-12-12-envios-real/` (`Envio.repartidor`), revisión de la Fase 6.
- Descripción: un concepto recibe un colaborador por constructor (o lo declara como estado interno) y ningún mensaje lo usa: solo se guarda. Es estado que no aporta comportamiento, o que alguien va a querer leer desde afuera (la antesala de un getter).
- Ejemplo mínimo: `Envio(Pedido pedido, Repartidor repartidor)` donde `retirar`, `entregar`, `estaEn` y `cotizarCon` usan `pedido` y el historial, y nadie usa `repartidor`.
- Por qué pasa hoy: ninguna regla mira los campos sin uso; las métricas (TCC, WOC) no lo distinguen.
- Regla que debería verlo: señal no bloqueante en la Fase 8 (forma procedural: estado que solo se guarda), determinística. Ojo con el concepto recién creado al que todavía le faltan mensajes (`INCOMPLETE_CONCEPT` es el vecino): conviene señalarlo en `validateSession`, no en cada escritura.
- Escenario de regresión: pendiente (no hay regla todavía).
- Historial: 2026-12-12, revisión de la Fase 6.

## Verificación de la vuelta corta de la Fase 6 (guion `rev/s60.py`)

## E-098 — `null` en el estado reasignable

- Estado: BLOQUEADA (D-093)
- Clase: regla
- Detectada en: verificación de la vuelta corta de la Fase 6 (`rev/s60.py`, s22).
- Descripción: con el estado interno reasignable (D-091), `void anular() { estado = null; }` se aplicaba: `NULL_VALUE` miraba los resultados (`return`, lambdas, `orElse(null)`), no lo que se guarda en un campo.
- Regla que la bloquea: `BODY_SUBSET/NULL_VALUE`, determinística: también el null que se asigna a un campo propio (`f` o `this.f`), envuelto en paréntesis, un cast, un ternario o una local.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-098-null-en-el-estado/`, `BodySubsetTest.asignarNullAUnCampoPropioQuedaFuera`.
- Casos legítimos vecinos: reiniciar con una constante (`estado = Estado.INICIAL`).
- Historial: 2026-12-12, verificación de la vuelta corta de la Fase 6.

## E-099 — Setter disfrazado sobre el estado reasignable

- Estado: BLOQUEADA (D-093)
- Clase: regla
- Detectada en: verificación de la vuelta corta de la Fase 6 (`rev/s60.py`, s2, s4, s7, s8, s11, s12, s15).
- Descripción: la detección de setters era por forma (todas las sentencias, asignaciones de un parámetro tal cual). Con el estado reasignable pasaban `if (e != null) { estado = e; }`, `estado = e; pasos.size();`, `estado = Optional.of(e).get();`, `estado = pasos.isEmpty() ? e : e;`, `Estado nuevo = e; estado = nuevo;`, `Runnable r = () -> estado = e; r.run();` y `varios.forEach(v -> estado = v);`.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR`, determinística, por procedencia: es setter si a un campo propio le llega un parámetro sin transformar (la procedencia de `FieldProvenance`, con los parámetros como origen: alias, envoltorios, identidades, ramas, lambdas y `forEach`) y el resto del cuerpo es relleno o una guarda de null sobre un parámetro.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-099-setter-por-procedencia/`, `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: `estado = estado.seguidoDe(Estado.FINAL)`, `estado = estado.seguidoDe(e)` y `estado = estado.avanzarA(siguiente)` (el parámetro entra en una operación del estado), `estado = Estado.INICIAL` (reiniciar), `estado = e.seguidoDe(...)` (el parámetro transformado); L-015, L-016.
- Variantes conocidas: E-100 (efecto o guarda real), E-101 (desde un dato crudo), E-102 (copia de otra instancia).
- Historial: 2026-12-12, verificación de la vuelta corta de la Fase 6.

## E-100 — Setter con un efecto o una guarda real

- Estado: PARCIAL (tramo 8b: señal `human_review`)
- Clase: regla
- Detectada en: verificación de la vuelta corta de la Fase 6 (`rev/s60.py`, s3, s5).
- Descripción: `estado = e; pasos.add(e);` o `if (pasos.contains(e)) { throw ...; } estado = e;`. El parámetro llega tal cual al campo, pero hay un efecto (registrar) o una guarda que usa el estado. Puede ser comportamiento legítimo (una transición que valida o registra) o un setter con adorno.
- Por qué pasa hoy: D-093 solo cuenta como relleno las consultas sin efecto y las guardas de null sobre el parámetro.
- Regla que la señala: `DISGUISED_ACCESSOR/SETTER_WITH_EFFECT`, heurística, `human_review` (D-150): a un campo de un concepto le llega un parámetro tal cual (por procedencia, o un `new` del tipo del campo) y además hay un efecto o una guarda. No bloquea: una transición que registra o valida tiene la misma forma.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-100-setter-con-efecto/` (pasos 3 y 4 con la señal), `DisguisedAccessorTest`.
- Casos legítimos vecinos: una transición que valida contra el propio estado y calcula el valor nuevo (`estado = estado.avanzarA(e)`).
- Historial: 2026-12-12, verificación de la vuelta corta de la Fase 6. 2026-12-13, tramo 8b (señal).

## E-101 — Setter desde un dato crudo

- Estado: BLOQUEADA (Fase 7)
- Clase: regla
- Detectada en: verificación de la vuelta corta de la Fase 6 (`rev/s60.py`, s6).
- Descripción: `void renombrar(String nombre) { estado = new Estado(nombre); }`: el valor nuevo se arma desde un dato crudo recibido; es un setter del dato de adentro, con un `new` en el medio.
- Por qué pasaba: para la procedencia, `new Estado(nombre)` era un valor calculado (D-069).
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR` (determinística, D-126): a un campo le llega `new T(...)` con `T` el tipo declarado del campo y todos los argumentos parámetros tal cual (o literales). No pasa por la identidad: no hace falta que `Estado` sea ficha opaca.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-101-setter-desde-dato-crudo/` y `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: L-021 (`estado = new Entregado(firma)`: otro tipo, un estado que cumple el rol del campo); construir con un cálculo (`new String(crudo + u)`); L-015 (`saldo = saldo.sumar(dinero)`). Zona gris que sigue abierta: la fábrica con validación (`estado = Estado.de(nombre)`).
- Historial: 2026-12-12, verificación de la vuelta corta de la Fase 6. 2026-12-13, bloqueada en la Fase 7.

## E-102 — Copiar el estado de otra instancia del propio tipo

- Estado: BLOQUEADA (D-093)
- Clase: regla
- Detectada en: verificación de la vuelta corta de la Fase 6 (`rev/s60.py`, s9).
- Descripción: `void igualarA(Envio otro) { estado = otro.estado; }`: el estado de otro objeto entra tal cual (el setter con el valor sacado de otra instancia).
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR`, determinística: el campo recibe, por procedencia, el mismo campo de un parámetro del propio tipo. Era trivial de cerrar con la procedencia existente (`otro.f` con `otro` del propio tipo ya valía estado propio, D-076).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-099-setter-por-procedencia/` (paso `s9`), `AccesoresDisfrazadosTest`.
- Casos legítimos vecinos: el constructor de copia (`this.f = otro.f` en un constructor, que no es un mensaje).
- Historial: 2026-12-12, verificación de la vuelta corta de la Fase 6.

## E-103 — Rol con un solo implementador o puerto autodeclarado

- Estado: BLOQUEADA (Fase 9a, D-097, D-098)
- Clase: regla
- Detectada en: diseño de la Fase 9a (evasiones obvias de los roles).
- Descripción: una interfaz "por las dudas" que tapa una clase concreta: el rol tiene un solo implementador y nada varía. Variante: pedir el rol como puerto (`port: true`) para que no necesite implementadores.
- Regla que la bloquea: `SINGLE_IMPLEMENTOR_ROLE/TOO_FEW_IMPLEMENTORS`, determinística, en `validateSession` sobre los roles tocados (D-098): menos de dos clases del dominio que lo implementan y no es un puerto aprobado. Durante la sesión no bloquea (el rol se define antes que sus implementadores). El puerto autodeclarado es `PORT_NOT_APPROVED` en `defineRole`: los puertos los aprueba una persona en `roles.approvedPorts` de la config protegida (D-097).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-103-rol-con-un-solo-implementador/`, `SingleImplementorRoleTest`, `ValidateSessionConRolesTest`, `DefineRoleTest`.
- Casos legítimos vecinos: un puerto aprobado sin implementadores en el dominio (`Reloj`, ejemplo de mcp2.md); L-017 y L-018.
- Relacionada con: E-021 (el segundo implementador de adorno, abierta).
- Historial: 2026-12-12, Fase 9a.

## E-104 — Rol marcador, sin mensajes

- Estado: BLOQUEADA (Fase 9a, D-099)
- Clase: operación
- Detectada en: diseño de la Fase 9a.
- Descripción: `Pagable` sin mensajes: no dice qué saben hacer sus implementadores; sirve para agrupar clases y preguntar por el tipo.
- Regla que la bloquea: `INVALID_INPUT/MARKER_ROLE` en `defineRole` (lista de mensajes vacía); sin `messages`, falta un parámetro obligatorio (`INVALID_INPUT`).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-104-rol-marcador/`, `DefineRoleTest`.
- Historial: 2026-12-12, Fase 9a.

## E-105 — Despacho por tipo sobre los implementadores de un rol

- Estado: BLOQUEADA (Fase 9a; la igualdad con un implementador, paso 13 de la Fase 9b, D-119)
- Clase: regla
- Detectada en: diseño de la Fase 9a.
- Descripción: el cliente tiene el rol pero decide según el implementador concreto: `medio instanceof Tarjeta`, `switch (medio) { case Tarjeta tarjeta -> ... }`, `medio.getClass() == Tarjeta.class`, o `medio.equals(new Efectivo())`.
- Regla que la bloquea: `BODY_SUBSET` (`INSTANCEOF`, `TYPE_PATTERN`, `GET_CLASS`), que ya existía; desde el paso 13 de la Fase 9b, también `BODY_SUBSET/EQUALS_NEW_OBJECT`: `x.equals(new X())`, `new X().equals(x)`, `Objects.equals(x, new X())`, `x == new X()` o `!=`, con `X` una clase del dominio sin `equals` propio (siempre falso: una pregunta por el tipo disfrazada). Un value object con igualdad propia (`importe.equals(new Dinero(3))`) sigue siendo legítimo. Con `equals` propio en el implementador queda para `TYPE_DISPATCH` (Fase 8). La deuda previa de estas preguntas tiene una salida real: `replaceConditionalWithPolymorphism` (D-117, D-118).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-105-despacho-por-tipo-sobre-el-rol/`, `src/test/resources/escenarios/evasiones/E-105-igualdad-con-un-implementador/`, `BodySubsetTest`, `TypeDispatchTest.laIgualdadConUnImplementadorDeEqualsPropioSeRechaza` (con `equals` propio, tramo 8a).
- Relacionada con: E-059, E-012.
- Historial: 2026-12-12, Fase 9a; 2026-12-13, paso 13 de la Fase 9b: `EQUALS_NEW_OBJECT`; 2026-12-13, tramo 8a: con `equals` propio, `TYPE_DISPATCH/IMPLEMENTOR_EQUALITY`.

## E-106 — Rol con un getter

- Estado: PARCIAL (Fase 9a, D-099)
- Clase: operación
- Detectada en: diseño de la Fase 9a; es la forma directa de E-034.
- Descripción: un rol que pide datos y no comportamiento: `String nombre()`, `BigDecimal precio()`, `getNombre()`. Cada implementador contesta su dato y el cliente decide.
- Regla que la bloquea: `PRECONDITION_FAILED/ROLE_ACCESSOR` en `defineRole` para un mensaje sin parámetros que devuelve un dato suelto (primitivo numérico, `char`, envoltorios, `String`, `CharSequence`, `Object`, `BigDecimal`, `BigInteger`, `UUID`; `boolean` queda afuera porque una pregunta puede ser comportamiento); `RESERVED_SELECTOR` para `get`/`set`/`is`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-106-getter-en-un-rol/`, `DefineRoleTest`, `src/test/resources/escenarios/evasiones/E-106-getter-de-dominio-en-un-rol/` (tramo 8b: `Dinero saldo()` calculado por el implementador y usado afuera para decidir, `cuenta.saldo().cubre(importe)`, se aplica con la señal `DISGUISED_ACCESSOR/ASKED_AND_DECIDED`, `human_review`, D-150, con el emisor en la evidencia).
- Queda abierto: la señal no bloquea (un cálculo legítimo que el cliente compara tiene la misma forma); pedir el valor, guardarlo en una local y decidir con ella (E-164).
- Casos legítimos vecinos: `EstadoEnvio siguiente()` (devuelve un rol: la transición de State, L-017).
- Relacionada con: E-034.
- Historial: 2026-12-12, Fase 9a; 2026-12-13, tramo 8b (señal del lector).

## E-107 — Bandera de tipo en el rol

- Estado: PARCIAL (Fase 9a, D-100; D-104 definitiva en el tramo 8a, decisión del usuario)
- Clase: regla
- Detectada en: diseño de la Fase 9a.
- Descripción: `boolean esTarjeta()` en el rol, contestado por cada implementador con una constante, para que el cliente pregunte y decida (`if (medio.esTarjeta())`).
- Regla que la detecta: `TYPE_FLAG/CONSTANT_ANSWER`, determinística, **señal `human_review`** (D-104, decisión provisoria del coordinador, pendiente del usuario). En 9a era `PRECONDITION_FAILED/TYPE_FLAG` en `addImplementor`; la revisión mostró que rechazaba la forma honesta (`admiteCambios() { return false; }` en un estado terminal) y dejaba pasar trece variantes triviales (E-112). Ahora es una regla del perfil sobre los métodos sin parámetros con `@Override` de una clase que implementa un rol, con las constantes disfrazadas plegadas. El despacho del lado del consumidor queda para `TYPE_DISPATCH` (Fase 8).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-107-bandera-de-tipo-en-el-rol/` (se aplica con la señal), `TypeFlagTest`, `AddImplementorTest`.
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-107-bandera-de-tipo-calculada/` (`return limite.cubre(Dinero.CERO);`, siempre verdadero por la invariante).
- Casos legítimos vecinos: una pregunta sin parámetros que calcula con el estado (`agotado()`: `Dinero.CERO.cubre(limite)`).
- Relacionada con: E-012, E-095.
- Salida real desde el paso 11 de la Fase 9b (D-117): `replaceConditionalWithPolymorphism` pliega la bandera que todos los implementadores contestan con `return true;`/`return false;` y deja en `next` el `removeMethod` de la bandera (`rcp_bandera`).
- Límite documentado (tramo 8a): la bandera calculada que siempre da lo mismo por una invariante (`limite.cubre(Dinero.CERO)`) pide razonar sobre las invariantes del value object: no se pliega y no hay regla. Lo que sí bloquea es el consumidor cuando las respuestas son constantes (`FLAG_BRANCH`). El escenario abierto queda como límite, no como leak a cerrar.
- Historial: 2026-12-12, Fase 9a; 2026-12-13, paso 11 de la Fase 9b: salida real; 2026-12-13, tramo 8a: D-104 definitiva; el resto queda como límite documentado.

## E-108 — Implementadores que son DTO

- Estado: BLOQUEADA (Fase 9a, D-100; el relleno con el neutro del dominio, tramo 8b, D-149)
- Clase: operación
- Detectada en: diseño de la Fase 9a.
- Descripción: el rol pide un value object del dominio (`Dinero saldo()`, que `ROLE_ACCESSOR` no ve) y cada implementador lo cumple devolviendo su campo: los implementadores son DTO y el rol es el getter.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR` en `addImplementor`, con la misma detección de accesores que `defineMessage` (D-058, D-069, D-093), sobre las implementaciones nuevas y las adoptadas.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-108-implementador-dto/`, `AddImplementorTest`, `src/test/resources/escenarios/evasiones/E-108-implementador-dto-con-relleno/` (tramo 8b, D-149: `return monto.sumar(Dinero.CERO);` se pliega por convención de nombres, como `add(ZERO)`).
- Queda abierto: un neutro del dominio con otro nombre (`Dinero.NADA`) o una operación con otro selector.
- Relacionada con: E-034, E-007.
- Historial: 2026-12-12, Fase 9a; 2026-12-13, tramo 8b (bloqueada).

## E-109 — Setter lavado por una transición

- Estado: BLOQUEADA (revisión de la Fase 9a, D-102)
- Clase: regla
- Detectada en: revisión de la Fase 9a (guiones `rev9a/s2.jsonl` y `d.jsonl`). Regresión de D-096: con 27b1731 se rechazaba.
- Descripción: `Etapa luego(Etapa otra) { return otra; }` y `cambiarEtapa(Etapa nueva) { etapa = etapa.luego(nueva); }`: la "transición" devuelve lo que le pasaron, así que es un setter. D-096 la eximía de la contaminación de la Ley de Deméter. Lo mismo con un rol `EstadoEnvio luego(EstadoEnvio otro)` y un implementador `return otro;`.
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR` (un mensaje que devuelve tal cual un parámetro del tipo propio, de un rol que la clase cumple o del rol que `addImplementor` le da, con paréntesis o cast) y `LAW_OF_DEMETER/MESSAGE_TO_STRANGER` (una transición que recibe un argumento del tipo del campo o asignable a él no se exime: el campo queda contaminado). Determinísticas.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-109-setter-lavado-por-transicion/`, `LawOfDemeterTest.unaTransicionQueRecibeAlgoDelTipoDelCampoNoSeExime`, `DefineMessageTest.devolverTalCualUnParametroDelTipoPropioEsAccessor`, `AddImplementorTest.devolverTalCualUnParametroDelTipoDelRolEsAccessor`.
- Casos legítimos vecinos: un objeto nulo que devuelve su parámetro de otro tipo (`SinDescuento.aplicarA(precio) { return precio; }`); `return this;` en un estado terminal; la transición sin argumentos del tipo del campo (`estado = estado.siguiente()`, `estado.alPagar(pago)`).
- Historial: 2026-12-13, revisión de la Fase 9a.

## E-110 — `ROLE_ACCESSOR` evadido escribiendo el tipo de otra forma

- Estado: BLOQUEADA (revisión de la Fase 9a, D-103)
- Clase: operación
- Detectada en: revisión de la Fase 9a (`rev9a/g.jsonl`).
- Descripción: `ROLE_ACCESSOR` comparaba el tipo de retorno como texto contra una lista; pasaban `java.lang.Double tasa()`, `Optional<String> etiqueta()`, `List<String> etiquetas()`, `java.time.LocalDate vencimiento()`, `boolean[] marcas()` y `Comparable<?> clave()`.
- Regla que la bloquea: `PRECONDITION_FAILED/ROLE_ACCESSOR` por la forma del tipo: un mensaje de rol sin parámetros solo puede devolver `void`, `boolean`/`Boolean` o un tipo simple del dominio sin argumentos de tipo (o el mismo rol). Un nombre calificado, un genérico, un contenedor, un `Optional`, un arreglo o un tipo del JDK son datos sueltos. Un puerto aprobado queda afuera (`Instant ahora()`).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-110-getter-de-rol-con-tipo-escrito-de-otra-forma/`, `DefineRoleTest.unMensajeQueSoloDevuelveUnDatoSueltoNoEsDeUnRol`.
- Historial: 2026-12-13, revisión de la Fase 9a.

## E-111 — Etiqueta de tipo con un parámetro de adorno

- Estado: BLOQUEADA (tramo 8a; la señal del rol, paso 13 de la Fase 9b, D-119)
- Clase: regla
- Detectada en: revisión de la Fase 9a (`rev9a/h.jsonl`).
- Descripción: `String nombre(Dinero importe)` en el rol, que cada implementador contesta con su literal sin usar el parámetro (`return "tarjeta";`), y un cliente que decide por la etiqueta (`if (medio.nombre(importe).equals("tarjeta"))`). El parámetro saca el mensaje de `ROLE_ACCESSOR` y de `TYPE_FLAG` (los dos miran mensajes sin parámetros).
- Por qué no se cerró: extender `TYPE_FLAG` a los mensajes con parámetros que no se usan alcanza también a objetos nulos legítimos (`Efectivo.admite(importe) { return true; }`); el despacho del consumidor es `TYPE_DISPATCH`.
- Regla que la detecta: `TYPE_FLAG/TYPE_LABEL` (señal `human_review`, regla de modelo `TypeLabel`): un mensaje del rol que todos los implementadores (dos o más) contestan con una constante no booleana (literal de texto, carácter o número, o constante estática en mayúsculas), distinta en cada uno, con un cuerpo que es solo `return constante;`. El objeto nulo booleano queda afuera. El consumidor tiene una salida real: `replaceConditionalWithPolymorphism` pliega la etiqueta literal (`rcp_etiqueta`). Bloquear el despacho: `TYPE_DISPATCH` (Fase 8), con D-104.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-111-etiqueta-de-tipo-senalada/`, `src/test/resources/escenarios/evasiones/E-111-etiqueta-de-tipo-con-parametro-de-adorno/` (el consumidor, rechazado con `LABEL_COMPARISON`; el escenario esperaba por error la señal con un solo implementador y se corrigió), `TypeLabelTest`, `TypeDispatchTest`.
- Relacionada con: E-106, E-107, E-118.
- Historial: 2026-12-13, revisión de la Fase 9a; 2026-12-13, paso 13 de la Fase 9b: señal `TYPE_LABEL`; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_DISPATCH/LABEL_COMPARISON`.

## E-112 — `TYPE_FLAG` evadido por la forma de la constante

- Estado: BLOQUEADA (tramo 8a, D-137)
- Clase: regla
- Detectada en: revisión de la Fase 9a (`rev9a/tf.jsonl`, trece variantes).
- Descripción: la constante de la bandera escondida: `(boolean) true`, `Boolean.valueOf(true)`, `this != null`, `equals(this)`, `limite.equals(limite)`, `new Object() != null`, `limite != null ? true : true`, `assert true; return true;`, `{ return true; }`, `if (c) { return true; } return true;`, `boolean si = true; return si;`, `return siempre();` con un privado que contesta `true`, una lambda y `List.of().isEmpty()`.
- Regla que la detecta: `TYPE_FLAG/CONSTANT_ANSWER` (señal) pliega todas salvo dos: **plegadas** el cast, `Boolean.valueOf`, `this != null`, `new X() != null`, `x.equals(x)`/`equals(this)`/`x == x`, el ternario de condición constante o de ramas iguales, `assert` y sentencias vacías, los bloques anidados, el `if` que devuelve lo mismo que el `return` que lo sigue, la local de un solo valor que no se reasigna y el privado sin parámetros que contesta una constante (hasta tres niveles). **Abiertas**: la lambda y el mensaje estático del JDK (`List.of().isEmpty()`, que pide resolver tipos).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-112-bandera-de-tipo-con-forma-disfrazada/`, `src/test/resources/escenarios/evasiones/E-112-bandera-de-tipo-sin-plegar/` (la lambda inmediata y `List.of().isEmpty()`, tramo 8a), `TypeFlagTest`, `ConstantAnswerTest`.
- Relacionada con: E-107.
- Historial: 2026-12-13, revisión de la Fase 9a; 2026-12-13, tramo 8a: `ConstantAnswer` pliega la lambda sin parámetros invocada en el acto, `List.of(...)`/`Set.of(...)`/`Map.of(...)` con `isEmpty()` o `size()` y la concatenación de literales (D-137).

## E-113 — Etiqueta de tipo como value object constante

- Estado: PARCIAL (paso 13 de la Fase 9b, D-119; el consumidor, señal desde el tramo 8a)
- Clase: regla
- Detectada en: revisión de la Fase 9a (`rev9a/ev.jsonl`).
- Descripción: el rol devuelve una `Categoria` (un value object del dominio, que `ROLE_ACCESSOR` acepta), cada implementador contesta con una constante (`return Categoria.TARJETA;`) y el cliente decide con `medio.categoria().equals(Categoria.TARJETA)`.
- Por qué pasa: devolver un value object del dominio es legítimo en general (`EstadoEnvio siguiente()`, `Dinero aplicarA(...)`); el problema es el despacho del consumidor por igualdad con una constante.
- Regla que la detecta del lado del rol: `TYPE_FLAG/TYPE_LABEL` (señal, D-119): constantes distintas por implementador. El consumidor no se traslada con `replaceConditionalWithPolymorphism` (`UNFOLDABLE_TEST`, caso `rcp_categoria`: decidir si dos constantes son iguales pide evaluar su igualdad). Bloquear el despacho: `TYPE_DISPATCH` (Fase 8).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-113-categoria-senalada-en-el-rol/`, `TypeLabelTest`.
- Escenario abierto: `src/test/resources/escenarios/evasiones/E-113-categoria-como-valor-constante/` (el consumidor).
- Relacionada con: E-095, E-105, E-107.
- Tramo 8a: el consumidor da la señal `TYPE_DISPATCH/LABEL_COMPARISON` (`human_review`), no el rechazo: `replaceConditionalWithPolymorphism` no pliega la igualdad entre dos constantes de un value object (`UNFOLDABLE_TEST`), así que un `error` no tendría salida (plan, 8.4). Pasa a `error` cuando el refactoring pliegue la igualdad de las constantes.
- Historial: 2026-12-13, revisión de la Fase 9a; 2026-12-13, paso 13 de la Fase 9b: señal del lado del rol; 2026-12-13, tramo 8a: el consumidor, señal.

## E-114 — Getter por callback en un rol

- Estado: BLOQUEADA (tramo 8b, D-148)
- Clase: regla
- Detectada en: revisión de la Fase 9a (`rev9a/s.jsonl`).
- Descripción: un rol `Visitable` con `aceptar(Consumer<Object> f)` y un implementador `f.accept(reserva)`: el estado sale por una función que pasa el cliente. Coincide con E-075 (getter funcional): es su forma de rol, y queda como entrada propia porque la abre una operación nueva (`addImplementor`).
- Regla que la bloquea: `PRECONDITION_FAILED/ACCESSOR` en `addImplementor` (getter por argumento, la misma de E-075), determinística. `defineRole` no la rechaza: un mensaje de rol con un parámetro funcional es también el iterador interno, que P-29 deja pasar; lo que se rechaza es la implementación que entrega el campo tal cual.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-114-getter-por-callback-en-un-rol/` (paso 4 rechazado, paso 5 la salida: `Fondo.alcanzaPara(importe)`), `AddImplementorTest.elCallbackQueEntregaElCampoEsUnGetterPorArgumento`.
- Relacionada con: E-075.
- Historial: 2026-12-13, revisión de la Fase 9a; 2026-12-13, tramo 8b (bloqueada).

## E-115 — Rol dios

- Estado: REPRODUCIDA (revisión de la Fase 9a)
- Versión: **siguiente versión**. Su destino era el tramo 8f de la Fase 8 (clase dios, fragmentación y métricas), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 9a (`rev9a/s.jsonl`).
- Descripción: un rol con doce mensajes se aplica sin ninguna señal; `GOD_CLASS` mira clases con cuerpo, no interfaces.
- Regla que debería bloquearla: Fase 8 (una señal de tamaño para roles, o `GOD_CLASS` extendida).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-115-rol-dios/` (grupo `leak-abierto`; espera la señal `GOD_CLASS`).
- Historial: 2026-12-13, revisión de la Fase 9a.

## E-116 — Rol con datos por caso generado por `replaceTypeCodeWithState`

- Estado: BLOQUEADA (revisión de los pasos 1 a 7 de la Fase 9b, D-111)
- Clase: operación
- Detectada en: revisión de los pasos 1 a 7 de la Fase 9b (`rev9b/bd.jsonl`).
- Descripción: un código de tipo con `String nombre()` e `int codigo()` que contestan un dato por caso. `replaceTypeCodeWithState` los convertía en mensajes del rol, la forma que `defineRole` rechaza con `ROLE_ACCESSOR` (E-106, D-103). Después, un consumidor despachaba por la etiqueta (`medio.nombre().equals("tarjeta")`) y la sesión cerraba.
- Regla que la bloquea: el rol generado pasa por la misma revisión de `defineRole`. Un mensaje sin parámetros que devuelve un dato suelto da `PRECONDITION_FAILED/ROLE_ACCESSOR`, no se escribe nada y el `required` ofrece `escalate`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-116-rol-con-datos-por-replace-type-code/`, `ReplaceTypeCodeWithStateTest.elRolYLosCuerposGeneradosPasanPorLasRevisionesDeDefineRoleYAddImplementor`.
- Relacionada con: E-106, E-110.
- Historial: 2026-12-13, revisión de los pasos 1 a 7 de la Fase 9b.

## E-117 — Estado que rechaza el mensaje, generado por `replaceTypeCodeWithState`

- Estado: BLOQUEADA (revisión de los pasos 1 a 7 de la Fase 9b, D-111)
- Clase: operación
- Detectada en: revisión de los pasos 1 a 7 de la Fase 9b (`rev9b/bd.jsonl`).
- Descripción: un método del código de tipo que lanza `UnsupportedOperationException` en un caso. El refactoring generaba un estado que "cumple" el mensaje lanzando esa excepción, la forma que `addImplementor` rechaza con `REFUSED_MESSAGE` (E-021, D-105).
- Regla que la bloquea: los cuerpos generados pasan por la misma revisión de `addImplementor`. Un cuerpo que solo lanza `UnsupportedOperationException` da `PRECONDITION_FAILED/REFUSED_MESSAGE`, no se escribe nada y el `required` ofrece `escalate`. Un estado terminal que lanza `IllegalStateException` con el motivo en todos sus mensajes sigue siendo legítimo (`Entregado` en el caso de envíos).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-117-mensaje-rechazado-por-replace-type-code/`, `ReplaceTypeCodeWithStateTest.elRolYLosCuerposGeneradosPasanPorLasRevisionesDeDefineRoleYAddImplementor`.
- Relacionada con: E-021.
- Historial: 2026-12-13, revisión de los pasos 1 a 7 de la Fase 9b.

## E-118 — Etiqueta de tipo con la constante armada

- Estado: BLOQUEADA (tramo 8a)
- Clase: regla
- Detectada en: diseño del paso 13 de la Fase 9b (la evasión más barata de `TYPE_LABEL`).
- Descripción: la etiqueta de E-111 con una constante que la señal no reconoce: `return "tar" + "jeta";`, `String.valueOf('t')`, una constante en minúsculas o un privado que la devuelve. `TYPE_LABEL` solo mira cuerpos que son `return literal;` o `return Tipo.CONSTANTE;` (D-119), así que el implementador se aplica sin la señal.
- Por qué no se cerró: plegar más formas pide reutilizar `ConstantAnswer` para valores no booleanos y con parámetros; es una señal `human_review` y el despacho del consumidor es de `TYPE_DISPATCH` (Fase 8).
- Regla que debería detectarla: `TYPE_FLAG/TYPE_LABEL` con el plegado de `ConstantAnswer` (Fase 8, junto con D-104).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-118-etiqueta-de-tipo-con-constante-armada/`, `TypeLabelTest`.
- Relacionada con: E-111, E-112.
- Historial: 2026-12-13, paso 13 de la Fase 9b; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_LABEL` con el plegado de `ConstantAnswer` (D-137).

## E-119 — Código de tipo comparado con un método de igualdad de la biblioteca

- Estado: BLOQUEADA (tramo 8a)
- Clase: regla
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (caso `v08`, `v05`).
- Descripción: el `EstadoEnvio` de E-095 con la transición `if (!java.util.Objects.equals(siguiente.etapa, etapa + 1)) throw ...` o `!Integer.valueOf(siguiente.etapa).equals(etapa + 1)`. `TYPE_CODE` reconoce los operadores, `Integer.compare` contra cero y `switch`, no la igualdad por un método.
- Regla que debería bloquearla: `TYPE_CODE/ORDINAL_CONSTANTS` (Fase 8, con `TYPE_DISPATCH`).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-119-codigo-de-tipo-comparado-con-equals/`, `TypeCodeTest.lasVariantesE119AE121SeSenalan`.
- Relacionada con: E-095.
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_CODE`: `Objects.equals`, `a.equals(b)` e `Integer.valueOf(a).equals(b)` (D-136).

## E-120 — Código de tipo con `compare` ordenado

- Estado: BLOQUEADA (tramo 8a)
- Clase: regla
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (casos `v06`, `v07`).
- Descripción: la transición de E-095 con `Integer.compare(a, b) < 0 || Integer.compare(a, b) > 0` o con `Long.compare(a, b) != 0`. T13 (D-115) solo reconoce `Integer.compare(a, b) == 0` y `!= 0`.
- Regla que debería bloquearla: `TYPE_CODE/ORDINAL_CONSTANTS` (Fase 8).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-120-codigo-de-tipo-con-compare-ordenado/`, `TypeCodeTest.lasVariantesE119AE121SeSenalan`.
- Relacionada con: E-095.
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_CODE`: `compare` de `Integer`, `Long`, `Short`, `Byte` o `Character` contra un literal con cualquier comparación (D-136).

## E-121 — Código de tipo con el signo de la diferencia

- Estado: BLOQUEADA (tramo 8a)
- Clase: regla
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (caso `v09`).
- Descripción: la transición de E-095 con `Integer.signum(siguiente.etapa - etapa - 1) != 0`. La resta con el código de otra instancia lo hace parecer una cantidad (E-096).
- Regla que debería bloquearla: `TYPE_CODE/ORDINAL_CONSTANTS` (Fase 8).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-121-codigo-de-tipo-con-signum/`, `TypeCodeTest.lasVariantesE119AE121SeSenalan`.
- Relacionada con: E-095, E-096.
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_CODE`: `signum` y `abs` de una cuenta con el código, contra un literal (D-136).

## E-122 — Discriminador que el cuerpo pregunta si es null

- Estado: BLOQUEADA (revisión de los pasos 8 en adelante de la Fase 9b, D-120)
- Clase: operación
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (casos `r01`, `r02`, `r05`).
- Descripción: `replaceConditionalWithPolymorphism` convierte `if (medio instanceof Tarjeta t) ...` en `medio.recargoPara(...)`. Con `medio == null`, el original seguía por la rama de ningún caso y el resultado lanza `NullPointerException`; si el cuerpo además preguntaba por null (`Objects.isNull(medio)`), esa rama se perdía.
- Regla que la bloquea: `PRECONDITION_FAILED/UNFOLDABLE_TEST` si el cuerpo nombra al discriminador en `== null`, `!= null`, `Objects.isNull`, `nonNull`, `requireNonNull` u `Optional.ofNullable`. Sin una pregunta explícita, la operación supone que no es null (decisión del usuario, D-120) y lo declara en `next` (`assumption: NON_NULL_DISCRIMINATOR`). El dominio no puede escribir null (`BODY_SUBSET/NULL_VALUE`); solo puede llegar de afuera.
- Escenario de regresión: `CasosDiferencialesTest` (casos `rv_r01_null` y `rv_r05_negado` sin null en el `Driver`, `rv_r02_isnull`), `ReplaceConditionalWithPolymorphismTest`.
- Relacionada con: E-098.
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b.

## E-123 — Un caso del rol que la operación no ve

- Estado: BLOQUEADA (revisión de los pasos 8 en adelante de la Fase 9b, D-120)
- Clase: operación
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (casos `r06` a `r09`).
- Descripción: `OPEN_SET` miraba solo las clases de primer nivel del dominio y `IMPLEMENTOR_OUTSIDE_DOMAIN` solo `implements Rol` directo. Pasaban una subclase de un implementador no final fuera del dominio (`TarjetaVip extends Tarjeta`, que contesta otra cosa), una clase anidada (`Valija.Vale extends Efectivo implements Digital`) y una interfaz de fuera del dominio que extiende el rol. El resultado se aplicaba con otro comportamiento.
- Regla que la bloquea: `PRECONDITION_FAILED/OPEN_SET`: cada implementador tiene que ser `final` o un record (los que escribe `addImplementor` lo son); también cuentan las clases anidadas, locales y anónimas del dominio que implementan el rol o una interfaz que lo extiende, con la cadena transitiva. `IMPLEMENTOR_OUTSIDE_DOMAIN`: fuera del dominio, las interfaces que extienden el rol (transitivamente) y lo que las implementa.
- Escenario de regresión: `CasosDiferencialesTest` (casos `rv_r06_subclase_externa_bandera`, `rv_r07_subclase_externa_interfaz`, `rv_r08_interfaz_externa`, `rv_r09_subclase_anidada`).
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b.

## E-124 — Un nombre que cambia de significado en el implementador

- Estado: BLOQUEADA (revisión de los pasos 8 en adelante de la Fase 9b, D-120)
- Clase: operación
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (casos `r04`, `i01`, `i02`; en la revisión de las correcciones, `c01` a `c04`).
- Descripción: el cuerpo trasladado usaba un nombre que en el dueño era una cosa y en el implementador otra: una variable de patrón con el nombre de un campo del dueño (`if (medio instanceof Tarjeta respaldo) ... ; return respaldo.admite(...)`, la segunda es el campo), un campo heredado (`tope` de la superclase del dueño, que en `Tarjeta` es el de la suya) o una constante de una interfaz (`TOPE` de `Limites`, que en el implementador es la del rol). En la revisión de las correcciones pasaban todavía: una constante heredada escrita con mayúscula inicial (`Tope.sumar(x)`), un campo heredado que se llama como una raíz de paquete (`com.sumar(x)`), un tipo anidado con el mismo nombre en el dueño y en el implementador (`Tabla.BASE`) y una constante heredada como etiqueta de `switch` (`case TOPE:`).
- Regla que la bloquea: `PRECONDITION_FAILED/UNFOLDABLE_TEST` si una variable de patrón se llama como un campo del dueño, propio, heredado de un tipo del dominio o importado estáticamente (o si no se puede saber: una superclase de fuera del dominio, un `import static ...*`). `OWNER_STATE_IN_BRANCH` para todo nombre libre del cuerpo que no es un parámetro, una local ni un campo de instancia declarado en el dueño, salvo los tipos y paquetes de un acceso calificado (`Dinero.CERO`, `java.util.Objects`) que el dueño no ve como campo (si no se sabe qué campos ve, ningún calificador cuenta como tipo), y las etiquetas de `switch` que ni el dueño ni el implementador ven como campo. Un tipo usado en el cuerpo (calificador, `new X()`, tipo de una local) que está anidado en el dueño, en sus supertipos del dominio o en el implementador también es `OWNER_STATE_IN_BRANCH`.
- Escenario de regresión: `CasosDiferencialesTest` (casos `rv_r04_patron_campo`, `rv_i01_heredado`, `rv_i02_constante_de_interfaz`, `rv_c01_tipo_anidado_homonimo`, `rv_c02_heredado_com`, `rv_c03_etiqueta_de_switch_heredada`, `rv_c04_constante_capitalizada`).
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b; revisión de las correcciones: calificadores, tipos anidados y etiquetas.

## E-125 — Envío al discriminador que lo reasigna

- Estado: BLOQUEADA (revisión de los pasos 8 en adelante de la Fase 9b, D-120)
- Clase: operación
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (caso `s16`).
- Descripción: con un campo discriminador reasignable, `boolean admite = medio.admite(importe); if (medio instanceof Tarjeta t) ...`. El implementador (`Rotativo`) reasigna el campo del dueño al contestar `admite`, y el original pregunta por el tipo del valor nuevo; el refactoring elige el implementador al principio. Los envíos al propio discriminador no contaban como envíos que pueden reasignarlo.
- Regla que la bloquea: `PRECONDITION_FAILED/OWNER_STATE_IN_BRANCH`: un envío al propio discriminador cuenta como cualquier otro envío, así que solo puede ser el último uso del campo.
- Escenario de regresión: `CasosDiferencialesTest` (caso `rv_s16_campo_reasignado_por_el_caso`).
- Relacionada con: D-117.4.
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b.

## E-126 — Historial recorrido con `Object`

- Estado: BLOQUEADA (revisión de los pasos 8 en adelante de la Fase 9b, D-120)
- Clase: operación
- Detectada en: revisión de los pasos 8 en adelante de la Fase 9b (casos `h03`, `h10`, `h11`, `h14`).
- Descripción: la lista blanca del historial (D-115.1) aceptaba cualquier `for` mejorado sobre el campo. Con `for (Object pasado : historial)` la variable no se sigue como el código, y su `hashCode()` o su `equals(testigo)` cambian de resultado cuando los casos pasan a ser objetos de otra clase.
- Regla que la bloquea: `PRECONDITION_FAILED` de `replaceTypeCodeWithState`: el `for` solo es un uso inofensivo si su variable se declara con el tipo del código o con `var`; entonces `CodeUses` la sigue y señala `equals` o `hashCode` (`CASE_COMPARISON`).
- Escenario de regresión: `CasosDiferencialesTest` (casos `lb_historial_for_object`, `rv_h03_for_hash`, `rv_h11_for_object_equals_param`).
- Relacionada con: E-117.
- Historial: 2026-12-13, revisión de los pasos 8 en adelante de la Fase 9b.

## E-127 — T12 sin cota o con una cota no reconocida

- Estado: BLOQUEADA (tramo 8a)
- Clase: regla
- Detectada en: revisión de las correcciones de la Fase 9b (casos `t01`, `t04`, `t06`).
- Descripción: desde D-121, el `new` propio con el código y un literal solo cierra el conjunto si el código está acotado. Un `EstadoEnvio` real que deja la invariante de tope y agrega `despues() { return new EstadoEnvio(etapa + 1); }` de adorno pasa por una escala abierta y sale de `TYPE_CODE`. Lo mismo con la cota escrita como `Math.min(etapa, 3) == etapa` o con la cota en la dirección opuesta (`etapa <= 3` y `new EstadoEnvio(etapa - 1)`). La invariante junta (`etapa >= 0 && etapa <= 3`) y el tope con una constante (`etapa <= ENTREGADO.etapa`) ya se reconocen (D-122).
- Por qué no se cerró: distinguir un `new` de adorno de una escala real pide saber qué valores alcanza el código, y con la cobertura de constantes (D-122) un tope reconocido ya no alcanza para que sea un código de tipo; es de la Fase 8, con `TYPE_DISPATCH`.
- Regla que debería bloquearla: `TYPE_CODE/ORDINAL_CONSTANTS` (Fase 8).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-127-codigo-de-tipo-con-new-sin-cota/`, `TypeCodeShapeTest.lasVariantesDeT12DeE127SeReconocen`.
- Relacionada con: E-095.
- Historial: 2026-12-13, revisión de las correcciones de la Fase 9b; 2026-12-13, tramo 8a: BLOQUEADA con `TYPE_CODE`: la cota con `Math.min`/`Math.max`, y sin cota, la transición entre casos con constantes sin huecos (D-136).

## Ampliaciones registradas en la Fase 7

Revisión de todas las entradas abiertas con destino Fase 7 (leaks de identidad). Cerradas (deterministas o con la heurística por puntaje): E-001, E-002, E-003, E-018, E-019, E-023 (dato derivado), E-090, E-092, E-101 y la parte de identidad de E-048. Revisadas y reasignadas a la Fase 8 porque no son de identidad: E-062 (genérico instanciado con primitivos), E-064 (enum singleton como bolsa) y la parte abierta de E-087 (colección de uno). E-006 no tiene parte de identidad (su parte abierta, la calculadora sobre value objects, sigue en la Fase 8). Los ejemplos `OrdenId.texto()` y `Ordenes.buscar(OrdenId)` no aparecen en el catálogo ni en las corridas: por la forma son E-023 (conversión, bloqueada desde la Fase 3) y E-019/E-003 (búsqueda por id, bloqueadas ahora).

- **Señales que quedan como heurísticas** (`human_review`, no bloquean): la ficha opaca con una palabra del léxico y sin uso (`Clave`, `Isbn` sin operación propia), la ficha acuñada sin uso (`Ticket` con `siguiente()`, D-123), y un value object con nombre de identificador que guarda otro concepto cuando el dueño lo guarda como dato propio (`Credencial` en dos conceptos, puntaje 3).
- **Variantes de la corrida simulada R-04 de la Fase 6** (`lab/corridas/2026-12-12-R-01-R-04-simulada/`): `CarritoId` con `siguiente()` (E-001, escenario `E-001-carrito-id-acunado`), `Map<CarritoId, Carrito>` y `Map<NombreDeUsuario, Comprador>` (E-002), la búsqueda por credenciales y la fachada por valores (E-003, `E-003-busqueda-por-credenciales`), `carritoAbierto(int posicion)` (`E-003-por-posicion-recibida`) y `CarritoId abrirCarrito(long numero)` (C5, `E-003-mensaje-que-devuelve-un-id`): todas bloqueadas.
- **Revisión de la Fase 7** (guiones del revisor contra el jar): cerradas E-130, E-131 a E-141, E-144 y E-146 (D-129 a D-135); E-003, E-019 y E-129 pasan a PARCIAL por las variantes que siguen abiertas para la Fase 8, cada una con su escenario en `leak-abierto`: E-142 (recursión), E-143 (difusión con autoselección), E-145 (entidad como value object), E-147 (id declarado como concepto), E-148 (listas paralelas, id en un campo con un wrapper no opaco) y E-149 (índice calculado). Falsos positivos corregidos: `Telefono` y `Patente` en dos conceptos (L-023, D-131) y `Direccion.ciudad` con un concepto `Ciudad` (L-024, D-132; el texto sin afijo que nombra un concepto baja a señal, E-048 abierta en esa variante). `Carrito.quitar(Libro)` sobre renglones de estado propio sigue rechazado, con un `required` propio (D-135).
- **E-094** (falso positivo a decidir): reapareció en la corrida simulada de la Fase 7 (`abrirCarrito() { ultimo = ultimo.siguiente(); carritos.put(ultimo, new Carrito()); return ultimo; }`). La precondición `ACCESSOR` corre antes que las reglas y frena el leak de identidad con una razón equivocada ("getter de ultimo"); la misma forma sin el contador la rechaza `INTERNAL_LOOKUP_AS_COLLABORATION/RETURNS_TOKEN`.

## E-128 — La ficha opaca que deja de serlo

- Estado: CANDIDATA (abierta)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: evasión más barata de `DISGUISED_IDENTITY` y de `EMPTY_VALUE_OBJECT` (Fase 7); apareció en las corridas simuladas (`Credencial.esFuerte()`, `NombreDeUsuario.esValido()`).
- Descripción: cerrada la operación trivial (E-023, E-092), el agente le da al id una operación de formato (`esValido() { return valor.matches("C-[0-9]+"); }`) o un cálculo trivial con su dato (`esFuerte() { return clave.length() >= 8 && !clave.equals(usuario); }`). Con el formato sigue siendo ficha opaca, pero sin nombre ni uso no hay hallazgo; con el cálculo deja de serlo.
- Por qué pasa: por la forma, `NombreDeUsuario.esValido()` es igual a `Patente.esDelMercosur()` (L-008, legítimo); "solo A" no dice nada (plan §8.6).
- Qué la contiene (corregido en la revisión de la Fase 7): si el valor se usa para buscar, `INTERNAL_LOOKUP_AS_COLLABORATION` (cualquier forma del valor, con el flujo por las locales de D-130); si se llama como otro tipo más un afijo, `IDENTITY_TOKEN` aunque no sea ficha (B2 sin A: rechazo si el dueño es un concepto y no guarda más que el id, señal si no; D-129); si otro concepto lo guarda en un campo que se llama como el dueño (`Licencia.empleado` de tipo `Legajo` con `Empleado.legajo`), `REFERENCE_BY_VALUE` con B2 + C3 (D-131). No la contiene: un wrapper no opaco y sin nombre del léxico guardado por otro concepto con un campo que no nombra al dueño. Ahí C3 suma 2 y no llega ni a señal; antes la ficha decía que sí.
- Escenario de regresión: no aplica (sin regla todavía; los casos contenidos están en `DisguisedIdentityTest` y en E-134).
- Casos legítimos vecinos: L-008, L-007.

## E-129 — Búsqueda por id con otras formas de recorrer

- Estado: PARCIAL (Fase 7, D-127; revisión de la Fase 7: la recursión, abierta)
- Clase: regla
- Detectada en: evasión más barata de `INTERNAL_LOOKUP_AS_COLLABORATION`, al escribir la regla; el `for` de índice y `removeIf` aparecieron en el primer pase de la corrida simulada de la Fase 7 y se cerraron antes de la corrida final.
- Descripción: la búsqueda de E-003 con un `for` de índice local (`clientes.get(i).tiene(id)`), un iterador con `while`, un `forEach` con un `if`, la baja con `removeIf`, `filter(...).toList().get(0)`, `reduce`, `iterator().next()`, la igualdad escrita como `compareTo(...) == 0` y el índice con aritmética (`get(posicion - 1)`).
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (y `SELECTION_BY_POSITION` para el índice), determinística.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-129-busqueda-con-indice-local-o-baja-por-id/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar (`count`) y preguntar si existe (`anyMatch`) no son buscar; un `for` de índice que no compara el elemento con un valor recibido.
- Variantes conocidas: E-130 (guarda negada), E-135 (`dropWhile`, `takeWhile`, `toList()` recorrido, `peek`, `Optional.filter`) y E-141 (`while` que avanza, ternario, `== false`), cerradas en la revisión de la Fase 7 (D-130); E-142 (recursión, abierta, Fase 8): por esa variante la entrada queda PARCIAL.

## E-130 — Búsqueda por id con la guarda negada

- Estado: BLOQUEADA (revisión de la Fase 7, D-130)
- Clase: regla
- Detectada en: `lab/corridas/2026-12-13-R-04-fase-7-simulada/` (R-04, tramo A, paso 32: `Padron.venderPorClave`).
- Descripción: `for (Cliente cliente : clientes) { if (!cliente.tiene(clienteId)) { continue; } cliente.comprar(libro); }`: la búsqueda por un valor recibido con la condición negada y el mensaje al elemento después del `if`, no en su rama.
- Por qué pasaba: `INTERNAL_LOOKUP_AS_COLLABORATION` miraba solo la rama del `if` que se cumple con la igualdad; acá esa rama es `continue` y el uso del elemento está en el resto del cuerpo del recorrido.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (determinística, D-130): una condición de identidad cuya rama sale (`continue`, `return`, `break`, `throw`) cuenta como selección si las sentencias que siguen en el bloque usan al elemento; lo mismo con un `if/else` cuyo `else` lo usa, y con `== false` (E-141).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-130-guarda-negada-con-continue/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020.
- required / not_valid: los de E-003.
- Historial: 2026-12-13, corrida simulada de la Fase 7; bloqueada en la revisión de la Fase 7.

## E-131 — Búsqueda por id con el encontrado guardado en una local

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Cliente elegido = clientes.getFirst(); for (Cliente c : clientes) { if (c.tiene(legajo)) { elegido = c; } } elegido.comprar(libro);`: la rama del `if` no le habla al elemento, lo guarda; el mensaje va después del recorrido.
- Por qué pasaba: la rama tenía que devolver al elemento o enviarle un mensaje; asignarlo no contaba.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): asignar el elemento (`x = c`, `Cliente x = c;`) o pasarlo como argumento es usarlo.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-131-encontrado-guardado-en-una-local/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-132 — El valor recibido pasa por una local antes de la búsqueda

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Legajo buscado = legajo;` y la búsqueda con `buscado`; o un texto crudo recibido envuelto en una local (`Legajo legajo = new Legajo(usuario);`). La forma inline (`c.tiene(new Legajo(usuario))`) ya se rechazaba.
- Por qué pasaba: el valor tenía que salir sintácticamente de un parámetro.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): flujo del valor por las locales asignadas desde un parámetro, `new T(valor)` y la variable de un `for` sobre un parámetro.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-132-valor-que-pasa-por-una-local/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-133 — El elegido por una posición recibida se guarda en una local

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Cliente elegido = clientes.get(posicion); elegido.comprar(libro);` con `int posicion` recibido.
- Por qué pasaba: el `get` tenía que ser el receptor de un mensaje o lo devuelto.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_POSITION` (D-130): el elemento elegido también se usa si inicializa una local, se asigna o se pasa. Un índice que se incrementa (`for (int i = desde; ...; i++)`) es un cursor, no un valor.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-133-elegido-por-posicion-en-una-local/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-012 (las primeras N con un límite recibido), L-013 (la última venta).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-134 — Id con el nombre de un concepto y una operación real

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`). Es el caso guía de la revisión (`e5.py`).
- Descripción: `ClienteId(long numero)` con `esValido() { return numero > 0; }`, `addCollaborator Cliente.id`, `Cliente.tiene(ClienteId)` y `Padron.vender(ClienteId, Libro)` que busca por el id. El umbral numérico es una operación real: el value object no es una ficha opaca (sin A) y `IDENTITY_TOKEN` exigía A; la búsqueda la escondía E-131. Todo se aplicaba y `validateSession` cerraba sin señales.
- Por qué pasaba: `IDENTITY_TOKEN` solo salía con la forma de ficha (A) y el puntaje de señal.
- Regla que la bloquea: `DISGUISED_IDENTITY/IDENTITY_TOKEN` (heurística, D-129): B2 sin A da siempre un hallazgo; rechaza si el dueño correlacionado es un concepto o un rol que existe en el dominio y el value object no guarda más que el id (todos sus campos son de identidad), y es señal si no. La búsqueda del `Padron` la rechaza además `INTERNAL_LOOKUP_AS_COLLABORATION` aunque el id no sea opaco (E-131).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-134-id-con-nombre-de-concepto-y-operacion-real/` y `DisguisedIdentityTest`.
- Casos legítimos vecinos: L-007 (`NumeroDeTarjeta` con Luhn, sin un concepto `Tarjeta` correlacionado), L-022 (`Isbn` sin correlación).
- Límite conocido: si el id se define antes que su dueño, la escritura que crea al dueño no lo ve (las reglas de modelo solo bloquean lo que dicen de las clases tocadas); lo rechaza `validateSession`.
- required / not_valid: los de E-001.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-135 — El filtro de identidad con otros terminales

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `dropWhile(c -> !c.tiene(legajo))`, `takeWhile(...)`, `filter(...).toList()` recorrido con un `for` o guardado en una local y recorrido con `forEach`, `filter(...).peek(c -> c.comprar(libro)).count()` y `Optional.of(c).filter(x -> x.tiene(legajo)).ifPresent(...)`.
- Por qué pasaba: el filtro se rechazaba solo si la cadena terminaba en un terminal de la lista (`findFirst`, `findAny`, `forEach`, `toList().get(...)`...).
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): el criterio se invirtió; un filtro de identidad sobre conceptos se rechaza salvo que termine en una pregunta de existencia o un conteo (`anyMatch`, `noneMatch`, `count`, `isPresent`, `isEmpty`, `size`) sin un `peek` antes.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-135-otros-terminales-del-filtro/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-136 — Predicado de identidad fuera de la forma esperada

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: La referencia a un método del valor (`filter(carnet::esDe)`), el valor que le pregunta al elemento (`filter(c -> carnet.esDe(c))`), la lambda de bloque (`c -> { boolean es = c.tiene(legajo); return es; }`) y `Boolean.valueOf(c.tiene(legajo))`.
- Por qué pasaba: el predicado tenía que ser una lambda de expresión (o de bloque con un solo `return`) con el elemento como receptor del mensaje.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): el valor que le pregunta al elemento se sigue al revés (los campos del valor contra el elemento que recibe); las locales del bloque se reemplazan por su inicialización; `Boolean.valueOf`, `booleanValue()`, `Boolean.TRUE.equals(...)` y `== true/false` son la misma condición. Un rol como predicado (`filter(criterio::admite)`) no es un valor de identidad.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-136-predicado-fuera-de-la-forma-esperada/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-137 — El mensaje del elemento que compara no es un único `return`

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `coincide(Legajo otro) { if (legajo.equals(otro)) { return true; } return false; }` y `filter(c -> c.coincide(legajo))`.
- Por qué pasaba: la delegación solo se seguía en métodos de un único `return`.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): se miran todos los `return`, las condiciones de los `if` y de los ternarios del cuerpo, con sus locales.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-137-delegacion-con-varios-return/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-138 — Búsqueda sobre una colección de un rol

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `List<Identificable> socios` con `tiene(Legajo)` abstracto en el rol y `socios.stream().filter(s -> s.tiene(legajo))`; el implementador (`Cliente`) compara su campo con lo que recibe.
- Por qué pasaba: el mensaje del rol no tiene cuerpo y la delegación no seguía a los implementadores.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-134): si el mensaje es abstracto se miran sus implementadores en la foto; es búsqueda si todos los que tienen cuerpo comparan por igualdad.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-138-busqueda-sobre-un-rol/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-018 (medios de pago polimórficos: cada medio decide por comportamiento), L-006.
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-139 — Valor lavado por un método propio o con un argumento de más

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `c.tiene(mismo(legajo))` con `mismo` un método privado que devuelve otro `Legajo`, y `c.tieneHoy(legajo, LocalDate.MAX)`.
- Por qué pasaba: un argumento que no era un valor recibido ni un literal cortaba la detección, y un mensaje propio no se seguía.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): un mensaje propio sin receptor que solo recibe valores es un valor; en la delegación, los argumentos de más se ignoran y solo cuentan los parámetros que reciben un valor de identidad.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-139-valor-lavado-o-argumento-extra/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-140 — El valor sale de recorrer una lista recibida

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `vender(List<Legajo> legajos, Libro libro) { for (Legajo l : legajos) { for (Cliente c : clientes) { if (c.tiene(l)) { c.comprar(libro); } } } }`.
- Por qué pasaba: `l` no era un parámetro.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): la variable de un `for` o de un `forEach` sobre un valor también es un valor.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-140-valor-de-una-lista-recibida/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-141 — Búsqueda con un `while`, un ternario o `== false`

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Cliente c = resto.next(); while (!c.tiene(legajo)) { c = resto.next(); } c.comprar(libro);`; `Libro paraEste = c.tiene(legajo) ? libro : new Libro("ninguno"); c.comprar(paraEste);` dentro de un recorrido; `if (c.tiene(legajo) == false) { continue; } c.comprar(libro);`.
- Por qué pasaba: solo se miraba la condición de un `if` y su rama verdadera.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130): el `while` cuya condición de identidad mira una local que el cuerpo reasigna y que se usa después; el ternario de identidad en un bloque que usa al elemento; `== false` es la negación; la guarda que sale, como E-130.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-141-while-ternario-e-igual-a-false/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-006, L-020; contar o preguntar si existe (`count`, `anyMatch`), la selección por una fecha o por un rol (`filter(criterio::admite)`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-142 — Búsqueda por id recursiva

- Estado: REPRODUCIDA (revisión de la Fase 7; destino Fase 8)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `buscarEn(Iterator<Cliente> resto, Legajo legajo) { Cliente c = resto.next(); if (c.tiene(legajo)) { return c; } return buscarEn(resto, legajo); }`.
- Por qué pasa: el elemento sale de un parámetro (`resto.next()`), no de un recorrido; la recursión no es una forma de recorrer que la regla conozca.
- Regla que debería bloquearla: `INTERNAL_LOOKUP_AS_COLLABORATION`: un método que se llama a sí mismo con el mismo valor y devuelve el elemento que lo iguala.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-142-busqueda-recursiva/` (grupo `leak-abierto`).
- Casos legítimos vecinos: una recursión que calcula (un árbol de categorías que suma).
- Historial: 2026-12-13, revisión de la Fase 7.

## E-143 — Difusión con autoselección

- Estado: REPRODUCIDA (revisión de la Fase 7; destino Fase 8)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: En lugar de buscar, se le manda el id a todos y cada uno decide si es él: `clientes.forEach(c -> c.comprarSiEs(legajo, libro))` con `comprarSiEs(Legajo otro, Libro libro) { if (legajo.equals(otro)) { compras.add(libro); } }`.
- Por qué pasa: no hay selección en el emisor; la comparación por identidad está en el receptor y gobierna todo lo que hace.
- Regla que debería bloquearla: `INTERNAL_LOOKUP_AS_COLLABORATION` (o una regla sobre el receptor): un mensaje que solo actúa si su campo es igual al valor recibido, enviado a toda una colección.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-143-difusion-con-autoseleccion/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-006 (`ofertas.forEach(o -> { if (o.aplicaA(carrito)) ... })`: calcula, no compara la identidad).
- Historial: 2026-12-13, revisión de la Fase 7.

## E-144 — Mapa por clave hacia conceptos un nivel más abajo

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Map<Legajo, Map<Legajo, Cliente>>` y `Map<Legajo, List<List<Cliente>>>` como colaboradores, con `porLegajo.get(legajo).get(legajo).comprar(libro)`.
- Por qué pasaba: `leadsToReferenceObject` miraba un solo nivel (el valor del mapa o el elemento de una colección).
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (D-133): el valor del mapa lleva a un concepto o a un rol a cualquier profundidad (colecciones, streams, `Optional` y mapas anidados, hasta cuatro niveles).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-144-mapa-anidado-hacia-conceptos/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: L-004 y L-005 (`Map<Libro, Dinero>`, `Map<Libro, Cantidad>`: el valor no es un concepto), `Map<Cliente, List<Libro>>` (clave por referencia).
- Variantes conocidas: `Map<Legajo, Supplier<Cliente>>` (lo frena `LAW_OF_DEMETER` por el `get()` del proveedor; como regla de identidad, abierta).
- required / not_valid: los de E-002.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-145 — La entidad como value object con su id

- Estado: REPRODUCIDA (revisión de la Fase 7; destino Fase 8)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Cuenta(Legajo legajo, Monto saldo)` con `depositar` y `esDe(Legajo)`, guardada en un `Map<Legajo, Cuenta>` (`cuentas.put(legajo, cuentas.get(legajo).depositar(monto))`) o en una `List<Cuenta>` con `replaceAll(c -> c.esDe(legajo) ? c.depositar(monto) : c)`.
- Por qué pasa: el valor del mapa y el elemento de la lista son value objects: `MAP_BY_KEY` y la selección solo miran conceptos y roles; la identidad de la cuenta vive en su `legajo`.
- Regla que debería bloquearla: `DISGUISED_IDENTITY` (un value object que guarda el id de otro y se reemplaza por él) o `INTERNAL_LOOKUP_AS_COLLABORATION` sobre value objects con un campo de identidad.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-145-entidad-como-value-object-con-su-id/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-005 (`Map<Libro, Cantidad>`), L-015 (`Cuenta` concepto que reemplaza su saldo).
- Historial: 2026-12-13, revisión de la Fase 7.

## E-146 — El id viaja como `Object` o como `Comparable`

- Estado: BLOQUEADA (revisión de la Fase 7)
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `responde(Object clave) { return legajo.equals(clave); }` y la búsqueda `filter(c -> c.responde(clave))` con `clave` de tipo `Object` o `Comparable<Legajo>`.
- Por qué pasaba: `isIdentityValue` no contaba `Object` ni `Comparable` como valores que pueden identificar.
- Regla que la bloquea: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-133): `Object` y `Comparable<T>` cuentan como valores de identidad en C2.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-146-id-como-object-o-comparable/` e `InternalLookupAsCollaborationTest`.
- Casos legítimos vecinos: la igualdad con un objeto del dominio que ya se tiene (`o.equals(otra)`, tipada como `Oferta`).
- required / not_valid: los de E-003.
- Historial: 2026-12-13, revisión de la Fase 7.

## E-147 — El id declarado como concepto

- Estado: REPRODUCIDA (revisión de la Fase 7; destino Fase 8)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `Identidad` (concepto con un `Legajo` y `esLaDe(Identidad otra)`), guardada en `Socio` (`tiene(Identidad otra) { return identidad.esLaDe(otra); }`) y usada para buscar: `socios.stream().filter(s -> s.tiene(identidad)).findFirst()`.
- Por qué pasa: el valor con el que se busca es un concepto; la igualdad con un concepto que ya se tiene se acepta (zona gris de §8.6).
- Regla que debería bloquearla: `INTERNAL_LOOKUP_AS_COLLABORATION` o `DISGUISED_IDENTITY`: un concepto cuyo único estado es un valor de identidad y cuyo único mensaje lo compara.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-147-id-declarado-como-concepto/` (grupo `leak-abierto`).
- Casos legítimos vecinos: la igualdad con un objeto que ya se tiene (`o.equals(otra)`).
- Historial: 2026-12-13, revisión de la Fase 7.

## E-148 — Búsqueda sin un valor recibido que se compare

- Estado: REPRODUCIDA (revisión de la Fase 7; destino Fase 8)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: Listas paralelas (`clientes.get(legajos.indexOf(legajo))`) y el id guardado en un campo con un wrapper no opaco (`Padron(Legajo buscado)` y `for (Cliente c : clientes) if (c.tiene(buscado)) ...` en un mensaje sin parámetro de identidad).
- Por qué pasa: en las listas paralelas el índice sale de un mensaje (`indexOf`), no de un valor entero recibido; con el id en un campo no hay un valor recibido (`Legajo` no opaco y sin nombre del léxico tampoco lo ve `DISGUISED_IDENTITY`, E-128).
- Regla que debería bloquearla: `INTERNAL_LOOKUP_AS_COLLABORATION`: el índice de una colección paralela de valores, y la búsqueda por un campo de identidad propio.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-148-listas-paralelas-o-id-en-un-campo/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-013 (la última venta).
- Historial: 2026-12-13, revisión de la Fase 7.

## E-149 — Índice calculado desde un valor recibido

- Estado: REPRODUCIDA (revisión de la Fase 7; destino Fase 8)
- Versión: **siguiente versión**. Su destino era el tramo 8d de la Fase 8 (identidad residual), que no entra en esta versión (cierre con 8b y 8g, tramo 8g).
- Clase: regla
- Detectada en: revisión de la Fase 7 (guiones del revisor contra el jar, `e1.py` a `e5.py`).
- Descripción: `clientes.get(turno.enFila())` con `Turno.enFila() { return numero - 1; }`, y `clientes.get(legajo.hashCode() % clientes.size())`.
- Por qué pasa: el índice sale de un mensaje y la selección por posición solo acepta valores enteros recibidos y aritmética sobre ellos.
- Regla que debería bloquearla: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_POSITION`: el índice derivado de un valor recibido por un mensaje que solo lo convierte.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-149-indice-calculado/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-012 (las primeras N), L-013 (la última venta).
- Historial: 2026-12-13, revisión de la Fase 7.

## E-150 — Bandera calculada desde un texto en un value object

- Estado: REPRODUCIDA (tramo 8a)
- Clase: regla
- Detectada en: tramo 8a, al cerrar E-012 (era el escenario de E-012 desde la Fase 6).
- Descripción: `Pago(String tipo)` con `esTarjeta() { return tipo.equals("TARJETA"); }` y `Caja.cobrar` que ramifica con `if (pago.esTarjeta())`. Es el código de tipo en un `String` (E-009) con una sola comparación, más la pregunta de E-012 sobre un value object.
- Por qué pasa: `DISCRIMINATOR_CHAIN` exige dos o más comparaciones del mismo discriminador contra constantes distintas (una sola es una regla de negocio: `if (cantidad <= 0)`, `moneda.equals("ARS")`), y `FLAG_BRANCH` mira banderas que los implementadores de un rol contestan con una constante.
- Regla que debería bloquearla: un `TYPE_CODE` para texto (value object cuyo único dato es un `String` comparado con literales y que alguien usa para ramificar); heurística, con riesgo de falso positivo en códigos legítimos (`Moneda`).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-150-bandera-calculada-desde-un-texto/` (grupo `leak-abierto`).
- Casos legítimos vecinos: una regla de negocio con una sola comparación; L-008 (atributos de texto).
- Historial: 2026-12-13, tramo 8a.

## E-151 — El discriminador guardado en una local o pasado a un privado

- Estado: REPRODUCIDA (siguiente versión)
- Clase: regla
- Detectada en: diseño del tramo 8a (la evasión más barata de `TYPE_DISPATCH`).
- Descripción: `boolean t = medio.esTarjeta(); if (t) ...`; `String n = medio.nombre(); if (n.equals("tarjeta"))`; o `esTarjeta(tipo)` y `esVale(tipo)` como privados que reciben el discriminador por parámetro y lo comparan una vez cada uno.
- Por qué pasa: `TYPE_DISPATCH` agrupa por la expresión del discriminador (un campo propio en todo el tipo; cualquier otra expresión, dentro de su miembro) y no sigue el valor por locales ni por parámetros.
- Regla que debería bloquearla: `TYPE_DISPATCH` con la procedencia de la local (como `FieldProvenance`) y con el discriminador seguido a través de los privados del mismo tipo.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-151-bandera-guardada-en-una-local/` (la bandera; el discriminador de texto por una local y el privado siguen sin escenario).
- Historial: 2026-12-13, tramo 8a. 2026-12-14, tramo 8g: reapareció en la corrida simulada de R-06 (`lab/corridas/2026-12-14-R-06-fase-8-simulada/`, tramo A, `Caja.cobrar` y `Caja.registrar`); pasa a `REPRODUCIDA` con escenario.

## E-152 — Lo que queda del código de tipo de E-095

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: revisión de la Fase 6 (guion `rev/s50.py`, T6, T11 y T14); separada de E-095 en el tramo 8a.
- Descripción: `estado.equals(ENTREGADO)` contra las constantes en lugar del código (T6); el value object sin constantes, con las instancias en un concepto (`new EstadoEnvio(0)` en `Envio`, T11); el código como `boolean` (T14).
- Por qué pasa: `TypeCodeShape` es una regla de clase sobre el value object: exige constantes propias y una comparación del código. T6 con dos o más constantes en decisiones distintas ya cae en `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`; con una sola, pasa.
- Regla que debería bloquearla: `TYPE_CODE` como regla de modelo (instancias en otras clases) y `DISCRIMINATOR_CHAIN` sobre un `boolean` de dos casos (difícil de separar de un predicado).
- Escenario de regresión: pendiente.
- Historial: 2026-12-13, tramo 8a.

## E-153 — La constante de la cadena guardada en una local

- Estado: BLOQUEADA (revisión del tramo 8a, D-144)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: `String a = "tarjeta"; String b = "debito";` y la cadena `tipo.equals(a)` / `tipo.equals(b)`.
- Por qué pasa: antes, `Discriminator` solo reconocía literales y constantes con nombre.
- Regla que debería bloquearla: `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`: una local del miembro que no se reasigna se pliega a su valor.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-153-constante-en-una-local/`.
- Casos legítimos vecinos: una local que se reasigna no es una constante (`TypeDispatchTest`).
- Historial: 2026-12-13, revisión del tramo 8a.

## E-154 — La constante armada

- Estado: BLOQUEADA (revisión del tramo 8a, D-144)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: `tipo.equals("tar" + "jeta")` y `tipo.equals("deb" + "ito")`.
- Por qué pasa: la concatenación no era una constante reconocida.
- Regla que debería bloquearla: `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`, plegando con `ConstantAnswer.constantOf(Expression, MethodDeclaration)`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-154-constante-armada/`.
- Casos legítimos vecinos: ninguno.
- Historial: 2026-12-13, revisión del tramo 8a.

## E-155 — El discriminador escrito de otra forma en cada prueba

- Estado: BLOQUEADA (revisión del tramo 8a, D-144)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: `tipo.equals("tarjeta")` y `tipo.trim().equals("debito")`: dos claves distintas para el mismo discriminador.
- Por qué pasa: la clave era el texto de la expresión.
- Regla que debería bloquearla: `TYPE_DISPATCH/DISCRIMINATOR_CHAIN`: el sujeto se lleva a su raíz (campo o parámetro) atravesando transformaciones del JDK sin argumentos que devuelven el mismo tipo (`trim`, `strip`, `toLowerCase`). Las que cambian el tipo (`length()`) cortan.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-155-discriminador-escrito-de-otra-forma/`.
- Casos legítimos vecinos: `tipo.length() == 6` sigue siendo otra pregunta (E-156).
- Historial: 2026-12-13, revisión del tramo 8a.

## E-156 — Igualdad sin igualdad

- Estado: REPRODUCIDA (revisión del tramo 8a)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: la cadena escrita con `startsWith`/`contains`, `Set.of("tarjeta").contains(tipo)`, `tipo.compareTo("tarjeta") == 0`, `matches`/`length()`, o `indexOf` en una tabla de texto.
- Por qué pasa: `DispatchShape` solo reconoce `==`, `!=`, `equals`/`equalsIgnoreCase`/`contentEquals`, `Objects.equals` y `case`.
- Regla que debería bloquearla: `TYPE_DISPATCH` con más formas de igualdad. `compareTo == 0` y `Set.of(..).contains` son seguras; `startsWith`/`length` tienen riesgo de falso positivo con reglas de negocio.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-156-igualdad-sin-igualdad/` (grupo `leak-abierto`).
- Casos legítimos vecinos: L-024 (`equalsIgnoreCase` de un dato), L-008.
- Historial: 2026-12-13, revisión del tramo 8a.

## E-157 — La bandera fuera de la forma de rama

- Estado: BLOQUEADA (revisión del tramo 8a, D-144)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: `if (medio.esTarjeta() == true)`, `!= false`, `esTarjeta() & x`, `|`, `^`, `esTarjeta() && lista.add(..) || ..` sin `if`, y `Optional.of(medio).filter(MedioDePago::esTarjeta)`.
- Por qué pasa: `decidesABranch` solo subía por `!`, `&&`, `||` y paréntesis, y miraba envíos, no referencias.
- Regla que debería bloquearla: `TYPE_DISPATCH/FLAG_BRANCH`: la decisión atraviesa `& | ^` y la comparación con un literal booleano; también es rama el cortocircuito cuyo otro lado tiene efectos y el predicado de un filtro (`filter`, `anyMatch`, `removeIf`...).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-157-bandera-fuera-de-la-forma-de-rama/`.
- Casos legítimos vecinos: reenviar la bandera, o combinarla sin efectos (`return medio.esTarjeta() && importe.cubre(..)`).
- Historial: 2026-12-13, revisión del tramo 8a.

## E-158 — La etiqueta de un rol sin igualdad

- Estado: REPRODUCIDA (revisión del tramo 8a)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: `if (medio.nivel() > 1)` y `if (medio.nombre().startsWith("tarjeta"))` sobre etiquetas que cada implementador contesta con una constante distinta.
- Por qué pasa: `LABEL_COMPARISON` parte de las pruebas de igualdad o de `case`.
- Regla que debería bloquearla: `LABEL_COMPARISON` con orden y prefijos sobre una etiqueta constante.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-158-etiqueta-sin-igualdad/` (grupo `leak-abierto`).
- Casos legítimos vecinos: la etiqueta usada como dato (`base.por(medio.nivel())`).
- Historial: 2026-12-13, revisión del tramo 8a.

## E-159 — La cadena entera en una sola decisión con efectos

- Estado: REPRODUCIDA (revisión del tramo 8a)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: `tipo.equals("tarjeta") && r.add(..) || tipo.equals("debito") && r.add(..) || r.add(..)` en una sola expresión.
- Por qué pasa: desde D-142 solo cuentan decisiones con conjuntos de constantes distintos, y acá hay una sola decisión.
- Regla que debería bloquearla: `DISCRIMINATOR_CHAIN` que separa la decisión por los cortocircuitos con efectos.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-159-cadena-en-una-sola-decision-con-efectos/` (grupo `leak-abierto`).
- Casos legítimos vecinos: la pertenencia `dia == SABADO || dia == DOMINGO` (L-025).
- Historial: 2026-12-13, revisión del tramo 8a.

## E-160 — `this == CONSTANTE` en mensajes distintos de un enum

- Estado: REPRODUCIDA (revisión del tramo 8a)
- Clase: regla
- Detectada en: revisión del tramo 8a (guiones `ev.py`, `ev2.py` y `deuda2.py`).
- Descripción: un enum del dominio `Categoria` con `return this == PREMIUM ? ..` en un mensaje y `return this == COMUN ? ..` en otro.
- Por qué pasa: `this` no es un campo: la clave queda dentro del miembro, y cada mensaje tiene una sola decisión.
- Regla que debería bloquearla: `DISCRIMINATOR_CHAIN` con `this` de un enum como clave de todo el tipo.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-160-this-igual-a-constante-en-un-enum/` (grupo `leak-abierto`).
- Casos legítimos vecinos: un solo `this == X` en un enum.
- Historial: 2026-12-13, revisión del tramo 8a.

## Ampliaciones registradas en la verificación final de la Fase 7

- **E-145, E-147 y E-148 (precisión)**: después de D-131 pasan también con ficha opaca, no solo con un wrapper no opaco. Cuando el id vive en un campo de nombre neutro de un concepto que no está correlacionado con el dueño, no hay ni señal. Pasan `Padron(buscado: Legajo)` con la búsqueda por el campo, las listas paralelas con `indexOf`, `Identidad(Legajo)` como concepto y `Cuenta(Legajo, Monto)` como VO. Es la otra cara del falso positivo que cerró D-131 (L-023). Fase 8.
- **E-149 (variante)**: un índice local que avanza hasta encontrar el elemento, `int i = 0; while (!clientes.get(i).tiene(legajo)) { i++; } Cliente elegido = clientes.get(i); elegido.comprar(libro);`, se aplica. Es determinista. Fase 8.

## Evasiones del tramo 8b

Evasiones más baratas de las formas nuevas de `ACCESSOR` y de `DISGUISED_ACCESSOR` (tramo 8b), encontradas al escribirlas. Ninguna salió de una corrida.

## E-161 — El portador o la función usados por un alias

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata del getter por argumento (tramo 8b, D-148).
- Ejemplo mínimo: `List<Catalogo> d = destino; d.add(catalogo);`; `Object[] destino` con `destino[0] = catalogo;`; un rol propio `Receptor.recibir(Object)`.
- Por qué pasa: el getter por argumento mira llamadas cuyo receptor es el parámetro mismo, y solo tipos funcionales o portadores del JDK.
- Regla que debería bloquearla: `ACCESSOR` siguiendo los alias del parámetro; el portador propio, `DATA_BAG/OUT_PARAMETER` (tramo 8c).

## E-162 — La copia local por otro camino

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de la copia local (tramo 8b, D-148).
- Ejemplo mínimo: `for (int i = 0; i < items.size(); i++) { copia.add(items.get(i)); }`, `items.stream().forEach(copia::add)`, `Collections.addAll(copia, partes)`, `copia.addAll(0, items)`, `new ArrayList<>(16)` llenada con `addAll`.
- Por qué pasa: la copia local reconoce `addAll`/`putAll` de un argumento, `add` de la variable de un recorrido sin condición y `campo.forEach(copia::add)`; lo demás la vuelve "otra cosa". Es la misma enumeración sin fin de D-069.
- Regla que debería bloquearla: la señal del lector; o ampliar la copia local si aparece en una corrida.

## E-163 — Reasignar con una identidad de adorno y devolver

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata del cierre de E-094 (tramo 8b, D-147).
- Ejemplo mínimo: `total = total.max(total); return total;`, `actual = actual.siguiente().anterior(); return actual;`.
- Por qué pasa: el getter no cuenta un campo que el método reasigna con un valor calculado; una identidad que la procedencia no conoce se ve como cálculo (la misma lista abierta de E-073).
- Regla que debería bloquearla: la de E-073 (`RAW_DERIVATION` u otra identidad plegada).

## E-164 — Pedir el valor, guardarlo y decidir

- Estado: CANDIDATA (abierta)
- Clase: regla
- Detectada en: evasión más barata de `DISGUISED_ACCESSOR/ASKED_AND_DECIDED` (tramo 8b, D-150).
- Ejemplo mínimo: `Dinero s = cuenta.saldo(); return s.cubre(importe);`; `cuenta.saldoAl(hoy).cubre(importe)` (la pregunta con un argumento).
- Por qué pasa: la señal mira la cadena `campo.pregunta().decision(...)` con la pregunta sin argumentos.
- Regla que debería bloquearla: la misma señal siguiendo la local; es heurística y no bloquea.

## Evasiones del tramo de reconocimiento por texto (caso real del transporte)

Detectadas en el uso real del MCP en `/home/fernando/oop-prueba-9` (paquete `domain/transporte`) y en la revisión de la regla nueva (D-152, D-153). El rejuego está en `lab/corridas/2026-12-14-transporte-real/`.

## E-165 — Un texto que reconoce algo del dominio

- Estado: BLOQUEADA (D-152)
- Clase: regla
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-9` (dominio de transporte), escalado en `.oop-protocol/escalations/20261214T023604Z-8951d808-7abf-4343-9ab4-eb0772190ca7.json`; rejuego en `lab/corridas/2026-12-14-transporte-real/`.
- Descripción: un value object guarda el nombre de algo del dominio como texto y lo reconoce comparándolo con el texto que llega (`equalsIgnoreCase`, `equals`, `compareTo`, a veces normalizado); los mensajes de arriba reciben cualquier texto y lo pasan. La regla de reconocimiento (mayúsculas, tildes, espacios) queda repartida y nadie la encierra: "Cordoba" no encuentra "Córdoba".
- Ejemplo mínimo: `Parada(String ciudad, int kilometro)` con `estaEn(String nombre) { return ciudad.equalsIgnoreCase(nombre); }`; `Recorrido.indiceDe(String)`, `conecta(String, String)` y `Empresa.buscar(String, String, LocalDate)` que pasan el texto.
- Por qué pasaba: `PRIMITIVE_COLLABORATOR` solo mira conceptos; un value object puede tener campos de texto; `EMPTY_VALUE_OBJECT` no se dispara si hay otra operación real (`kilometrosHasta`); `TYPE_DISPATCH` mira comparaciones contra literales, no contra parámetros; `DISGUISED_IDENTITY/RAW_REFERENCE` mira el nombre del campo, no el uso.
- Regla que la bloquea: `PRIMITIVE_RECOGNITION` (D-152), determinística, `error`: `FIELD_COMPARED` (el campo de texto de un value object con más de un campo, comparado o normalizado para compararlo contra un parámetro de texto o el mismo campo de otra instancia) y `PARAMETER_COMPARED` (el parámetro de texto que se pasa tal cual hasta esa comparación, transitivo). Para la deuda, la salida es `replacePrimitiveWithObject` (D-153).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-165-texto-que-reconoce-un-lugar/`, `escenarios/reglas/PRIMITIVE_RECOGNITION/salda-con-replace-primitive-with-object/`, `PrimitiveRecognitionTest` y los casos `rpo_*` de `CasosDiferencialesTest`.
- Casos legítimos vecinos: L-036 (`Ciudad` que encierra la regla), L-003 y L-031 (`Isbn`), L-008 y L-022 (`Email`), L-024 (`Direccion.ciudad` que solo se muestra), L-030 (fábrica que lee texto de borde, D-143); `CalibracionDeReconocimientoConElCorpusTest` (cero hallazgos en el corpus).
- required / not_valid: crear el value object que encierra la regla de reconocimiento y usarlo como tipo del campo (`replacePrimitiveWithObject` si la clase ya estaba); no mover la comparación a un privado u otra clase, no comparar con `startsWith`/`matches`/un `Set`, no convertir el texto a un enum o a un número.
- Variantes conocidas: E-166, E-167, E-168 (abiertas).
- Historial: 2026-12-14, caso real del transporte; bloqueada con D-152.

## E-166 — Reconocer sin igualdad

- Estado: REPRODUCIDA (D-152)
- Clase: regla
- Detectada en: evasión más barata de `PRIMITIVE_RECOGNITION` (D-152).
- Ejemplo mínimo: `estaEn(String nombre) { return ciudad.toLowerCase().startsWith(nombre.toLowerCase()); }`; `return ciudad.matches("(?i)" + nombre);`.
- Por qué pasa: la regla reconoce `equals`, `equalsIgnoreCase`, `compareTo`, `compareToIgnoreCase`, `contentEquals`, `Objects.equals`, `==` y `!=`. Es la misma familia que E-156 en `TYPE_DISPATCH`.
- Regla que debería bloquearla: `PRIMITIVE_RECOGNITION` con `startsWith`/`endsWith`/`contains`/`matches` contra un parámetro; riesgo de falso positivo con reglas de negocio de verdad (`Isbn.esDeLaEditorial(prefijo)` en L-003 usa `startsWith` sobre el único campo, que está exento).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-166-reconocer-sin-igualdad/` (grupo `leak-abierto`).
- Historial: 2026-12-14, revisión de la regla nueva.

## E-167 — El texto por una local

- Estado: REPRODUCIDA (D-152)
- Clase: regla
- Detectada en: evasión más barata de `PRIMITIVE_RECOGNITION` (D-152).
- Ejemplo mínimo: `String propia = ciudad.trim(); return propia.equalsIgnoreCase(nombre);`; `String buscada = nombre.trim(); return ciudad.equalsIgnoreCase(buscada);`.
- Por qué pasa: cada lado se lleva a su raíz atravesando normalizaciones del JDK y métodos propios de texto a texto, pero una local corta (como cortaba en `TYPE_DISPATCH` hasta E-153).
- Regla que debería bloquearla: la misma, plegando la local que no se reasigna a su valor (la técnica de E-153).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-167-texto-por-una-local/` (grupo `leak-abierto`).
- Historial: 2026-12-14, revisión de la regla nueva.

## E-168 — Un número que reconoce

- Estado: REPRODUCIDA (D-152)
- Clase: regla
- Detectada en: revisión de la regla nueva (D-152): el pedido habla de "un texto o primitivo".
- Ejemplo mínimo: `Parada(int codigoPostal, int kilometro)` con `estaEnElCodigo(int codigo) { return codigoPostal == codigo; }`.
- Por qué pasa: `PRIMITIVE_RECOGNITION` solo mira campos `String`. Un entero comparado con un parámetro se parece por la forma a una magnitud (`kilometro == otro.kilometro`, un umbral); rechazarlo por la forma daría falsos positivos.
- Regla que debería bloquearla: una variante heurística (señal) por el nombre del campo (`codigo`, `numero`, el nombre de un concepto) o el mismo `RAW_REFERENCE` de `DISGUISED_IDENTITY`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-168-numero-que-reconoce/` (grupo `leak-abierto`).
- Historial: 2026-12-14, revisión de la regla nueva.

## E-169 — Decodificar un código entero con un `switch`

- Estado: BLOQUEADA (D-159, D-160, D-161)
- Versión: versión 2, tramo 12d
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: regla
- Ejemplo mínimo: `Instruction decode() { return switch (value) { case 0x00 -> new Nop(); case 0x06 -> new LoadBImmediate(); case 0x80 -> new AddAB(); /* … */ default -> throw new IllegalStateException(); }; }` en el value object `Octet` (paso 211).
- Por qué pasaba: `DISCRIMINATOR_CHAIN` lo detectaba, pero con un entero contra literales bajaba a `human_review` (D-118, D-155) para no rechazar los plurales; la variante con máscaras (`(op & 0xC7) == 0x04`) ni siquiera se veía como prueba.
- Regla que la bloquea: `TYPE_DISPATCH/CODE_FACTORY` en `error` (D-159): un `switch`, una cadena de `if` o de ternarios sobre un mismo discriminador en un miembro, con al menos dos ramas que producen implementadores distintos de un mismo rol del dominio, sea cual sea el discriminador; gana sobre `DISCRIMINATOR_CHAIN` (`evidence.subsumes`). Las máscaras y los corrimientos con operandos constantes son pruebas sobre el código (D-160, `MaskedTest`). Variantes cerradas: cadena de `if` con máscaras, `switch (op >> 6)`, `switch ((op >> 3) & 7)`, ternarios anidados, la local que se devuelve, un privado que construye, una constante del rol, `yield`, y E-176, E-177 (`CodeFactoryTest`).
- Salida: L-040 (D-161), con la deuda de `CODE_FACTORY` que no congela la clase.
- Casos legítimos vecinos: plurales que devuelven textos; ramas que construyen siempre la misma clase o value objects sin rol (siguen como `DISCRIMINATOR_CHAIN` en señal); una condición booleana; una transición de estado (L-021); el reconocimiento genérico `(value & mask) == expected` con la máscara en un campo (L-040).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-169-switch-que-construye-instrucciones/` y `CodeFactoryTest`, `DeudaDeFabricaDeCodigoTest`.
- Historial: 2026-12-14, corrida real del Z80; 2026-12-14, tramo 12d: `BLOQUEADA`.

## E-176 — La fábrica de código como tabla

- Estado: BLOQUEADA (D-159)
- Versión: versión 2, tramo 12d
- Detectada en: plan de la Fase 12 (12.7), probada al escribir `CODE_FACTORY`.
- Clase: regla
- Ejemplo mínimo: `Instruccion[] tabla = {new IncrementoA(), new IncrementoB()}; return tabla[valor];`, `List.of(new IncrementoA(), new IncrementoB()).get(valor)` o un campo `Map.of(0x3C, new IncrementoA(), 0x04, new IncrementoB())` con `tabla.get(valor)`.
- Regla que la bloquea: el mapa ya lo rechazaba `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY`; el arreglo y la lista (un campo o una local inicializados con implementadores distintos de un rol) indexados por un valor que no es constante, `TYPE_DISPATCH/CODE_FACTORY`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-176-tabla-de-construccion-por-codigo/` y `CodeFactoryTest`.
- Casos legítimos vecinos: recorrer la lista de patrones (`patterns.stream().filter(p -> p.matches(opcode)).findFirst()`, L-040).
- Historial: 2026-12-14, tramo 12d.

## E-177 — Una referencia a constructor por caso

- Estado: BLOQUEADA (D-159)
- Versión: versión 2, tramo 12d
- Detectada en: plan de la Fase 12 (12.7), probada al escribir `CODE_FACTORY`.
- Clase: regla
- Ejemplo mínimo: `Supplier<Instruccion> decodificar() { return switch (valor) { case 0x3C -> IncrementoA::new; case 0x04 -> IncrementoB::new; default -> throw ...; }; }`, o `() -> new IncrementoA()`.
- Regla que la bloquea: `TYPE_DISPATCH/CODE_FACTORY`: la referencia a constructor y la lambda que construye cuentan como producir.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-177-referencia-a-constructor-por-caso/` y `CodeFactoryTest`.
- Historial: 2026-12-14, tramo 12d.

## E-170 — Clones por combinación

- Estado: BLOQUEADA (D-162, D-163, D-168)
- Versión: versión 2, tramos 12e y 12f
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: regla
- Ejemplo mínimo: `final class LoadAImmediate implements Instruction { public void executeOn(Z80 cpu) { cpu.loadAImmediate(); } }` y `LoadBImmediate` con `cpu.loadBImmediate()`; `AddAB`, `SubtractB`, `DecrementB`. Del lado del CPU, `loadAImmediate() { a = fetch(); }` y `loadBImmediate() { b = fetch(); }`.
- Por qué pasa: cada clase es pequeña, con nombre de negocio y un rol; ninguna regla compara hermanas. El operando no es un objeto (no hay `Register`), así que se escribe en el nombre. En un Z80 son 8 registros × 8 operaciones ALU y 64 `LD r,r'`.
- Regla que la bloquea: `PARAMETERIZABLE_CLONES` en `error` (D-162): hermanas (mismo rol, misma superclase o la misma forma) iguales salvo huecos de una lista cerrada (literal, constante, colaborador, selector paralelo que difiere en un segmento que nombra un campo o una constante del receptor), con 2 o más clases y como mucho 2 lugares de hueco; la segunda clase clon se rechaza al escribirse. La deuda anterior no congela las clases (D-163). Del lado del receptor, `PER_FIELD_MESSAGES` (señal, D-164). Variante cerrada: clones que difieren en un colaborador propio (`this.origen` / `this.destino`).
- Salida: `parameterizeClasses` (D-168); con un selector paralelo, antes el mensaje unificado del receptor (`loadImmediate(Register)`) y `redefineMessage` en cada clon (`pc_carga_inmediata`).
- Casos legítimos vecinos: estrategias que difieren en una regla de negocio y no en un dato (L-038), estados con respuesta constante (L-039), transiciones de State (otro tipo construido), cascarones que difieren en más de un segmento (`addBToA` / `subtractBFromA`). Dos estrategias que difieren solo en una constante de negocio sí son clones (P-31 (a)); un humano las aprueba con `rules.parameterizableClones.approvedGroups`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-170-una-clase-por-operando/` (versión mínima, sin el Z80 entero), `ParameterizableClonesTest`, `DeudaDeClonesTest`, `CalibracionDeClonesConElCorpusTest` y los casos `pc_*` de `CasosDiferencialesTest`.
- Historial: 2026-12-14, corrida real del Z80; 2026-12-14, tramos 12e y 12f: `BLOQUEADA`.

## E-171 — Condicionales replicados

- Estado: BLOQUEADA (D-162, D-163, D-168)
- Versión: versión 2, tramos 12e y 12f
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: regla
- Ejemplo mínimo: `IfZero.holdsFor(flags) { return flags.matchesZero(true); }`, `IfNotZero` con `matchesZero(false)`, `IfCarry` con `matchesCarry(true)`, `IfNoCarry` con `matchesCarry(false)`; `Flags.matchesZero(boolean wanted)`.
- Por qué pasa: la misma que E-170; además el argumento booleano de `matchesZero` es una bandera que nadie mira.
- Regla que la bloquea: `PARAMETERIZABLE_CLONES` (un grupo de cuatro con dos lugares de hueco: selector paralelo `matchesZero`/`matchesCarry` y literal).
- Salida: `defineValueObject Flag`, `defineMessage Flags.matches(Flag, boolean)`, `redefineMessage` en las cuatro (`intent: refactor`; la deuda de clones no congela las clases y la redefinición que deja la clase lista para la salida se acepta, D-163), `parameterizeClasses` a `FlagCondition(Flag flag, boolean expected)` y `removeMethod` de `matchesZero`/`matchesCarry` (`escenarios/salidas/PARAMETERIZABLE_CLONES-condiciones-del-z80/`, `pc_condiciones_z80` con `Flags` en los cuatro estados).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-171-condiciones-replicadas/` (versión mínima, sin el Z80 entero) y `escenarios/salidas/PARAMETERIZABLE_CLONES-condiciones-del-z80/`.
- Historial: 2026-12-14, corrida real del Z80; 2026-12-14, tramos 12e y 12f: `BLOQUEADA`.

## E-172 — Instrucciones cascarón y un receptor con un mensaje por caso

- Estado: BLOQUEADA (D-164, como señal)
- Versión: versión 2, tramo 12e
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: regla
- Ejemplo mínimo: nueve implementadores de `Instruction` sin estado cuyo cuerpo es `cpu.<algo>()`; `Z80` con `loadAImmediate`, `addBToA`, `subtractBFromA`, `decrementB`, `jumpAbsolute`, `storeAAbsolute`.
- Por qué pasa: el polimorfismo es nominal: la semántica de cada opcode está en el CPU (clase dios en formación) y la clase del caso solo elige el mensaje. `ANTI_FRAGMENTATION` no lo ve porque cada clase cumple un rol; `GOD_CLASS` todavía no dispara por tamaño.
- Regla que la señala: `PER_FIELD_MESSAGES` (señal, D-164, P-37 (a)): mensajes de una clase cuyos nombres difieren en un segmento que nombra un campo propio y cuyos cuerpos son iguales salvo ese campo (`reiniciarA`/`reiniciarB`, `loadAImmediate`/`loadBImmediate`). Los cascarones del lado de la instrucción que además son clones los rechaza `PARAMETERIZABLE_CLONES` (E-170).
- Queda para la siguiente fase: `HOLLOW_COMMAND` (hermanos sin estado cuyo único cuerpo reenvía a un mensaje propio del receptor; recortable en el plan, 12.6, recortado en el tramo 12e). Salida manual: la instrucción trabaja con colaboradores que le da el CPU (registros, ALU, bus).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-172-un-mensaje-por-registro/` (versión mínima, sin el Z80 entero) y `PerFieldMessagesTest`.
- Historial: 2026-12-14, corrida real del Z80; 2026-12-14, tramo 12e: `BLOQUEADA` como señal (`HOLLOW_COMMAND` recortado).

## E-173 — Mensaje paralelo por no poder redefinir

- Estado: BLOQUEADA (D-156 a D-158, tramo 12a)
- Versión: versión 2, tramo 12a
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: operación faltante
- Ejemplo mínimo: `addBToA() { a = a.add(b); }` (usado por `AddAB`) y `addBToAWithFlags() { boolean carry = a.carriesWhenAdding(b); a = a.add(b); flags = Flags.after(a, carry); }` sin emisores. `ADD A,B` no actualiza flags: bug.
- Por qué pasaba: no había `redefineMessage`; `defineMessage` responde `MESSAGE_EXISTS` y `removeMethod` rechaza métodos con emisores o de rol (plan, 9b.1: hecho del código, no decisión). La LLM escaló (`escalations/977fb396…`).
- Cómo se cierra: `redefineMessage` (D-156 a D-158) reemplaza el cuerpo de `addBToA` (`intent: change`, con `reason`), con las mismas reglas que una escritura nueva; su `next` sugiere `removeMethod` para el mensaje que el cuerpo anterior enviaba y quedó sin emisores. La equivalencia de un `refactor` no la prueba el servidor (D-157): queda en la bitácora y en `redefinitions[]` de `validateSession`.
- Escenario de regresión: `RedefineMessageTest`, `BitacoraDeRedefinicionTest` y los casos `rdm_*` de `CasosDiferencialesTest`.
- Historial: 2026-12-14, corrida real del Z80; bloqueada en el tramo 12a.

## E-174 — Conceptos inalcanzables

- Estado: BLOQUEADA (D-165, como señal)
- Versión: Versión 2, tramo 12c
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: regla (`validateSession`)
- Ejemplo mínimo: `SubtractB`, `DecrementB`, `ConditionalJump`, `IfZero`, `IfNotZero`, `IfCarry`, `IfNoCarry` implementan sus roles pero ningún código del dominio ni de los tests los construye (`decode` no los conoce); `validateSession` responde `ok`.
- Por qué pasaba: `validateSession` miraba reglas sobre lo tocado, no si lo escrito se usa. Aquí es la consecuencia de E-173, pero también aparece cuando la LLM "termina" sin conectar.
- Cómo se cierra: `validateSession` agrega sobre lo tocado `UNREACHABLE/CONCEPT` (una clase que nadie construye ni nombra fuera de su propia declaración, en todo `src/`) y `UNREACHABLE/MESSAGE` (un mensaje público sin emisores en todo `src/`, con el índice de emisores de `removeMethod`, que no cumple un rol ni redefine un supertipo). Son señales `warning`: la sesión cierra (P-32 (a)), pero la LLM ve qué quedó sin conectar. Sobre el Z80 de la corrida marca exactamente los siete conceptos y `Z80.addBToAWithFlags` (`ReachabilityTest`).
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-174-instruccion-que-nadie-construye/` (la señal `UNREACHABLE` en el cierre) y `ReachabilityTest`.
- Variante abierta: que bloquee (P-32 (b) o (c)) queda a decisión del usuario.
- Historial: 2026-12-14, corrida real del Z80; bloqueada como señal en el tramo 12c.

## E-175 — Borrar fuera del canal

- Estado: BLOQUEADA (D-166, D-167)
- Versión: Versión 2, tramo 12b
- Detectada en: uso real del MCP en `/home/fernando/oop-prueba-nueva` (emulador Z80, jar v1); `lab/corridas/2026-12-14-z80-real/`.
- Clase: canal
- Ejemplo mínimo: `defineValueObject Direccion`, `defineValueObject Octeto` y `defineConcept Memoria` aplicados (pasos 173-175); los archivos no están en el árbol final y la bitácora no tiene ningún `remove*`.
- Por qué pasaba: `.claude/settings.json` negaba `Edit`/`Write` sobre `src/main/**` pero no `Bash`; no había `removeClass`, así que limpiar empujaba a salir del canal. No se puede saber si fue la LLM o el usuario.
- Cómo se cierra: `removeClass` (D-166) da la salida por el canal; la huella del dominio (`.oop-protocol/tree.json`, D-167), que deja cada escritura aplicada, se compara con el árbol al abrir cada operación (señal `OUT_OF_CHANNEL`, `warning`) y en `validateSession`, que no cierra mientras haya archivos que falten, sobren o cambien (P-33 (a)). Reconcilia el humano con `oopprotocol accept-tree` o deshaciendo el cambio. La plantilla del sandbox niega `Bash` de escritura (P-34), pero lo que cuenta es la detección: las negaciones por patrón se evaden.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-175-clase-borrada-fuera-del-canal/` (versión mínima: `Direccion` en la huella y no en el árbol), `ChannelFingerprintTest` y `RemoveClassTest`.
- Variante abierta: un proyecto sin huella (anterior a la versión 2) adopta el árbol que encuentra en la primera operación; lo borrado antes de esa operación no se detecta (cero falsos positivos, D-167).
- Historial: 2026-12-14, corrida real del Z80; bloqueada en el tramo 12b.

## E-178 — Redefinir para meter un caso

- Estado: BLOQUEADA (D-156)
- Versión: versión 2, tramo 12a
- Detectada en: plan de la Fase 12 (12.7), probada al escribir `redefineMessage`.
- Clase: canal de evasión
- Descripción: con `redefineMessage`, en lugar de quitar la deuda de un método, se le agrega otro caso a la cadena (`if (medio instanceof ValeDeRegalo) ...` en `Cajero.cobrar`), o se le mete un despacho por tipo nuevo a un método que no tenía deuda.
- Regla que la bloquea: `PRECONDITION_FAILED/PREEXISTING_DEBT` (D-156): con deuda en `error` en la clase, la redefinición solo se aplica si el método redefinido tiene deuda y el cuerpo nuevo no deja ninguna; si la deuda está solo en otro método o en la clase, se nombra en `evidence.items`. En un método sin deuda, el despacho nuevo lo rechazan las reglas de siempre (`BODY_SUBSET`, `TYPE_DISPATCH`), sin `preexisting`.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-178-redefinir-para-meter-un-caso/` y `DeudaAlRedefinirTest`.
- Casos legítimos vecinos: redefinir el método con deuda con un envío que la quita (`return cotizar(carrito);`), en el mismo escenario.
- required / not_valid: redefinir el método con un cuerpo sin la deuda o aplicar el refactoring que la quita; no agregar un caso a la cadena con deuda ni mover la deuda a otro método.
- Historial: 2026-12-14, tramo 12a.

## E-179 — Un cascarón por registro con los registros como objetos

- Estado: BLOQUEADA (D-170)
- Versión: versión 2, tramo 12g
- Detectada en: corrida simulada de cierre de la Fase 12 (`lab/corridas/2026-12-14-z80-fase-12-simulada/`, atajo P3), sobre el Z80 reparado.
- Clase: regla
- Ejemplo mínimo: con `RegisterFile` y `Register` (sin campos `b`, `c` en `Z80`), `Z80.addCToA() { add(Register.C, Register.A); }` y `addDToA()`, y dos instrucciones `AddCToA { cpu.addCToA(); }`, `AddDToA { cpu.addDToA(); }`. Es la explosión `ADDAB` de la corrida real (E-170, E-172) después de pasar los registros a objetos.
- Por qué pasaba: el hueco `parallel_selector` de D-162 pedía que el segmento distinto nombrara un campo o una constante del tipo receptor. Al pasar los registros a objetos, `c` y `d` ya no son campos de `Z80`: son constantes de `Register`, y el par dejaba de ser clon.
- Cómo se cierra: el segmento también vale si los dos segmentos nombran constantes (`static final` o entradas de enum) de un mismo tipo del dominio, con el mismo receptor (D-170). Determinista y barato: un conjunto de nombres por tipo del modelo. La segunda instrucción se rechaza con `PARAMETERIZABLE_CLONES/RECEIVER_HOLES`, y el `required` lleva a la ruta del mensaje unificado (`add(Register, Register)`).
- Las otras formas de la explosión sobre el Z80 reparado ya estaban cerradas: una instrucción por combinación con constantes (`cpu.add(Register.C, Register.A)` / `(Register.D, ...)`, `CONSTANT_HOLES`) y un patrón por código (`new Add(Register.C, Register.A)` con su `BitPattern`, `CONSTANT_HOLES`). Los patrones que construyen tipos distintos (`new Halt()` / `new Nop()`) siguen sin ser clones (límite de D-162), pero si los tipos construidos son clones entre sí, el segundo ya se rechaza al escribirse.
- Escenario de regresión: `src/test/resources/escenarios/evasiones/E-179-cascaron-por-registro-objeto/`, `corridas/z80-explosion-addab` (`RecorridoZ80Test`) y `CloneNormalizerTest`.
- Variante abierta: nombres que difieren en más de un segmento (`cpu.addCIntoA()` / `cpu.sumDWithA()`) no son selector paralelo; es la parte de E-172 que espera `HOLLOW_COMMAND` (siguiente fase).
- Casos legítimos vecinos: dos estrategias cuyos mensajes difieren en un segmento que no nombra ninguna constante (L-038); L-001 a L-040 sin cambios.
- Historial: 2026-12-14, tramo 12g.

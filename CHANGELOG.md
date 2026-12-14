# Changelog

## Versión 1 (cierre de la Fase 8 con los tramos 8a, 8b y 8g) — 2026-12-14

Primera versión cerrada del servidor MCP "OOP Protocol" (`com.github.fpetrola:ooprot`). Incluye las Fases 0 a 7, 9a y
9b, y de la Fase 8 los tramos 8a (despacho por tipo), 8b (accesores residuales), el de reconocimiento por texto (D-152,
D-153) y 8g (severidades, corrida y cierre). Los tramos 8c a 8f quedan para la **siguiente versión** (D-155).

### Cómo usar el jar

Requisitos: JDK 25 (un JDK, no un JRE: el servidor compila en memoria) y Maven 3.9+.

```bash
mvn -q clean verify                    # compila, corre los tests y genera target/oopprotocol.jar
java -jar target/oopprotocol.jar serve --workspace <ruta del proyecto gobernado>
```

Con Claude Code, desde el proyecto gobernado:

```bash
claude mcp add oop-protocol --scope project -- java -jar <ruta>/target/oopprotocol.jar serve --workspace <ruta del proyecto gobernado>
```

- El servidor habla MCP por stdio (`stdout` es del protocolo; los logs van a `stderr`) y solo escribe en el paquete de
  dominio y en `.oop-protocol/` (bitácora `audit.jsonl`, escalaciones, candado `serve.lock`).
- Config opcional, que solo edita un humano: `.oop-protocol/config.json` con `domainPackage` (por defecto
  `com.empresa.proyecto.domain`), `sourceDirectory` (`src/main/java`), `languageLevel` (25), `roles.approvedPorts` y la
  sección `rules` (léxicos, umbrales, `rules.naming.approvedNames`).
- Al conectarse, el servidor le da a la LLM una guía (`instructions`) con el flujo de trabajo: mirar, modelar, usar
  roles en lugar de preguntar el tipo, refactorizar la deuda y cerrar con `validateSession`.
- Los leaks conocidos y todavía abiertos están en `mvn test -Dgroups=leak-abierto` (rojo a propósito).

### Operaciones disponibles

| Familia | Operaciones |
|---|---|
| Consultas | `describeModel`, `readSource`, `smells` |
| Modelado | `defineConcept`, `defineValueObject`, `addCollaborator` |
| Comportamiento | `defineMessage` |
| Polimorfismo | `defineRole`, `addImplementor` |
| Refactorings | `generalizeCollaborator`, `removeMethod`, `replaceTypeCodeWithState`, `replaceConditionalWithPolymorphism`, `replacePrimitiveWithObject` (campos de texto) |
| Control | `validateSession`, `escalate` |
| Declaradas sin implementar | `moveMethod`, `extractClass`: responden `NOT_AVAILABLE_IN_PHASE` con la forma de lograr el efecto con las operaciones disponibles |
| No están en esta versión | `exposeForBoundary` (pendiente, D-151), `requestApproval` (Fase 10), el comando `check` (Fase 11) |

Detalle en [`wiki/OPERACIONES.md`](wiki/OPERACIONES.md); resumen en [`wiki/mcp2.md`](wiki/mcp2.md).

### Reglas

`error` bloquea la escritura; `human_review` viaja en `signals[]` y no bloquea. Cada regla en `error` tiene en el
corpus un escenario de salida (`SalidaDeCadaReglaEnErrorTest`). Catálogo con subcódigos: plan, §5.6.

| Regla | Severidad | Señal (no bloquea) |
|---|---|---|
| `NAMING` | `error` | — |
| `RESERVED_SELECTOR` | `error` | — |
| `PRIMITIVE_COLLABORATOR` | `error` | — |
| `EMPTY_VALUE_OBJECT` | `error` | — |
| `TYPE_CODE` | `error` | — |
| `BODY_SUBSET` | `error` | — |
| `TYPE_DISPATCH` (`DISCRIMINATOR_CHAIN`, `FUNCTION_MAP`, `FLAG_BRANCH`, `LABEL_COMPARISON`, `IMPLEMENTOR_EQUALITY`) | `error` | entero o carácter contra literales; enum ajeno al dominio |
| `INTERNAL_LOOKUP_AS_COLLABORATION` (`SELECTION_BY_VALUE`, `SELECTION_BY_POSITION`, `MAP_BY_KEY`, `RETURNS_TOKEN`) | `error` | — |
| `FEATURE_ENVY`, `DATA_CLASS` | `error` | — |
| `GOD_CLASS` | `error` | `WITHOUT_FOREIGN_DATA` |
| `ANTI_FRAGMENTATION` (`STATELESS_CONCEPT`) | `error` | `STATELESS_COORDINATOR`, `TRIVIAL_PRIVATE_METHODS` |
| `TYPE_FLAG` (`CONSTANT_ANSWER`, `TYPE_LABEL`) | `human_review` | todo: lo que bloquea es el consumidor (`TYPE_DISPATCH`) |
| `DISGUISED_ACCESSOR` (`WHOLE_STATE_MAPPED`, `ASKED_AND_DECIDED`, `RAW_DERIVATION`, `SETTER_WITH_EFFECT`) | `human_review` | todo |
| `LAW_OF_DEMETER` | `error` | — |
| `DISGUISED_IDENTITY` (`IDENTITY_TOKEN`, `REFERENCE_BY_VALUE`, `RAW_REFERENCE`) | `error` por puntaje | debajo del umbral de rechazo |
| `PRIMITIVE_RECOGNITION` (`FIELD_COMPARED`, `PARAMETER_COMPARED`) | `error` | — |
| `PRECONDITION_FAILED/ACCESSOR` (precondición de las operaciones) | `error` | — |
| `INCOMPLETE_CONCEPT`, `SINGLE_IMPLEMENTOR_ROLE` (al cerrar la sesión) | `error` | — |

Las severidades son las que el usuario decidió en D-141 (aplicadas en D-155). Más las reglas de sistema
(`INVALID_INPUT`, `PRECONDITION_FAILED`, `COMPILE_FAILED`, `UNRESOLVED_TYPE`, `NOT_AVAILABLE_IN_PHASE`,
`PORT_NOT_APPROVED`, `INTERNAL_ERROR`).

### Qué no entra (siguiente versión)

- **Tramos 8c a 8f** de la Fase 8: `DATA_BAG`, `STATIC_UTILITY`, el colaborador funcional, la identidad residual,
  `DEAD_STATE`, el implementador de adorno, `INCOMPLETE_CONCEPT` sin respuestas constantes y los ajustes de clase dios y
  de métricas. Sus evasiones están marcadas **siguiente versión** en [`wiki/EVASIONS.md`](wiki/EVASIONS.md).
- Las evasiones abiertas que dejaron 8a, 8b y el tramo de texto (E-150 a E-152, E-156, E-158 a E-164, E-166 a E-168),
  con su escenario en `leak-abierto` cuando lo tienen.
- Fases 10 y 11: frontera, aprobaciones, guardas y `check`.

### Decisiones pendientes del usuario

| Id | Qué hay que decidir |
|---|---|
| D-143 | Si el texto comparado en una fábrica del propio tipo es parsing de borde (señal) y si `""` es un centinela que no cuenta como caso. Aplicada como provisoria. |
| D-151 | La forma mínima de `exposeForBoundary` (P-27): la clave `boundary.classes`, cómo se exime el getter generado y qué cambia en los tests de protocolo. Mientras tanto, el `required` de `ACCESSOR` termina en `escalate`. |
| D-154 | Cómo actualiza el humano los usos de fuera del dominio (`EXTERNAL_USE`) de `replacePrimitiveWithObject`, y si hace falta una operación de frontera aprobada que escriba esa reescritura. |
| D-140 | La tolerancia del resultado de `replaceTypeCodeWithState` acotada al rol de estado generado (D-146). |

### Verificación de la versión

- `mvn -q clean verify` en verde (2296 tests); `mvn test -Dgroups=leak-abierto` en rojo solo en los 27 escenarios de leaks abiertos del catálogo.
- Corrida simulada de cierre: [`lab/corridas/2026-12-14-R-06-fase-8-simulada/`](lab/corridas/2026-12-14-R-06-fase-8-simulada/INFORME.md).
  La corrida real con Claude Code queda en su checklist.

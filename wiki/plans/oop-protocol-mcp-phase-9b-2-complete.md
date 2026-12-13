## Phase 9b (pasos 8 en adelante) Complete: TYPE_CODE como error y replaceConditionalWithPolymorphism

Con esto termina la Fase 9 (adelantada por el usuario). TYPE_CODE rechaza un código de tipo, salvo que sea un valor de conjunto abierto o un contador cuyas constantes no cubren el rango. La salida es el State manual o `replaceTypeCodeWithState`, que ahora también acepta enums. `replaceConditionalWithPolymorphism` convierte `instanceof`, `switch` por patrón, banderas y etiquetas en mensajes de un rol existente, y falla cerrado ante cualquier caso que no pueda trasladar con el mismo comportamiento. Se agregaron la señal de etiqueta de tipo y el rechazo de la comparación contra un `new`.

**Files created/changed:**
- `operation/refactoring/ReplaceConditionalWithPolymorphism.java`, `ConditionalReplacementRequest.java`, `HistoryLists.java`, `StateReplacementRequest.java`, `StatePlan.java`, `CodeUses.java`, `CodeParameters.java`
- `operation/refactoring/cases/`: `ImplementorCases`, `EnumCases`, `ConstantFolding`, `CodePositions`, `Residue`, `TranslatableShape`, `DeadCodePruning`
- `rules/structure/TypeCode.java` (a `error`), `TypeCodeShape.java`, `TypeLabel.java` (nuevo); `rules/body/BodySubset.java` (`EQUALS_NEW_OBJECT`); `rules/Violation`, `RuleVerdict`, `Profile`
- `workspace/ChangeSet.java` (`toleratingDebt`, D-118), `DomainSnapshot.java`, `OutsideSources.java`; `pipeline/OperationContext.java`; `outcome/Applied.java` (`next`); `operation/OperationCatalog.java`; `protocol/McpServerBootstrap.java`
- `wiki/DECISIONS.md` (D-115 a D-122), `wiki/EVASIONS.md` (E-118 a E-127, L-019), `wiki/OPERACIONES.md`, `wiki/mcp2.md`
- `src/test/resources/diferenciales/` (161 casos), `dominios/medios-con-condicional/`, escenarios L-016 (reescrito), L-019, E-095, E-111, E-113, E-116 a E-121, E-127

**Functions created/changed:**
- `replaceConditionalWithPolymorphism` hacia un rol existente: implementadores `final` o record, conjunto cerrado incluso con anidados, locales y externos; nombres libres e heredados en `OWNER_STATE_IN_BRANCH`; supuesto de no-nulo declarado en `next` (decisión del usuario)
- TYPE_CODE `error`, con `required` según el caso y T12 acotado con cobertura de constantes (decisiones del usuario)
- Forma enum en `replaceTypeCodeWithState`; T7, T12 y T13; historial `List<Estado>` admitido con usos seguros
- Señal `TYPE_FLAG/TYPE_LABEL`; `BODY_SUBSET/EQUALS_NEW_OBJECT`; `STATIC_IMPORT`; poda de `switch` corregida en `DeadCodePruning`

**Tests created/changed:**
- `ReplaceConditionalWithPolymorphismTest`, `TypeLabelTest`, `MedicionDeLaListaBlancaTest`, `CaseSpecializerTest`, `TypeCodeShapeTest`, `TypeCodeTest`, `BodySubsetTest`, `ReplaceTypeCodeWithStateTest`, `CasosDiferencialesTest` (161 casos antes y después), `ContratoConMcp2Test` y otros
- Total: 1757 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor); `-Dgroups=leak-abierto` en rojo en los 36 abiertos

**Review Status:** APPROVED con arrastres, después de dos vueltas: 6 CRITICAL y 2 MAJOR, y después el calificador de tipo y T12. Las tres decisiones del usuario se aplicaron: null, T12 acotado y cobertura de constantes. Quedan para la Fase 8:
- las variantes abiertas de TYPE_CODE: E-119 a E-121 y E-127 (`new` sin cota, `Math.min`, cota en la dirección opuesta);
- el paso 12 (rol nuevo desde `instanceof`) y la lambda de E-112;
- los menores de D-120: el `required` de dos discriminadores, las tautologías generadas, los nombres calificados y el `analyze` doble.

D-118 (tolerancia acotada de deuda `INSTANCEOF`/`TYPE_PATTERN`) quedó verificado como acotado por el revisor y espera la confirmación del usuario.

**Git Commit Message:**
```
feature: Add conditional-to-polymorphism refactoring

- Add replaceConditionalWithPolymorphism toward an existing role
- Turn TYPE_CODE into an error with case-specific guidance
- Accept enums and bounded codes in replaceTypeCodeWithState
- Assume non-null discriminators and declare it in the response
- Add type label signal and reject equality against new objects
- Grow differential tests to 161 before/after cases
```

## Phase 9b (pasos 1 a 7) Complete: replaceTypeCodeWithState

`replaceTypeCodeWithState` funciona de verdad. Convierte un código de tipo ordinal con constantes en un rol más un estado por constante, en todo el dominio y en una sola escritura. Para eso especializa cada método por caso y falla cerrado ante cualquier uso que no sepa trasladar. El caso real de envíos (el `EstadoEnvio` entero de la corrida) se refactoriza con `removeMethod` más una sola llamada y cierra la sesión en `ok`. El dominio resultante responde igual que el original en las 39 secuencias probadas.

**Files created/changed:**
- `operation/refactoring/ReplaceTypeCodeWithState.java` (reescrito), `StatePlan`, `StateReplacementRequest`, `StateNames`, `CodeUses`, `CodeParameters`
- `operation/refactoring/cases/`: `CaseOracle`, `ConstantFolding`, `DeadCodePruning`, `CaseSpecializer`, `CaseMark`, `OrdinalCases`, `Residue`, `TranslatableShape`, `MovedMessage`, `CodePositions`
- `operation/polymorphism/RoleContract.java` (extraído de `RoleBlueprint` e `ImplementorRequest`)
- `rules/structure/TypeCodeShape.java`, `rules/structure/TypeCode.java`
- `workspace/OutsideSources.java`, `DomainSnapshot.java`, `DomainType.java`; `operation/modeling/NewClass.java`, `GeneratedCode.java`; `operation/OperationCatalog.java`; `protocol/McpServerBootstrap.java`
- `wiki/DECISIONS.md` (D-106 a D-114), `wiki/EVASIONS.md` (E-116, E-117), `wiki/OPERACIONES.md`, `wiki/mcp2.md`
- Recursos: `dominios/envios-codigo-de-tipo`, `dominios/tramites-codigo-de-tipo`, `escenarios/recorridos/envios-real-*`, `diferenciales/` (29 casos)

**Functions created/changed:**
- Especialización por caso (plegado de constantes solo `int`/`char` exacto, oráculo, poda) con tres fuentes de comportamiento: métodos del código, pruebas de caso del dueño y envíos con argumento constante
- Lista blanca de posiciones del código (`CASE_COMPARISON` para todo lo demás, también records e igualdad implícita)
- `OWNER_STATE_IN_BRANCH`, `CODE_OF_ANOTHER_INSTANCE`, `UNFOLDABLE_TEST`, `STATE_NAME`, `EXTERNAL_USE` (falla cerrado, con imports estáticos), `NOT_A_TYPE_CODE` con motivo
- El código generado pasa por el perfil, javac y las revisiones de roles (`ROLE_ACCESSOR`, `REFUSED_MESSAGE`)

**Tests created/changed:**
- `ReplaceTypeCodeWithStateTest`, `RecorridoDeEnviosRealTest`, `CasosDiferencialesTest` (29 casos diferenciales antes y después), `TypeCodeShapeTest`, `CaseSpecializerTest`, `ResidueTest`, `TranslatableShapeTest`, `ConstantFoldingTest`, `StateNamesTest`
- `ContratoConMcp2Test`, `UnavailableOperationTest`, `CatalogoDocumentadoTest`
- Total: 1564 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor)

**Review Status:** APPROVED con arrastres, después de una vuelta que cerró 3 CRITICAL (cambio silencioso de comportamiento) y 2 MAJOR. La verificación final con el arnés y 16 casos nuevos dio todo equivalente o rechazado con el workspace intacto. Arrastres:
- límites D-112 y D-114;
- la lista blanca conservadora, que hay que medir antes de pasar TYPE_CODE a `error`;
- el campo `next` en `applied`;
- T12 de punta a punta;
- `estado = estado.avanzarA(X); return;` y el ternario de transición;
- portar los guiones `n_*` del revisor a `diferenciales/`.

**Git Commit Message:**
```
feature: Implement replaceTypeCodeWithState refactoring

- Convert ordinal type codes into a state role and implementors
- Specialize owner methods per case and fail closed on leftovers
- Whitelist type-code uses and reject value-equality dependencies
- Reject external uses, including static imports, outside the domain
- Run generated code through role checks, rules and javac
- Add differential tests comparing behavior before and after
```

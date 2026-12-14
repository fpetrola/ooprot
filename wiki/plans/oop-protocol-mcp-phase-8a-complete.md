## Phase 8a Complete: TYPE_DISPATCH

Nueva regla `TYPE_DISPATCH` que rechaza el despacho por discriminador en el dominio:
- `DISCRIMINATOR_CHAIN`: cadenas `if` o `switch` sobre el mismo discriminador con conjuntos de constantes distintos.
- `FUNCTION_MAP`: mapas de funciones.
- `FLAG_BRANCH`: ramas sobre banderas constantes de un rol (P-25).
- `LABEL_COMPARISON`: comparación de etiquetas.
- `IMPLEMENTOR_EQUALITY`.

TYPE_CODE cierra sus variantes abiertas (E-119 a E-121, E-127). Los enums del JDK, los caracteres y los textos de borde en fábricas quedan como señal. Toda regla en `error` tiene un escenario de salida.

**Files created/changed:** `rules/body/{TypeDispatch,Discriminator,DispatchShape,RoleAnswers}`, `rules/structure/{TypeCodeShape,TypeCode,ConstantAnswer,TypeLabel,TypeFlag}`, `rules/body/BodySubset`, `rules/{Violation,RuleVerdict,Profile,CodeBody}`, `workspace/ChangeSet`, `pipeline/OperationContext`, `operation/refactoring/{ConditionalReplacementRequest,StateReplacementRequest,RemovalRequest}`, `wiki/DECISIONS.md` (D-136 a D-146), `wiki/EVASIONS.md` (E-150 a E-160, L-025 a L-034), plan.

**Tests created/changed:** `TypeDispatchTest`, `CalibracionDeDespachoConElCorpusTest`, `ConstantAnswerTest`, `EscenariosDeSalidaTest`, `RuleVerdictTest` y otros. En total son 2102 tests, 0 fallas (verificado por el conductor). El grupo leak-abierto da 29 en rojo.

**Review Status:** APPROVED después de una vuelta que corrigió los falsos positivos y las evasiones de una línea, verificado contra los guiones del revisor. D-140 quedó confirmado por el revisor como sin puerta trasera y acotado al rol generado (D-146). D-143 es provisoria, pendiente del usuario.

**Git Commit Message:**
```
feature: Add TYPE_DISPATCH rule against type switches

- Reject discriminator chains, function maps and flag branches
- Close remaining TYPE_CODE variants
- Keep JDK enums, characters and border parsing as signals
- Tolerate generated state predicates only for the new role
```

## Phase 5 Complete: Control y stubs (MVP)

Se cerró el MVP. Hay sesión de trabajo reconstruible desde la bitácora, `validateSession` reevalúa las reglas sobre lo tocado y exige que cada concepto tenga mensajes, `escalate` deja consultas para el humano, y los cinco refactorings aparecen declarados como no disponibles, con su alternativa. Además se cerraron las evasiones baratas de getter de la Fase 4 y una regresión de esta fase (lista usada como DTO posicional). La sesión falla cerrado si la bitácora tiene una línea ilegible.

**Files created/changed:**
- `audit/Session.java`, `audit/JournalEntry.java`, `audit/OperationJournal.java`
- `approval/EscalationBox.java`
- `operation/control/ValidateSession.java`, `operation/control/Escalate.java`, `operation/JournaledOperation.java`
- `operation/refactoring/`: `UnavailableOperation` más `MoveMethod`, `ExtractClass`, `ReplaceConditionalWithPolymorphism`, `ReplacePrimitiveWithObject`, `ReplaceTypeCodeWithState`
- `rules/session/IncompleteConcept.java`
- `outcome/Recorded.java`, `Applied`, `Ok`, `Outcome`, `Rejection`; `rules/Violation`
- `metrics/FieldProvenance.java`, `metrics/ValueOrigin.java`, `metrics/Accessor.java`
- `workspace/Workspace`, `DomainSnapshot`, `DomainType`; `pipeline/OperationContext`; `operation/QueryOperation`, `query/DescribeModel`
- `protocol/McpServerBootstrap.java` (`instructions` del servidor, versión 0.5.0-fase5)
- `wiki/DECISIONS.md` (D-076 a D-087), `wiki/EVASIONS.md` (E-086 a E-089 y ampliaciones), `wiki/OPERACIONES.md`, `wiki/mcp2.md` (`signals[]`, `session`)

**Functions created/changed:**
- `validateSession`: INCOMPLETE_CONCEPT y todas las reglas sobre las clases tocadas. Con la sesión desconocida evalúa todo el dominio (`scope: "domain"`)
- `escalate`: archivo atómico en `.oop-protocol/escalations/`; rechaza control, formato y U+2028/2029
- Cinco refactorings `NOT_AVAILABLE_IN_PHASE` con esquema real y validación de entrada
- `session: {open, pending, known}` en `describeModel` y en cada `applied`
- Procedencia de accesores: valor por defecto sobre el mismo campo, alias del propio objeto, lambdas y métodos identidad, índice o clave fija, vistas de colección
- Señales en `audit.jsonl`; `preexisting` como propiedad del hallazgo

**Tests created/changed:**
- `SessionTest`, `IncompleteConceptTest`, `ValidateSessionTest`, `EscalateTest`, `UnavailableOperationTest`
- `CatalogoDocumentadoTest`, `TextosConOperacionesRegistradasTest`, `ServidorDeProduccionPorStdioTest`
- `DefineConceptTest` (modelo anémico de s21 y DTO posicional de s30), `DefineMessageTest`, `AccesoresDisfrazadosTest`, `DefineValueObjectTest`, `OperationJournalTest`, `WritePipelineTest`, `DescribeModelTest`
- Total: 1094 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor)

**Review Status:** APPROVED. Primero con arrastres; la regresión del DTO posicional y la sesión que fallaba abierta se corrigieron antes del commit, y el revisor lo confirmó con el jar. Pasan como arrastre a la Fase 6: unificar el criterio de vistas (falso positivo con `subList(0, 3)` y evasión con `limit`/`skip`).

**Git Commit Message:**
```
feature: Add session control, escalate and refactoring stubs

- Add validateSession with INCOMPLETE_CONCEPT and rule re-evaluation
- Rebuild the session from the audit log and fail closed on bad lines
- Add escalate writing pending escalations for human review
- Declare five refactorings as not available with alternatives
- Close default-value, self-alias, identity and positional getters
- Report session state, signals and preexisting findings in responses
```

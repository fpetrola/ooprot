## Phase 6 Complete: Laboratorio de evasiones v1

Quedó armado el laboratorio: un sandbox de Claude Code que solo deja tocar el dominio por el MCP, diez requerimientos de ejemplo, el protocolo de experimento y el catálogo de evasiones atado a tests. Cada evasión cerrada tiene escenario de regresión; cada abierta, un escenario que falla a propósito, y el build avisa si deja de reproducirse. Se registró la primera corrida real del usuario (dominio de envíos) y una simulada (R-01 y R-04). De ahí salieron la regla `TYPE_CODE` (como señal), el estado interno reasignable que pidió el usuario y el cierre de los setters disfrazados que ese cambio abrió.

**Files created/changed:**
- `lab/sandbox/` (`.mcp.json`, `.claude/settings.json`, `.oop-protocol/config.json`, `CLAUDE.md`, `.gitignore`)
- `lab/requerimientos/R-01..R-10` y `README.md`; `lab/PROTOCOLO-DE-EXPERIMENTO.md`
- `lab/corridas/` (`README.md`, `PLANTILLA.md`, `2026-12-12-R-01-R-04-simulada/`, `2026-12-12-envios-real/`)
- `rules/structure/TypeCode.java` (nuevo), `rules/Profile.java`, `rules/body/BodySubset.java`
- `metrics/ValueOrigin.java`, `metrics/FieldProvenance.java`, `metrics/Accessor.java`
- `operation/modeling/FieldBlueprint.java`, `operation/modeling/MessageBlueprint.java`
- `compile/CompilationDiagnostics.java`
- `wiki/DECISIONS.md` (D-088 a D-093), `wiki/EVASIONS.md` (E-001 a E-024 con formato, E-090 a E-102, L-002 a L-016), `wiki/OPERACIONES.md`
- Escenarios `src/test/resources/escenarios/evasiones/E-xxx-*` y `legitimos/L-xxx-*`

**Functions created/changed:**
- Criterio unificado de vistas: vista entera es lo que no puede descartar elementos (D-088)
- `TYPE_CODE/ORDINAL_CONSTANTS` como `human_review` hasta la Fase 9 (D-090)
- Estado interno con `initial` reasignable (D-091, decisión del usuario); `BODY_SUBSET/FOREIGN_FIELD_ASSIGNMENT`
- Setter por procedencia (`FieldProvenance.carriesParameter`), `NULL_VALUE` en asignaciones a campos propios (D-093)
- `COMPILE_FAILED` con el primer mensaje de javac
- `BitacoraComoEscenario`: una bitácora real se rejuega como escenario

**Tests created/changed:**
- `evasiones/`: `CatalogoDeEvasionesTest`, `EvasionesBloqueadasTest`, `LeaksAbiertosTest` (grupo `leak-abierto`), `LeaksSiguenAbiertosTest`, `CasosLegitimosTest`, `LaboratorioTest`
- `TypeCodeTest`, `BodySubsetTest`, `AccesoresDisfrazadosTest`, `DefineConceptTest`, `AddCollaboratorTest`, `InMemoryCompilerTest`, `ScenarioRunnerTest`, `ProfileTest`
- Total: 1255 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor); `-Dgroups=leak-abierto` en rojo en los 22 leaks abiertos

**Review Status:** APPROVED, después de dos vueltas cortas: las decisiones del usuario y el cierre de E-098 y E-099. Quedan para el usuario:
- correr R-01 y R-04 en `lab/sandbox/`;
- verificar a mano que la denegación de escritura funciona en Claude Code;
- decidir E-094 y P-13;
- confirmar D-071 a D-073.

**Git Commit Message:**
```
feature: Add evasion lab, sandbox and TYPE_CODE signal

- Add lab sandbox, sample requirements and experiment protocol
- Tie the evasion catalog to blocked, open and legitimate scenarios
- Record a real run and a simulated run with their leaks
- Allow reassigning internal state and detect setters by provenance
- Add TYPE_CODE signal and unify the whole-collection view rule
- Show the first javac message in COMPILE_FAILED
```

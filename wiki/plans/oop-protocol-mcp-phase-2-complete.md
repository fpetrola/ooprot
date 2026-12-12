## Phase 2 Complete: Métricas y consultas

El servidor mide el dominio con las métricas de Lanza y Marinescu (TCC, WOC, WMC, ATFD, LAA y FDP), con definiciones exactas en D-036, y responde las tres consultas sobre el código real: `describeModel`, `readSource` y `smells`. Las escrituras informan métricas antes/después. Un fallo del analizador nunca bloquea por la foto de partida, y sobre la resultante se decide con javac (`COMPILE_FAILED` o `ANALYZER_LIMIT`). La revisión dejó registradas 22 evasiones candidatas de las métricas (E-026 a E-047).

**Files created/changed:**
- src/main/java/com/github/fpetrola/ooprot/metrics/* (MetricsCalculator, ClassMetrics, MethodMetrics, DataAccesses, MeasuredClass, CyclomaticComplexity, Accessor, ForeignDataAccess, Ratio, OperationBody, SwitchPatternVariable, UnresolvedSymbolException)
- src/main/java/com/github/fpetrola/ooprot/model/* (ConceptView, MessageSignature, Collaborator, Responsibility, Stereotype, PackageName, ClassSource)
- src/main/java/com/github/fpetrola/ooprot/operation/QueryOperation.java, operation/query/* (DescribeModel, ReadSource, Smells, Smell, SmellDetector, DomainClassArgument)
- src/main/java/com/github/fpetrola/ooprot/durability/* (DirectorySync, ForcedDirectorySync)
- src/main/java/com/github/fpetrola/ooprot/workspace/* (TypeInspector, ConceptReader, WorkspaceInUseException; Workspace con ReadWriteLock y FileLock)
- src/main/java/com/github/fpetrola/ooprot/outcome/RuleId.java
- pipeline (OperationContext, RuleStage), audit, protocol, cli
- src/test/resources/dominios/metricas/*, dominios/contrato/*, escenarios/consultas/*
- wiki/DECISIONS.md (D-034 a D-044), wiki/EVASIONS.md (E-026 a E-047), wiki/OPERACIONES.md, README.md, plan

**Functions created/changed:**
- `MetricsCalculator.measure` → `ClassMetrics.asJsonObject()` / `asDetailedJsonObject()`
- `DomainSnapshot.concepts()`, `sourceOf`, `inspect`, `inspectEach`
- `QueryOperation.answer` (Template Method que valida argumentos)
- `Smells` con `SmellDetector` (listo para conectar el motor de reglas)
- `OperationContext.measureWith` (`before` nunca rechaza; `after` sin resolver se decide en `compile`)
- `Workspace` con `ReadWriteLock`, `FileLock` en `.oop-protocol/serve.lock` y `close()` idempotente

**Tests created/changed:** (284 en total, todos pasan)
- MetricsCalculatorTest, MetricasEnCasosLimiteTest
- DescribeModelTest, ReadSourceTest, SmellsTest, ContratoConMcp2Test
- WritePipelineTest (`before` no medible, `COMPILE_FAILED`, `ANALYZER_LIMIT`)
- WorkspaceTest, MainTest (segundo `serve` real en otra JVM), AtomicWriterTest, OperationJournalTest, DirectorySyncTest
- DependenciasEntrePaquetesTest (14 reglas), ScenarioRunnerTest, EscenariosDeConsultasTest

**Review Status:** APPROVED with minor recommendations (casos de Java válido que todavía fallan cerrado, guarda en `commit()` y resoluciones sueltas del solver; pasados como arrastre a la Fase 3).

**Git Commit Message:**
```
feature: Add design metrics and read-only queries

- Measure TCC, WOC, WMC, ATFD, LAA and FDP over the domain AST
- Answer describeModel, readSource and smells from real sources
- Report before/after metrics on writes; javac decides unresolved cases
- Lock the workspace per process and coordinate reads with writes
- Count record accessors and patterns as data accesses
- Catalog 22 candidate metric evasions in EVASIONS.md
```

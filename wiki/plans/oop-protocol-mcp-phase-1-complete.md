## Phase 1 Complete: Núcleo de escritura

El servidor tiene el pipeline de escritura completo: guarda → parseo de fragmentos → precondiciones → transformación AST en una foto en memoria → reglas (vacía hasta la Fase 3) → javac en memoria → escritura atómica + bitácora `audit.jsonl`. Un rechazo o fallo en cualquier etapa deja `src/` byte a byte igual. El spike confirmó que el symbol solver de JavaParser resuelve tipos sobre ASTs en memoria (22/22, sin plan B). La revisión detectó la primera evasión real (inyección por escapes Unicode, E-025) y quedó bloqueada.

**Files created/changed:**
- src/main/java/com/github/fpetrola/ooprot/workspace/* (Workspace, DomainSnapshot, DomainType, ChangeSet, FileChange, AtomicWriter, SnapshotCompiler, NoLinksPath)
- src/main/java/com/github/fpetrola/ooprot/parser/* (SnippetParser, ParsedBody, ParsedType, SnapshotTypeSolver, UnicodeEscapes)
- src/main/java/com/github/fpetrola/ooprot/model/* (ClassName, Selector, TypeName, JavaIdentifier)
- src/main/java/com/github/fpetrola/ooprot/pipeline/* (WritePipeline, OperationContext, Stage + 7 etapas, PipelinedOperation)
- src/main/java/com/github/fpetrola/ooprot/compile/* (InMemoryCompiler, CompilationDiagnostics)
- src/main/java/com/github/fpetrola/ooprot/audit/* (OperationJournal, JournalEntry)
- src/main/java/com/github/fpetrola/ooprot/config/ProtectedConfig.java
- src/main/java/com/github/fpetrola/ooprot/outcome/* (Applied, Rejected, Rejection, RejectedException, Timings, ServerFault, OperationId)
- src/main/java/com/github/fpetrola/ooprot/operation/{WriteOperation, Precondition}.java
- src/main/java/com/github/fpetrola/ooprot/protocol/BoundedLineReader.java
- cli, protocol, operation y outcome existentes (Workspace hasta execute, chequeo de JDK, INTERNAL_ERROR)
- src/test/resources/dominios/tuslibros/*, src/test/resources/escenarios/nucleo/*
- wiki/DECISIONS.md (D-020 a D-033), wiki/EVASIONS.md (E-025, L-001), wiki/OPERACIONES.md, README.md, plan (§5.1 y arrastres)

**Functions created/changed:**
- `WritePipeline` con lock justo; `PipelinedOperation.execute`
- `DomainSnapshot.sendersOf`, `constructionSitesOf` (fallan cerrado con `UNRESOLVED_TYPE`), `apply`, `compileWith`
- `SnapshotTypeSolver.connect` (vacía la caché estática de JavaParser para evitar la fuga de memoria)
- `SnippetParser.body/type/selector/className` (rechaza escapes Unicode, anotaciones, `void`/`var` y anidamiento excesivo)
- `AtomicWriter.write` (rollback ante cualquier `Throwable`, conserva respaldos si falla un `undo`)
- `Workspace.at` (valida config y enlaces simbólicos, barre restos de escrituras interrumpidas)
- `ServerFault.journaled/loggedOnly` (sin mensajes crudos ni rutas del host)

**Tests created/changed:** (165 en total, todos pasan)
- WritePipelineTest, PipelinedOperationTest, AtomicWriterTest, WorkspaceTest, DomainSnapshotTest, ChangeSetTest
- SnippetParserTest, SnapshotTypeSolverTest (spike: genéricos, lambdas, `var`, fuga de memoria)
- InMemoryCompilerTest, OperationJournalTest, ProtectedConfigTest, ValueObjectsDelModeloTest
- AppliedTest, RejectedTest, ServerFaultTest, TimingsTest, OperationIdTest, JsonRpcInputFilterTest
- DependenciasEntrePaquetesTest (10 reglas de arquitectura)
- EscenariosDelNucleoTest (escenarios crear-clase-y-rechazos e inyeccion-por-escapes-unicode)

**Review Status:** APPROVED with minor recommendations (lock entre procesos, coordinación consultas/commit y demás arrastres anotados en la Fase 2).

**Git Commit Message:**
```
feature: Add atomic write pipeline with in-memory javac

- Run writes through guard, parse, precondition, AST, rules, compile, commit
- Write all files or none, with rollback and kept backups on failure
- Resolve types over in-memory ASTs with JavaParser symbol solver
- Reject unicode escapes in snippets to block AST/javac divergence
- Log every operation to an fsynced JSONL audit journal
- Validate config and symlinks at startup; check JDK presence

## Phase 4 Complete: Modelado y comportamiento

El servidor ya modela dominios: `defineConcept`, `defineValueObject`, `defineMessage` y `addCollaborator` pasan por el pipeline completo y se publican en el catálogo de producción. Se agregaron las reglas FEATURE_ENVY, DATA_CLASS, GOD_CLASS y ANTI_FRAGMENTATION, y la detección de accesores pasó de una lista de formas a una de procedencia. Un trozo de TusLibros se modela desde cero con el jar real y las evasiones típicas (Service, getter disfrazado, envidia partida, id en wrapper, cadena de Deméter) se rechazan.

**Files created/changed:**
- `operation/modeling/`: `DefineConcept`, `DefineValueObject`, `AddCollaborator`, `ConceptBlueprint`, `ValueObjectBlueprint`, `MessageBlueprint`, `FieldBlueprint`, `NewClass`, `ConstructorCallSites`, `CollaboratorRequest`, `GeneratedCode`, `InvalidArgument`
- `operation/behavior/`: `DefineMessage`, `MessageRequest`; `operation/WritePublisher`
- `rules/design/`: `FeatureEnvy`, `DataClass`, `GodClass`, `AntiFragmentation`, `TrivialPrivateMethods`, `StatelessConcept`
- `rules/`: `Suggestion`, `body/DirectCollaborator`, `Violation`, `RuleVerdict`, `body/MessageSend`, `body/LawOfDemeter`, `body/BodySubset`, `naming/Naming`
- `metrics/`: `FieldProvenance`, `ValueOrigin`, `OwnCallClosure`, `DataUse`, `EnvyStrategy`, `Envy`, `EffectiveInterface`, `DataClassStrategy`, `GodClassStrategy`, `TrivialWrapper`, `StreamElement`, `Accessor`, `ClassMetrics`, etc.
- `parser/`: `ParsedExpression`, `ParsedResponsibility`, `BooleanShape`, `SnippetParser`
- `workspace/`: `MissingImports`, `OutsideSources`, `DomainSnapshot`, `DomainType`, `Workspace`
- `outcome/`: `Severity` (movido desde `rules`), `Applied` (`signals[]`), `Rejection`
- `config/RuleSettings` (umbrales nuevos), `pipeline/OperationContext`, `pipeline/WritePipeline`, `cli/ServeCommand`
- `wiki/DECISIONS.md` (D-056 a D-075), `wiki/EVASIONS.md` (E-071 a E-085), `wiki/OPERACIONES.md`, `wiki/mcp2.md` (ejemplo `Catalogo`)
- Recursos de test: dominios `contrato-modelado`, `contrato-envidia`, `contrato-colaborador`, `composed-method`, `tuslibros-modelado`; escenarios de reglas, de operaciones y el recorrido `tuslibros-recorrido`

**Functions created/changed:**
- Las cuatro operaciones de escritura y sus rechazos propios (`CLASS_EXISTS`, `ACCESSOR`, `MUTABLE_VO_FIELD`, `MISSING_CONSTRUCTOR_ARGS`, `CONSTRUCTION_OUTSIDE_DOMAIN`, `UNSUPPORTED_CONSTRUCTION`, `NULL_VALUE`, `MESSAGE_EXISTS`)
- `Accessor.returned` por procedencia (`FieldProvenance`), aplicado a `ACCESSOR`, WOC, la interfaz de DATA_CLASS y ATFD
- `addCollaborator`: reescritura de cada `new` (con delegación `this(...)`) y búsqueda en todo `src/`
- Señales no bloqueantes en `signals[]`; `preexisting` más `escalate` en `required` (D-074)
- `STATELESS_COORDINATOR`, `GOD_CLASS/WITHOUT_FOREIGN_DATA` y `TRIVIAL_PRIVATE_METHODS` como `human_review`

**Tests created/changed:**
- `DefineConceptTest`, `DefineValueObjectTest`, `DefineMessageTest` (incluye las 48 formas de getter), `AddCollaboratorTest`
- `FeatureEnvyTest`, `DataClassTest`, `GodClassTest`, `AntiFragmentationTest`, `AccesoresDisfrazadosTest` (71 casos)
- `CalibracionConElCorpusTest` (las cuatro reglas sobre más de 20 dominios legítimos, sin hallazgos bloqueantes)
- `EscenariosDeOperacionesTest`, `RuleVerdictTest`; extendidos `ContratoConMcp2Test`, `LawOfDemeterTest`, `BodySubsetTest`, `NamingTest` y otros
- Total: 945 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor)

**Review Status:** APPROVED with minor recommendations, en la segunda revisión. Las evasiones baratas que quedan (E-082 a E-084) y los detalles menores (elemento de colección tomado por getter, señales en la bitácora, `signals[]` en mcp2.md, `preexisting`) pasan como arrastre a la Fase 5. Quedan pendientes de confirmación del usuario las decisiones provisorias D-071 (TRIVIAL_PRIVATE_METHODS como revisión humana), D-072 (parte de revisión humana de STATELESS) y D-073 (GOD_CLASS sin ATFD como revisión humana).

**Git Commit Message:**
```
feature: Add modeling operations and design rules

- Add defineConcept, defineValueObject, defineMessage, addCollaborator
- Add FEATURE_ENVY, DATA_CLASS, GOD_CLASS, ANTI_FRAGMENTATION rules
- Detect accessors by field provenance instead of fixed shapes
- Rewrite constructor call sites and reject sites outside the domain
- Return non-blocking human_review findings in signals[]
- Record decisions D-056 to D-075 and evasions E-071 to E-085
```

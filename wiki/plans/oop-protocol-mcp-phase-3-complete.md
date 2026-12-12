## Phase 3 Complete: Motor de reglas y reglas base

El servidor tiene un motor de reglas (`ClassRule`, `BodyRule`, `ModelRule`) conectado a la etapa `rules` de cada escritura y a `smells`. Incluye seis reglas base: NAMING, RESERVED_SELECTOR, PRIMITIVE_COLLABORATOR, EMPTY_VALUE_OBJECT, LAW_OF_DEMETER (con procedencia por flujo) y BODY_SUBSET. Las tres rondas de revisión corrigieron falsos positivos sobre Java idiomático y bloquearon la mayoría de las evasiones E-050 a E-068. El fixture `tuslibros` quedó limpio. Las decisiones de léxico de NAMING son provisorias (P-16 a P-18).

**Files created/changed:**
- src/main/java/com/github/fpetrola/ooprot/rules/* (Rule, ClassRule, BodyRule, ModelRule, RuleSet, RuleVerdict, RuleDescription, Violation, Profile, InspectedType, CodeBody, TypeList, ...)
- rules/naming/* (Naming, UniqueSimpleNames, ReservedSelector, Lexicon, DeclaredResponsibility)
- rules/structure/* (PrimitiveCollaborator, EmptyValueObject, TrivialOperation)
- rules/body/* (LawOfDemeter, MessageSend, ReceiverKind, ReceiverTypes, Call, BodySubset, ForbiddenApi, NullResult)
- metrics/* (ClassCode, CodeTotals, MemberName, TightClassCohesion, WeightOfClass, PatternVariable, StaticType, Invocation, AmbiguousName; DataAccesses como visitor)
- workspace/* (ModelInspector, LocalTypeDeclarations, JavaText; contrato y dependientes en DomainSnapshot/DomainType)
- parser/DeclaredStereotype.java, parser/LocalTypeReading.java, config/RuleSettings.java, operation/query/RuleSetDetector.java
- src/test/resources/escenarios/reglas/*, dominios/tuslibros (limpio, con Isbn), dominios/tuslibros-con-deuda
- wiki/DECISIONS.md (D-045, D-047 a D-055), wiki/EVASIONS.md (E-048 a E-070), wiki/OPERACIONES.md, plan (arrastres a la Fase 4, P-12 a P-18)

**Functions created/changed:**
- `Profile.DOMAIN.rulesWith(RuleSettings)`, `RuleSet`, `RuleVerdict` (D-042: veredicto diferido a javac; `introducedSince` para dependientes)
- `DomainSnapshot.inspectAffected` / `inspectContractDependents` (reevaluación cuando cambia un contrato)
- `MessageSend` (procedencia por flujo: locales, campos, contenedores, estáticas, mapeos, referencias ligadas)
- `BodySubset` (tipo declarante de toda llamada y referencia; supertipos; `SECONDARY_TYPE`)
- `DeclaredResponsibility` (oraciones, conectores con verbo, abreviaturas, responsabilidades genéricas)
- `Lexicon` (léxico normalizado NFKC, `MIXED_SCRIPT`, `suffixOnlyWords`, `approvedNames`)

**Tests created/changed:** (653 en total, todos pasan)
- RuleSetTest, ProfileTest, NamingTest, UniqueSimpleNamesTest, ReservedSelectorTest
- PrimitiveCollaboratorTest, EmptyValueObjectTest, LawOfDemeterTest, BodySubsetTest
- RuleSetDetectorTest, DeclaredStereotypeTest, EscenariosDeReglasTest (rechaza/acepta por regla)
- WritePipelineTest, DomainSnapshotTest, MetricasEnCasosLimiteTest, DependenciasEntrePaquetesTest

**Review Status:** APPROVED with minor recommendations (falso positivo "y la <sustantivo>", E-070 y demás arrastres anotados en la Fase 4; léxico NAMING pendiente del usuario).

**Git Commit Message:**
```
feature: Add rule engine with six base OOP rules

- Run class, body and model rules on writes and in smells
- Add NAMING, RESERVED_SELECTOR and PRIMITIVE_COLLABORATOR
- Add EMPTY_VALUE_OBJECT, LAW_OF_DEMETER and BODY_SUBSET
- Track receiver provenance to block laundered stranger calls
- Re-evaluate dependents when a class contract changes
- Clean tuslibros fixture and catalog evasions E-048 to E-070
```

## Phase 7 Complete: Leaks de identidad

Se rechazan los ids encubiertos y las búsquedas internas por identidad, que eran la motivación original del proyecto. Una ficha de identidad se detecta por uso y no por nombre (`Legajo`, `Credencial` o `Ticket` caen igual), y el caso guía `ClienteId(long)` con un operador de relleno se rechaza cuando su dueño existe. Las búsquedas por id se reconocen siguiendo el valor y el elemento encontrado por locales, campos, streams, delegaciones e implementadores de un rol. Un filtro de identidad solo se acepta si pregunta existencia o cuenta. Lo legítimo sigue pasando: `Isbn`, `Telefono` en dos conceptos, `Direccion.ciudad`, filtros por comportamiento y búsquedas por un objeto del dominio.

**Files created/changed:**
- `rules/identity/`: `DisguisedIdentity`, `InternalLookupAsCollaboration`, `OpaqueToken`, `IdentityLexicon`, `LookupPattern`, `IdentityScore`, `DomainTypes`
- `config/RuleSettings.java` (`rules.identity`: léxico, pesos, `reviewAt`, `rejectAt`), `rules/Profile.java`, `rules/structure/TrivialOperation.java`, `EmptyValueObject.java`, `PrimitiveCollaborator.java`, `metrics/Accessor.java`, `parser/SnapshotTypeSolver.java`
- `wiki/DECISIONS.md` (D-123 a D-135), `wiki/EVASIONS.md` (E-128 a E-149, L-020 a L-024)
- `lab/corridas/2026-12-13-R-04-fase-7-simulada/`
- Escenarios: evasiones E-001, E-003, E-048, E-129 a E-149 y otros; legítimos L-020 a L-024

**Functions created/changed:**
- `DISGUISED_IDENTITY` (ficha opaca, `IDENTITY_TOKEN` con dueño correlacionado, `REFERENCE_BY_VALUE`, `RAW_REFERENCE`) como regla de modelo
- `INTERNAL_LOOKUP_AS_COLLABORATION` con flujo por locales: mapas por id (recursivos), filtros, recorridos, índices, delegación y roles; terminales invertidos (solo existencia o conteo)
- `Object` y `Comparable` como valores de identidad; `required` propio para la selección sobre estado propio

**Tests created/changed:**
- `OpaqueTokenTest`, `InternalLookupAsCollaborationTest`, `DisguisedIdentityTest`, `IdentityLexiconTest`, `CalibracionDeIdentidadConElCorpusTest`
- `ProtectedConfigTest`, `EmptyValueObjectTest`, `AccesoresDisfrazadosTest`, `ProfileTest`, `ScenarioRunnerTest`
- Total: 1967 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor); `-Dgroups=leak-abierto` en rojo en los 34 abiertos

**Review Status:** APPROVED con arrastres, después de una vuelta que cerró 2 CRITICAL (caso guía y flujo por locales) y 5 MAJOR (falsos positivos y listas cerradas). Quedan para la Fase 8:
- E-142 (búsqueda recursiva);
- E-143 (difusión con autoselección);
- E-145, E-147 y E-148 (id en un campo neutro, también con ficha opaca después de D-131);
- E-149 (índice calculado o que avanza);
- E-128 y la parte abierta de E-003, E-019 y E-129.

Decisiones pendientes del usuario: E-094 (avanzar y devolver el estado) y la regla principal con clave primitiva (F2). La corrida real de R-04 con Claude Code queda como checklist del usuario.

**Git Commit Message:**
```
feature: Reject disguised identities and lookups by id

- Detect identity tokens by use, including renamed wrappers
- Reject lookups by id across locals, streams, loops and roles
- Accept identity filters only for existence or counting
- Keep shared value objects and text attributes legitimate
- Add simulated R-04 run and identity calibration tests
```

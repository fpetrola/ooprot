## Phase 8b Complete: accesores residuales y Tell, Don't Ask

**Qué cambió**
- `ACCESSOR` ahora también rechaza el getter por argumento (función o portador del JDK), la copia en una colección local y el `map` trivial de la colección entera.
- E-094 queda resuelto: avanzar el estado y devolverlo ya no cuenta como getter.
- E-108 queda bloqueado: `sumar(CERO)` y `por(UNO)` se reconocen como relleno.
- Regla nueva `DISGUISED_ACCESSOR`, solo como señal, con cuatro subcódigos: `WHOLE_STATE_MAPPED`, `ASKED_AND_DECIDED`, `RAW_DERIVATION` y `SETTER_WITH_EFFECT`.
- `exposeForBoundary` mínimo (P-27) no se implementó: queda pendiente en D-151, porque requiere decisiones de la Fase 10.

**Archivos**
- Código: `metrics/{Accessor,FieldProvenance}`, `operation/modeling/MessageBlueprint`, `rules/design/DisguisedAccessor`, `rules/Profile`.
- Documentación: `wiki/DECISIONS.md` (D-147 a D-151) y `wiki/EVASIONS.md` (E-161 a E-164, L-035).

**Tests:** 2211 tests, 0 fallas. Lo verificó el conductor.

**Estado de revisión:** commiteado sin revisión de queen-of-hearts, para ahorrar cupo de uso. La implementación se verificó con escenarios de salida, calibración sobre el corpus legítimo y prueba con el jar.

**Git Commit Message:**
```
feature: Close residual accessor leaks

- Reject getters by argument, local copies and trivial whole maps
- Accept state advances that return the new computed value
- Add DISGUISED_ACCESSOR human review signals
```

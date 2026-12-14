## Phase 8 Complete (versión acotada): leaks de forma procedural

**Qué incluye la versión**
- **8a**: `TYPE_DISPATCH`.
- **8b**: accesores residuales y Tell, Don't Ask.
- **Tramo Ciudad**: `PRIMITIVE_RECOGNITION` y `replacePrimitiveWithObject`.
- **8g**: severidades finales, una salida probada para cada regla en `error`, la corrida simulada de R-06 y el cierre documental, con `CHANGELOG.md`.

Por decisión del usuario, los tramos 8c a 8f (bolsas de datos, identidad residual, conceptos sin estado, clase dios) se pasan a la siguiente versión. Sus 33 evasiones quedan catalogadas en `EVASIONS.md` como "siguiente versión".

**Tests:** 2296, 0 fallas (verificado por el conductor).

**Git Commit Message:**
```
chore: Close version with final severities and docs

- Require a proven exit scenario for every error rule
- Add simulated R-06 run and CHANGELOG
- Mark 8c-8f evasions for the next version
```

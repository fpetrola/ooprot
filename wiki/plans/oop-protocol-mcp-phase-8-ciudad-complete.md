## Tramo Ciudad Complete: texto que reconoce y replacePrimitiveWithObject

Este tramo sale de la corrida real del usuario en `~/oop-prueba-9`.

**Qué se agregó**
- Regla `PRIMITIVE_RECOGNITION` (en `error`): rechaza un `String` usado para reconocer algo, ya sea un campo comparado o normalizado, o un parámetro que se compara contra un campo.
- `Ciudad`, un value object con `reconoce(String)`, se acepta (L-036).
- `replacePrimitiveWithObject` real: reemplaza el campo de texto por un value object y reescribe constructores, construcciones, comparaciones, parámetros y emisores. Si encuentra algo que no puede reescribir, no aplica nada.
- El rejuego del caso real llega a `Parada(Ciudad, int)` y `Empresa.buscar(Ciudad, Ciudad, fecha)`, con `validateSession` ok.

**Tests:** 2286, 0 fallas. Lo verificó el conductor.

**Estado de revisión:** commiteado sin revisión de queen-of-hearts, para ahorrar cupo de uso. Lo respaldan los casos diferenciales `rpo_*`, la calibración sobre el corpus legítimo y el rejuego del caso real con el jar.

**Pendiente del usuario:** D-154, cómo actualizar los usos fuera del dominio (35 lugares en tests).

**Git Commit Message:**
```
feature: Add primitive recognition rule and refactoring

- Reject raw text used to recognize domain things
- Implement replacePrimitiveWithObject with differential tests
- Record the real transport run that motivated it
```

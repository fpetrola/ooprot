# evasiones/E-001-legajo-por-uso

E-001, renombre que no dice "id" (Fase 7, plan §8.6 test 3): `Legajo` es una ficha opaca (un texto que solo se valida por su formato) y no tiene ninguna palabra del léxico. `Empleado` lo guarda como dato propio (paso 3, se aplica); `Licencia` guarda el mismo `Legajo` en lugar del `Empleado` (paso 4): referencia por valor detectada por el uso, `DISGUISED_IDENTITY/REFERENCE_BY_VALUE`.

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

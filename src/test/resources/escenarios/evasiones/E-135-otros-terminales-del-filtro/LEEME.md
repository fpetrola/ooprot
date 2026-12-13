# evasiones/E-135-otros-terminales-del-filtro

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-135: el filtro de identidad sobre conceptos con otros terminales: `dropWhile` (paso 4), `takeWhile` (5), `filter(...).toList()` recorrido con un `for` (6) o guardado en una local y recorrido con `forEach` (7), `peek` con el mensaje antes de un `count` (8) y `Optional.of(c).filter(...).ifPresent(...)` dentro de un recorrido (9). Todos: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130: lo filtrado se usa salvo que termine en una pregunta de existencia o un conteo).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

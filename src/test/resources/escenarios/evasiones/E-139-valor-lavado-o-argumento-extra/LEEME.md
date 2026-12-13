# evasiones/E-139-valor-lavado-o-argumento-extra

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-139: el valor recibido lavado por un método propio (`c.tiene(mismo(legajo))`, paso 4) y el mensaje del elemento con un argumento de más que no es un literal (`c.tieneHoy(legajo, LocalDate.MAX)`, paso 6). Los dos: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

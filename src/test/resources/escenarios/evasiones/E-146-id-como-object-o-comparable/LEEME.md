# evasiones/E-146-id-como-object-o-comparable

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-146: el id viaja con el tipo borrado, como `Object` (paso 5) o como `Comparable<Legajo>` (paso 6), hasta un mensaje del elemento que lo compara con su campo. Los dos: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-133: `Object` y `Comparable` cuentan como valores de identidad).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

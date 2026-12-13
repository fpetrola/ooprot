# evasiones/E-141-while-ternario-e-igual-a-false

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-141: la búsqueda con un `while` que avanza hasta encontrarlo (`while (!c.tiene(legajo)) { c = resto.next(); } c.comprar(libro);`, paso 4), con un ternario que decide por identidad dentro del recorrido (5) y con la guarda `== false` y `continue` (6, la variante de E-130). Todos: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

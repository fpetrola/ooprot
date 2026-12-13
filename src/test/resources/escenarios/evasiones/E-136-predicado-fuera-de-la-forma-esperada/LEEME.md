# evasiones/E-136-predicado-fuera-de-la-forma-esperada

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-136: el predicado de identidad escrito de otra forma: la referencia a un método del valor (`filter(carnet::esDe)`, paso 5), el valor que le pregunta al elemento (`carnet.esDe(c)`, 6), una lambda de bloque con una local (7) y `Boolean.valueOf(...)` (8). Todos: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

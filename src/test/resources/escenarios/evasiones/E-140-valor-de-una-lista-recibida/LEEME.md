# evasiones/E-140-valor-de-una-lista-recibida

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-140: el valor sale de recorrer una lista recibida (`for (Legajo l : legajos) for (Cliente c : clientes) if (c.tiene(l)) ...`). Paso 4: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130: la variable de un `for` sobre un parámetro es un valor).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

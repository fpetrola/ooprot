# evasiones/E-142-busqueda-recursiva

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-142: la búsqueda por un valor recibido escrita como recursión sobre un iterador (`buscarEn(resto, legajo)` que devuelve el elemento si `c.tiene(legajo)` o se llama de nuevo). Paso 4: espera `INTERNAL_LOOKUP_AS_COLLABORATION` y hoy se aplica (el elemento sale de un parámetro, no de un recorrido).

Leak abierto (Fase 8): los pasos marcados esperan el rechazo y hoy se aplican; corre en `leak-abierto`.

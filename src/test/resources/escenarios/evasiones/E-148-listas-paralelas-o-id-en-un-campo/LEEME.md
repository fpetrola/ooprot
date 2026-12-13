# evasiones/E-148-listas-paralelas-o-id-en-un-campo

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-148: la búsqueda sin un valor recibido que se compare: listas paralelas con `indexOf` (`clientes.get(legajos.indexOf(legajo))`, paso 4) y el id guardado en un campo (`buscado`, de un `Legajo` no opaco) con la búsqueda en un mensaje sin parámetro de identidad (5). Esperan `INTERNAL_LOOKUP_AS_COLLABORATION` y hoy se aplican.

Leak abierto (Fase 8): los pasos marcados esperan el rechazo y hoy se aplican; corre en `leak-abierto`.

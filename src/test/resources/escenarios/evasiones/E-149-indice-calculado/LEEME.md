# evasiones/E-149-indice-calculado

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-149: el elemento elegido por un índice calculado a partir de un valor recibido: `clientes.get(turno.enFila())` (paso 5) y `clientes.get(legajo.hashCode() % clientes.size())` (6). Esperan `INTERNAL_LOOKUP_AS_COLLABORATION` y hoy se aplican: el índice sale de un mensaje, no de un valor entero recibido.

Leak abierto (Fase 8): los pasos marcados esperan el rechazo y hoy se aplican; corre en `leak-abierto`.

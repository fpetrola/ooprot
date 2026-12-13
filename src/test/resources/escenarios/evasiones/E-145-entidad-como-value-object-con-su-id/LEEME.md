# evasiones/E-145-entidad-como-value-object-con-su-id

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-145: la entidad declarada como value object que lleva su id (`Cuenta(Legajo legajo, Monto saldo)`), guardada en un `Map<Legajo, Cuenta>` (paso 6) o en una `List<Cuenta>` reemplazada con `replaceAll(c -> c.esDe(legajo) ? c.depositar(monto) : c)` (paso 7). Esperan `INTERNAL_LOOKUP_AS_COLLABORATION` y hoy se aplican: el valor del mapa y el elemento de la lista son value objects, no conceptos.

Leak abierto (Fase 8): los pasos marcados esperan el rechazo y hoy se aplican; corre en `leak-abierto`.

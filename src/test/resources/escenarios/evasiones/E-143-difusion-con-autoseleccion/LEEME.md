# evasiones/E-143-difusion-con-autoseleccion

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-143: en lugar de buscar, se le manda el id a todos y cada elemento decide si es él (`clientes.forEach(c -> c.comprarSiEs(legajo, libro))` con `comprarSiEs` que compara su campo con el id). Paso 5: espera `INTERNAL_LOOKUP_AS_COLLABORATION` y hoy se aplica.

Leak abierto (Fase 8): los pasos marcados esperan el rechazo y hoy se aplican; corre en `leak-abierto`.

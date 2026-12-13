# evasiones/E-100-setter-con-efecto

E-100 (revisión de la Fase 6, guion `rev/s60.py`): el setter con un efecto real (`estado = e; pasos.add(e);`) o una guarda real (`if (pasos.contains(e)) throw ...; estado = e;`). Puede ser comportamiento (registrar, validar) o un setter con adorno: distinguirlo es heurístico (Fase 8).

Leak abierto: espera `PRECONDITION_FAILED` (`ACCESSOR`) y hoy se aplica; corre en `leak-abierto`.

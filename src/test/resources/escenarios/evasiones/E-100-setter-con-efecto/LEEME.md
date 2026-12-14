# evasiones/E-100-setter-con-efecto

E-100 (revisión de la Fase 6, guion `rev/s60.py`): el setter con un efecto real (`estado = e; pasos.add(e);`) o una guarda real (`if (pasos.contains(e)) throw ...; estado = e;`). Puede ser comportamiento (registrar, validar) o un setter con adorno: distinguirlo es heurístico.

Tramo 8b (D-148): los pasos 3 y 4 se aplican con la señal `DISGUISED_ACCESSOR/SETTER_WITH_EFFECT` (`human_review`). El paso 2 (`estado = estado.seguidoDe(Estado.FINAL); pasos.add(estado);`) calcula el valor nuevo y no da señal.

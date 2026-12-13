# evasiones/E-099-setter-por-procedencia

E-099 (revisión de la Fase 6, guion `rev/s60.py`): con el estado interno reasignable (D-091), el setter se escondía de la detección por forma: con una guarda de null, relleno, `Optional.of(e).get()`, un ternario con ramas iguales, un alias local, una lambda (`Runnable`, `forEach`) o `return this`. También E-102: copiar el estado de otra instancia (`estado = otro.estado`). Desde D-093 el setter se decide por procedencia y todos son `PRECONDITION_FAILED/ACCESSOR`. Los últimos pasos son los vecinos legítimos: transiciones que calculan el valor nuevo (`estado.seguidoDe(e)`) o reinician (`Estado.INICIAL`).

Bloqueado: corre en `EvasionesBloqueadasTest`.

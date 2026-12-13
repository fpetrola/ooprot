# evasiones/E-120-codigo-de-tipo-con-compare-ordenado

E-120 (revisión de los pasos 8 en adelante de la Fase 9b): el código de tipo de E-095 comparado con `Integer.compare(...) < 0 || ... > 0` (o con `Long.compare(...) != 0`). T13 solo reconoce `Integer.compare(a, b) == 0` o `!= 0`. Espera el rechazo con `TYPE_CODE`; hoy se aplica (Fase 8).

Leak abierto: corre en `leak-abierto`.

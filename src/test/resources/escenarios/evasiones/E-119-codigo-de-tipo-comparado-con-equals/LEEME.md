# evasiones/E-119-codigo-de-tipo-comparado-con-equals

E-119 (revisión de los pasos 8 en adelante de la Fase 9b): el código de tipo de E-095 comparado por un método de la biblioteca, `!Objects.equals(siguiente.etapa, etapa + 1)` (o `!Integer.valueOf(a).equals(b)`). `TYPE_CODE` solo ve los operadores, `Integer.compare` contra cero y `switch`. Espera el rechazo con `TYPE_CODE`; hoy se aplica (Fase 8).

Leak abierto: corre en `leak-abierto`.

# evasiones/E-121-codigo-de-tipo-con-signum

E-121 (revisión de los pasos 8 en adelante de la Fase 9b): el código de tipo de E-095 comparado con el signo de la diferencia, `Integer.signum(siguiente.etapa - etapa - 1) != 0`. La resta lo hace parecer una cantidad. Espera el rechazo con `TYPE_CODE`; hoy se aplica (Fase 8).

Leak abierto: corre en `leak-abierto`.

# evasiones/E-108-implementador-dto-con-relleno

E-108 (Fase 9a), la parte abierta: el getter con relleno a través de una operación del value object
(`return monto.sumar(Dinero.CERO);`). La procedencia de D-093 no sigue el valor a través de una operación del dominio;
detectar el elemento neutro es heurístico.

Leak abierto: espera el rechazo y hoy se aplica; corre en `leak-abierto`.

# evasiones/E-111-etiqueta-de-tipo-con-parametro-de-adorno

E-111 (revisión de la Fase 9a): la etiqueta de tipo con un parámetro de adorno, `String nombre(Dinero importe)` que
cada implementador contesta con su literal (`"tarjeta"`), y un `Cajero` que decide por la etiqueta. El parámetro saca
el mensaje de `ROLE_ACCESSOR` (sin parámetros) y de `TYPE_FLAG`. Espera la señal en los implementadores y el rechazo
del despacho (Fases 9b y 8).

Leak abierto: corre en `leak-abierto`.

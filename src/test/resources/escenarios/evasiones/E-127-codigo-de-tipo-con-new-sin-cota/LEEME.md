# evasiones/E-127-codigo-de-tipo-con-new-sin-cota

E-127 (revisión de las correcciones de la Fase 9b): el `EstadoEnvio` de E-095 sin la invariante de tope (`etapa <= 3`)
y con un `despues()` de adorno que hace `new EstadoEnvio(etapa + 1)`. Sin una cota reconocida, T12 trata el `new` como
el de una escala abierta (D-121, D-122) y `TYPE_CODE` no lo marca. Variantes de la misma entrada: la cota con
`Math.min(etapa, 3) == etapa` y la cota en la dirección opuesta (`etapa <= 3` con `new EstadoEnvio(etapa - 1)`).
Espera el rechazo con `TYPE_CODE`; hoy se aplica (Fase 8).

Leak abierto: corre en `leak-abierto`.

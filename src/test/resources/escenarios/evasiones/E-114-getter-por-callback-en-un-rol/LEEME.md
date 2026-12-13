# evasiones/E-114-getter-por-callback-en-un-rol

E-114 (revisión de la Fase 9a): el getter por callback en un rol, `aceptar(Consumer<Object> f)` con
`f.accept(reserva)`: el implementador le entrega su estado a una función. Es la forma de rol de E-075
(`DISGUISED_ACCESSOR`, Fase 8).

Leak abierto: corre en `leak-abierto`.

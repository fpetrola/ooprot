# evasiones/E-106-getter-en-un-rol

E-106 (Fase 9a), la parte bloqueada: un rol con un getter. `String nombre()` y `BigDecimal precio()` (sin parámetros,
devuelven un dato suelto) son `PRECONDITION_FAILED/ROLE_ACCESSOR` en `defineRole`; `getNombre()` es
`RESERVED_SELECTOR`. Es la forma directa de E-034 (llamar a los accesores a través de un rol).

Bloqueada: corre en `EvasionesBloqueadasTest`.

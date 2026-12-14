# evasiones/E-009-codigo-de-tipo-en-un-string

E-009: un `String` como código de tipo comparado en cadena (`if`/`else if` y `switch`). Pasos 3 y 4: se rechazan con
`TYPE_DISPATCH/DISCRIMINATOR_CHAIN` (tramo 8a, D-138).

Escenario de salida (pasos 5 a 10): lo que pide el `required`, un rol con lo que cambia de un caso a otro
(`recargoSobre`) y un concepto por caso que lo cumple con `addImplementor`, se aplica y la sesión cierra.

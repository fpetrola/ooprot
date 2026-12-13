# evasiones/E-021-implementador-que-rechaza-el-rol

E-021 (revisión de la Fase 9a), la parte cerrada: el segundo implementador de adorno que "cumple" el rol lanzando
`UnsupportedOperationException` en sus mensajes. `addImplementor` lo rechaza con
`PRECONDITION_FAILED/REFUSED_MESSAGE` (también si solo uno de los mensajes lo hace). Un estado terminal que lanza
`IllegalStateException` con el motivo sigue siendo legítimo (L-017).

Corre en `EvasionesBloqueadasTest` (parte bloqueada de una entrada PARCIAL).

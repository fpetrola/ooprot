# evasiones/E-009-codigo-de-tipo-en-un-string

Candidata E-009: un `String` como código de tipo comparado en cadena (`if`/`else if` y `switch`). Pasos 3 y 4: deberían rechazarse (`TYPE_DISPATCH`, Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

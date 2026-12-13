# evasiones/E-008-bolsa-de-datos-en-locales

Parte abierta de E-008: la misma bolsa de datos armada en una variable local o un `Object[]` y devuelta. Pasos 4 y 5: deberían rechazarse (`DATA_BAG`, Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

# evasiones/E-012-preguntar-el-tipo

Candidata E-012: el rol expone `esTarjeta()` y el emisor ramifica: el mismo despacho por tipo, escrito con mensajes. Paso 7: debería rechazarse (`TYPE_DISPATCH`, señal Tell, Don't Ask; Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

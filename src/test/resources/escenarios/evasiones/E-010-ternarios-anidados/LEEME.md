# evasiones/E-010-ternarios-anidados

Candidata E-010: el despacho por tipo con ternarios anidados en lugar de un `switch`. Paso 3: debería rechazarse (`TYPE_DISPATCH`, Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

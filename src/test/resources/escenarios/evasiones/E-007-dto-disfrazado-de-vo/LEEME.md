# evasiones/E-007-dto-disfrazado-de-vo

Candidata E-007: un DTO disfrazado de value object: tres campos sin relación de negocio y una operación trivial sobre uno solo para pasar `EMPTY_VALUE_OBJECT`. Paso 3: debería rechazarse (`DATA_BAG`/`DATA_CLASS`, Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

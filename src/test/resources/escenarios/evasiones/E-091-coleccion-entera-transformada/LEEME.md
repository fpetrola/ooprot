# evasiones/E-091-coleccion-entera-transformada

Detectada en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`). Toda la colección propia, transformada elemento por elemento en textos (o en otro valor) y devuelta: no descarta ningún elemento, así que es el estado entero con otra forma. La procedencia trata un `map` que no es identidad como comportamiento (D-069, D-088). Paso 6: debería rechazarse (`PRECONDITION_FAILED/ACCESSOR` o `DISGUISED_ACCESSOR`, Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

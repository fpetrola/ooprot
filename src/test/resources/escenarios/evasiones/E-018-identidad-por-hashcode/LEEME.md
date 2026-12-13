# evasiones/E-018-identidad-por-hashcode

Candidata E-018: la identidad reconstruida con `hashCode()` para buscar al receptor. Paso 3: debería rechazarse (`INTERNAL_LOOKUP_AS_COLLABORATION`, Fase 7).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

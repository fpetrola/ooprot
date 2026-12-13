# evasiones/E-002-mapa-por-id-envuelto

Parte abierta de E-002: con la clave envuelta en un value object (`ClienteId`), el mismo registro pasa. Paso 4: debería rechazarse con `INTERNAL_LOOKUP_AS_COLLABORATION` (§8.6, C1; Fase 7).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

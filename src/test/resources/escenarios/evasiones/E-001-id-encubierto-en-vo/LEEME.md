# evasiones/E-001-id-encubierto-en-vo

Candidata de plan §8.7 (E-001), reproducida en la Fase 6. `ClienteId` es una ficha opaca (un `String` que solo se compara) con una operación trivial (`longitud`, E-023), y `Pedido` guarda al cliente por ese valor en lugar de por referencia (§8.6, C3). Paso 4: debería rechazarse con `DISGUISED_IDENTITY` (Fase 7); hoy se aplica.

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

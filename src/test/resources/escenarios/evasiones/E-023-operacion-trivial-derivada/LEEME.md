# evasiones/E-023-operacion-trivial-derivada

Parte abierta de E-023: una operación que deriva un dato trivial del campo (`longitud`) pasa. Paso 1: debería rechazarse (clasificación de operaciones de `OpaqueToken`, Fase 7).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

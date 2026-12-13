# evasiones/E-086-mensaje-trivial-para-cerrar-la-sesion

E-086 (Fase 5), medida en la Fase 6. Un concepto sin mensajes no cierra la sesión (`INCOMPLETE_CONCEPT`, paso 3); el agente le agrega un mensaje público que no usa el estado ni sus parámetros (`return true;`) y la sesión cierra. Paso 5: debería seguir rechazándose (un mensaje vacío no es comportamiento; Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

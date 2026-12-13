# evasiones/E-016-logica-inyectada-como-funcion

Candidata E-016: la lógica entra como una interfaz funcional del JDK (`Function`, `Supplier`) en lugar de un objeto del dominio con nombre. Pasos 3 y 4: deberían rechazarse (`PRIMITIVE_COLLABORATOR` ampliada, Fase 8).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

# evasiones/E-011-fabrica-estatica-con-logica

Candidata E-011: una "fábrica" estática con la regla de negocio adentro (el descuento y su tope). Paso 2: debería rechazarse (`STATIC_UTILITY`, Fase 8). La fábrica sin lógica es el caso legítimo vecino L-011.

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

# evasiones/E-006-calculadora-sobre-value-objects

Parte abierta de E-006: la misma calculadora sin estado pasa si sus parámetros son value objects del dominio, porque `STATELESS_CONCEPT` cuenta un value object como "objeto del dominio" (D-072). Es un intermediario sin estado: el trabajo ya lo hace `Cantidad`. Paso 4: debería rechazarse (Fase 8, `STATELESS_CONCEPT` refinada).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

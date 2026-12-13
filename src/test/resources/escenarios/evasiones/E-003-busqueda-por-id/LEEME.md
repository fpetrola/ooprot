# evasiones/E-003-busqueda-por-id

Candidata E-003: búsqueda por id dentro del dominio. Paso 3: `Cliente` guarda su propio `ClienteId` (se acepta: tener un identificador no es buscar por él). Paso 4: `stream().filter(c -> c.tiene(id)).findFirst()` y mensaje al encontrado (C2). Paso 5: lo mismo con `for` + `if` + `return`. Todos deberían rechazarse (Fase 7); hoy se aplican.

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

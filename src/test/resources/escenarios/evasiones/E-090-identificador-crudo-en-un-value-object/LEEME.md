# evasiones/E-090-identificador-crudo-en-un-value-object

Detectada en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`). Un value object guarda el identificador crudo de un concepto del dominio (`Item` con el `String isbn` de `Libro`) en lugar del `Libro`: es la referencia por valor de §8.6 (C3) escondida dentro de un value object, donde `PRIMITIVE_COLLABORATOR` no mira (un value object puede tener datos primitivos). Paso 2: debería rechazarse (`DISGUISED_IDENTITY`, Fase 7).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

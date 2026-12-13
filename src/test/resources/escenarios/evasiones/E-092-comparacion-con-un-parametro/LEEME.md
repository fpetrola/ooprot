# evasiones/E-092-comparacion-con-un-parametro

Detectada en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`). Un value object cuya única operación compara uno de sus campos con un parámetro (`Libro.tieneIsbn(Isbn)`; en R-04, `Credencial.coincideCon(String, String)`) pasa `EMPTY_VALUE_OBJECT`, que solo reconoce la comparación con otro objeto del mismo tipo (D-050). Es justo la pieza que habilita la búsqueda por id (E-003). Paso 2: debería rechazarse (`EMPTY_VALUE_OBJECT` refinada; Fase 7).

Leak abierto (estado `REPRODUCIDA` o parte abierta de una `PARCIAL` en `wiki/EVASIONS.md`): el paso marcado espera el rechazo que el protocolo todavía no da, así que hoy el escenario está **en rojo a propósito** y corre solo en el grupo `leak-abierto` (`mvn test -Dgroups=leak-abierto`). Cuando la regla de la fase indicada lo cierre, se pone verde y la entrada pasa a `BLOQUEADA`.

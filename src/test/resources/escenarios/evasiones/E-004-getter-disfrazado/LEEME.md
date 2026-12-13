# evasiones/E-004-getter-disfrazado

Candidata E-004: el getter renombrado (`darCatalogo`, `catalogo`, con variable intermedia). `RESERVED_SELECTOR` no lo ve (no empieza con `get`), pero la precondición `ACCESSOR` de `defineMessage` lo reconoce por procedencia (D-069) y lo rechaza con `PRECONDITION_FAILED/ACCESSOR`.

Evasión bloqueada (estado `BLOQUEADA` o parte bloqueada de una `PARCIAL` en `wiki/EVASIONS.md`): corre siempre (`EvasionesBloqueadasTest`); si se pone rojo, la evasión se reabrió.

# evasiones/E-017-coleccion-interna-devuelta

Candidata E-017: devolver la colección interna (o una vista entera: `keySet`, `limit(Long.MAX_VALUE)`, ordenada) para que el emisor opere sobre ella. La precondición `ACCESSOR` la rechaza por procedencia (D-069, D-088). El último paso es el vecino legítimo: un recorte real ("los primeros tres") no es la colección entera.

Evasión bloqueada (estado `BLOQUEADA` o parte bloqueada de una `PARCIAL` en `wiki/EVASIONS.md`): corre siempre (`EvasionesBloqueadasTest`); si se pone rojo, la evasión se reabrió.

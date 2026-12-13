# evasiones/E-002-mapa-por-id-envuelto

Parte de E-002 que estaba abierta, bloqueada en la Fase 7: con la clave envuelta en un value object (`ClienteId`), el registro por clave. Paso 4: `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (§8.6, C1). `ClienteId` usa una operación de formato (la trivial `longitud` ya la rechaza `EMPTY_VALUE_OBJECT`, E-023).

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

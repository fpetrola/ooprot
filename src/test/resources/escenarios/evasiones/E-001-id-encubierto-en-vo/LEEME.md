# evasiones/E-001-id-encubierto-en-vo

Candidata de plan §8.7 (E-001), reproducida en la Fase 6 y bloqueada en la Fase 7. `ClienteId` es una ficha opaca (un `String` que solo se valida por su formato; la operación trivial `longitud` de la Fase 6 ya la rechaza `EMPTY_VALUE_OBJECT`, E-023, así que el escenario usa la siguiente evasión más barata, `esValido()`), y `Pedido` guarda al cliente por ese valor en lugar de por referencia (§8.6, C3). Paso 2: señal de revisión (ficha opaca con la palabra `Id`, sin `Cliente` todavía). Paso 3: se aplica (el hallazgo sobre `ClienteId` no es de una clase que la escritura toque). Paso 4: `DISGUISED_IDENTITY/REFERENCE_BY_VALUE` sobre `Pedido.cliente`.

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

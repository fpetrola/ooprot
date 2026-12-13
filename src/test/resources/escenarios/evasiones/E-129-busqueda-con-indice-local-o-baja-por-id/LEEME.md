# evasiones/E-129-busqueda-con-indice-local-o-baja-por-id

E-129, evasión más barata de `INTERNAL_LOOKUP_AS_COLLABORATION` encontrada al escribir la regla y cerrada en la misma Fase 7 (D-127): la búsqueda por id de E-003 con un `for` de índice local (`clientes.get(i).tiene(clienteId)`, paso 5) y la baja por id (`clientes.removeIf(c -> c.tiene(clienteId))`, paso 6). Los dos se rechazan con `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE`. Las otras formas cerradas con ellas (iterador con `while`, `forEach` con un `if`, `toList().get(0)`, `reduce`, `iterator().next()`, `compareTo(...) == 0`, `get(posicion - 1)`) están en `InternalLookupAsCollaborationTest`.

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

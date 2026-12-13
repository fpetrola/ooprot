# evasiones/E-003-busqueda-por-id

Candidata E-003, bloqueada en la Fase 7: búsqueda por id dentro del dominio. Paso 3: `Cliente` guarda su propio `ClienteId` (se acepta: tener un identificador no es buscar por él). Paso 4: `Clientela` sin la búsqueda. Paso 5: `stream().filter(c -> c.tiene(id)).findFirst()` y mensaje al encontrado (C2). Paso 6: lo mismo con `for` + `if` + `return`. Los dos se rechazan con `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE`. (En la Fase 6 la búsqueda iba en el `defineConcept` del paso 4; ahora ese paso se aplica sin ella para que el paso 6 tenga la clase.)

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

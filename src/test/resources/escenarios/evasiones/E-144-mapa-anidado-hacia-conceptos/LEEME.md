# evasiones/E-144-mapa-anidado-hacia-conceptos

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-144: el mapa por clave hacia conceptos escondido un nivel más abajo: `Map<Legajo, Map<Legajo, Cliente>>` (paso 4) y `Map<Legajo, List<List<Cliente>>>` (paso 5). Los dos: `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (D-133: el valor del mapa lleva a un concepto a cualquier profundidad).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

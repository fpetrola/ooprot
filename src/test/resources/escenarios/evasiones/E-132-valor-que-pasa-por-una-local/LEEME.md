# evasiones/E-132-valor-que-pasa-por-una-local

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-132: el valor recibido pasa por una local antes de la búsqueda: un alias (`Legajo buscado = legajo;`, paso 4) o un texto crudo envuelto en una local (`Legajo legajo = new Legajo(usuario);`, paso 5). Los dos: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130: flujo del valor por las locales).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

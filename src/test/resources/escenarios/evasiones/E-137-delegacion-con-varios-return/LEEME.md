# evasiones/E-137-delegacion-con-varios-return

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-137: el mensaje del elemento que compara su campo con lo que recibe no es un único `return` (`if (legajo.equals(otro)) { return true; } return false;`). Paso 5: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-130: se miran todos los `return` y las condiciones del cuerpo).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

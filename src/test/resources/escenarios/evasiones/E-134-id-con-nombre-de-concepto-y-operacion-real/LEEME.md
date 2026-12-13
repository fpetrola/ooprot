# evasiones/E-134-id-con-nombre-de-concepto-y-operacion-real

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-134, el caso guía de la revisión (`e5.py`): `ClienteId(long numero)` con `esValido() { return numero > 0; }` cuando `Cliente` ya está en el dominio. El umbral es una operación real, así que no es una ficha opaca (sin A), pero el nombre es el de `Cliente` con un afijo (B2) y no guarda más que el id. Paso 3: `DISGUISED_IDENTITY/IDENTITY_TOKEN` (D-129).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

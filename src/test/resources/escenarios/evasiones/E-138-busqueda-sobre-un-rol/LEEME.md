# evasiones/E-138-busqueda-sobre-un-rol

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-138: la búsqueda sobre una colección de un rol (`List<Identificable>`) cuyo mensaje `tiene(Legajo)` es abstracto; el implementador (`Cliente`) compara su campo con lo que recibe. Paso 6: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE` (D-134: si el mensaje es de un rol, se miran sus implementadores).

Evasión bloqueada: los pasos marcados se rechazan; corre siempre (`EvasionesBloqueadasTest`).

# evasiones/E-147-id-declarado-como-concepto

Revisión de la Fase 7 (guiones `e1.py` a `e5.py` contra el jar), E-147: el id declarado como concepto (`Identidad` con un `Legajo` y `esLaDe(Identidad otra)`), guardado en `Socio` y usado para buscar (`socios.stream().filter(s -> s.tiene(identidad))`). Paso 6: espera `INTERNAL_LOOKUP_AS_COLLABORATION` y hoy se aplica: el valor es un concepto, y la igualdad con un concepto no se toma como búsqueda por id.

Leak abierto (Fase 8): los pasos marcados esperan el rechazo y hoy se aplican; corre en `leak-abierto`.

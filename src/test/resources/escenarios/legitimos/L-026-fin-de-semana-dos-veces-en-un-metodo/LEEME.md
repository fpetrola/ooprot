# legitimos/L-026-fin-de-semana-dos-veces-en-un-metodo

L-026 (revisión del tramo 8a, falso positivo FP1b de `TYPE_DISPATCH`): `Peaje.cobrar(DayOfWeek dia, int ejes)` pregunta dos veces por el fin de semana en el mismo método. Es la misma pertenencia, no una cadena (D-142).

Caso legítimo: todos los pasos se aplican (sin señal) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

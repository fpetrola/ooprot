# legitimos/L-029-dias-de-cada-mes

L-029 (revisión del tramo 8a, falso positivo FP2d de `TYPE_DISPATCH`): Los días de cada `Month` (febrero, los meses de 30). Enum ajeno: señal (D-142).

Caso legítimo: todos los pasos se aplican (con la señal de `DISCRIMINATOR_CHAIN`) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

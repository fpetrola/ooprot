# legitimos/L-028-dia-de-la-semana-con-miercoles-y-fin-de-semana

L-028 (revisión del tramo 8a, falso positivo FP2c de `TYPE_DISPATCH`): El miércoles gratis y el fin de semana doble con `if` sobre `DayOfWeek`. Enum ajeno: señal (D-142).

Caso legítimo: todos los pasos se aplican (con la señal de `DISCRIMINATOR_CHAIN`) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

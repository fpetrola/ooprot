# legitimos/L-027-switch-de-dia-de-la-semana-con-tres-tarifas

L-027 (revisión del tramo 8a, falso positivo FP2b de `TYPE_DISPATCH`): `switch (dia)` sobre `DayOfWeek` con tres tarifas. Es un enum ajeno al dominio, que el protocolo no puede convertir en un rol: señal `human_review` (D-142).

Caso legítimo: todos los pasos se aplican (con la señal de `DISCRIMINATOR_CHAIN`) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

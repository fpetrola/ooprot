# legitimos/L-030-moneda-desde-su-simbolo

L-030 (revisión del tramo 8a, falso positivo FP4 de `TYPE_DISPATCH`): `Moneda.desde(String)` compara el texto con `"$"` y `"U$S"` en una fábrica estática que construye el propio tipo. Es parsing de borde: señal, no `error` (D-143, provisoria, pendiente del usuario).

Caso legítimo: todos los pasos se aplican (con la señal de `DISCRIMINATOR_CHAIN`) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

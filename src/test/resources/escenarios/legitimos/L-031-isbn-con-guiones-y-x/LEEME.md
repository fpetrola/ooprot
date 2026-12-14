# legitimos/L-031-isbn-con-guiones-y-x

L-031 (revisión del tramo 8a, falso positivo FP5 de `TYPE_DISPATCH`): `Isbn.verificador()` compara cada carácter con `'-'` y `'X'`. Comparar un carácter contra literales casi siempre es parsing: señal, como el entero (D-142).

Caso legítimo: todos los pasos se aplican (con la señal de `DISCRIMINATOR_CHAIN`) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

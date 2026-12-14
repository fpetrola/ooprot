# legitimos/L-032-signo-de-un-importe-en-texto

L-032 (revisión del tramo 8a, falso positivo FP5b de `TYPE_DISPATCH`): `Importe.signo()` compara el primer carácter con `'-'` y `'+'`. Carácter: señal (D-142).

Caso legítimo: todos los pasos se aplican (con la señal de `DISCRIMINATOR_CHAIN`) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

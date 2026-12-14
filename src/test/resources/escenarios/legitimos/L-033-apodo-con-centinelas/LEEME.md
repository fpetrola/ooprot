# legitimos/L-033-apodo-con-centinelas

L-033 (revisión del tramo 8a, falso positivo FP8 de `TYPE_DISPATCH`): `Apodo.mostrarCon` compara el texto con `""` y con `"-"`. El texto vacío es un centinela, no un caso, así que queda una sola constante (D-143, provisoria).

Caso legítimo: todos los pasos se aplican (sin señal) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

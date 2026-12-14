# legitimos/L-034-saldo-comparado-con-sus-constantes

L-034 (revisión del tramo 8a, falso positivo FP9 de `TYPE_DISPATCH`): `Saldo.sumar` compara con sus constantes `CERO` y `TOPE`. `Saldo` se construye fuera de sus constantes: no es un tipo cerrado, y sus constantes no son casos (D-142).

Caso legítimo: todos los pasos se aplican (sin señal) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

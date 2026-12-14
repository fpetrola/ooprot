# legitimos/L-025-fin-de-semana-repetido-en-dos-metodos

L-025 (revisión del tramo 8a, falso positivo FP1 de `TYPE_DISPATCH`): `Tarifa` con un `DayOfWeek` como campo y `dia == SATURDAY || dia == SUNDAY` en `cobrar` y en `reservar`. Es la misma pertenencia repetida, no una cadena: solo cuentan las decisiones con conjuntos de constantes distintos (D-142).

Caso legítimo: todos los pasos se aplican (sin señal) y la sesión cierra (`CasosLegitimosTest`). El estado final está en `esperado/` y lo recorre `CalibracionDeDespachoConElCorpusTest`.

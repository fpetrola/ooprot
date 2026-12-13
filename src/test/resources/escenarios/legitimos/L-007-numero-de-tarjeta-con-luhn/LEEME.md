# legitimos/L-007-numero-de-tarjeta-con-luhn

L-007 (plan §8.6): `NumeroDeTarjeta` tiene nombre "de id" (§8.6 B1) pero comportamiento propio (validación de Luhn, `enmascarado()`): no es una ficha opaca. Vecino de E-001.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre). No se puede romper al endurecer una regla (plan §8.5, paso 5).

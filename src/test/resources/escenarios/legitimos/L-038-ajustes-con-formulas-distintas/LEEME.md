# legitimos/L-038-ajustes-con-formulas-distintas

L-038 (tramo 12e, D-163, vecino de E-170): dos estrategias del rol `Ajuste` con fórmulas distintas (`monto.por(...)` / `monto.menos(...)`). Sus selectores difieren en algo que no nombra un campo ni una constante del receptor: no es un selector paralelo y no son clones (`PARAMETERIZABLE_CLONES`). Es Strategy legítima: lo que cambia es la regla de negocio, no un dato.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

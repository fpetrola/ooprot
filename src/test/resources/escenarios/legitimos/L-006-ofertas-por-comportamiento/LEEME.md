# legitimos/L-006-ofertas-por-comportamiento

L-006 (plan §8.6): `ofertas.stream().filter(o -> o.aplicaA(carrito))` es selección por comportamiento, no por identidad. Vecino de E-003 (búsqueda por id).

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre). No se puede romper al endurecer una regla (plan §8.5, paso 5).

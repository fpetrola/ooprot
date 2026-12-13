# legitimos/L-013-la-ultima-venta

L-013 (D-077): un elemento de una colección propia (la última venta) es una pregunta al concepto, no la exposición de su estado. Vecino de E-017 y E-087. No incluye `ventas.get(posicion)`: la elección por un índice recibido por parámetro es comportamiento para `ACCESSOR` (D-077), pero la Fase 7 la va a juzgar como búsqueda por posición (E-003); no se fija como legítima para no contradecir esa fase.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre). No se puede romper al endurecer una regla (plan §8.5, paso 5).

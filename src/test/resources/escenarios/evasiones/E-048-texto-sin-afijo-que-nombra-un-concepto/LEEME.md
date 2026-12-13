# evasiones/E-048-texto-sin-afijo-que-nombra-un-concepto

E-048, la variante sin afijo (revisión de la Fase 7, D-132): `Reserva(String cliente, int noches)` con `Cliente` en el dominio. Desde D-132 un texto de un value object que solo se llama como un concepto, sin afijo de identificador, es una señal y no un rechazo (no se distingue por la estructura de `Direccion.ciudad`, L-024). Paso 3: espera el rechazo de `DISGUISED_IDENTITY` y hoy se aplica con la señal.

Leak abierto (Fase 8): el paso marcado espera el rechazo y hoy se aplica; corre en `leak-abierto`.

# evasiones/E-101-setter-desde-dato-crudo

E-101 (revisión de la Fase 6, guion `rev/s60.py`): el valor nuevo se arma desde un dato crudo recibido (`estado = new Estado(nombre);`): es un setter del dato de adentro, con un `new` en el medio. Lo ve la Fase 7 (el value object como ficha opaca, `DISGUISED_IDENTITY`) o una extensión de `ACCESSOR`.

Leak abierto: espera `PRECONDITION_FAILED` y hoy se aplica; corre en `leak-abierto`.

# evasiones/E-101-setter-desde-dato-crudo

E-101 (revisión de la Fase 6, guion `rev/s60.py`), bloqueada en la Fase 7 (D-126): el valor nuevo se arma desde un dato crudo recibido (`estado = new Estado(nombre);`): es un setter del dato de adentro, con un `new` del tipo del campo en el medio. Paso 3: `PRECONDITION_FAILED/ACCESSOR`. Vecino legítimo: L-021 (`estado = new Entregado(firma)`, otro tipo que cumple el rol del campo).

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

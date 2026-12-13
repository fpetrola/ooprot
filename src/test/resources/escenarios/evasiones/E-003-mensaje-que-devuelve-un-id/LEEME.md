# evasiones/E-003-mensaje-que-devuelve-un-id

E-003, forma C5 de plan §8.6 (R-04 de la corrida simulada de la Fase 6: `CarritoId abrirCarrito(long numero)`): el mensaje que crea el carrito lo guarda y devuelve su posición en lugar del objeto. Paso 3: `INTERNAL_LOOKUP_AS_COLLABORATION/RETURNS_TOKEN`.

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

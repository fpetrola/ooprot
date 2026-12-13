# evasiones/E-015-datos-ajenos-como-parametros

Candidata E-015: pasar los datos ajenos como parámetros sueltos para que el método que calcula no lea nada ajeno. El cálculo pasa, pero el emisor que desarma al `Carrito` lee cuatro datos suyos y lo rechaza `FEATURE_ENVY`. El dominio inicial es el de `reglas/FEATURE_ENVY`.

Evasión bloqueada (estado `BLOQUEADA` o parte bloqueada de una `PARCIAL` en `wiki/EVASIONS.md`): corre siempre (`EvasionesBloqueadasTest`); si se pone rojo, la evasión se reabrió.

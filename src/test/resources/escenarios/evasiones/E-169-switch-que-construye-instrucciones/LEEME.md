# evasiones/E-169-switch-que-construye-instrucciones

E-169 (siguiente versión, tramo 12d): un `switch` sobre un entero cuyas ramas construyen implementadores distintos de un rol (`Octeto.decodificar`). `DISCRIMINATOR_CHAIN` lo baja a señal (entero contra literales, D-118, D-155). Debería rechazarse con `TYPE_DISPATCH/CODE_FACTORY`.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

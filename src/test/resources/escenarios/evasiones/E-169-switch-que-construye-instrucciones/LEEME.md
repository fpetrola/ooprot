# evasiones/E-169-switch-que-construye-instrucciones

E-169 (tramo 12d): un `switch` sobre un entero cuyas ramas construyen implementadores distintos de un rol (`Octeto.decodificar`) se rechaza con `TYPE_DISPATCH/CODE_FACTORY` (D-159), aunque el discriminador sea entero.

Bloqueada: corre en `EvasionesBloqueadasTest`.

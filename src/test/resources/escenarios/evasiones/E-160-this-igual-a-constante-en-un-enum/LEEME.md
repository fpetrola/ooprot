# evasiones/E-160-this-igual-a-constante-en-un-enum

E-160 (revisión del tramo 8a): un enum del dominio `Categoria` con `this == PREMIUM` en un mensaje y `this == COMUN` en otro. El discriminador `this` no es un campo, así que cada mensaje es su propia clave. El paso 2 debería rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

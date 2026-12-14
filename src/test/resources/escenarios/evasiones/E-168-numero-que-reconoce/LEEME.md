# evasiones/E-168-numero-que-reconoce

E-168 (D-152): un número que reconoce algo del dominio (el código postal de la ciudad comparado con `==`). `PRIMITIVE_RECOGNITION` solo mira texto; un entero se parece demasiado a una magnitud (`kilometro == otro.kilometro`) para rechazarlo por la forma. Debería rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

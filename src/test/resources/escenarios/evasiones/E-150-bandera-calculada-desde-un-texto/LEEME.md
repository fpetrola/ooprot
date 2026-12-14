# evasiones/E-150-bandera-calculada-desde-un-texto

E-150 (tramo 8a; antes, el escenario de E-012): un value object `Pago(String tipo)` con una bandera calculada con una
sola comparación (`esTarjeta() { return tipo.equals("TARJETA"); }`) y un emisor que ramifica (`if (pago.esTarjeta())`).
No es un rol ni una cadena: `TYPE_DISPATCH` exige dos comparaciones del mismo discriminador (una sola es una regla de
negocio) y `FLAG_BRANCH` mira banderas que los implementadores de un rol contestan con una constante. Paso 7: debería
rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

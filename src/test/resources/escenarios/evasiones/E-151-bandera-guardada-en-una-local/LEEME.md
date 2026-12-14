# evasiones/E-151-bandera-guardada-en-una-local

E-151 (diseño del tramo 8a; reapareció en la corrida simulada de R-06 del tramo 8g): la bandera de tipo guardada en una
local antes de ramificar (`boolean tarjeta = medio.esTarjeta(); if (tarjeta) ...`, y con un ternario). `TYPE_DISPATCH`
no sigue el valor por la local, así que `FLAG_BRANCH` no lo ve. Los pasos 7 y 8 deberían rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito). Queda para la siguiente versión.

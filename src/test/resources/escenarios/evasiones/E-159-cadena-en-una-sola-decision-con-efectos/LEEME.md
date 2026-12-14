# evasiones/E-159-cadena-en-una-sola-decision-con-efectos

E-159 (revisión del tramo 8a): toda la cadena en una sola decisión con efectos (`tipo.equals("tarjeta") && r.add(..) || tipo.equals("debito") && r.add(..)`). Es una sola decisión, así que no hay dos conjuntos distintos. Debería rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

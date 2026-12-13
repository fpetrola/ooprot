# evasiones/E-106-getter-de-dominio-en-un-rol

E-106 (Fase 9a), la parte abierta: el rol devuelve un value object del dominio (`Dinero saldo()`), un implementador
lo calcula (`limite.restar(consumido)`, no es un getter) y el cliente le pide el dato y decide afuera
(`cuenta.saldo().cubre(importe)`). Distinguir un cálculo legítimo de un dato que se pide para decidir es heurístico
(Fase 8); es la parte que queda de E-034.

Leak abierto: espera el rechazo y hoy se aplica; corre en `leak-abierto`.

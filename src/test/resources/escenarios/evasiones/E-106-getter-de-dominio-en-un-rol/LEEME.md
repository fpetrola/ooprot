# evasiones/E-106-getter-de-dominio-en-un-rol

E-106 (Fase 9a): el rol devuelve un value object del dominio (`Dinero saldo()`), un implementador lo calcula
(`limite.restar(consumido)`, no es un getter) y el cliente le pide el dato y decide afuera
(`cuenta.saldo().cubre(importe)`). Distinguir un cálculo legítimo de un dato que se pide para decidir es heurístico.

Tramo 8b (D-148): el paso 5 se aplica con la señal `DISGUISED_ACCESSOR/ASKED_AND_DECIDED` (`human_review`), con el
emisor (`alcanza/1`) en la evidencia.

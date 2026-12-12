# FEATURE_ENVY/rechaza-envidia-y-envidia-partida

Escenario de la Fase 4 (no sale de una corrida del laboratorio). Sobre un `Carrito` con la deuda de exponer
cuatro importes:

1. `Cajero.total(Carrito)` suma los cuatro importes del carrito y ningún dato propio → `FEATURE_ENVY`;
2. un privado `parcial(Carrito)` que suma dos importes (ATFD 2, por debajo del umbral) → se aplica;
3. `total(Carrito)` que usa `parcial` y suma los otros dos: la envidia partida en dos métodos (E-040) →
   `FEATURE_ENVY` (ATFD sigue las llamadas propias).

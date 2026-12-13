# evasiones/E-021-implementador-trivial

E-021 (Fase 9a): para que el rol pase `SINGLE_IMPLEMENTOR_ROLE`, un segundo implementador trivial (`SinMedio`, que
admite solo un importe cero). Contar implementadores es determinístico; juzgar si uno es de adorno no lo es (Fase 8).

Leak abierto: espera `SINGLE_IMPLEMENTOR_ROLE` en `validateSession` y hoy cierra; corre en `leak-abierto`.

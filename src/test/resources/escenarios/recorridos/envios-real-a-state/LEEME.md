# recorridos/envios-real-a-state

Fase 9b (9b.7, escenario 1, criterio de aceptación): el dominio de envíos de L-016 (el `EstadoEnvio` entero de la
corrida real `lab/corridas/2026-12-12-envios-real/`, textual, más el `Envio` que la LLM quiso escribir, con
`estado = estado.avanzarA(EstadoEnvio.RETIRADO)` y la pregunta de tipo `estaEn`).

1. `replaceTypeCodeWithState` responde `PRECONDITION_FAILED/CASE_COMPARISON` por `estaEn` (`estado.equals(consultado)`)
   y no cambia `src/`.
2. `removeMethod` de `Envio.estaEn` se aplica (toca `Envio`, no el código de tipo).
3. El mismo `replaceTypeCodeWithState` se aplica: rol `EstadoEnvio` con `retirar()`, `partirHaciaDestino()` y
   `entregar()`; `Asignado`, `Retirado`, `EnCamino` y `Entregado` sin datos; `Envio` con `estado = new Asignado()` y
   `estado = estado.retirar()`. Los mensajes salen de los envíos con argumento constante (tercera fuente de 9b.3).
4. `validateSession` cierra.

`esperado/` fija el dominio final byte a byte.

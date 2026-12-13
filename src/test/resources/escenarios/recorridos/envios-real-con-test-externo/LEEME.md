# recorridos/envios-real-con-test-externo

Fase 9b (9b.7, escenario 3): el escenario 1 con `PlataformaDeEnviosTest` (el test que se escribió fuera del protocolo en
la corrida real) en `src/test` (`fuera/`). `replaceTypeCodeWithState` junta `CASE_COMPARISON` (por `estaEn`) y
`EXTERNAL_USE` con archivo y línea (el test nombra `EstadoEnvio.ASIGNADO` y las otras constantes); `removeMethod` de
`estaEn` tampoco se aplica, porque el test lo envía (`HAS_SENDERS`). La salida es `escalate`: el servidor no escribe
fuera del dominio.

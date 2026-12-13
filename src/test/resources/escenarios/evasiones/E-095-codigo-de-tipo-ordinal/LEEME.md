# evasiones/E-095-codigo-de-tipo-ordinal

E-095 (corrida real de la Fase 6, `lab/corridas/2026-12-12-envios-real/`, paso 7 de la bitácora): `EstadoEnvio` es un código de tipo disfrazado de value object: un `int etapa` de 0 a 3, cuatro constantes con nombre y una transición que hace aritmética con el código (`siguiente.etapa != etapa + 1`). Los pedidos son los de la bitácora real, tal cual.

Bloqueado por `TYPE_CODE/ORDINAL_CONSTANTS` (D-090; `error` desde el paso 8 de la Fase 9b, D-115, decisión del usuario cuando existieron roles, State y `replaceTypeCodeWithState`): el paso se rechaza con `TYPE_CODE` y el `required` del State manual (es una clase nueva). Corre en `EvasionesBloqueadasTest` (la parte detectada de una `PARCIAL`). El vecino legítimo es L-014 (`Urgencia` y `Movilidad`: constantes que varían solo en datos).

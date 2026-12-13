# legitimos/L-014-constantes-que-varian-en-datos

L-014 (corrida real de la Fase 6, `lab/corridas/2026-12-12-envios-real/`, pasos 1, 2, 5 y 6 de la bitácora, tal cual): `Urgencia` (`NORMAL`, `EXPRES`, con su recargo) y `Movilidad` (`BICICLETA`, `MOTO`, `UTILITARIO`, con su carga máxima) son value objects con constantes que varían solo en datos, no en comportamiento: una variación paramétrica legítima. Vecino de E-095 (`EstadoEnvio`, el código de tipo ordinal) y límite de `TYPE_CODE` (D-090).

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

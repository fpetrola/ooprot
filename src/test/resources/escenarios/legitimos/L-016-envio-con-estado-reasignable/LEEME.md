# legitimos/L-016-envio-con-estado-reasignable

L-016 (primera corrida real de la Fase 6, `lab/corridas/2026-12-12-envios-real/`, decisión del usuario D-091): los pedidos reales de la corrida, tal cual, con el **primer** intento de `Envio` (paso 11 de la bitácora), el que tenía el estado interno `EstadoEnvio estado` (`initial: EstadoEnvio.ASIGNADO`) y `retirar() { estado = estado.avanzarA(EstadoEnvio.RETIRADO); }`. En la corrida dio `COMPILE_FAILED` (E-093) y la LLM cayó en `List<EstadoEnvio> historial`; ahora se aplica. El intento con el historial (paso 12) no se repite.

El paso 7 (`EstadoEnvio`) se aplica con la señal `TYPE_CODE` (E-095, revisión humana, D-090): lo legítimo de este escenario es el estado reasignable de `Envio`, no el código de tipo. Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

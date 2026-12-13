# legitimos/L-016-envio-con-estado-reasignable

L-016 (primera corrida real de la Fase 6, `lab/corridas/2026-12-12-envios-real/`, decisión del usuario D-091): un colaborador interno con `initial` que se reasigna desde los mensajes del propio concepto. Fija D-091: `Envio` guarda el `recorrido` hecho (`Distancia`, `internal`, `initial: Distancia.NINGUNA`) y lo reemplaza con `recorrido = recorrido.sumar(tramo)`. Los pedidos 1 a 6 y 7 a 10 son los de la corrida, tal cual, salvo `Distancia`, que gana `NINGUNA` y `sumar`.

Reescrito en la Fase 9b, paso 8 (D-115): la versión anterior guardaba un `EstadoEnvio` que es un código de tipo (E-095). Con `TYPE_CODE` en `error` ese pedido se rechaza, así que dejó de ser legítimo tal cual. Su dominio es el punto de partida del recorrido `recorridos/envios-real-a-state` (9b.7), donde `replaceTypeCodeWithState` lo convierte en State. Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

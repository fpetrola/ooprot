# recorridos/envios-real-grabado

Fase 9b (9b.7, escenario 2): el dominio grabado de la corrida real (`lab/corridas/2026-12-12-envios-real/dominio/`)
tal cual. `Envio` guarda `List<EstadoEnvio> historial` (la salida que encontró la LLM al falso positivo E-093), no un
campo del tipo del código: `replaceTypeCodeWithState` responde `PRECONDITION_FAILED/FIELD_IS_NOT_THE_CODE`, no escribe
nada, y queda `escalate`. Documenta el límite (P-22).

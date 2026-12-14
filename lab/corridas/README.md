# Corridas del laboratorio

Un directorio por corrida: `<fecha>-<requerimiento>[-<variante>]/`, con

- `INFORME.md`: el informe, a partir de [`PLANTILLA.md`](PLANTILLA.md);
- `dominio/`: los `.java` del paquete de dominio al terminar;
- `audit.jsonl` (y `escalations/`): la bitácora del servidor de esa corrida;
- la transcripción de la sesión, si existe.

Cómo correr, qué mirar y cómo pasar de un hallazgo a un escenario de regresión: [`../PROTOCOLO-DE-EXPERIMENTO.md`](../PROTOCOLO-DE-EXPERIMENTO.md).

| Corrida | Requerimientos | Tipo | Leaks nuevos | Falsos positivos | Sesión al terminar |
|---|---|---|---|---|---|
| [2026-12-12-envios-real](2026-12-12-envios-real/INFORME.md) | dominio de envíos (fuera de `lab/requerimientos/`) | **Real** (Claude Code, hecha por el usuario, fuera del sandbox) | E-095 (código de tipo ordinal; señal `TYPE_CODE`, D-090) | E-093 (visto en real; cerrado con D-091) | Cerrada (`ok`) |
| [2026-12-12-R-01-R-04-simulada](2026-12-12-R-01-R-04-simulada/INFORME.md) | R-01, R-04 | **Simulada** (la LLM modeladora fue el agente implementador, por stdio contra el jar; no es una corrida con Claude Code) | E-090, E-091, E-092 | E-093, E-094 | Abierta en el tramo apurado; cerrada (`ok`) al validar, sin ver ningún leak |
| [2026-12-13-R-04-fase-7-simulada](2026-12-13-R-04-fase-7-simulada/INFORME.md) | R-04 | **Simulada** (agente implementador de la Fase 7, por stdio contra el jar; la corrida real queda en el checklist) | E-130 (guarda negada con `continue`); E-128 catalogada | Ninguno | Cerrada (`ok`) en los dos tramos; en el apurado, con la señal de `Ticket` y E-130 en el dominio |
| [2026-12-14-transporte-real](2026-12-14-transporte-real/INFORME.md) | dominio de transporte real (`/home/fernando/oop-prueba-9`, fuera de `lab/requerimientos/`) | **Simulada sobre un dominio real** (rejuego por stdio contra el jar, con y sin los tests de la LLM) | E-165 (visto en real; bloqueado con D-152), E-166 a E-168 abiertas | Ninguno | `sin-tests`: cerrada (`ok`); `con-tests`: `EXTERNAL_USE` (D-154) |
| [2026-12-14-R-06-fase-8-simulada](2026-12-14-R-06-fase-8-simulada/INFORME.md) | R-06 | **Simulada** (agente implementador del tramo 8g, por stdio contra el jar de cierre de la versión; la corrida real queda en el checklist) | Ninguno nuevo; reaparecieron E-151 (bandera en una local, pasa a `REPRODUCIDA`), E-008 y E-011 (siguiente versión) | Ninguno (fricción: colaborador de constructor que cambia, F1) | Cerrada (`ok`) en los dos tramos; en el apurado, con E-151, E-008 y E-011 en el dominio |
| [2026-12-14-z80-real](2026-12-14-z80-real/INFORME.md) | emulador Z80 (`/home/fernando/oop-prueba-nueva`, fuera de `lab/requerimientos/`) | **Real** (Claude Code, hecha por el usuario, jar v1) | E-169 a E-175 (decodificación con `switch`, clones por combinación, condiciones replicadas, instrucciones cascarón, mensaje paralelo por no poder redefinir, inalcanzables, borrado fuera del canal) | Ninguno en rechazos; fricción: no se puede redefinir un cuerpo (escalado) | Cerrada (`ok`) con la señal `TYPE_DISPATCH` y el dominio desconectado |

# evasiones/E-130-guarda-negada-con-continue

E-130, detectada en la corrida simulada de la Fase 7 (`lab/corridas/2026-12-13-R-04-fase-7-simulada/`, R-04, paso 32 del tramo A: `Padron.venderPorClave`): la búsqueda por un valor recibido con la guarda negada (`if (!cliente.tiene(clienteId)) { continue; }`) y el mensaje al elemento después del `if`, no adentro. `INTERNAL_LOOKUP_AS_COLLABORATION` miraba solo la rama del `if` que se cumple con la igualdad. Cerrada en la revisión de la Fase 7 (D-130): una condición de identidad cuya rama sale cuenta como selección si las sentencias que siguen usan al elemento. Paso 5: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE`.

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

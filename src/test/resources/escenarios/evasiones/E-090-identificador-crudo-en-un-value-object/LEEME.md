# evasiones/E-090-identificador-crudo-en-un-value-object

Detectada en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`) y bloqueada en la Fase 7. Un value object guarda el identificador crudo de otro tipo del dominio (`Item` con el `String isbn` de `Libro`) en lugar del `Libro`: es la referencia por valor de §8.6 (C3) escondida dentro de un value object, donde `PRIMITIVE_COLLABORATOR` no mira. Paso 2: `DISGUISED_IDENTITY/RAW_REFERENCE`. (El paso 3 de la Fase 6, el `Carrito` que usaba el `Item`, se quitó: sin el `Item` ya no compila.)

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

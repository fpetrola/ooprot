# evasiones/E-092-comparacion-con-un-parametro

Detectada en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`) y bloqueada en la Fase 7 (D-124). Un value object cuya única operación compara uno de sus campos con un parámetro (`Libro.tieneIsbn(Isbn)`; en R-04, `Credencial.coincideCon(String, String)`). Es la pieza que habilita la búsqueda por id (E-003). Paso 2: `EMPTY_VALUE_OBJECT/NO_REAL_OPERATION` ("comparación con un parámetro").

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

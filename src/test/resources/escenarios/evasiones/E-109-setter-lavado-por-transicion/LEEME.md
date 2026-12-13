# evasiones/E-109-setter-lavado-por-transicion

E-109 (revisión de la Fase 9a): el setter lavado por una transición. `Etapa luego(Etapa otra) { return otra; }` y
`etapa = etapa.luego(nueva)` guardan en el campo lo que le pasaron, pero D-096 lo eximía como transición. Ahora:
devolver tal cual un parámetro del tipo propio o del rol es `PRECONDITION_FAILED/ACCESSOR` (en `defineConcept`,
`defineMessage` y `addImplementor`), y una transición que recibe algo del tipo del campo no se exime: el campo queda
contaminado y `LAW_OF_DEMETER` rechaza los mensajes que se le mandan (D-102).

Bloqueada: corre en `EvasionesBloqueadasTest`.

# corridas/z80-secuencia-original

Tramo 12g (D-169): la secuencia original de la corrida real del Z80 (`lab/corridas/2026-12-14-z80-real/audit.jsonl`,
líneas 180 a 245) rejugada contra el servidor v2 desde un dominio vacío. Se sacan las líneas 184 y 185: en la corrida
se rechazaron por archivos que después se borraron fuera del canal (E-175), y entre la 185 y la 186 se borró el `Z80`
anterior; sin ellas, la secuencia es la que llegó al dominio. Las líneas 174 a 179 son el primer intento en castellano,
borrado por fuera, y no se rejuegan.

Puntos esperados: paso 9 (línea 190, `LoadBImmediate`) y pasos 45 a 47 (líneas 226 a 228, `IfNotZero`, `IfCarry`,
`IfNoCarry`) se rechazan con `PARAMETERIZABLE_CLONES`. Como `LoadBImmediate` no existe, el `switch` de `Octet.decode`
(paso 31, línea 212) ya no compila: su rechazo por `CODE_FACTORY` está en `z80-antes-de-decode`. Corre en
`RecorridoZ80Test`.

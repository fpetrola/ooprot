# corridas/z80-antes-de-decode

Tramo 12g (D-169): el dominio de la corrida real del Z80 justo antes de la línea 212 de su bitácora, reconstruido con
las escrituras aplicadas de las líneas 180 a 211 (los fuentes de `corridas/z80-corrida` sin lo que se escribió
después: `Octet.decode`, `executeAsOpcodeOn`, las operaciones de resta y decremento, `Flags`, las condiciones, y
`Running` todavía sin implementar `ExecutionState`). Se rejuegan las líneas 212 a 245.

Puntos esperados: paso 1 (línea 212, `Octet.decode`) se rechaza con `TYPE_DISPATCH` (subcódigo `CODE_FACTORY`,
D-159); pasos 15 a 17 (`IfNotZero`, `IfCarry`, `IfNoCarry`) con `PARAMETERIZABLE_CLONES`. Lo que depende de `decode`
ya no compila. Corre en `RecorridoZ80Test`.

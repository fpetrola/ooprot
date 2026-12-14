# legitimos/L-040-decodificador-por-patrones

L-040 (tramo 12d, D-161): la salida de `TYPE_DISPATCH/CODE_FACTORY` sobre el dominio final de la corrida real del Z80 (`corridas/z80-corrida`, en `dominio/z80/`). Con la fábrica de `Octet.decode` como deuda en `error`, operación por operación: `fitsMask` en `Octet` (la deuda de `CODE_FACTORY` no congela la clase, D-161), el value object `BitPattern`, el rol `OpcodePattern` (`matches`, `executeOn(Octet, Z80)`), un concepto por patrón con su `BitPattern`, el conjunto `InstructionSet` (`List.of` de los patrones, recorrido con `stream().filter(...).findFirst()`), `redefineMessage Octet.executeAsOpcodeOn` (`refactor`) y `removeMethod Octet.decode`. Ninguna regla bloquea la ruta y la sesión cierra.

Los patrones son uno por código porque el dominio de la corrida no tiene registros: las familias (`01yyyzzz`, `10yyyzzz`) piden `Register` y son de 12e/12f.

Corre en `CasosLegitimosTest` y en `SalidaDelDecodificadorTest`.

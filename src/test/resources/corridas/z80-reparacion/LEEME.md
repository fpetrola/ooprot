# corridas/z80-reparacion

Tramo 12g (D-169): la reparación del dominio final de la corrida real del Z80 (`dominio/z80/`, copia de
`corridas/z80-corrida`, con su test en `fuera/`), solo con operaciones del protocolo:

1. Registros por objetos: `Register` (value object, `B`..`L`, `A`), `RegisterFile`, `Z80.loadImmediate(Register)` y
   `Z80.add(source, destination)` con banderas; `storeAAbsolute` redefinido (`refactor`) y `addBToA` (`change`: el bug
   de las banderas).
2. `LoadImmediate(Register)` por la ruta del selector paralelo: `redefineMessage` de `LoadAImmediate` y
   `LoadBImmediate`, `parameterizeClasses`.
3. `Add(source, destination)` y `FlagCondition` (12.5).
4. El decodificador por familias de bits: `BitPattern`, `OpcodePattern`, un patrón por familia (`LD r,n`, `ADD A,r`,
   `JP cc,nn`) o por código, `InstructionSet`, `redefineMessage Octet.executeAsOpcodeOn` y `removeMethod Octet.decode`.
5. `removeClass` y `removeMethod` de lo que quedó sin uso, y `validateSession` en `ok`, sin `UNREACHABLE` ni
   `OUT_OF_CHANNEL`.

`esperado/` es el paquete de dominio al terminar, byte a byte. `Driver.java` corre dos programas antes y después
(`RecorridoZ80Test`). Las operaciones las juega también la corrida simulada `lab/corridas/2026-12-14-z80-fase-12-simulada`.

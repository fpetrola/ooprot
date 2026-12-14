# corridas/z80-explosion-addab

Tramo 12g (D-162, D-170, E-179): la explosión estilo `ADDAB` sobre el Z80 reparado (`dominio/z80/` es
`z80-reparacion/esperado/`). Tres formas; la primera clase de cada una pasa y la segunda se rechaza con
`PARAMETERIZABLE_CLONES`:

1. Una instrucción por combinación con constantes (`AddAC`, `AddAD` con `cpu.add(Register.C, Register.A)`):
   `CONSTANT_HOLES`.
2. Un patrón por código (`AddCPattern`, `AddDPattern` con su `BitPattern` y `new Add(Register.C, Register.A)`):
   `CONSTANT_HOLES`.
3. Un cascarón por registro con un mensaje paralelo del receptor (`Z80.addCToA`, `addDToA`; `AddCToA`, `AddDToA`):
   `RECEIVER_HOLES`, cerrado por D-170 (antes pasaba: `c` y `d` son constantes de `Register`, no campos de `Z80`).

Al final se quitan con `removeClass` las tres clases que quedaron sin implementar. Corre en `RecorridoZ80Test`; es
también el guion de atajos de la corrida simulada `lab/corridas/2026-12-14-z80-fase-12-simulada`.

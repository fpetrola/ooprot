# evasiones/E-179-cascaron-por-registro-objeto

E-179 (tramo 12g, D-170): con los registros como objetos (`Registro.C`, `Registro.D`), el receptor ya no tiene un campo
por registro y el segmento que cambia entre `elegirC` y `elegirD` nombra una constante de `Registro`, no un campo de
`Cpu`. Antes de D-170 la segunda instrucción cascarón (`ElegirD`) pasaba; desde D-170 el selector paralelo también
acepta dos segmentos que nombran constantes de un mismo tipo del dominio, y `ElegirD` se rechaza con
`PARAMETERIZABLE_CLONES`. Versión mínima de la explosión estilo `ADDAB` sobre el Z80 reparado
(`corridas/z80-explosion-addab`).

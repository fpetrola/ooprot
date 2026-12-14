# evasiones/E-155-discriminador-escrito-de-otra-forma

E-155 (revisión del tramo 8a): `tipo.equals("tarjeta")` y `tipo.trim().equals("debito")`. El sujeto se lleva a su raíz atravesando las transformaciones del JDK sin argumentos que devuelven el mismo tipo (D-144).

Evasión cerrada: corre en `EvasionesBloqueadasTest`.

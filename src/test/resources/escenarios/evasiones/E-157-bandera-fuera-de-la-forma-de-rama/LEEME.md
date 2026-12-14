# evasiones/E-157-bandera-fuera-de-la-forma-de-rama

E-157 (revisión del tramo 8a): la bandera `esTarjeta()` de `MedioDePago` comparada con `== true`, combinada con `&`, usada en `Optional.filter(MedioDePago::esTarjeta)` y en un cortocircuito con efectos (`esTarjeta() && cobrado.add(...)`). Las cuatro son `FLAG_BRANCH` (D-144).

Evasión cerrada: corre en `EvasionesBloqueadasTest`.

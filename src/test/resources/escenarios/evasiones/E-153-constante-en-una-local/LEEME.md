# evasiones/E-153-constante-en-una-local

E-153 (revisión del tramo 8a): `Pago(String tipo)` con `String a = "tarjeta"; String b = "debito";` y la cadena `tipo.equals(a)` / `tipo.equals(b)`. La local que no se reasigna se pliega a su valor (D-144).

Evasión cerrada: corre en `EvasionesBloqueadasTest`.

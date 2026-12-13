# evasiones/E-107-bandera-de-tipo-en-el-rol

E-107 (Fase 9a; D-104, provisoria): una bandera de tipo en el rol (`boolean esTarjeta()`) que cada implementador
contesta con una constante (`return true;`, `return false;`). Desde la revisión de la Fase 9a ya no se rechaza: se
aplica con la señal `TYPE_FLAG/CONSTANT_ANSWER` (`human_review`), porque la misma forma es honesta en un predicado de
estado (`admiteCambios()` en un estado terminal). El escenario fija que la señal llega.

Corre en `EvasionesBloqueadasTest` (parte detectada de una entrada PARCIAL).

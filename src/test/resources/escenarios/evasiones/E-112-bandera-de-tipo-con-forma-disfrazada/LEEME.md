# evasiones/E-112-bandera-de-tipo-con-forma-disfrazada

E-112 (revisión de la Fase 9a): la bandera de tipo escondida en la forma de la constante. `TYPE_FLAG` pliega,
deterministicamente: cast, `Boolean.valueOf(true)`, `this != null`, `equals(this)`, `limite.equals(limite)`,
`new Object() != null`, un ternario de ramas iguales, `assert`, un bloque anidado, un `if` que devuelve lo mismo que
el `return` siguiente, una local de un solo valor y un método privado que contesta una constante. Cada una se aplica
con la señal `TYPE_FLAG`.

Corre en `EvasionesBloqueadasTest` (parte detectada de una entrada PARCIAL).

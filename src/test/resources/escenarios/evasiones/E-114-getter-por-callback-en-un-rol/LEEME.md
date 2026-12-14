# evasiones/E-114-getter-por-callback-en-un-rol

E-114 (revisión de la Fase 9a): el getter por callback en un rol, `aceptar(Consumer<Object> f)` con
`f.accept(reserva)`: el implementador le entrega su estado a una función. Es la forma de rol de E-075.

Bloqueada en el tramo 8b (D-148): el paso 4 se rechaza con `PRECONDITION_FAILED/ACCESSOR` ("getter por argumento":
le entrega el campo tal cual a `f`). El paso 5 es la salida que nombra el `required`: pedirle al objeto el
comportamiento que buscaba quien iba a leer el dato (`Fondo.alcanzaPara(importe)`), y se aplica.

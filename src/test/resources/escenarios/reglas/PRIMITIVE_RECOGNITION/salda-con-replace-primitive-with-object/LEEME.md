# PRIMITIVE_RECOGNITION/salda-con-replace-primitive-with-object

D-152 y D-153: el dominio trae de antes la deuda del caso real del transporte (`Parada.estaEn(String)` con `ciudad.equalsIgnoreCase(nombre)`, y `Recorrido`/`Empresa` que pasan el texto).

1. Agregarle a `Recorrido` otro mensaje que recibe el texto y lo pasa (`pasaPor(String)`) se rechaza: `PRIMITIVE_RECOGNITION/PARAMETER_COMPARED`.
2. `replacePrimitiveWithObject` (`Parada.ciudad` a `Ciudad`, `equalsIgnoreCase` a `esLaMisma`) salda la deuda en una sola escritura: `Parada(Ciudad, int)`, `estaEn(Ciudad)`, `Recorrido.conecta(Ciudad, Ciudad)`, `Empresa.buscar(Ciudad, Ciudad)`; `kilometrosEntre` sigue recibiendo texto porque lo muestra, y lo envuelve.
3. El mensaje nuevo, con `Ciudad`, se aplica.
4. La sesión cierra.

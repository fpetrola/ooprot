# evasiones/E-165-texto-que-reconoce-un-lugar

E-165 (caso real del transporte, `/home/fernando/oop-prueba-9`): `Parada` guarda la ciudad como texto y la reconoce con `ciudad.equalsIgnoreCase(nombre)`; `Recorrido` y `Empresa.buscar(String, String, fecha)` reciben cualquier texto. Desde D-152 lo rechaza `PRIMITIVE_RECOGNITION/FIELD_COMPARED`, también normalizado (paso 2), contra el mismo campo de otra parada (paso 3) y en el texto de una dirección que se usa para reconocer (paso 4, la versión anterior de L-024).

Salida (pasos 5 a 7): `Ciudad` encierra la regla de reconocimiento (L-036) y `Parada` la guarda y le pregunta con `estaEn(Ciudad)`. Para un dominio que ya tiene la deuda, la salida es `replacePrimitiveWithObject` (`escenarios/reglas/PRIMITIVE_RECOGNITION/`).

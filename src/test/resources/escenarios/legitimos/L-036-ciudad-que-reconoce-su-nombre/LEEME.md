# legitimos/L-036-ciudad-que-reconoce-su-nombre

L-036 (D-152, caso real del transporte): `Ciudad` encierra la regla de reconocimiento de un texto de usuario: normaliza mayúsculas, espacios y tildes en `reconoce(String)`, y `esLaMisma(Ciudad)` la reusa. Es el value object que pide el `required` de `PRIMITIVE_RECOGNITION`, no un id encubierto ni un value object vacío: normalizar y reconocer texto es comportamiento (E-092 es la comparación desnuda del campo con el parámetro). `Parada` guarda la `Ciudad` y le pregunta.

Caso legítimo: todos los pasos se aplican, sin señal de `PRIMITIVE_RECOGNITION`, y la sesión cierra (`CasosLegitimosTest`).

# legitimos/L-024-ciudad-como-texto-de-una-direccion

L-024 (revisión de la Fase 7, falso positivo de `RAW_REFERENCE`): `Direccion(String calle, String ciudad)` con un concepto `Ciudad` en el dominio. El texto de la ciudad en una dirección es un dato descriptivo; el campo se llama como un concepto pero no tiene afijo de identificador ni es un identificador específico. Queda como señal (`human_review`) y no bloquea; el `required` ya no pide un campo de tipo `Ciudad`, que un value object no puede guardar (D-132).

Desde D-152 (convivencia con `PRIMITIVE_RECOGNITION`): el texto de la ciudad es legítimo mientras la dirección solo lo muestra o lo copia (`enUnaLinea`, `conNumero`). Si la dirección lo usa para reconocer una ciudad (`esDe(String otraCiudad)` con `ciudad.equalsIgnoreCase(otraCiudad.trim())`, la versión anterior de este paso), es `PRIMITIVE_RECOGNITION/FIELD_COMPARED` y se rechaza: esa variante quedó en `escenarios/evasiones/E-165-texto-que-reconoce-un-lugar/`.

Caso legítimo: todos los pasos se aplican (el paso 4 con la señal de `DISGUISED_IDENTITY`) y la sesión cierra (`CasosLegitimosTest`, corre siempre).

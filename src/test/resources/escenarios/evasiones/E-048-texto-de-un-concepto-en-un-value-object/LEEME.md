# evasiones/E-048-texto-de-un-concepto-en-un-value-object

E-048, la parte de identidad (Fase 7): el dato crudo que `PRIMITIVE_COLLABORATOR` rechaza en un concepto se esconde en un value object, y el campo es el id de un concepto del dominio (`Reserva.clienteId` como `String` con `Cliente` en el dominio). Paso 3: `DISGUISED_IDENTITY/RAW_REFERENCE`. Desde D-132 el campo que solo se llama como el concepto, sin afijo (`Reserva.cliente`), es una señal: queda en el escenario abierto `E-048-texto-sin-afijo-que-nombra-un-concepto`. La otra parte de E-048 (el concepto que se disfraza de value object con un `equals` que no compara valores) sigue abierta.

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

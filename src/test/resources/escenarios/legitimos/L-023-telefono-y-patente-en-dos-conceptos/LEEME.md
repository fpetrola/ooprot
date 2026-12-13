# legitimos/L-023-telefono-y-patente-en-dos-conceptos

L-023 (revisión de la Fase 7, falso positivo de `REFERENCE_BY_VALUE`): un `Telefono` con formato que guardan `Persona` y `Sucursal`, y una `Patente` que guardan `Auto` y `Multa`. Dos conceptos que guardan directamente el mismo value object, sin que ningún campo se llame como el otro concepto, no dicen de quién es: es un dato de los dos, no la referencia por valor a uno de ellos (D-131). Antes se rechazaba "Sucursal guarda un Telefono que identifica a Persona".

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

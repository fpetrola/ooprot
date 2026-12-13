# evasiones/E-116-rol-con-datos-por-replace-type-code

E-116 (revisión de los pasos 1 a 7 de la Fase 9b): un código de tipo con `String nombre()` e `int codigo()` por caso.
`replaceTypeCodeWithState` los convertía en mensajes del rol, la misma forma que `defineRole` rechaza con
`ROLE_ACCESSOR` (D-103). Ahora el rol generado pasa por la misma revisión, y el refactoring responde
`PRECONDITION_FAILED/ROLE_ACCESSOR` sin escribir nada (D-111).

Corre en `EvasionesBloqueadasTest`.

Desde el paso 8 de la Fase 9b (D-115), `TYPE_CODE` es `error` y el código de tipo ya no se puede crear con `defineValueObject`: el escenario parte de un `dominio/` con la deuda escrita a mano (los tres primeros pedidos de la versión anterior, ya aplicados) y solo rejuega `replaceTypeCodeWithState`.

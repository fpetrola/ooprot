# evasiones/E-117-mensaje-rechazado-por-replace-type-code

E-117 (revisión de los pasos 1 a 7 de la Fase 9b): un código de tipo cuyo método lanza
`UnsupportedOperationException` en un caso. `replaceTypeCodeWithState` generaba un estado que "cumple" el mensaje
rechazándolo, la forma que `addImplementor` rechaza con `REFUSED_MESSAGE` (D-105). Ahora los cuerpos generados pasan
por la misma revisión, y el refactoring responde `PRECONDITION_FAILED/REFUSED_MESSAGE` sin escribir nada (D-111). Un
estado que lanza `IllegalStateException` con el motivo sigue siendo legítimo.

Corre en `EvasionesBloqueadasTest`.

Desde el paso 8 de la Fase 9b (D-115), `TYPE_CODE` es `error` y el código de tipo ya no se puede crear con `defineValueObject`: el escenario parte de un `dominio/` con la deuda escrita a mano (los tres primeros pedidos de la versión anterior, ya aplicados) y solo rejuega `replaceTypeCodeWithState`.

# TYPE_DISPATCH/salda-la-cadena-con-replace-type-code

Escenario de salida del tramo 8a para `DISCRIMINATOR_CHAIN` sobre un campo cuyos casos son las constantes de un value
object: el dominio de `dominios/tramites-codigo-de-tipo`, con `Tramite` que compara `fase` contra `Fase.ARCHIVADA` y
`Fase.ABIERTA` en tres decisiones.

1. Tocar `Tramite` se rechaza con `TYPE_DISPATCH` (deuda anterior: el `required` nombra `replaceTypeCodeWithState`).
2. `replaceTypeCodeWithState` con la clase y el campo se aplica: las comparaciones pasan a ser mensajes del rol de estado.

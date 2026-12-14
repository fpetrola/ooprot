# TYPE_DISPATCH/salda-el-predicado-de-replace-type-code

Escenario de salida de D-140 (con el alcance de D-146). El dominio inicial es el del diferencial `compar`: `Tramite` con el código de tipo ordinal `Estado`, que ya tiene el predicado `temprano()`.

1. `Mesa` se escribe con `if (estado.temprano())` sobre el código de tipo (todavía no es un rol, así que se aplica).
2. `replaceTypeCodeWithState` (con `stateRoleName` `Estado`) se aplica con la señal `TYPE_DISPATCH/FLAG_BRANCH`. El predicado, que ya existía en el código de tipo, queda en el rol y cada caso lo contesta con una constante. Solo se toleran las ramas sobre las banderas del rol generado.
3. `validateSession` rechaza: la rama sigue ahí.
4. Escribir a mano la misma rama en una clase nueva (`Ventanilla`) se rechaza (P-25).
5. y 6. `replaceConditionalWithPolymorphism` sobre `Tramite.cobrar` y `Mesa.cotizar` traslada las ramas.
7. `validateSession` cierra.

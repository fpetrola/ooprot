# salidas/PARAMETERIZABLE_CLONES-condiciones-del-z80

Tramos 12e y 12f (D-162, D-163, D-168, E-171): escenario de salida de `PARAMETERIZABLE_CLONES` sobre el dominio final de la corrida real del Z80 (`corridas/z80-corrida`, en `dominio/z80/`), con las cuatro condiciones (`IfZero`, `IfNotZero`, `IfCarry`, `IfNoCarry`) como deuda.

1. Una condición más igual a las que hay (`IfZeroAgain`) se rechaza al implementar el rol: pasa a ser clon. Se quita con `removeClass`.
2. La ruta de 12.5: `defineValueObject Flag` (`ZERO`, `CARRY`), `defineMessage Flags.matches(Flag, boolean)`.
3. `parameterizeClasses` todavía no se aplica: el hueco es un selector paralelo (`matchesZero` / `matchesCarry`), `PARALLEL_SELECTOR`.
4. `redefineMessage` en las cuatro (`intent: refactor`): la deuda de clones no congela las clases (D-163) y el hueco pasa a ser una constante y un literal.
5. `parameterizeClasses` a `FlagCondition(Flag flag, boolean expected)`, un value object; `matchesZero`/`matchesCarry` quedan sin emisores y `removeMethod` los quita.

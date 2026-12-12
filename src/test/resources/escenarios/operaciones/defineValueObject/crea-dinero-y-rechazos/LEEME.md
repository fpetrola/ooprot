# defineValueObject/crea-dinero-y-rechazos

Escenario de la Fase 4 (no sale de una corrida del laboratorio), sobre un dominio vacío:

1. el ejemplo `Dinero` de mcp2.md → se aplica (clase final, campo final, invariante en el constructor,
   `equals`/`hashCode` por valor, constante `CERO`);
2. otra vez `Dinero` → `PRECONDITION_FAILED` (`CLASS_EXISTS`);
3. `Codigo` cuya única operación compara → `EMPTY_VALUE_OBJECT`;
4. `Canasta` con un campo `List<String>` → `PRECONDITION_FAILED` (`MUTABLE_VO_FIELD`);
5. una invariante que es una asignación → `INVALID_INPUT`;
6. una operación que solo devuelve el campo (getter) → `PRECONDITION_FAILED` (`ACCESSOR`).

`esperado/` fija el `Dinero` generado byte a byte.

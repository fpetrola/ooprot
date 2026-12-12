# addCollaborator/agrega-cajero-y-rechazos

Escenario de la Fase 4 (no sale de una corrida del laboratorio), sobre `Libreria`, `SesionDeCarrito`,
`Cajero`, `Carrito` y `Dinero`:

1. `cajero` en `SesionDeCarrito` sin `constructorArgs` → `PRECONDITION_FAILED` (`MISSING_CONSTRUCTOR_ARGS`,
   lista `Libreria`);
2. el ejemplo de mcp2.md (`{"Libreria": "cajero"}`) → se aplica y reescribe el `new SesionDeCarrito(...)`;
3. un `id` de tipo `String` en `Carrito` (la identidad en un dato suelto) → `PRIMITIVE_COLLABORATOR`;
4. un colaborador en el value object `Dinero` → `PRECONDITION_FAILED` (`NOT_A_CONCEPT`).

`esperado/` fija el dominio final byte a byte.

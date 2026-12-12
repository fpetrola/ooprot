# recorridos/tuslibros-recorrido

Escenario de la Fase 4 (plan, test 7): la secuencia de los ejemplos de mcp2.md, completada con los pasos que
los ejemplos dan por hechos, modela un trozo de TusLibros desde un dominio vacío y produce un dominio que
compila y pasa todas las reglas:

1. `defineValueObject Libro` (un ISBN con una operación real);
2. `defineValueObject Dinero` (ejemplo de mcp2.md);
3. `defineConcept Catalogo` (ejemplo de mcp2.md, corregido en D-066);
4. `defineValueObject Cantidad`;
5. `defineConcept Carrito` (conoce al catálogo; las cantidades por libro son estado interno);
6. `defineMessage Carrito.total` (ejemplo de mcp2.md);
7. `defineConcept Cajero` (acumula lo que cobra);
8. `defineConcept SesionDeCarrito`;
9. `defineConcept Libreria` (crea sesiones y cobra);
10. `addCollaborator SesionDeCarrito.cajero` (ejemplo de mcp2.md: reescribe el `new` de `Libreria`);
11. `defineMessage SesionDeCarrito.pagar`.

`esperado/` fija el dominio final byte a byte.

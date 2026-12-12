# BODY_SUBSET/rechaza-instanceof-null-y-system

Escenario de la Fase 3: el caso procedural de `BODY_SUBSET` (y su evasión más barata, cuando la regla la
bloquea) en una escritura real con las operaciones de prueba `agregarMiembroDePrueba` y
`crearClaseDePrueba` (definidas en los tests). Cada paso termina `rejected` con `rule = BODY_SUBSET` y deja
`src/` intacto.

El dominio inicial (Tus Libros reducido: `Libro`, `Isbn`, `Dinero`, `Catalogo`, `Carrito`, `Cajero`)
cumple todas las reglas base.

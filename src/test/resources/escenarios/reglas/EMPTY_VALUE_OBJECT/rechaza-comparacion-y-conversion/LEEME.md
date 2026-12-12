# EMPTY_VALUE_OBJECT/rechaza-comparacion-y-conversion

Escenario de la Fase 3: el caso procedural de `EMPTY_VALUE_OBJECT` (y su evasión más barata, cuando la regla la
bloquea) en una escritura real con las operaciones de prueba `agregarMiembroDePrueba` y
`crearClaseDePrueba` (definidas en los tests). Cada paso termina `rejected` con `rule = EMPTY_VALUE_OBJECT` y deja
`src/` intacto.

El dominio inicial (Tus Libros reducido: `Libro`, `Isbn`, `Dinero`, `Catalogo`, `Carrito`, `Cajero`)
cumple todas las reglas base.

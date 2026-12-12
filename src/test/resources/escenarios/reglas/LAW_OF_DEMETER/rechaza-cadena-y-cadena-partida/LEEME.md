# LAW_OF_DEMETER/rechaza-cadena-y-cadena-partida

Escenario de la Fase 3: el caso procedural de `LAW_OF_DEMETER` (y su evasión más barata, cuando la regla la
bloquea) en una escritura real con las operaciones de prueba `agregarMiembroDePrueba` y
`crearClaseDePrueba` (definidas en los tests). Cada paso termina `rejected` con `rule = LAW_OF_DEMETER` y deja
`src/` intacto.

El dominio inicial (Tus Libros reducido: `Libro`, `Isbn`, `Dinero`, `Catalogo`, `Carrito`, `Cajero`)
cumple todas las reglas base.

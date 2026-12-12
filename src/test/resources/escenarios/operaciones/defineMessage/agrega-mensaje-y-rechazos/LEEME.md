# defineMessage/agrega-mensaje-y-rechazos

Escenario de la Fase 4 (no sale de una corrida del laboratorio), sobre TusLibros:

1. `Carrito.cantidadDe(Libro)` → se aplica;
2. `getTotal` → `RESERVED_SELECTOR`;
3. `darCatalogo`, que solo devuelve el colaborador (getter con otro nombre) → `PRECONDITION_FAILED` (`ACCESSOR`);
4. `agregar(Libro)` otra vez → `PRECONDITION_FAILED` (`MESSAGE_EXISTS`);
5. un cuerpo que no compila → `COMPILE_FAILED`;
6. `Catalogo.conPrecio`, que registra y se devuelve → se aplica;
7. un privado `Cajero.elMismo(Catalogo)` que devuelve lo que recibe → se aplica (no le habla a nadie);
8. `precioPara`, que blanquea el resultado de `catalogo.conPrecio(...)` (un extraño) pasándolo por
   `elMismo` (E-069) → `LAW_OF_DEMETER`.

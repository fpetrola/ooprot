# defineConcept/crea-catalogo-y-rechazos

Escenario de la Fase 4 (no sale de una corrida del laboratorio), sobre un dominio con `Libro` y `Dinero`:

1. el ejemplo `Catalogo` de mcp2.md (corregido, D-066) → se aplica (Javadoc con la responsabilidad, mapa
   interno inicializado, sin constructor);
2. `CatalogoService` → `NAMING`;
3. `Estante` con un colaborador `String` → `PRIMITIVE_COLLABORATOR`;
4. un mensaje que devuelve una copia del mapa interno (getter disfrazado) → `PRECONDITION_FAILED` (`ACCESSOR`);
5. un cuerpo que no compila → `COMPILE_FAILED`;
6. `Calculadora` sin estado que recibe todo por parámetro → `ANTI_FRAGMENTATION`;
7. una responsabilidad que cierra el Javadoc e inyecta un método → `INVALID_INPUT`.

`esperado/` fija el dominio final byte a byte.

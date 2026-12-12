# crear-clase-y-rechazos

Escenario de la Fase 1 (no sale de una corrida del laboratorio). Recorre el pipeline de escritura
con la operación de prueba `crearClaseDePrueba` (definida en los tests) sobre un dominio con
`Libro` y `Dinero`:

1. crea `Editorial` (aplicada);
2. la vuelve a crear (precondición `CLASS_EXISTS`);
3. un cuerpo que no compila en un método `void` (`COMPILE_FAILED`);
4. un nombre de clase con punto (`INVALID_INPUT`);
5. un cuerpo que cierra la llave y declara otro método (`INVALID_INPUT`, inyección);
6. un cuerpo válido que usa una clase del dominio (aplicada);
7. una consulta (`ok`).

Al final, `esperado/` fija los fuentes del dominio byte a byte (`Libro`, `Dinero`, `Editorial` y `Autor`).

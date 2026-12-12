# leer-lo-recien-escrito

Escenario de la Fase 2. Una consulta lee la foto del disco en el momento en que se la pide:

1. `readSource` de `Editorial` antes de crearla (`INVALID_INPUT`);
2. se crea `Editorial` con la operación de prueba (aplicada);
3. `readSource`, `describeModel` y `smells` ya la ven (`ok`).

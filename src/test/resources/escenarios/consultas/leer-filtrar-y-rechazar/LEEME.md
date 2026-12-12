# leer-filtrar-y-rechazar

Escenario de la Fase 2 (no sale de una corrida del laboratorio). Recorre las tres consultas sobre
un dominio con `Libro` y `Dinero`:

1. `describeModel` sin filtro y con el paquete de dominio (`ok`);
2. `describeModel` con un paquete fuera del dominio y con un nombre de paquete mal formado (`INVALID_INPUT`);
3. `readSource` de una clase del dominio (`ok`);
4. `readSource` de una clase inexistente, con una ruta, con un nombre calificado y sin `class` (`INVALID_INPUT`);
5. `smells` de una clase del dominio (`ok`);
6. `smells` con un argumento no declarado y con un escape Unicode en el nombre (`INVALID_INPUT`).

Ninguna consulta toca la bitácora (el runner lo verifica para cada `ok`) y al final los fuentes son
byte a byte los iniciales (`esperado/`).

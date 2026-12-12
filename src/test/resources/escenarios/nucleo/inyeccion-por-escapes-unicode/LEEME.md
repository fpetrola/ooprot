# inyeccion-por-escapes-unicode

Regresión de la evasión E-025 (ver `wiki/EVASIONS.md`), detectada en la revisión de la Fase 1.
JavaParser no traduce los escapes Unicode (`\uXXXX`) y javac sí, así que un fragmento podía ser
un comentario o un literal para el AST y código para el compilador:

1. `// \u000a } public void inyectado() { ... }`: el `\u000a` termina el comentario de línea para javac;
2. `/* \u002a/ } public void otro2() { /* */`: el `\u002a/` cierra el comentario de bloque para javac;
3. `"\u0022 + System.getProperty(\u0022x\u0022) + \u0022"`: el AST ve un literal, javac una llamada;
4. un nombre de clase con un escape.

Los cuatro se rechazan con `INVALID_INPUT` (subcódigo `UNICODE_ESCAPE`) y `src/` no cambia. El
paso 5 es el caso legítimo vecino: una barra invertida escapada seguida de `u` dentro de un
literal (`"C:\\users"`) no es un escape Unicode y se aplica.

# diferenciales

Revisión de los pasos 1 a 7 de la Fase 9b: los casos del arnés diferencial del revisor. Cada caso tiene:
- `fuentes/`: lo que se planta en `src/main/java`, el dominio y, si hace falta, código de fuera del dominio (`app/`);
- `Driver.java`: recorre los cuatro estados y anota qué responde cada mensaje;
- `operacion.json`: los argumentos de `replaceTypeCodeWithState`;
- `esperado.txt`: `equivalente`, o `rechazado` con los subcódigos que tiene que traer.

`CasosDiferencialesTest` compila y corre el `Driver` antes y después. Un caso aplicado tiene que dar la misma salida.
Un caso rechazado tiene que dejar `src/` igual que antes, byte a byte.

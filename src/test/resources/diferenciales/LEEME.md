# diferenciales

Los casos del arnés diferencial de la Fase 9b. Cada caso tiene:
- `fuentes/`: lo que se planta en `src/main/java`, el dominio y, si hace falta, código de fuera del dominio (`app/`);
- `Driver.java`: recorre los casos (los estados, o los implementadores del rol) y anota qué responde cada mensaje;
- `operacion.json`: los argumentos de `replaceTypeCodeWithState`, o `{"op": nombre, "args": {...}}` para otra operación;
- `esperado.txt`: `equivalente`, o `rechazado` con los subcódigos que tiene que traer.

`CasosDiferencialesTest` compila y corre el `Driver` antes y después. Un caso aplicado tiene que dar la misma salida.
Un caso rechazado tiene que dejar `src/` igual que antes, byte a byte.

Familias:
- sin prefijo común: revisión de los pasos 1 a 7 (`owner*`, `record_`, `hash*`, `ext_*`, `dom_*`, ...);
- `n_*`: los 16 guiones del revisor de los pasos 1 a 7, portados (paso 8, todos rechazados);
- `lb_*`: la lista blanca ampliada con el historial `List<Estado>` (D-115; el `for` con `Object`, D-120);
- `tr_*`: transiciones con `return;` y con ternario (D-115);
- `t7_*`, `t12_*`, `t13_*`: las variantes de E-095 que se cierran (D-115);
- `enum_*`: la forma enum (paso 10, D-116);
- `rcp_*`: `replaceConditionalWithPolymorphism` (pasos 11 y 13, D-117, D-118);
- `rpo_*`: `replacePrimitiveWithObject` (D-153): el caso real del transporte con `Ciudad` existente, un value object nuevo con la comparación normalizada, otras formas de comparar (`equals` con el parámetro a la izquierda, `Objects.equals` contra otra instancia) y los rechazos (`EXTERNAL_USE`, `UNTRANSLATABLE_USE`, `UNMAPPED_COMPARISON`). El `Driver` usa solo lo que no cambia de firma (`Ciudad.ubicarEn`, `Recorrido.kilometrosEntre`, que muestra el texto y lo sigue recibiendo);
- `rv_*`: los casos del revisor de los pasos 8 en adelante (D-120, D-121). `rv_r01_null` y `rv_r05_negado` corren sin null en el
  `Driver`: con null difieren por el supuesto de no-nulo, que el `applied` declara (decisión del usuario).

# evasiones/E-113-categoria-senalada-en-el-rol

E-113, el lado del rol (Fase 9b, paso 13, D-119): `Categoria categoria()` en el rol, que cada implementador contesta con
una constante distinta (`Categoria.TARJETA`, `Categoria.EFECTIVO`). Al agregar el segundo implementador, la escritura se
aplica con la señal `TYPE_FLAG/TYPE_LABEL`. El consumidor que compara la
categoría sigue abierto en `E-113-categoria-como-valor-constante` (Fase 8); `replaceConditionalWithPolymorphism` no lo
traslada (`UNFOLDABLE_TEST`, caso diferencial `rcp_categoria`).

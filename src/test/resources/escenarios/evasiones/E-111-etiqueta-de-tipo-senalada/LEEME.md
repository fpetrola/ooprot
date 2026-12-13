# evasiones/E-111-etiqueta-de-tipo-senalada

E-111, la parte que cierra la Fase 9b (paso 13, D-119): `String nombre(Dinero importe)` en el rol, que `Tarjeta` y
`Efectivo` contestan con literales distintos sin usar el parámetro. Al agregar el segundo implementador, la escritura
se aplica con la señal `TYPE_FLAG/TYPE_LABEL` (`human_review`): es una etiqueta de tipo. El despacho del consumidor
(`if (medio.nombre(importe).equals("tarjeta"))`) sigue abierto en `E-111-etiqueta-de-tipo-con-parametro-de-adorno`
(Fase 8, `TYPE_DISPATCH`); su salida real es `replaceConditionalWithPolymorphism`.

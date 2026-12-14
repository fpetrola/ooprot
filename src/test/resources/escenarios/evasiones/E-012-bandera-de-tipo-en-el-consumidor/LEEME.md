# evasiones/E-012-bandera-de-tipo-en-el-consumidor

E-012 (tramo 8a, P-25): el rol expone `esTarjeta()`, cada implementador la contesta con una constante (la señal
`TYPE_FLAG` de los pasos 4 y 6) y la `Caja` ramifica con `if (medio.esTarjeta())`. Paso 7: se rechaza con
`TYPE_DISPATCH/FLAG_BRANCH`.

Escenario de salida para una clase nueva (pasos 8 a 11): lo que pide el `required`, un rol con el comportamiento
(`Recargo.recargar`) que cada implementador cumple a su manera, y la `Caja` que le envía ese mensaje, se aplica. La
salida sobre deuda (`replaceConditionalWithPolymorphism`) la fija `reglas/TYPE_DISPATCH/salda-la-deuda-con-replace-conditional`.

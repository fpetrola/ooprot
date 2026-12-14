# salidas/GOD_CLASS-el-calculo-en-la-duena-de-los-datos

Tramo 8g (plan, 8.6, "Tests primero", punto 2): escenario de salida de una regla en `error`. `GOD_CLASS` con ATFD solo
se alcanza con un dominio heredado (D-073): aquí `Despacho` (WMC 50, TCC 0) y una `Ficha` record sin comportamiento.
El paso 1 (`tarifa(Ficha)` que lee los seis datos de la ficha) se rechaza. Los pasos 2 y 3 son el `required` ("llevar
cada cálculo a la clase dueña de los datos que usa"): la ficha calcula su tarifa (y con eso salda su deuda de
`EMPTY_VALUE_OBJECT`) y el despacho se la pide.

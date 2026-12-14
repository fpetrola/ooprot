# legitimos/L-039-estados-con-respuesta-constante

L-039 (tramo 12e, D-163, vecino de E-171): los estados `Abierto` y `Cerrado` de un local contestan `admitePedidos()` con `true` y `false`, y su transición construye el otro estado. Todos los métodos con huecos son `return <literal>;`: es polimorfismo por respuesta constante (lo trata `TYPE_FLAG` del lado del rol, D-104), no un clon; y la transición construye otro tipo, que no es un hueco.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

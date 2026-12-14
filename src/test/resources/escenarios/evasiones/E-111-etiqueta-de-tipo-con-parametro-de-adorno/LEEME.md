# evasiones/E-111-etiqueta-de-tipo-con-parametro-de-adorno

E-111 (revisión de la Fase 9a): la etiqueta de tipo con un parámetro de adorno, `String nombre(Dinero importe)` que
cada implementador contesta con su literal (`"tarjeta"`), y un `Cajero` que decide por la etiqueta. Con el segundo
implementador (paso 6) aparece la señal `TYPE_FLAG/TYPE_LABEL`; el despacho del consumidor (paso 7) se rechaza con
`TYPE_DISPATCH/LABEL_COMPARISON` (tramo 8a). Hasta el tramo 8a el escenario esperaba la señal también en el paso 4,
donde todavía hay un solo implementador y no puede haber etiqueta: se corrigió.

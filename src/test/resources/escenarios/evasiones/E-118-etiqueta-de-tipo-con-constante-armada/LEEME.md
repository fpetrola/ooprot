# evasiones/E-118-etiqueta-de-tipo-con-constante-armada

E-118 (Fase 9b, paso 13): la etiqueta de tipo de E-111 con la constante armada (`return "tar" + "jeta";`). La señal
`TYPE_FLAG/TYPE_LABEL` solo reconoce literales y constantes estáticas en mayúsculas (D-119), así que el segundo
implementador se aplica sin la señal. Espera la señal.

Leak abierto: corre en `leak-abierto`.

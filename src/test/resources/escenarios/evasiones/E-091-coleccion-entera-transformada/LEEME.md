# evasiones/E-091-coleccion-entera-transformada

Detectada en la corrida simulada de la Fase 6 (`lab/corridas/2026-12-12-R-01-R-04-simulada/`). Toda la colección propia, transformada elemento por elemento y devuelta: no descarta ningún elemento, así que es el estado entero con otra forma.

Tramo 8b (D-148, D-150):

- Paso 6: la transformación con un cálculo (`libro -> libro + " x " + cantidades.get(libro)`) se aplica con la señal `DISGUISED_ACCESSOR/WHOLE_STATE_MAPPED` (`human_review`): distinguirla de un cálculo legítimo por elemento es heurístico.
- Paso 7: la conversión a texto sin cálculo (`libro -> libro.toString()`) es un getter: `PRECONDITION_FAILED/ACCESSOR`.
- Paso 8: la salida que nombra el `required`: pedirle al carrito el comportamiento que buscaba quien iba a recorrer la lista.

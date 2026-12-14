# evasiones/E-108-implementador-dto-con-relleno

E-108 (Fase 9a): el getter con relleno a través de una operación del value object (`return monto.sumar(Dinero.CERO);`).

Bloqueada en el tramo 8b (D-149): la procedencia pliega el neutro del dominio por convención de nombres, como ya
hacía con `add(ZERO)` y `multiply(ONE)`: `sumar`/`restar`/`mas`/`menos` con un `CERO`, y `por`/`multiplicar`/
`dividir`/`divididoPor`/`multiplicadoPor` con un `UNO`. El paso 4 se rechaza con `PRECONDITION_FAILED/ACCESSOR`.

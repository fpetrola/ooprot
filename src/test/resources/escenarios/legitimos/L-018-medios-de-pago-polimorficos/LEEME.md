# legitimos/L-018-medios-de-pago-polimorficos

L-018 (Fase 9a): R-06 (`lab/requerimientos/R-06-medios-de-pago.md`) resuelto con polimorfismo simple. El rol
`MedioDePago` (`admite(Dinero)`, `pagar(Dinero)`) con tres implementadores:

- `Tarjeta`: se crea con sus dos mensajes (crédito con límite) y `addImplementor` los adopta.
- `ValeDeRegalo`: un monto que se usa una sola vez; se crea sin mensajes y recibe los cuerpos con `addImplementor`.
- `SaldoAFavor`: lo acreditado, que se descuenta y no puede quedar negativo (la invariante de `Dinero`).

`Cliente` se crea con `medioPreferido: Tarjeta` y solo le envía mensajes del rol; `generalizeCollaborator` lo pasa a
`MedioDePago` sin tocar los puntos de llamada. Nadie pregunta qué medio es: cada uno decide si admite el pago y cómo
lo cobra. Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`).

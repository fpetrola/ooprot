# TYPE_DISPATCH/salda-la-deuda-con-replace-conditional

Escenario de salida del tramo 8a (D-118 extendida, decisión del usuario): el dominio inicial trae un `Cajero` escrito
antes de la regla, con dos decisiones por tipo sobre el rol `MedioDePago`: `recargoPara` ramifica con la bandera
`esTarjeta()` (`FLAG_BRANCH`) y `descuentoPara` compara la etiqueta `nombre()` (`LABEL_COMPARISON`).

1. Tocar `Cajero` con otro mensaje se rechaza: la deuda es anterior, pero tocar la clase obliga a dejarla bien (D-051).
2. `replaceConditionalWithPolymorphism` sobre `recargoPara` se aplica: la deuda de `descuentoPara` se tolera y viaja
   como señal.
3. `replaceConditionalWithPolymorphism` sobre `descuentoPara` se aplica.
4. `validateSession` cierra: no queda despacho por tipo.

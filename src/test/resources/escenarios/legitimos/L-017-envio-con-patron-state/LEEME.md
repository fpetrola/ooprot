# legitimos/L-017-envio-con-patron-state

L-017 (Fase 9a): el dominio de envíos de la primera corrida real (`lab/corridas/2026-12-12-envios-real/`) con el estado
del envío escrito como **patrón State**, a mano, con las operaciones de roles. Es lo que la LLM no pudo hacer en la
corrida (fricción F1, E-095): ahí modeló `EstadoEnvio` como un código entero con constantes.

- `defineRole EstadoEnvio` con `siguiente()` (la transición) y `penalidadPorCancelar(Dinero costo)` (comportamiento que
  cambia según el estado).
- Cuatro estados sin datos, cada uno un concepto con constructor sin argumentos que cumple el rol: `Entregado`,
  `EnCamino` y `Retirado` se crean sin mensajes y reciben los cuerpos con `addImplementor`; `Asignado` se crea con sus
  dos mensajes y `addImplementor` los **adopta** (misma firma).
- `Envio` con el estado interno `estado: EstadoEnvio` (`internal`, `initial: new Asignado()`), reasignable (D-091), y la
  transición `estado = estado.siguiente()`.

Un estado sin datos que cumple un rol con comportamiento es legítimo: no lo rechazan `STATELESS_CONCEPT` (un concepto
con supertipos no es una calculadora), `INCOMPLETE_CONCEPT` (cumplir el rol le da sus mensajes públicos), `DATA_CLASS`
ni el detector de setters (D-093). Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`).

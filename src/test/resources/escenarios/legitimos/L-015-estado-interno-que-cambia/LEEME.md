# legitimos/L-015-estado-interno-que-cambia

L-015 (E-093 cerrada, decisión del usuario D-091): un concepto cambia su estado propio reemplazándolo por un valor nuevo que calcula (`Cuenta.depositar(dinero) { saldo = saldo.sumar(dinero); }`). El estado interno con `initial` se genera sin `final` para eso; las colecciones internas, los colaboradores de constructor y los campos de los value objects siguen `final`. Vecinos rechazados: el setter (`cambiarSaldo(Dinero otro) { saldo = otro; }`, `ACCESSOR`), asignar el campo de otra instancia (`BODY_SUBSET/FOREIGN_FIELD_ASSIGNMENT`) y reasignar un colaborador de constructor (`COMPILE_FAILED`), en `DefineConceptTest`.

Antes era el escenario abierto de E-093 (`evasiones/E-093-estado-interno-que-no-puede-cambiar/`). Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

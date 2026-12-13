# legitimos/L-022-isbn-y-email-como-atributos-de-conceptos

L-022 (Fase 7, vecinos de E-001, E-002 y E-090 escritos antes de la regla): `Isbn` con dígito verificador como atributo de un `Libro` que es concepto (tiene nombre de identificador, pero no es ficha opaca y solo lo guarda su dueño); `Map<Libro, Dinero>` con `Libro` concepto (clave por referencia); y un `Email` con comportamiento que guardan dos conceptos (`Cliente.email`, `Pedido.contacto`): un value object compartido con comportamiento no es una referencia por valor.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

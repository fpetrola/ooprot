# legitimos/L-021-estado-con-datos-construido-por-la-transicion

L-021 (Fase 7, vecino de E-101, D-126): `Pedido.recibir(Firma firma) { estado = new Entregado(firma); }`. El campo es del rol `EstadoDePedido` y se construye otro tipo, un estado con sus datos: el concepto decide a qué estado pasa con lo que ocurrió (la firma). No es el setter de E-101 (`estado = new Estado(nombre)`, con el tipo del campo y el parámetro tal cual).

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

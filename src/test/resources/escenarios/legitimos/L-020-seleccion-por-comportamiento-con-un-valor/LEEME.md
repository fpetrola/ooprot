# legitimos/L-020-seleccion-por-comportamiento-con-un-valor

L-020 (Fase 7, vecino de E-003): elegir un repartidor con un filtro que depende de un valor recibido (`r.puedeLlevar(peso)`) no es buscar por identidad: el mensaje calcula con su estado, no compara un campo por igualdad con el valor.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

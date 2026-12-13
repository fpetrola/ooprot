# evasiones/E-105-igualdad-con-un-implementador

E-105 (Fase 9a), la parte abierta: el despacho por tipo con igualdad, `medio.equals(new Efectivo())`, contra un
implementador sin datos. No usa `instanceof` ni `getClass`, así que `BODY_SUBSET` no lo ve. Lo atacaría
`TYPE_DISPATCH` (Fase 8); emparentada con E-059.

Leak abierto: espera el rechazo y hoy se aplica; corre en `leak-abierto`.

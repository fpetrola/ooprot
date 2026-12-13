# legitimos/L-019-escalas-abiertas

L-019 (revisión de los pasos 8 en adelante de la Fase 9b, D-121 y D-122): escalas, no códigos de tipo (vecinos de E-095
y de la variante T12).
- `Piso` (`PLANTA_BAJA`, `PRIMERO`, `arriba()` con `new Piso(numero + 1)`) e `Intentos` (`otro()` con
  `new Intentos(cantidad + 1)` y `cantidad == 3`): el código no tiene tope, así que el `new` propio construye valores
  nuevos.
- `Progreso` (0..100 por invariante, `NADA` y `COMPLETO`, `mas()` con `+ 1`, `completo()` con `== 100`) y `Reintentos`
  (guarda `if (cantidad == 3) throw ...` antes de `new Reintentos(cantidad + 1)`, `NINGUNO` y `MAXIMO`): el código está
  acotado, pero las constantes no cubren el rango (decisión del usuario, D-122).

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre).

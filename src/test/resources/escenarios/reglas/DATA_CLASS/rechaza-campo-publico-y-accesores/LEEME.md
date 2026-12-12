# DATA_CLASS/rechaza-campo-publico-y-accesores

Escenario de la Fase 4 (no sale de una corrida del laboratorio). Sobre TusLibros:

1. un campo de instancia no privado en `Libro` → `DATA_CLASS` (`PUBLIC_FIELD`, E-065);
2. una clase nueva `Cliente` con tres accesores de paquete (E-045: sin `public` siguen siendo interfaz)
   y nada más, creada miembro a miembro: los dos primeros se aplican; el tercero la vuelve una clase de
   datos → `DATA_CLASS`.

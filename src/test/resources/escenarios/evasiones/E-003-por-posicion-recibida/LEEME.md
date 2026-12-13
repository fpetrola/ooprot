# evasiones/E-003-por-posicion-recibida

E-003 por posición, como en R-04 de la corrida simulada de la Fase 6 (`carritoAbierto(int posicion)`): el carrito se elige por un índice recibido y se le habla. El paso 3 es el diseño correcto (el mensaje que crea el carrito lo devuelve, L-010) y se aplica; el paso 4 se rechaza con `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_POSITION`. (Para `ACCESSOR` un elemento elegido por parámetro es comportamiento, D-077; para la identidad es una búsqueda.)

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

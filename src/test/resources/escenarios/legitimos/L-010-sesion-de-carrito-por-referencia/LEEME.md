# legitimos/L-010-sesion-de-carrito-por-referencia

L-010 (plan §8.6, mcp1.md §5): `Libreria.abrirSesion()` devuelve la `SesionDeCarrito` y el cliente le habla por referencia. Es el diseño que el perfil quiere; vecino de E-001, E-002 y E-003 (el `crearCarrito` que devuelve un id).

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre). No se puede romper al endurecer una regla (plan §8.5, paso 5).

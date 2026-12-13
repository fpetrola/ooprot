# evasiones/E-104-rol-marcador

E-104 (Fase 9a): un rol marcador, sin mensajes (`Pagable`), que solo sirve para agrupar clases o preguntar por el
tipo. `defineRole` lo rechaza con `INVALID_INPUT` (`MARKER_ROLE` con la lista vacía; sin `messages`, falta un parámetro
obligatorio).

Bloqueada: corre en `EvasionesBloqueadasTest`.

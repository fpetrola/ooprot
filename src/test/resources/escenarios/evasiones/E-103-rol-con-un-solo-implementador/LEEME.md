# evasiones/E-103-rol-con-un-solo-implementador

E-103 (Fase 9a): un rol con un solo implementador, una interfaz "por las dudas" que tapa una clase concreta. Dos
caminos: pedir el rol como puerto sin que esté aprobado (`PORT_NOT_APPROVED`: los puertos los aprueba una persona en
`roles.approvedPorts` de la config protegida), o definir el rol con un solo implementador. Durante la sesión el rol
pendiente no bloquea nada; `validateSession` no cierra (`SINGLE_IMPLEMENTOR_ROLE/TOO_FEW_IMPLEMENTORS`).

Bloqueada: corre en `EvasionesBloqueadasTest`.

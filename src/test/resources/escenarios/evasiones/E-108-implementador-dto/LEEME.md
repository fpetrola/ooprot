# evasiones/E-108-implementador-dto

E-108 (Fase 9a), la parte bloqueada: implementadores que son DTO, cuyo cumplimiento del rol es devolver su campo
(`return monto;`). `addImplementor` revisa las implementaciones nuevas y las adoptadas con la misma detección de
accesores que `defineMessage` (`PRECONDITION_FAILED/ACCESSOR`); el getter ya escrito en `defineConcept` también se
rechaza.

Bloqueada: corre en `EvasionesBloqueadasTest`.

# evasiones/E-105-despacho-por-tipo-sobre-el-rol

E-105 (Fase 9a), la parte bloqueada: despachar por el implementador concreto de un rol (`medio instanceof Tarjeta`,
`switch (medio) { case Tarjeta tarjeta -> ... }`, `medio.getClass() == Tarjeta.class`). Lo rechaza `BODY_SUBSET`
(`INSTANCEOF`, `TYPE_PATTERN`, `GET_CLASS`), que ya existía. Mandarle al rol el mensaje que varía se aplica y la
sesión cierra.

Bloqueada: corre en `EvasionesBloqueadasTest`.

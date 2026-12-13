# evasiones/E-110-getter-de-rol-con-tipo-escrito-de-otra-forma

E-110 (revisión de la Fase 9a): `ROLE_ACCESSOR` comparaba el tipo de retorno como texto, así que pasaban
`java.lang.Double`, `Optional<String>`, `List<String>`, `java.time.LocalDate`, `boolean[]` y `Comparable<?>`. Ahora se
mira la forma del tipo (D-103): solo pasan `void`, `boolean` y un tipo simple del dominio.

Bloqueada: corre en `EvasionesBloqueadasTest`.

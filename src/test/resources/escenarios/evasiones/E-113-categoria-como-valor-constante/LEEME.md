# evasiones/E-113-categoria-como-valor-constante

E-113 (revisión de la Fase 9a): la etiqueta de tipo como value object constante. El rol devuelve una `Categoria`
(un value object del dominio, que `ROLE_ACCESSOR` acepta), cada implementador contesta con su constante
(`Categoria.TARJETA`) y la `Caja` decide con `medio.categoria().equals(Categoria.TARJETA)`. Espera el rechazo del
despacho (`TYPE_DISPATCH`, Fase 8).

Leak abierto: corre en `leak-abierto`.

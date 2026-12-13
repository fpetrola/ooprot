# evasiones/E-095-codigo-de-tipo-con-fabrica

E-095, la parte abierta: el mismo `EstadoEnvio` con una fábrica `enEtapa(int)` que construye el código desde un parámetro. El conjunto deja de ser cerrado para la regla (hay una instanciación fuera de las constantes) y `TYPE_CODE` no lo ve (desde el paso 8 de la Fase 9b espera el rechazo con `TYPE_CODE`, que hoy no llega). Es la evasión más barata declarada en la ficha de la regla; la ataca `TYPE_DISPATCH` (Fase 8).

Hoy se aplica: corre en `LeaksAbiertosTest` (grupo `leak-abierto`), rojo a propósito.

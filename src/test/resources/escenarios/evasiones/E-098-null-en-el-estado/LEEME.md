# evasiones/E-098-null-en-el-estado

E-098 (revisión de la Fase 6, guion `rev/s60.py`): con el estado interno reasignable (D-091), `void anular() { estado = null; }` se aplicaba. Desde D-093 `BODY_SUBSET/NULL_VALUE` mira también el null que se guarda en un campo propio, envuelto (`(Estado) null`, ternario) o por una local.

Bloqueado: corre en `EvasionesBloqueadasTest`.

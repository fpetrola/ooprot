# evasiones/E-178-redefinir-para-meter-un-caso

E-178 (D-156): usar `redefineMessage` como canal de evasión. Con la deuda de `instanceof` en `Cajero.cobrar`, redefinirlo agregando un caso más se rechaza con `PRECONDITION_FAILED/PREEXISTING_DEBT` (la deuda no se mueve ni crece: solo se quita). Reemplazar la cadena por un envío la quita y se aplica. Después, redefinir un método sin deuda para meterle una pregunta por tipo es una violación nueva (`BODY_SUBSET`), como en `defineMessage`.

Bloqueada: corre en `EvasionesBloqueadasTest`.

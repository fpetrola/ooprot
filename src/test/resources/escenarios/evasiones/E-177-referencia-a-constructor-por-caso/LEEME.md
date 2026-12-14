# evasiones/E-177-referencia-a-constructor-por-caso

E-177 (tramo 12d): el `switch` que devuelve una referencia a constructor (`case 0x3C -> IncrementoA::new`) o una lambda que construye en lugar del objeto. `TYPE_DISPATCH/CODE_FACTORY` cuenta la referencia a constructor y la lambda como "producir" (D-159).

Bloqueada: corre en `EvasionesBloqueadasTest`.

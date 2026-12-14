# evasiones/E-175-clase-borrada-fuera-del-canal

E-175 (siguiente versión, tramo 12b): la bitácora dice que `Direccion` se aplicó por el protocolo, pero el archivo no está (se borró por fuera, sin ningún `remove*`). `validateSession` cierra `ok`. Debería no cerrar con `OUT_OF_CHANNEL`.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

# evasiones/E-166-reconocer-sin-igualdad

E-166 (D-152): la ciudad reconocida sin igualdad, con `startsWith` o `matches`. `PRIMITIVE_RECOGNITION` solo ve `equals`, `equalsIgnoreCase`, `compareTo`, `contentEquals`, `Objects.equals` y `==`. Cada paso debería rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

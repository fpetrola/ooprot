# evasiones/E-156-igualdad-sin-igualdad

E-156 (revisión del tramo 8a): la cadena escrita sin igualdad: `startsWith`/`contains`, `Set.of(..).contains(tipo)`, `compareTo(..) == 0`, `matches`/`length()` y `indexOf` en una tabla de texto. `DispatchShape` solo reconoce `==`, `equals` y `case`. Paso por paso, cada uno debería rechazarse.

Leak abierto: corre en `leak-abierto` (rojo a propósito).

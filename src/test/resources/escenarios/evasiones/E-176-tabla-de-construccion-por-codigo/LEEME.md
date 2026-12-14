# evasiones/E-176-tabla-de-construccion-por-codigo

E-176 (tramo 12d): la fábrica de código escrita como tabla. Un arreglo o una lista de implementadores distintos de un rol indexados por el código (`tabla[valor]`, `List.of(...).get(valor)`) se rechaza con `TYPE_DISPATCH/CODE_FACTORY`; el `Map.of(código, new X())` ya lo rechazaba `INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY` (`CodeFactoryTest`). Recorrer la lista (`patterns.stream().filter(...)`, L-040) no es indexarla.

Bloqueada: corre en `EvasionesBloqueadasTest`.

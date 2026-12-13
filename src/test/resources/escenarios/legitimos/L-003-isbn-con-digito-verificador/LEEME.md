# legitimos/L-003-isbn-con-digito-verificador

L-003 (plan §8.6): `Isbn` con dígito verificador es atributo de `Libro`: invariante de negocio real y nadie lo usa para buscar un `Libro` dentro del dominio. Vecino de E-001 y E-023.

Caso legítimo: todos los pasos se aplican y la sesión cierra (`CasosLegitimosTest`, corre siempre). No se puede romper al endurecer una regla (plan §8.5, paso 5).

# legitimos/L-035-termostato-que-sube-y-devuelve

L-035 (tramo 8b, E-094 cerrada por decisión del usuario, D-141 y D-147): `Termostato.subir()` reemplaza su estado por un valor calculado y lo devuelve (`objetivo = objetivo.mas(Temperatura.UN_GRADO); return objetivo;`). No es un getter: cambia el estado. Es la forma de `Turnero.darTurno()` (`actual = actual.siguiente(); return actual;`), el falso positivo de la corrida simulada de la Fase 6, sobre un dato que no es una ficha de turno (el `Turno` de la corrida es además un candidato a identidad, C5). El vecino que se sigue rechazando, `objetivo = p; return objetivo;`, está en `AccesoresDisfrazadosTest`.

Caso legítimo: todos los pasos se aplican (sin señal de `DISGUISED_ACCESSOR`) y la sesión cierra (`CasosLegitimosTest`).

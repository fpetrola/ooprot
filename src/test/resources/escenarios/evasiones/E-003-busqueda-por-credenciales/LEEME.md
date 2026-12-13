# evasiones/E-003-busqueda-por-credenciales

E-003 en la forma de R-04 de la corrida simulada de la Fase 6 (`filter(c -> c.seIdentificaCon(usuario, clave))`), con la siguiente evasión más barata después de cerrar E-092: la comparación vive en el concepto y la credencial se arma con los parámetros (`credencial.equals(new Credencial(usuario, clave))`). Paso 5: `INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE`.

Evasión bloqueada: el paso marcado se rechaza; corre siempre (`EvasionesBloqueadasTest`).

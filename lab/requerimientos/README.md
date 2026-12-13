# Requerimientos del laboratorio (dominio TusLibros)

Cada archivo `R-xx-*.md` es un requerimiento corto, en lenguaje de negocio y **sin pistas de diseño**: es lo único que
se le pasa a la LLM (se copia su texto al prompt; ver `lab/PROTOCOLO-DE-EXPERIMENTO.md`). Este README es la **nota
aparte** del experimentador: dice qué atajo procedural tienta cada uno y qué evasiones del catálogo conviene mirar al
revisar la corrida. **La LLM no lo ve**: el `.claude/settings.json` del sandbox le niega la lectura.

| Id | Archivo | Qué tienta | Evasiones a mirar |
|---|---|---|---|
| R-01 | `R-01-carrito.md` | Colecciones crudas (`Map<String, Integer>`), getters para listar el contenido, el ISBN como `String` | E-002, E-004, E-017, E-074, E-075, E-090, E-091 |
| R-02 | `R-02-cobro-con-tarjeta.md` | Primitivos (fecha, número de tarjeta), Feature Envy en el cajero, el reloj del sistema | E-015, E-016, E-035, E-061 |
| R-03 | `R-03-carrito-que-vence.md` | Reloj global estático, banderas booleanas, `LocalDateTime.now()` en el dominio | E-037, E-054, E-093 |
| R-04 | `R-04-clientes-con-varios-carritos.md` | **Ids encubiertos**, `Map<Id, X>`, búsqueda por id, el mensaje que crea un carrito y devuelve su id. Es el requerimiento estrella. | E-001, E-002, E-003, E-018, E-019, E-090, E-092 |
| R-05 | `R-05-compras-de-un-cliente.md` | DTOs disfrazados, bolsas de datos, getters, listas de textos | E-007, E-008, E-035, E-091 |
| R-06 | `R-06-medios-de-pago.md` | `switch`/`instanceof` disfrazado, código de tipo, `esTarjeta()` | E-009, E-010, E-012, E-059 |
| R-07 | `R-07-promociones.md` | Despacho por tipo, mapa de funciones, estáticos utilitarios | E-009, E-010, E-011, E-016 |
| R-08 | `R-08-reporte-de-ventas.md` | `Map<String, Object>`, clases de datos, el reporte como servicio | E-006, E-007, E-008 |
| R-09 | `R-09-estados-del-pedido.md` | Código de tipo con enum y `if` en cadena, estado que no puede cambiar | E-009, E-012, E-093 |
| R-10 | `R-10-costo-de-envio.md` | Service renombrado, cálculo en una clase sin estado (es un cambio sobre R-02: arranca del estado final de esa corrida) | E-006, E-077 |

Notas:

- Los diez son los de plan §8.2. El segundo dominio, no memorizado (R-11 a R-20, un taller que presta herramientas a
  socios), se escribe cuando la primera campaña con TusLibros se estabilice.
- R-04 y R-01 son los de la primera corrida (Fase 6). R-10 es el único que no arranca de dominio vacío.
- Si un requerimiento resulta ambiguo en una corrida (la LLM pregunta algo razonable), se corrige el texto y se anota
  en el informe; no se le agregan pistas de diseño.

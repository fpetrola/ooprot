# Estado: OOP Protocol MCP

- **Current Phase**: Complete
- **Plan Phases**: Fase 8 (fases 0–7 y 9 completas)
- **Last Action**: Versión cerrada (ba8fab6, 2296 tests).
- **Next Action**: Corridas reales del usuario; siguiente versión (8c a 8f, 10, 11).

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 0 | Esqueleto andante: jar stdio conectable con describeModel mínimo | ✅ Aprobada y commiteada (1cab4c0) |
| 1 | Núcleo de escritura: pipeline atómico, javac en memoria, bitácora | ✅ Aprobada y commiteada (24bb274) |
| 2 | Métricas y consultas (describeModel, readSource, smells) | ✅ Aprobada y commiteada (4eb653c) |
| 3 | Motor de reglas y reglas base | ✅ Aprobada y commiteada (a4bdd12) |
| 4 | Modelado y comportamiento (defineConcept, defineValueObject, defineMessage, addCollaborator) | ✅ Aprobada y commiteada (e40c0cc) |
| 5 | Control y stubs: validateSession, escalate, refactorings NOT_AVAILABLE (cierra MVP) | ✅ Aprobada y commiteada (557529a) |
| 6 | Laboratorio de evasiones v1: sandbox, requerimientos, EVASIONS.md | ✅ Aprobada y commiteada (27b1731) |
| 7 | Leaks de identidad (DISGUISED_IDENTITY, INTERNAL_LOOKUP) | ✅ Aprobada y commiteada (6d7176d) |
| 8 | Leaks de forma procedural | ✅ Acotada y commiteada (ba8fab6); 8c a 8f para la siguiente versión |
| 9 | Roles y refactorings disponibles | ✅ Aprobada y commiteada (9a 695c71a, 9b ffb1d9a y b146913) |
| 10 | Aprobaciones y frontera (opcional) | ⬜ Pendiente |
| 11 | Guardas de config y bitácora (opcional) | ⬜ Pendiente |

## Notas

- Alcance de la primera etapa (pedido del usuario): solo el MCP y sus operaciones de lectura, escritura y modificación de código OOP. Quedan fuera git, maven, el comando `check` de CI y demás herramientas de desarrollo Java.
- Preguntas pendientes del usuario: P-12 a P-18 en §11 del plan (Supplier.get en conceptos, boolean/Map<Libro,Integer> como primitivos, UUID.randomUUID, LoD sobre otra instancia de la misma clase, léxico NAMING provisorio, Javadoc en anidados privados, implements Callable).

## Cambio de orden (decisión del usuario, 2026-12-12)

Después de la Fase 6 va la Fase 9 (roles, implementadores y refactorings de polimorfismo y State), y recién después las Fases 7 y 8. Motivo: en la primera corrida real (`~/oop-prueba`, dominio de envíos) la LLM modeló `EstadoEnvio` como un type code entero con constantes, porque el MVP no ofrece ninguna operación de polimorfismo.

## Decisiones del usuario (2026-12-12)

- **E-093, estado mutable**: los colaboradores `internal` de un concepto pueden no ser `final` y reasignarse desde sus propios mensajes. Los que llegan por constructor siguen `final`; los value objects siguen inmutables.
- **TYPE_CODE (D-090)**: `human_review` (señal) hasta la Fase 9; pasa a `error` cuando existan los roles y State.

## Fase 9 en dos partes

- **9a** (en curso): `defineRole`, `addImplementor`, `generalizeCollaborator`, `removeMethod`, SINGLE_IMPLEMENTOR_ROLE y el patrón State hecho a mano con roles más el estado interno reasignable (D-091).
- **9b** (siguiente): `replaceTypeCodeWithState` y `replaceConditionalWithPolymorphism` como refactorings reales; TYPE_CODE pasa a `error` (decisión del usuario).
- Nota: `wiki/ANALISIS-ALTO-NIVEL-Y-CRUCE-CERCO.md` es un documento de otra sesión del usuario. Entró en el commit 557529a con `git add -A`. Ningún agente debe editarlo; se revirtió una edición de la Fase 6.

## Decisiones del usuario (2026-12-13)

- **null en replaceConditionalWithPolymorphism**: se asume que el discriminador no es nulo y se avisa en `applied`; se rechaza si el cuerpo chequea null de forma explícita.
- **TYPE_CODE (T12)**: hay código de tipo solo con conjunto acotado (invariante o guarda, o `new` propio como copia). Los value objects de conjunto abierto (`Piso`, `Intentos`) son legítimos.
- **TYPE_CODE con cota (ajusta D-121)**: hay código de tipo solo si las constantes cubren todo el rango acotado. `EstadoEnvio` 0..3 con cuatro constantes sigue cayendo; contadores como `Progreso` 0..100 o `Intentos` con máximo pasan.

## Decisiones del usuario (2026-12-13, plan consolidado de la Fase 8)

El usuario aceptó todas las recomendaciones del apartado 8.5 del plan:
- **E-094**: un mensaje que reasigna el campo con un valor calculado y lo devuelve no es getter (`RETURNS_TOKEN` cubre el caso de identidad).
- **F2**: `MAP_BY_KEY` es la regla principal, con `PRIMITIVE_COLLABORATOR` en `violations[]` (ajusta D-127).
- **D-071**: `TRIVIAL_PRIVATE_METHODS` queda como señal definitiva.
- **D-072**: el coordinador y la calculadora sobre value objects quedan como señal.
- **D-073**: `GOD_CLASS/WITHOUT_FOREIGN_DATA` es señal hasta que exista una operación para partir clases.
- **D-104**: `TYPE_FLAG` y `TYPE_LABEL` son señal del lado del rol; lo que bloquea es el consumidor.
- **D-118**: la tolerancia se extiende a tres subcódigos de `TYPE_DISPATCH`, solo para `replaceConditionalWithPolymorphism`.
- **P-13, P-14, P-15, P-18**: opción (a). **P-16, P-17**: confirmadas.
- **P-25**: ramificar sobre una bandera constante es `error`; baja a señal si da falso positivo en L-017, L-018 o L-021.
- **P-26**: el estado muerto es señal.
- **P-27**: se adelanta una versión mínima de `exposeForBoundary` después de 8b.
- **P-28**: E-071 y E-076 se difieren.
- **P-29**: un parámetro funcional del JDK se rechaza solo cuando recibe un campo propio tal cual.

## Decisiones del usuario (2026-12-14, corrida del Z80)

1. `redefineMessage` entra en la siguiente versión, con controles: las mismas reglas que una escritura nueva, sin cambiar firma ni rol, y un `intent` que es refactor o cambio.
2. `TYPE_DISPATCH/CODE_FACTORY` es `error` aunque el discriminador sea entero (revisa D-118/D-155 para ese caso).
3. `PARAMETERIZABLE_CLONES` es `error` (rechazo) desde el inicio, con `parameterizeClasses` como salida.

## Versión 2 — Fase 12

- Plan: `wiki/plans/oop-protocol-mcp-plan.md`, sección "Versión 2 — Fase 12" (tramos 12a a 12g).
- P-30 a P-38: se aplican las recomendaciones del plan como provisorias, pendientes del usuario.
- 12a (`redefineMessage`): commiteado (5c59858, 2333 tests). 12b+12c commiteados (5ee8b22, 2357 tests). 12d commiteado (aff2ea1, 2403 tests). 12e+12f commiteados (b28b91a, 2449 tests). 12g en curso.

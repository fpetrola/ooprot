# Estado: OOP Protocol MCP

- **Current Phase**: Implementation
- **Plan Phases**: Fase 9 (adelantada) de 0–11
- **Last Action**: Revisión de los pasos 1–7 de la 9b: NEEDS_REVISION (3 críticos: el refactoring cambia el comportamiento con estado reasignado a mitad del método, con igualdad por valor y con plegado entero; 2 mayores).
- **Next Action**: mad-hatter corrige; reverificación con el arnés diferencial del revisor; commit; después los pasos 8 en adelante.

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
| 7 | Leaks de identidad (DISGUISED_IDENTITY, INTERNAL_LOOKUP) | ⬜ Pendiente |
| 8 | Leaks de forma procedural | ⬜ Pendiente |
| 9 | Roles y refactorings disponibles | ⚠️ 9a commiteada (695c71a); 9b pasos 1–7 necesitan revisión — corrigiendo (adelantada) |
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

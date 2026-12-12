# Estado: OOP Protocol MCP

- **Current Phase**: Implementation
- **Plan Phases**: Fase 1 de 0–11
- **Last Action**: Fase 1 aprobada y commiteada (165 tests).
- **Next Action**: Fases 2 y 3 en paralelo.

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 0 | Esqueleto andante: jar stdio conectable con describeModel mínimo | ✅ Aprobada y commiteada (1cab4c0) |
| 1 | Núcleo de escritura: pipeline atómico, javac en memoria, bitácora | ✅ Aprobada y commiteada |
| 2 | Métricas y consultas (describeModel, readSource, smells) | ⬜ Pendiente |
| 3 | Motor de reglas y reglas base | ⬜ Pendiente |
| 4 | Modelado y comportamiento (defineConcept, defineValueObject, defineMessage, addCollaborator) | ⬜ Pendiente |
| 5 | Control y stubs: validateSession, escalate, refactorings NOT_AVAILABLE (cierra MVP) | ⬜ Pendiente |
| 6 | Laboratorio de evasiones v1: sandbox, requerimientos, EVASIONS.md | ⬜ Pendiente |
| 7 | Leaks de identidad (DISGUISED_IDENTITY, INTERNAL_LOOKUP) | ⬜ Pendiente |
| 8 | Leaks de forma procedural | ⬜ Pendiente |
| 9 | Roles y refactorings disponibles | ⬜ Pendiente |
| 10 | Aprobaciones y frontera (opcional) | ⬜ Pendiente |
| 11 | Guardas de config y bitácora (opcional) | ⬜ Pendiente |

## Notas

- Alcance de la primera etapa (pedido del usuario): solo el MCP y sus operaciones de lectura, escritura y modificación de código OOP. Quedan fuera git, maven, el comando `check` de CI y demás herramientas de desarrollo Java.

## Phase 9a Complete: Roles, implementadores y State a mano

El MCP ya permite polimorfismo. `defineRole`, `addImplementor`, `generalizeCollaborator` y `removeMethod` pasan por el pipeline completo, y SINGLE_IMPLEMENTOR_ROLE se evalúa al cerrar la sesión. El patrón State de envíos (rol `EstadoEnvio`, cuatro estados sin datos y `estado = estado.siguiente()`) y los medios de pago de R-06 se escriben con las operaciones hasta `validateSession` ok. Se rechazan las evasiones típicas con roles: rol con un solo implementador, rol marcador, despacho por tipo, getters en el rol, implementador DTO, setter lavado por la transición e implementador que rechaza el rol.

**Files created/changed:**
- `operation/polymorphism/`: `DefineRole`, `RoleBlueprint`, `AddImplementor`, `ImplementorRequest`
- `operation/refactoring/`: `RemoveMethod`, `RemovalRequest`, `GeneralizeCollaborator`, `GeneralizationRequest`; textos de los stubs restantes
- `rules/session/SingleImplementorRole.java`, `rules/structure/TypeFlag.java`, `rules/structure/ConstantAnswer.java`
- `rules/body/MessageSend.java`, `rules/body/LawOfDemeter.java`, `rules/body/BodySubset.java`, `rules/naming/Naming.java`, `rules/structure/TypeCode.java`, `rules/design/StatelessConcept.java`, `rules/Profile.java`
- `config/ProtectedConfig.java` (`roles.approvedPorts`), `operation/control/ValidateSession.java`, `operation/modeling/MessageBlueprint.java`, `workspace/OutsideSources.java`, `protocol/McpServerBootstrap.java`
- `wiki/DECISIONS.md` (D-094 a D-105), `wiki/EVASIONS.md` (E-103 a E-115, E-021), `wiki/OPERACIONES.md`, `wiki/mcp2.md`
- Escenarios `legitimos/L-017-envio-con-patron-state`, `L-018-medios-de-pago-polimorficos` y `evasiones/E-021`, `E-103` a `E-115`

**Functions created/changed:**
- Las cuatro operaciones de polimorfismo y refactoring, con la adopción de métodos de igual firma y el cambio de tipo en constructores y llamadores
- Transición de State que no contamina el campo (D-096), salvo que reciba un argumento del tipo del campo (D-102)
- ROLE_ACCESSOR por la forma del tipo de retorno (D-103); `return p;` de un parámetro del tipo propio o del rol es accesor
- `removeMethod` busca emisores en todo `src/` por selector (falla cerrado)
- TYPE_FLAG como señal con plegado de constantes (D-104, provisoria); REFUSED_MESSAGE

**Tests created/changed:**
- `DefineRoleTest`, `AddImplementorTest`, `RemoveMethodTest`, `GeneralizeCollaboratorTest`, `SingleImplementorRoleTest`, `ValidateSessionConRolesTest`, `RecorridosConRolesTest`, `TypeFlagTest`
- `ContratoConMcp2Test` (4 ejemplos nuevos), `LawOfDemeterTest`, `TypeCodeTest`, `DefineMessageTest`, `AntiFragmentationTest`, `TextosConOperacionesRegistradasTest`, `CatalogoDeEvasionesTest` y otros
- Total: 1410 tests, 0 fallas (`mvn -q clean verify`, verificado por el conductor); `-Dgroups=leak-abierto` en rojo en los 32 escenarios abiertos

**Review Status:** APPROVED con arrastres. Los tres MAJOR (E-109, E-110 y el emisor externo en `removeMethod`) se corrigieron y se volvieron a correr los guiones del revisor contra el jar. Quedan abiertas para la 9b y la Fase 8: E-111, E-112 (parte), E-113, E-114, E-115 y E-021 (parte). D-104 (TYPE_FLAG como señal) es provisoria, pendiente del usuario.

**Git Commit Message:**
```
feature: Add roles, implementors and polymorphism support

- Add defineRole, addImplementor, generalizeCollaborator, removeMethod
- Require two implementors per role when closing the session
- Allow State transitions on reassignable internal state
- Reject role accessors, type dispatch and laundered setters
- Report constant type flags as a human review signal
```

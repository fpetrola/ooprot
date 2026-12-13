package com.github.fpetrola.ooprot.operation.polymorphism;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.operation.modeling.MessageBlueprint;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code defineRole} (Fase 9): crea un rol, una interfaz con su responsabilidad y las firmas de sus mensajes. Necesita
 * al menos dos implementadores al cerrar la sesión ({@code SINGLE_IMPLEMENTOR_ROLE}), salvo que sea un puerto aprobado
 * ({@code roles.approvedPorts}); pedirlo como puerto sin aprobación es {@code PORT_NOT_APPROVED}. El nombre y la
 * responsabilidad los juzga {@code NAMING} (sin prefijo {@code I} ni sufijo {@code Impl}); los selectores,
 * {@code RESERVED_SELECTOR}; los tipos, javac.
 */
public final class DefineRole implements WriteOperation<RoleBlueprint> {

    private static final OperationId NAME = new OperationId("defineRole");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("name", "Nombre del rol: el papel que cumplen sus implementadores (sin prefijo I ni sufijo"
                    + " Impl).")
            .withRequiredText("responsibility", "Una oración corta, sin conectores: qué saben hacer los que cumplen el rol.")
            .withRequiredObjectList("messages", "Mensajes {selector, params, returnType}: al menos uno, sin cuerpo y sin"
                    + " repetir selector.", MessageBlueprint.SIGNATURE)
            .withOptionalFlag("port", "true para un puerto (rol hacia el exterior); tiene que estar en roles.approvedPorts.")
            .withOptionalText("package", "Subpaquete del dominio (por defecto, el paquete de dominio).");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Crea un rol (interfaz). Necesita al menos 2 implementadores, salvo que sea un"
                + " puerto aprobado (roles.approvedPorts).", PARAMETERS);
    }

    @Override
    public RoleBlueprint parse(OperationRequest request, SnippetParser parser) {
        return RoleBlueprint.from(request, parser);
    }

    @Override
    public List<Precondition<RoleBlueprint>> preconditions() {
        return List.of((role, snapshot) -> role.verifyTarget(snapshot),
                (role, snapshot) -> role.verifyPort(snapshot),
                (role, snapshot) -> role.verifyNoAccessors(snapshot));
    }

    @Override
    public ChangeSet transform(RoleBlueprint role, DomainSnapshot snapshot) {
        return role.transform(snapshot);
    }
}

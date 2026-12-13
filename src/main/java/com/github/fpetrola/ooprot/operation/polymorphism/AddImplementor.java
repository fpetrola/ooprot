package com.github.fpetrola.ooprot.operation.polymorphism;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code addImplementor} (Fase 9): hace que una clase cumpla un rol. Agrega {@code implements}, adopta los métodos que
 * la clase ya tiene con la misma firma y agrega, con {@code @Override}, los que faltan con los cuerpos dados. Los
 * cuerpos pasan por todas las reglas (las de cuerpo, como en {@code defineMessage}) y por javac. Completa un concepto
 * incompleto (un estado sin datos creado sin mensajes) y un rol pendiente. Las precondiciones se verifican en cadena:
 * cada una necesita que la anterior se cumpla (el rol y la clase existen antes de comparar sus mensajes).
 */
public final class AddImplementor implements WriteOperation<ImplementorRequest> {

    private static final OperationId NAME = new OperationId("addImplementor");

    private static final ParameterSpec IMPLEMENTATION = ParameterSpec.none()
            .withRequiredText("selector", "Selector de un mensaje del rol que la clase todavía no responde.")
            .withRequiredText("body", "Solo las sentencias del cuerpo; los parámetros se llaman como en el rol.");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("role", "Rol que la clase va a cumplir.")
            .withRequiredText("class", "Clase que cumple el rol.")
            .withOptionalObjectList("implementations", "Cuerpos {selector, body}: exactamente los mensajes del rol que la"
                    + " clase todavía no define (los que ya tiene con la misma firma se adoptan).", IMPLEMENTATION);

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Hace que una clase implemente un rol. Agrega cuerpos nuevos o adopta métodos"
                + " existentes de igual firma.", PARAMETERS);
    }

    @Override
    public ImplementorRequest parse(OperationRequest request, SnippetParser parser) {
        return ImplementorRequest.from(request, parser);
    }

    @Override
    public List<Precondition<ImplementorRequest>> preconditions() {
        return List.of((implementor, snapshot) -> implementor.verifyRole(snapshot)
                .or(() -> implementor.verifyImplementor(snapshot))
                .or(() -> implementor.verifyCoverage(snapshot))
                .or(() -> implementor.verifyBodies(snapshot)));
    }

    @Override
    public ChangeSet transform(ImplementorRequest implementor, DomainSnapshot snapshot) {
        return implementor.transform(snapshot);
    }
}

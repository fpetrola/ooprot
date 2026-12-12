package com.github.fpetrola.ooprot.operation.query;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.ClassSource;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.TypeInspector;

/**
 * El argumento {@code class} de una consulta: un nombre de clase simple (D-024) que además tiene que
 * estar en el dominio. Si no está (no existe o es de otro paquete del proyecto), la consulta rechaza
 * con {@code INVALID_INPUT}: el servidor solo lee el paquete de dominio.
 */
final class DomainClassArgument {

    private static final String ARGUMENT = "class";

    private final ClassName name;

    private DomainClassArgument(ClassName name) {
        this.name = name;
    }

    static DomainClassArgument parse(OperationRequest request, SnippetParser parser) {
        return new DomainClassArgument(parser.className(ARGUMENT, request.requiredText(ARGUMENT)));
    }

    String qualifiedIn(DomainSnapshot snapshot) {
        return snapshot.qualifiedNameOf(name).orElseThrow(this::notInDomain);
    }

    ClassSource sourceIn(DomainSnapshot snapshot) {
        return snapshot.sourceOf(name).orElseThrow(this::notInDomain);
    }

    <T> T inspectedIn(DomainSnapshot snapshot, TypeInspector<T> inspector) {
        return snapshot.inspect(name, inspector).orElseThrow(this::notInDomain);
    }

    List<Smell> smellsFrom(SmellDetector detector, DomainSnapshot snapshot) {
        return detector.detectIn(name, snapshot);
    }

    private RejectedException notInDomain() {
        return new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                        "La clase '" + name + "' no está en el paquete de dominio.")
                .withEvidence(Map.of("argument", ARGUMENT, "value", name.toString()))
                .requiring("Usar describeModel para ver las clases del dominio y reenviar con una de ellas.")
                .notValid("pedir clases fuera del paquete de dominio", "usar rutas o nombres calificados"));
    }
}

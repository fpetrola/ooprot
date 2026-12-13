package com.github.fpetrola.ooprot.rules.session;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.ModelRule;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;

/**
 * {@code SINGLE_IMPLEMENTOR_ROLE} (Fase 9, mcp2.md, Control): al cerrar la sesión, cada rol tiene al menos dos
 * implementadores en el dominio (clases, records o enums que lo nombran en {@code implements}), salvo que sea un puerto
 * aprobado en {@code roles.approvedPorts}: su implementación vive fuera del dominio. Un rol con un solo implementador
 * es una interfaz "por las dudas" que tapa una clase concreta (E-103). Determinística.
 *
 * <p>No es parte del perfil que corre en cada escritura: mientras se modela, el rol recién creado queda "pendiente"
 * hasta que se le agregan los implementadores. Solo la evalúa {@code validateSession}, sobre los roles tocados.
 *
 * <p><b>Evasión más barata</b> (E-021, abierta): un segundo implementador trivial (que no hace nada o que lanza una
 * excepción en todos los mensajes) solo para llegar a dos.
 */
public final class SingleImplementorRole implements ModelRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("SINGLE_IMPLEMENTOR_ROLE"),
            "Al cerrar la sesión, un rol tiene al menos dos implementadores en el dominio, salvo que sea un puerto aprobado"
                    + " (roles.approvedPorts).",
            Scope.MODEL, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-021: un segundo implementador trivial (vacío o que lanza una excepción) solo para llegar a dos (abierta).");

    private final List<String> approvedPorts;

    public SingleImplementorRole(List<String> approvedPorts) {
        this.approvedPorts = List.copyOf(approvedPorts);
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(List<InspectedType> model) {
        List<Violation> violations = new ArrayList<>();
        for (InspectedType type : model) {
            String role = type.simpleName();
            if (type.stereotype() != Stereotype.ROLE || approvedPorts.contains(role)) {
                continue;
            }
            List<String> implementors = model.stream().filter(candidate -> implementsRole(candidate, role))
                    .map(InspectedType::simpleName).toList();
            if (implementors.size() < 2) {
                violations.add(type.violation(DESCRIPTION, "El rol '" + role + "' tiene " + implementors.size()
                                + " implementador(es) en el dominio: un rol existe para que varios objetos respondan el mismo"
                                + " mensaje cada uno a su manera.")
                        .withSubcode("TOO_FEW_IMPLEMENTORS")
                        .withEvidence(Map.of("role", role, "implementors", implementors))
                        .requiring("Darle al rol los implementadores que faltan (addImplementor en cada clase que cumple el"
                                + " papel) y volver a validar la sesión. Si hay una sola forma, el rol sobra: que los"
                                + " colaboradores usen la clase concreta. Si es un puerto hacia el exterior, pedir su"
                                + " aprobación en roles.approvedPorts con escalate.")
                        .notValid("un segundo implementador que no hace nada o que lanza una excepción",
                                "declararlo puerto sin aprobación")
                        .suggesting("addImplementor", role, "Cada forma del papel, un implementador con su comportamiento."));
            }
        }
        return violations;
    }

    private static boolean implementsRole(InspectedType candidate, String role) {
        return candidate.declaredTypes().stream().filter(candidate::isMain)
                .anyMatch(declared -> implementing(declared, role));
    }

    private static boolean implementing(TypeDeclaration<?> declared, String role) {
        return declared instanceof NodeWithImplements<?> implementing && !(declared instanceof
                com.github.javaparser.ast.body.ClassOrInterfaceDeclaration declaration && declaration.isInterface())
                && implementing.getImplementedTypes().stream().anyMatch(name -> name.getNameAsString().equals(role));
    }
}

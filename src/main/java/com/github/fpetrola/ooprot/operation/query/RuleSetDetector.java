package com.github.fpetrola.ooprot.operation.query;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.RuleVerdict;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * Presenta un conjunto de reglas como un detector de {@code smells} (D-041): evalúa la clase pedida
 * (reglas de clase y de cuerpo) y las reglas de modelo que la nombran, y convierte cada violación en un
 * hallazgo. Si el analizador no resuelve un símbolo, {@code UNRESOLVED_TYPE} con un {@code required}
 * neutro (D-042 en consultas).
 */
public final class RuleSetDetector implements SmellDetector {

    private final RuleSet rules;

    public RuleSetDetector(RuleSet rules) {
        this.rules = rules;
    }

    @Override
    public List<Smell> detectIn(ClassName name, DomainSnapshot snapshot) {
        String qualifiedName = snapshot.qualifiedNameOf(name).orElseThrow(() ->
                new IllegalStateException("La clase " + name + " no está en la foto"));
        RuleVerdict verdict = snapshot.inspect(name, rules::evaluate).orElseGet(RuleVerdict::clean)
                .plus(snapshot.inspectModel(rules::evaluateModel).about(qualifiedName));
        return verdict.findings(RuleSetDetector::smellOf);
    }

    private static Smell smellOf(Violation violation) {
        return violation.describeOn((rule, subcode, member, evidence, reason, refactoring, target, hint) -> {
            Smell smell = Smell.of(rule, reason).withSubcode(subcode).inMember(member).suggesting(refactoring, target, hint);
            for (Map<String, Object> item : evidence) {
                smell = smell.withEvidence(item);
            }
            return smell;
        });
    }
}

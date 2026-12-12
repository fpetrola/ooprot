package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Las reglas activas de un perfil. Evalúa una clase (sus reglas de clase y las de cuerpo sobre todo su
 * código) o el dominio entero (las reglas de modelo), y junta todas las violaciones en un
 * {@link RuleVerdict}. Si una regla no puede resolver un símbolo, las demás siguen y el veredicto lo
 * registra (D-042). Qué clases evaluar en una escritura (las tocadas y sus dependientes) lo decide la
 * foto ({@code DomainSnapshot.inspectAffected}).
 */
public final class RuleSet {

    private final List<ClassRule> classRules;
    private final List<BodyRule> bodyRules;
    private final List<ModelRule> modelRules;

    public RuleSet(List<ClassRule> classRules, List<BodyRule> bodyRules, List<ModelRule> modelRules) {
        this.classRules = List.copyOf(classRules);
        this.bodyRules = List.copyOf(bodyRules);
        this.modelRules = List.copyOf(modelRules);
    }

    /** Sin reglas: todo pasa. */
    public static RuleSet none() {
        return new RuleSet(List.of(), List.of(), List.of());
    }

    /** Las reglas de clase y de cuerpo sobre una clase del dominio (sirve como {@code TypeInspector}). */
    public RuleVerdict evaluate(TypeDeclaration<?> declaration) {
        InspectedType type = new InspectedType(declaration);
        RuleVerdict verdict = RuleVerdict.clean();
        for (ClassRule rule : classRules) {
            verdict = checked(verdict, () -> rule.check(type));
        }
        for (CodeBody body : type.bodies()) {
            for (BodyRule rule : bodyRules) {
                verdict = checked(verdict, () -> rule.check(body));
            }
        }
        return verdict;
    }

    /** Las reglas de modelo sobre el dominio entero (sirve como {@code ModelInspector}). */
    public RuleVerdict evaluateModel(List<TypeDeclaration<?>> declarations) {
        List<InspectedType> model = declarations.stream().map(InspectedType::new).toList();
        RuleVerdict verdict = RuleVerdict.clean();
        for (ModelRule rule : modelRules) {
            verdict = checked(verdict, () -> rule.check(model));
        }
        return verdict;
    }

    /** Cada regla registrada, de clase, de cuerpo y de modelo, una vez (una regla puede mirar clases y cuerpos). */
    public void forEachRule(Consumer<Rule> action) {
        List<Rule> all = new ArrayList<>(classRules);
        all.addAll(bodyRules);
        all.addAll(modelRules);
        all.stream().distinct().forEach(action);
    }

    private static RuleVerdict checked(RuleVerdict verdict, Supplier<List<Violation>> check) {
        try {
            return verdict.with(check.get());
        } catch (UnresolvedSymbolException e) {
            return verdict.unresolvedAt(e);
        }
    }
}

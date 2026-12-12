package com.github.fpetrola.ooprot.operation.modeling;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedExpression;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.expr.ObjectCreationExpr;

/**
 * Los {@code new Clase(...)} que hay que reescribir cuando una clase recibe un colaborador por constructor
 * ({@code addCollaborator}): cada clase dueña de un punto de llamada recibe el argumento que el agente dio
 * para ella en {@code constructorArgs}, con la clave del nombre de la clase o del archivo
 * ({@code Libreria} o {@code Libreria.java}). Falta una clave: {@code MISSING_CONSTRUCTOR_ARGS}; sobra
 * una: {@code UNKNOWN_CONSTRUCTOR_ARGS}.
 */
final class ConstructorCallSites {

    private final ClassName constructed;
    private final Map<String, ParsedExpression> arguments;

    ConstructorCallSites(ClassName constructed, Map<String, ParsedExpression> arguments) {
        this.constructed = constructed;
        this.arguments = Map.copyOf(arguments);
    }

    Optional<Rejection> verify(DomainSnapshot snapshot) {
        List<String> outside = snapshot.constructionSitesOutsideDomain(constructed);
        if (!outside.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "Hay código fuera del paquete de dominio que"
                            + " construye " + constructed + " (" + String.join(", ", outside) + "): el servidor no lo"
                            + " escribe y dejaría de compilar.")
                    .withSubcode("CONSTRUCTION_OUTSIDE_DOMAIN")
                    .withEvidence(Map.of("class", constructed.toString(), "sites", outside))
                    .requiring("Agregar el colaborador como estado interno (internal: true, con initial si hace falta) o"
                            + " pedir revisión humana con escalate para adaptar esos sitios.")
                    .notValid("Pasar null como argumento.", "Agregar un segundo constructor sin el colaborador."));
        }
        List<String> unsupported = snapshot.unsupportedConstructionsOf(constructed);
        if (!unsupported.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "Hay construcciones de " + constructed
                            + " que addCollaborator no puede reescribir (" + String.join(", ", unsupported)
                            + "): referencias a constructor, subclases anónimas o subclases con super(...).")
                    .withSubcode("UNSUPPORTED_CONSTRUCTION")
                    .withEvidence(Map.of("class", constructed.toString(), "sites", unsupported))
                    .requiring("Reemplazar esas construcciones por new " + constructed + "(...) explícitos con las"
                            + " operaciones del protocolo, agregar el colaborador como estado interno (internal: true) o"
                            + " pedir revisión humana con escalate.")
                    .notValid("Pasar null como argumento.", "Agregar un segundo constructor sin el colaborador."));
        }
        Set<ClassName> owners = snapshot.constructionSitesOf(constructed);
        Set<String> missing = new TreeSet<>();
        owners.stream().filter(owner -> argumentFor(owner).isEmpty()).forEach(owner -> missing.add(owner.toString()));
        if (!missing.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "Falta el argumento del colaborador nuevo para los new "
                            + constructed + "(...) de " + String.join(", ", missing) + ".")
                    .withSubcode("MISSING_CONSTRUCTOR_ARGS")
                    .withEvidence(Map.of("class", constructed.toString(), "owners", List.copyOf(missing)))
                    .requiring("Reenviar addCollaborator con constructorArgs: {" + String.join(", ", missing.stream()
                            .map(owner -> "\"" + owner + "\": \"<expresión>\"").toList()) + "}, o con internal: true si"
                            + " es estado propio.")
                    .notValid("Pasar null como argumento.", "Agregar un segundo constructor sin el colaborador."));
        }
        Set<String> known = new TreeSet<>();
        owners.forEach(owner -> {
            known.add(owner.toString());
            known.add(owner.sourceFileName());
        });
        List<String> unknown = arguments.keySet().stream().filter(key -> !known.contains(key)).sorted().toList();
        return unknown.isEmpty() ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED,
                        "En " + String.join(", ", unknown) + " no hay ningún new " + constructed + "(...).")
                .withSubcode("UNKNOWN_CONSTRUCTOR_ARGS")
                .withEvidence(Map.of("class", constructed.toString(), "keys", unknown,
                        "owners", known.stream().filter(key -> !key.endsWith(".java")).toList()))
                .requiring("Dar constructorArgs solo para las clases que construyen " + constructed + "."));
    }

    /** Reescribe los puntos de llamada sobre la foto ya editada; los cambios siguen a los anteriores. */
    ChangeSet rewrite(DomainSnapshot snapshot, ChangeSet previous) {
        ChangeSet changes = previous;
        DomainSnapshot current = snapshot.apply(previous);
        List<ClassName> owners = new ArrayList<>(current.constructionSitesOf(constructed));
        for (ClassName owner : owners) {
            ParsedExpression argument = argumentFor(owner).orElseThrow();
            ChangeSet rewritten = current.edit(owner, type -> type.findAll(ObjectCreationExpr.class,
                            creation -> creation.getType().getNameAsString().equals(constructed.toString()))
                    .forEach(creation -> creation.addArgument(argument.copy())));
            changes = changes.followedBy(rewritten);
            current = current.apply(rewritten);
        }
        return changes;
    }

    private Optional<ParsedExpression> argumentFor(ClassName owner) {
        return Optional.ofNullable(arguments.get(owner.toString()))
                .or(() -> Optional.ofNullable(arguments.get(owner.sourceFileName())));
    }

    @Override
    public String toString() {
        return new LinkedHashMap<>(arguments).toString();
    }
}

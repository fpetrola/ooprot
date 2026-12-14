package com.github.fpetrola.ooprot.operation.modeling;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;

/**
 * {@code removeClass} (Versión 2, tramo 12b, D-166, E-175): quita del dominio una clase o un rol que nadie usa. Sin esta
 * operación, limpiar empujaba a borrar por fuera del canal. Precondiciones, en orden: {@code CLASS_NOT_FOUND},
 * {@code ROLE_WITH_IMPLEMENTORS} (un rol con implementadores, en el dominio o fuera de él) y {@code REFERENCED} (con
 * cada uso en todo {@code src/}: {@code Clase:línea} en el dominio, {@code archivo:línea} fuera; por nombre simple, falla
 * cerrado). Una clase con deuda se puede quitar: quitar deuda está siempre permitido. La respuesta y la bitácora llevan
 * {@code removed: {class, source}} con el fuente completo borrado.
 */
public final class RemoveClass implements WriteOperation<ClassName> {

    private static final OperationId NAME = new OperationId("removeClass");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase o rol que se quita (nombre simple).");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Quita del dominio una clase o un rol que nadie usa (ni el dominio, ni la"
                + " aplicación, ni los tests). La bitácora guarda el fuente borrado.", PARAMETERS);
    }

    @Override
    public ClassName parse(OperationRequest request, SnippetParser parser) {
        return parser.className("class", request.requiredText("class"));
    }

    @Override
    public List<Precondition<ClassName>> preconditions() {
        return List.of((removed, snapshot) -> exists(removed, snapshot)
                .or(() -> withoutImplementors(removed, snapshot))
                .or(() -> unreferenced(removed, snapshot)));
    }

    @Override
    public ChangeSet transform(ClassName removed, DomainSnapshot snapshot) {
        ChangeSet deletion = snapshot.deleting(removed);
        return snapshot.sourceOf(removed).map(source -> deletion.reporting("removed", source.asJsonObject()))
                .orElse(deletion);
    }

    private static Optional<Rejection> exists(ClassName removed, DomainSnapshot snapshot) {
        return snapshot.contains(removed) ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED,
                        "La clase " + removed + " no está en el dominio.")
                .withSubcode("CLASS_NOT_FOUND")
                .withEvidence(Map.of("class", removed.toString()))
                .requiring("Corregir el nombre de la clase (describeModel lista las del dominio)."));
    }

    private static Optional<Rejection> withoutImplementors(ClassName removed, DomainSnapshot snapshot) {
        boolean role = snapshot.inspect(removed, type -> type instanceof ClassOrInterfaceDeclaration declaration
                && declaration.isInterface()).orElse(false);
        List<String> implementors = role ? snapshot.implementorsOf(removed) : List.of();
        return implementors.isEmpty() ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED,
                        "El rol " + removed + " tiene " + implementors.size() + " implementador(es): sin el rol no compilan.")
                .withSubcode("ROLE_WITH_IMPLEMENTORS")
                .withEvidence(Map.of("class", removed.toString(), "items", implementors))
                .requiring("Quitar antes cada implementador que sobra (removeClass) o dejar el rol. Un implementador fuera"
                        + " del dominio lo cambia un humano: escalate.")
                .notValid("borrar los archivos por fuera del protocolo"));
    }

    private static Optional<Rejection> unreferenced(ClassName removed, DomainSnapshot snapshot) {
        List<String> sites = snapshot.referenceSitesOf(removed);
        return sites.isEmpty() ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED,
                        "La clase " + removed + " se usa en " + sites.size() + " lugar(es).")
                .withSubcode("REFERENCED")
                .withEvidence(Map.of("class", removed.toString(), "items", sites))
                .requiring("Sacar antes cada uso (redefineMessage en los emisores, removeMethod o removeClass de lo que"
                        + " sobra) o dejar la clase. Un uso fuera del dominio (aplicación, tests) lo cambia un humano:"
                        + " escalate.")
                .notValid("borrar el archivo por fuera del protocolo", "vaciar la clase"));
    }
}

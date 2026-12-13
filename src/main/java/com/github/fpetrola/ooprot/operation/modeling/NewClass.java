package com.github.fpetrola.ooprot.operation.modeling;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;

/**
 * La clase nueva que crea {@code defineConcept} o {@code defineValueObject}: su nombre y, si lo pidió, un
 * subpaquete del dominio. Verifica que el nombre esté libre ({@code CLASS_EXISTS}) y que el paquete sea
 * del dominio ({@code PACKAGE_OUTSIDE_DOMAIN}); crea la clase {@code public final}, o la interfaz pública de un rol
 * ({@code defineRole}, Fase 9).
 */
public final class NewClass {

    private final ClassName name;
    private final Optional<PackageName> packageName;

    private NewClass(ClassName name, Optional<PackageName> packageName) {
        this.name = name;
        this.packageName = packageName;
    }

    public static NewClass from(OperationRequest request, SnippetParser parser) {
        return new NewClass(parser.className("name", request.requiredText("name")),
                request.text("package").map(text -> parser.packageName("package", text)));
    }

    /**
     * Una clase nueva que crea el servidor (no el agente), en el paquete dado: los implementadores y el rol de
     * {@code replaceTypeCodeWithState} van al paquete del código de tipo (Fase 9b).
     */
    public static NewClass named(ClassName name, PackageName packageName) {
        return new NewClass(name, Optional.of(packageName));
    }

    public ClassName name() {
        return name;
    }

    public Optional<Rejection> verify(DomainSnapshot snapshot) {
        if (snapshot.contains(name)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + name + " ya existe en el dominio.")
                    .withSubcode("CLASS_EXISTS")
                    .withEvidence(Map.of("class", snapshot.qualifiedNameOf(name).orElse(name.toString())))
                    .requiring("Elegir otro nombre del dominio, o agregarle a " + name
                            + " lo que falta (defineMessage, addCollaborator).")
                    .notValid("Agregar un sufijo (" + name + "2, " + name + "Nuevo) para esquivar el nombre."));
        }
        return packageName.filter(requested -> !snapshot.governs(requested))
                .map(requested -> Rejection.of(RuleId.PRECONDITION_FAILED,
                                "El paquete " + requested + " no es del dominio gobernado.")
                        .withSubcode("PACKAGE_OUTSIDE_DOMAIN")
                        .withEvidence(Map.of("package", requested.toString()))
                        .requiring("Omitir package (va al paquete de dominio) o usar un subpaquete del dominio."));
    }

    /** Crea la clase {@code public final} con la forma que le dé {@code shape}. */
    public ChangeSet create(DomainSnapshot snapshot, Consumer<ClassOrInterfaceDeclaration> shape) {
        Consumer<ClassOrInterfaceDeclaration> finalClass = declaration -> {
            declaration.addModifier(Modifier.Keyword.FINAL);
            shape.accept(declaration);
        };
        return packageName.map(requested -> snapshot.newClass(requested, name, finalClass))
                .orElseGet(() -> snapshot.newClass(name, finalClass));
    }

    /** Crea la interfaz pública de un rol con la forma que le dé {@code shape} (Fase 9). */
    public ChangeSet createRole(DomainSnapshot snapshot, Consumer<ClassOrInterfaceDeclaration> shape) {
        Consumer<ClassOrInterfaceDeclaration> role = declaration -> {
            declaration.setInterface(true);
            shape.accept(declaration);
        };
        return packageName.map(requested -> snapshot.newClass(requested, name, role))
                .orElseGet(() -> snapshot.newClass(name, role));
    }

    /** Un borrador de la clase, solo para juzgar sus mensajes antes de crearla. */
    ClassOrInterfaceDeclaration draft(Consumer<ClassOrInterfaceDeclaration> shape) {
        ClassOrInterfaceDeclaration declaration = new ClassOrInterfaceDeclaration();
        declaration.setName(name.toString());
        shape.accept(declaration);
        return declaration;
    }
}

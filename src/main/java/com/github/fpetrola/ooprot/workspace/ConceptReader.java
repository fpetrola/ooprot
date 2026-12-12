package com.github.fpetrola.ooprot.workspace;

import java.util.ArrayList;
import java.util.List;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Collaborator;
import com.github.fpetrola.ooprot.model.ConceptView;
import com.github.fpetrola.ooprot.model.MessageSignature;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.model.Responsibility;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.model.TypeName;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * Lee la declaración de un tipo del dominio y la convierte en una {@link ConceptView} (D-038):
 * colaboradores = campos de instancia (y componentes de un record); mensajes = métodos públicos
 * (en una interfaz, los que no son privados); tipos tal como se escriben en el código.
 */
final class ConceptReader {

    private final ClassName name;
    private final PackageName packageName;
    private final TypeDeclaration<?> type;

    ConceptReader(ClassName name, PackageName packageName, TypeDeclaration<?> type) {
        this.name = name;
        this.packageName = packageName;
        this.type = type;
    }

    ConceptView view() {
        return new ConceptView(name, packageName, kind(), stereotype(), responsibility(), extended(), implemented(),
                collaborators(), messages());
    }

    private ConceptView.Kind kind() {
        if (type instanceof ClassOrInterfaceDeclaration declaration) {
            return declaration.isInterface() ? ConceptView.Kind.INTERFACE : ConceptView.Kind.CLASS;
        }
        if (type instanceof EnumDeclaration) {
            return ConceptView.Kind.ENUM;
        }
        return type instanceof RecordDeclaration ? ConceptView.Kind.RECORD : ConceptView.Kind.INTERFACE;
    }

    /** Rol: interfaz. Value object: record, enum o clase con estado propio todo final que define {@code equals}. */
    private Stereotype stereotype() {
        return switch (kind()) {
            case INTERFACE -> Stereotype.ROLE;
            case RECORD, ENUM -> Stereotype.VALUE_OBJECT;
            case CLASS -> immutableWithValueEquality() ? Stereotype.VALUE_OBJECT : Stereotype.CONCEPT;
        };
    }

    private boolean immutableWithValueEquality() {
        List<FieldDeclaration> state = instanceFields();
        boolean definesEquals = type.getMethodsBySignature("equals", "Object").stream().findAny().isPresent();
        return !state.isEmpty() && state.stream().allMatch(FieldDeclaration::isFinal) && definesEquals;
    }

    private Responsibility responsibility() {
        return type.getJavadoc().map(javadoc -> Responsibility.from(javadoc.getDescription().toText()))
                .orElseGet(Responsibility::none);
    }

    private List<TypeName> extended() {
        return type instanceof ClassOrInterfaceDeclaration declaration ? names(declaration.getExtendedTypes()) : List.of();
    }

    private List<TypeName> implemented() {
        return type instanceof NodeWithImplements<?> declaration ? names(declaration.getImplementedTypes()) : List.of();
    }

    private List<Collaborator> collaborators() {
        List<Collaborator> collaborators = new ArrayList<>();
        if (type instanceof RecordDeclaration record) {
            record.getParameters().forEach(component -> collaborators.add(
                    new Collaborator(component.getNameAsString(), new TypeName(component.getType().asString()))));
        }
        instanceFields().forEach(field -> field.getVariables().forEach(variable -> collaborators.add(
                new Collaborator(variable.getNameAsString(), new TypeName(variable.getType().asString())))));
        return collaborators;
    }

    /**
     * Los accesores implícitos de un record (los componentes sin un método explícito que los lea), en
     * orden de componentes, y después los métodos públicos declarados, en orden de declaración (D-038).
     */
    private List<MessageSignature> messages() {
        List<MessageSignature> messages = new ArrayList<>();
        if (type instanceof RecordDeclaration record) {
            record.getParameters().stream()
                    .filter(component -> record.getMethodsBySignature(component.getNameAsString()).isEmpty())
                    .forEach(component -> messages.add(new MessageSignature(new Selector(component.getNameAsString()),
                            List.of(), new TypeName(component.getType().asString()), false)));
        }
        type.getMethods().stream().filter(this::isMessage).map(ConceptReader::signatureOf).forEach(messages::add);
        return messages;
    }

    private boolean isMessage(MethodDeclaration method) {
        boolean inInterface = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
        return method.isPublic() || inInterface && !method.isPrivate();
    }

    private List<FieldDeclaration> instanceFields() {
        return type.getFields().stream().filter(field -> !field.isStatic()).toList();
    }

    private static MessageSignature signatureOf(MethodDeclaration method) {
        return new MessageSignature(new Selector(method.getNameAsString()),
                method.getParameters().stream().map(ConceptReader::parameterType).toList(),
                new TypeName(method.getType().asString()), method.isStatic());
    }

    private static TypeName parameterType(Parameter parameter) {
        return new TypeName(parameter.getType().asString() + (parameter.isVarArgs() ? "..." : ""));
    }

    private static List<TypeName> names(NodeList<ClassOrInterfaceType> types) {
        return types.stream().map(supertype -> new TypeName(supertype.asString())).toList();
    }
}

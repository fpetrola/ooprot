package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Una clase del dominio tal como la ven las reglas: su declaración (con símbolos resueltos contra la
 * foto y el JDK), su nombre calificado, su estereotipo y todo su código. El motor recorre el tipo
 * entero (E-038, E-039): métodos, constructores, bloques, inicializadores de campos, tipos anidados y
 * cuerpos de constantes de enum; las clases anónimas y locales quedan dentro del código que las declara.
 * No modifica la declaración (contrato de {@code TypeInspector}).
 */
public final class InspectedType {

    private final TypeDeclaration<?> declaration;
    private final String qualifiedName;

    public InspectedType(TypeDeclaration<?> declaration) {
        this.declaration = declaration;
        this.qualifiedName = declaration.getFullyQualifiedName().orElse(declaration.getNameAsString());
    }

    /** La declaración del tipo principal; las reglas la leen, no la modifican. */
    public TypeDeclaration<?> declaration() {
        return declaration;
    }

    public Stereotype stereotype() {
        return new DeclaredStereotype(declaration).stereotype();
    }

    /** El tipo principal y los anidados, en orden de declaración (para reglas de nombres). */
    public List<TypeDeclaration<?>> declaredTypes() {
        List<TypeDeclaration<?>> types = new ArrayList<>();
        collectTypes(declaration, types);
        return types;
    }

    /** Todo el código del archivo, cada pieza con el miembro al que pertenece. */
    public List<CodeBody> bodies() {
        List<CodeBody> bodies = new ArrayList<>();
        collectBodies(declaration, "", bodies);
        return bodies;
    }

    /** Una violación de la regla sobre esta clase, con la clase como primera evidencia. */
    public Violation violation(RuleDescription rule, String reason) {
        return rule.violation(qualifiedName, reason).withEvidence(Map.of("class", qualifiedName));
    }

    /** Resuelve con el symbol solver; si no puede, lanza {@link UnresolvedSymbolException} (D-002, D-042). */
    public <T> T resolved(Node node, Supplier<T> resolution) {
        try {
            return resolution.get();
        } catch (RuntimeException e) {
            throw UnresolvedSymbolException.at(qualifiedName, node, e);
        }
    }

    /** Si el nombre calificado es el de esta clase. */
    public boolean isNamed(String candidate) {
        return qualifiedName.equals(candidate);
    }

    @Override
    public String toString() {
        return qualifiedName;
    }

    private static void collectTypes(TypeDeclaration<?> type, List<TypeDeclaration<?>> types) {
        types.add(type);
        type.getMembers().stream().filter(TypeDeclaration.class::isInstance)
                .forEach(member -> collectTypes((TypeDeclaration<?>) member, types));
    }

    private void collectBodies(TypeDeclaration<?> type, String prefix, List<CodeBody> bodies) {
        for (BodyDeclaration<?> member : type.getMembers()) {
            collectBodiesOf(type, member, prefix, bodies);
        }
        if (type instanceof EnumDeclaration enumeration) {
            for (EnumConstantDeclaration constant : enumeration.getEntries()) {
                constant.getClassBody().forEach(member ->
                        collectBodiesOf(type, member, prefix + constant.getNameAsString() + ".", bodies));
            }
        }
    }

    private void collectBodiesOf(TypeDeclaration<?> owner, BodyDeclaration<?> member, String prefix, List<CodeBody> bodies) {
        if (member instanceof MethodDeclaration method) {
            method.getBody().ifPresent(body -> bodies.add(new CodeBody(this, owner, Optional.of(method),
                    prefix + method.getNameAsString() + "/" + method.getParameters().size(), body)));
        } else if (member instanceof ConstructorDeclaration constructor) {
            bodies.add(new CodeBody(this, owner, Optional.empty(),
                    prefix + "<init>/" + constructor.getParameters().size(), constructor.getBody()));
        } else if (member instanceof CompactConstructorDeclaration compact) {
            bodies.add(new CodeBody(this, owner, Optional.empty(), prefix + "<init>", compact.getBody()));
        } else if (member instanceof InitializerDeclaration initializer) {
            bodies.add(new CodeBody(this, owner, Optional.empty(),
                    prefix + (initializer.isStatic() ? "<clinit>" : "<init-block>"), initializer.getBody()));
        } else if (member instanceof FieldDeclaration field) {
            field.getVariables().forEach(variable -> variable.getInitializer().ifPresent(initial ->
                    bodies.add(new CodeBody(this, owner, Optional.empty(), prefix + variable.getNameAsString(), initial))));
        } else if (member instanceof TypeDeclaration<?> nested) {
            collectBodies(nested, prefix + nested.getNameAsString() + ".", bodies);
        }
    }
}

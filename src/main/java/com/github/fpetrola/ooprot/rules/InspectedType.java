package com.github.fpetrola.ooprot.rules;

import com.github.fpetrola.ooprot.metrics.ClassMetrics;
import com.github.fpetrola.ooprot.metrics.MetricsCalculator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.parser.LocalTypeReading;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.AnnotationDeclaration;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.visitor.VoidVisitorWithDefaults;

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

    /** Si la declaración es la del tipo principal (y no la de un anidado). */
    public boolean isMain(TypeDeclaration<?> candidate) {
        return candidate == declaration;
    }

    /** El nombre simple del tipo principal. */
    public String simpleName() {
        return declaration.getNameAsString();
    }

    /** Si el archivo tiene tipos locales que el analizador no puede leer (D-052). */
    public boolean hasUnreadableLocalTypes() {
        return LocalTypeReading.of(declaration).isUnreadable();
    }

    /** Cuántos tipos de primer nivel declara el archivo (D-049 mide uno). */
    public int topLevelTypesInFile() {
        return declaration.findCompilationUnit().map(unit -> unit.getTypes().size()).orElse(1);
    }

    /** Los {@code import static} del archivo. */
    public List<ImportDeclaration> staticImports() {
        return declaration.findCompilationUnit().map(unit -> unit.getImports().stream().filter(ImportDeclaration::isStatic)
                .toList()).orElse(List.of());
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

    /**
     * Una violación de la regla sobre esta clase cuya primera evidencia la arma la regla (con la clase
     * adentro, como la de {@code FEATURE_ENVY} de mcp2.md).
     */
    public Violation violation(RuleDescription rule, String reason, Map<String, Object> evidence) {
        return rule.violation(qualifiedName, reason).withEvidence(evidence);
    }

    /** Las métricas de la clase (D-036), para las reglas de diseño. */
    public ClassMetrics metrics() {
        return new MetricsCalculator().measure(declaration);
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
        member.accept(new BodyCollector(owner, prefix), bodies);
    }

    /** El código de cada clase de miembro (§5.3: un visitor en lugar de una cadena de {@code instanceof}). */
    private final class BodyCollector extends VoidVisitorWithDefaults<List<CodeBody>> {

        private final TypeDeclaration<?> owner;
        private final String prefix;

        BodyCollector(TypeDeclaration<?> owner, String prefix) {
            this.owner = owner;
            this.prefix = prefix;
        }

        @Override
        public void visit(MethodDeclaration method, List<CodeBody> bodies) {
            method.getBody().ifPresent(body -> bodies.add(new CodeBody(InspectedType.this, owner, Optional.of(method),
                    prefix + method.getNameAsString() + "/" + method.getParameters().size(), body)));
        }

        @Override
        public void visit(ConstructorDeclaration constructor, List<CodeBody> bodies) {
            bodies.add(new CodeBody(InspectedType.this, owner, Optional.empty(),
                    prefix + "<init>/" + constructor.getParameters().size(), constructor.getBody()));
        }

        @Override
        public void visit(CompactConstructorDeclaration compact, List<CodeBody> bodies) {
            bodies.add(new CodeBody(InspectedType.this, owner, Optional.empty(), prefix + "<init>", compact.getBody()));
        }

        @Override
        public void visit(InitializerDeclaration initializer, List<CodeBody> bodies) {
            bodies.add(new CodeBody(InspectedType.this, owner, Optional.empty(),
                    prefix + (initializer.isStatic() ? "<clinit>" : "<init-block>"), initializer.getBody()));
        }

        @Override
        public void visit(FieldDeclaration field, List<CodeBody> bodies) {
            field.getVariables().forEach(variable -> variable.getInitializer().ifPresent(initial -> bodies.add(
                    new CodeBody(InspectedType.this, owner, Optional.empty(), prefix + variable.getNameAsString(), initial))));
        }

        @Override
        public void visit(ClassOrInterfaceDeclaration nested, List<CodeBody> bodies) {
            collectBodies(nested, prefix + nested.getNameAsString() + ".", bodies);
        }

        @Override
        public void visit(EnumDeclaration nested, List<CodeBody> bodies) {
            collectBodies(nested, prefix + nested.getNameAsString() + ".", bodies);
        }

        @Override
        public void visit(RecordDeclaration nested, List<CodeBody> bodies) {
            collectBodies(nested, prefix + nested.getNameAsString() + ".", bodies);
        }

        @Override
        public void visit(AnnotationDeclaration nested, List<CodeBody> bodies) {
            collectBodies(nested, prefix + nested.getNameAsString() + ".", bodies);
        }
    }
}

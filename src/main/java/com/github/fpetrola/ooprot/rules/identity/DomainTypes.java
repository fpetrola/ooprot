package com.github.fpetrola.ooprot.rules.identity;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import com.github.fpetrola.ooprot.metrics.StaticType;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.resolution.types.ResolvedReferenceType;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Lo que las reglas de identidad necesitan saber de un tipo resuelto: si es un objeto del dominio por referencia
 * (concepto o rol), un enum del dominio, un value object del dominio, un valor de identidad (texto, entero,
 * {@code UUID}, o un value object del dominio que no es enum) y los argumentos de un {@code Map} o de una colección.
 * Si el solver no resuelve algo, la regla no decide sobre esa expresión (como {@code BODY_SUBSET/EQUALS_NEW_OBJECT},
 * D-119): una búsqueda que no se puede tipar no se afirma.
 */
final class DomainTypes {

    private static final Set<String> IDENTITY_VALUES = Set.of("java.lang.String", "java.lang.CharSequence",
            "java.lang.Integer", "java.lang.Long", "java.lang.Short", "java.lang.Byte", "java.lang.Character",
            "java.math.BigInteger", "java.util.UUID", "java.lang.Object", "java.lang.Comparable");
    private static final Set<String> INTEGRAL = Set.of("int", "long", "short", "byte", "java.lang.Integer",
            "java.lang.Long", "java.lang.Short", "java.lang.Byte");

    private static final int MAX_NESTING = 4;

    private DomainTypes() {
    }

    /** El tipo de una expresión, o vacío si el solver no lo sabe. */
    static Optional<ResolvedType> of(Expression expression) {
        return attempt(() -> unbounded(new StaticType(expression).resolve()));
    }

    /** El tipo escrito, resuelto, o vacío si el solver no lo sabe ({@code var} no se resuelve acá). */
    static Optional<ResolvedType> of(Type written) {
        if (written.isVarType()) {
            return Optional.empty();
        }
        return attempt(written::resolve);
    }

    /** La declaración del dominio de un tipo (tiene fuente en la foto), o vacío. */
    static Optional<TypeDeclaration<?>> declarationOf(ResolvedType type) {
        if (!type.isReferenceType()) {
            return Optional.empty();
        }
        return attempt(() -> type.asReferenceType().getTypeDeclaration()
                .flatMap(declaration -> declaration.toAst())
                .filter(TypeDeclaration.class::isInstance)
                .map(node -> (TypeDeclaration<?>) node)).flatMap(found -> found);
    }

    /** Un concepto o un rol del dominio: un objeto con el que se colabora por referencia. */
    static boolean isReferenceObject(ResolvedType type) {
        return declarationOf(type).filter(declaration -> !declaration.isEnumDeclaration()
                && new DeclaredStereotype(declaration).stereotype() != Stereotype.VALUE_OBJECT).isPresent();
    }

    static boolean isDomainEnum(ResolvedType type) {
        return declarationOf(type).filter(TypeDeclaration::isEnumDeclaration).isPresent();
    }

    /**
     * Un valor que puede identificar: texto, entero, {@code UUID}, o un value object del dominio que no es enum. También
     * {@code Object} y {@code Comparable}: un id que viaja con el tipo borrado sigue siendo un id (E-146, D-133).
     */
    static boolean isIdentityValue(ResolvedType type) {
        if (type.isPrimitive()) {
            return INTEGRAL.contains(type.describe()) || type.describe().equals("char");
        }
        if (!type.isReferenceType()) {
            return false;
        }
        if (IDENTITY_VALUES.contains(type.asReferenceType().getQualifiedName())) {
            return true;
        }
        return declarationOf(type).filter(declaration -> !declaration.isEnumDeclaration()
                && new DeclaredStereotype(declaration).stereotype() == Stereotype.VALUE_OBJECT).isPresent();
    }

    static boolean isIntegral(ResolvedType type) {
        return INTEGRAL.contains(type.isReferenceType() ? type.asReferenceType().getQualifiedName() : type.describe());
    }

    /** Los argumentos {@code [K, V]} del {@code java.util.Map} que el tipo es o hereda, o vacío. */
    static Optional<List<ResolvedType>> mapArguments(ResolvedType type) {
        return ancestorArguments(type, "java.util.Map").filter(arguments -> arguments.size() == 2);
    }

    /** El elemento de la colección ({@code Iterable}), del stream o del {@code Optional}, o vacío. */
    static Optional<ResolvedType> elementOf(ResolvedType type) {
        for (String container : List.of("java.lang.Iterable", "java.util.stream.BaseStream", "java.util.Optional")) {
            Optional<List<ResolvedType>> arguments = ancestorArguments(type, container);
            if (arguments.isPresent() && !arguments.get().isEmpty()) {
                return Optional.of(unbounded(arguments.get().getFirst()));
            }
        }
        return Optional.empty();
    }

    /** Si es una lista ({@code java.util.List} o lo hereda). */
    static boolean isList(ResolvedType type) {
        return ancestorArguments(type, "java.util.List").isPresent();
    }

    /**
     * Un objeto del dominio por referencia, o una colección, un stream, un {@code Optional} o un {@code Map} que lleva a
     * ellos, a cualquier profundidad ({@code List<List<Cliente>>}, {@code Map<Legajo, Cliente>} como valor de otro mapa:
     * E-144, D-133).
     */
    static boolean leadsToReferenceObject(ResolvedType type) {
        return leadsToReferenceObject(type, 0);
    }

    private static boolean leadsToReferenceObject(ResolvedType type, int depth) {
        if (isReferenceObject(type)) {
            return true;
        }
        if (depth >= MAX_NESTING) {
            return false;
        }
        return elementOf(type).filter(element -> leadsToReferenceObject(element, depth + 1)).isPresent()
                || mapArguments(type).filter(arguments -> leadsToReferenceObject(unbounded(arguments.get(1)), depth + 1))
                        .isPresent();
    }

    private static Optional<List<ResolvedType>> ancestorArguments(ResolvedType type, String qualified) {
        if (!type.isReferenceType()) {
            return Optional.empty();
        }
        ResolvedReferenceType reference = type.asReferenceType();
        if (reference.getQualifiedName().equals(qualified)) {
            return Optional.of(reference.typeParametersValues());
        }
        return attempt(() -> reference.getAllAncestors().stream()
                .filter(ancestor -> ancestor.getQualifiedName().equals(qualified))
                .map(ResolvedReferenceType::typeParametersValues).findFirst()).flatMap(found -> found);
    }

    private static ResolvedType unbounded(ResolvedType type) {
        if (type.isConstraint()) {
            return type.asConstraintType().getBound();
        }
        return type.isWildcard() && type.asWildcard().isBounded() ? type.asWildcard().getBoundedType() : type;
    }

    private static <T> Optional<T> attempt(Supplier<T> resolution) {
        try {
            return Optional.ofNullable(resolution.get());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** La línea de un nodo, para la evidencia. */
    static int lineOf(Node node) {
        return node.getBegin().map(position -> position.line).orElse(0);
    }
}

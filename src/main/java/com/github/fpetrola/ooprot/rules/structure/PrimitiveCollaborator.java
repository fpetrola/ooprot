package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.TypeList;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.types.ResolvedReferenceType;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * {@code PRIMITIVE_COLLABORATOR}: un concepto colabora con objetos del dominio (o del tiempo,
 * {@code java.time}), no con datos sueltos. Ningún campo de instancia de un concepto (o de un tipo
 * anidado que sea concepto) es de un tipo primitivo, de un tipo de la lista configurable ({@code String},
 * {@code Object}, wrappers, {@code BigDecimal}, {@code UUID}...), ni de un tipo genérico o arreglo que
 * los contenga ({@code List<String>}, {@code Map<String, Libro>}, {@code int[]}). Decide por el tipo
 * resuelto, no por el texto: {@code java.util.List<java.lang.String>} y {@code List<String>} importado son
 * lo mismo (mcp1.md §4). Un value object sí puede tener campos primitivos (es su representación); las
 * constantes estáticas no son colaboradores. Una variable de tipo ({@code T}) no se juzga. Determinística.
 *
 * <p><b>Evasión más barata</b> (E-048, parcial): agregarle {@code equals} y campos {@code final} al concepto
 * para que su estructura sea la de un value object. La envoltura trivial del primitivo en un value object
 * sin comportamiento la bloquea {@code EMPTY_VALUE_OBJECT}; si el dato crudo nombra a un concepto, lo ve
 * {@code DISGUISED_IDENTITY/RAW_REFERENCE} (Fase 7); un mapa hacia un concepto, {@code INTERNAL_LOOKUP_AS_COLLABORATION}.
 */
public final class PrimitiveCollaborator implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("PRIMITIVE_COLLABORATOR"),
            "Un concepto no tiene colaboradores primitivos, String, Object, wrappers ni colecciones de ellos.",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-048: agregarle equals y campos final al concepto para que parezca un value object (abierta); envolver el"
                    + " primitivo en un value object trivial lo bloquea EMPTY_VALUE_OBJECT.");

    private static final Set<String> COLLECTIONS = Set.of("java.util.Collection", "java.util.Map", "java.util.Dictionary");

    private final TypeList primitiveTypes;

    public PrimitiveCollaborator(RuleSettings settings) {
        this.primitiveTypes = new TypeList(settings.primitiveTypes());
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            String prefix = type.isMain(declared) ? "" : declared.getNameAsString() + ".";
            collectionSupertype(type, declared, prefix).ifPresent(violations::add);
            if (new DeclaredStereotype(declared).stereotype() == Stereotype.CONCEPT) {
                declared.getFields().stream().filter(field -> !field.isStatic()).forEach(field ->
                        field.getVariables().forEach(variable -> check(type, field, variable, prefix, violations)));
            }
        }
        return violations;
    }

    private void check(InspectedType type, FieldDeclaration field, VariableDeclarator variable, String prefix,
            List<Violation> violations) {
        ResolvedType resolved = type.resolved(variable, () -> variable.getType().resolve());
        if (isPrimitiveLike(resolved)) {
            String member = prefix + variable.getNameAsString();
            String written = variable.getType().asString();
            violations.add(type.violation(DESCRIPTION, "El colaborador '" + variable.getNameAsString() + "' es de tipo "
                            + written + ": un dato suelto, no un objeto del dominio con el que colaborar.")
                    .withSubcode("PRIMITIVE_TYPE").inMember(member)
                    .withEvidence(Map.of("field", member, "type", written, "resolved", resolved.describe(),
                            "line", field.getBegin().map(position -> position.line).orElse(0)))
                    .requiring("Representar el dato con un value object que tenga comportamiento propio (defineValueObject)"
                            + " o colaborar con el concepto al que el dato identifica, por referencia (addCollaborator).")
                    .notValid("envolver el dato en un value object sin operaciones o con una operación trivial",
                            "cambiar el tipo por Object, CharSequence o Number", "guardarlo en un Map<String, ?>",
                            "agregarle equals al concepto para que parezca un value object")
                    .suggesting("defineValueObject", member, "Un value object con las operaciones que hoy hace quien usa"
                            + " el dato, o la referencia al objeto que el dato identifica."));
        }
    }

    /** E-063: un tipo del dominio que extiende una colección o un mapa del JDK es una bolsa de datos con nombre. */
    private Optional<Violation> collectionSupertype(InspectedType type, TypeDeclaration<?> declared, String prefix) {
        if (!(declared instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()) {
            return Optional.empty();
        }
        ResolvedReferenceTypeDeclaration resolved = type.resolved(declared, declared::resolve);
        Optional<ResolvedReferenceType> collection = type.resolved(declared, resolved::getAllAncestors).stream()
                .filter(ancestor -> COLLECTIONS.contains(ancestor.getQualifiedName())).findFirst();
        String member = prefix.isEmpty() ? "" : prefix.substring(0, prefix.length() - 1);
        return collection.map(found -> type.violation(DESCRIPTION, "El tipo " + declared.getNameAsString() + " extiende "
                        + found.describe() + ": es una colección de datos con nombre, no un objeto que colabora.")
                .withSubcode("COLLECTION_SUPERTYPE").inMember(member)
                .withEvidence(Map.of("type", declared.getNameAsString(), "supertype", found.describe()))
                .requiring("Componer en lugar de heredar: guardar la colección en un campo privado y exponer solo los"
                        + " mensajes del dominio que la usan (addCollaborator, defineMessage).")
                .notValid("heredar de AbstractMap, AbstractList o de otra colección intermedia",
                        "implementar Map o Collection a mano")
                .suggesting("addCollaborator", declared.getNameAsString(), "Un campo privado con la colección y"
                        + " mensajes del dominio que la recorren."));
    }

    private boolean isPrimitiveLike(ResolvedType type) {
        if (type.isPrimitive()) {
            return true;
        }
        if (type.isArray()) {
            return isPrimitiveLike(type.asArrayType().getComponentType());
        }
        if (type.isWildcard()) {
            return !type.asWildcard().isBounded() || isPrimitiveLike(type.asWildcard().getBoundedType());
        }
        if (!type.isReferenceType()) {
            return false;
        }
        return primitiveTypes.contains(type.asReferenceType().getQualifiedName())
                || type.asReferenceType().isRawType()
                || type.asReferenceType().typeParametersValues().stream().anyMatch(this::isPrimitiveLike);
    }
}

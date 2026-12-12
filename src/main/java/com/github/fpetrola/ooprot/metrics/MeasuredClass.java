package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;

/**
 * La clase que se mide: su nombre calificado, las clases "relacionadas" (ella y sus ancestros, cuyos
 * datos no son ajenos), sus atributos propios (campos de instancia declarados en ella y componentes
 * de record) y los nombres de todos los campos que ve (para saber qué nombres simples resolver).
 * Toda resolución que falle lanza {@link UnresolvedSymbolException} (D-002).
 */
final class MeasuredClass {

    private final String qualifiedName;
    private final Set<String> related;
    private final Set<String> ownAttributes;
    private final Set<String> visibleFieldNames;
    private final Set<String> inheritedInstanceFields;

    MeasuredClass(TypeDeclaration<?> type) {
        this.qualifiedName = type.getFullyQualifiedName().orElse(type.getNameAsString());
        ResolvedReferenceTypeDeclaration resolved = resolved(type, type::resolve);
        Set<String> relatives = new HashSet<>();
        relatives.add(qualifiedName);
        resolved(type, resolved::getAllAncestors).forEach(ancestor -> relatives.add(ancestor.getQualifiedName()));
        this.related = Collections.unmodifiableSet(relatives);
        Set<String> own = new HashSet<>();
        type.getFields().stream().filter(field -> !field.isStatic())
                .forEach(field -> field.getVariables().forEach(variable -> own.add(variable.getNameAsString())));
        if (type instanceof RecordDeclaration record) {
            record.getParameters().forEach(component -> own.add(component.getNameAsString()));
        }
        this.ownAttributes = Collections.unmodifiableSet(own);
        Set<String> visible = new HashSet<>(own);
        Set<String> inherited = new HashSet<>();
        resolved(type, resolved::getAllFields).forEach(field -> {
            visible.add(field.getName());
            if (!field.isStatic() && !own.contains(field.getName())) {
                inherited.add(field.getName());
            }
        });
        this.visibleFieldNames = Collections.unmodifiableSet(visible);
        this.inheritedInstanceFields = Collections.unmodifiableSet(inherited);
    }

    boolean isItself(String candidate) {
        return qualifiedName.equals(candidate);
    }

    /**
     * Ella misma, uno de sus ancestros o un tipo que ella declara adentro (anidado, local o anónimo,
     * cuyo nombre calificado empieza con el suyo): sus datos son locales, no ajenos (E-038).
     */
    boolean isRelatedTo(String candidate) {
        return related.contains(candidate) || candidate.startsWith(qualifiedName + ".");
    }

    /** Agrega los campos de instancia que la clase hereda de sus ancestros (para los accesores, E-032). */
    void addInheritedInstanceFieldsTo(Set<String> fields) {
        fields.addAll(inheritedInstanceFields);
    }

    boolean declaresAttribute(String name) {
        return ownAttributes.contains(name);
    }

    /** Si un nombre simple puede referirse a un campo (propio o heredado) y vale la pena resolverlo. */
    boolean mayReferToField(String simpleName) {
        return visibleFieldNames.contains(simpleName);
    }

    /** Resuelve con el symbol solver; si no puede, falla cerrado (D-002). */
    <T> T resolved(Node node, Supplier<T> resolution) {
        try {
            return resolution.get();
        } catch (RuntimeException e) {
            throw UnresolvedSymbolException.at(qualifiedName, node, e);
        }
    }

    @Override
    public String toString() {
        return qualifiedName;
    }
}

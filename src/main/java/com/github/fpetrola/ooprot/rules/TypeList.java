package com.github.fpetrola.ooprot.rules;

import java.util.List;

import com.github.javaparser.resolution.types.ResolvedReferenceType;

/**
 * Una lista de tipos de la config protegida, por nombre calificado; {@code paquete.*} abarca el paquete
 * entero (y sus subpaquetes). Sirve a las listas blancas y negras de las reglas.
 */
public final class TypeList {

    private final List<String> entries;

    public TypeList(List<String> entries) {
        this.entries = List.copyOf(entries);
    }

    /** Si el nombre calificado está en la lista (exacto o dentro de un paquete con {@code .*}). */
    public boolean contains(String qualifiedName) {
        return entries.stream().anyMatch(entry -> entry.endsWith(".*")
                ? qualifiedName.startsWith(entry.substring(0, entry.length() - 1))
                : entry.equals(qualifiedName));
    }

    /** Si el tipo o alguno de sus ancestros está en la lista ({@code ArrayList} por {@code java.util.Collection}). */
    public boolean containsTypeOrAncestorOf(ResolvedReferenceType type) {
        return contains(type.getQualifiedName())
                || type.getAllAncestors().stream().anyMatch(ancestor -> contains(ancestor.getQualifiedName()));
    }

    @Override
    public String toString() {
        return entries.toString();
    }
}

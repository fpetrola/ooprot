package com.github.fpetrola.ooprot.parser;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.DataKey;
import com.github.javaparser.ast.Node;

/**
 * Cómo leyó el analizador un archivo con enums o interfaces locales, que JavaParser no parsea (D-052):
 * con esas declaraciones reubicadas como tipos anidados, o sin poder leerlo. Las reglas lo consultan para
 * dar el hallazgo {@code BODY_SUBSET/LOCAL_CLASS}; las escrituras, para no imprimir esa lectura.
 */
public final class LocalTypeReading {

    private static final DataKey<Boolean> RELOCATED = new DataKey<>() { };
    private static final DataKey<Boolean> UNREADABLE = new DataKey<>() { };

    private final CompilationUnit unit;

    public LocalTypeReading(CompilationUnit unit) {
        this.unit = unit;
    }

    /** La lectura del nodo, la de su unidad de compilación. */
    public static LocalTypeReading of(Node node) {
        return node.findCompilationUnit().map(LocalTypeReading::new).orElseGet(() -> new LocalTypeReading(new CompilationUnit()));
    }

    public void markRelocated() {
        unit.setData(RELOCATED, true);
    }

    public void markUnreadable() {
        unit.setData(UNREADABLE, true);
    }

    /** Si el AST no es el texto del archivo: tiene tipos locales reubicados o es un sustituto. */
    public boolean differsFromSource() {
        return unit.containsData(RELOCATED) || unit.containsData(UNREADABLE);
    }

    /** Si el archivo no se pudo leer ni reubicando sus tipos locales: el AST es un sustituto vacío. */
    public boolean isUnreadable() {
        return unit.containsData(UNREADABLE);
    }
}

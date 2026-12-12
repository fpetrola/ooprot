package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.github.fpetrola.ooprot.parser.LocalTypeReading;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.Position;
import com.github.javaparser.Problem;
import com.github.javaparser.Range;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Los enums e interfaces locales (Java 16) que JavaParser no sabe parsear (D-052). Para que el archivo
 * no deje toda la foto en error interno, el analizador lee cada uno como un tipo anidado del tipo de
 * primer nivel que lo contiene, con un nombre único ({@code Paso$1}: dos métodos pueden declarar un
 * {@code Paso} cada uno), y deja en su lugar una clase local vacía con las mismas líneas, que
 * {@code BODY_SUBSET/LOCAL_CLASS} rechaza. Los usos del nombre en el resto del bloque pasan al nombre
 * único. Son implícitamente estáticos y no capturan nada del método, así que resuelven igual. Las
 * posiciones del tipo reubicado se devuelven a las líneas del texto original, para la evidencia. Las
 * llaves se cuentan sin mirar comentarios, cadenas, caracteres ni bloques de texto.
 *
 * <p>Si aun así el archivo no parsea, se lee como un sustituto vacío marcado como ilegible, que
 * {@code BODY_SUBSET} reporta como clase local del archivo. En los dos casos el AST no es el texto del
 * archivo ({@link LocalTypeReading}) y ninguna escritura lo imprime. El texto del archivo no cambia.
 */
final class LocalTypeDeclarations {

    private static final int MAX_REWRITES = 32;
    private static final Pattern LOCAL_HEADER = Pattern.compile("\\b(enum|interface)(\\s+\\w+[^;{}()=]*)$");
    private static final Pattern PACKAGE = Pattern.compile("\\bpackage\\s+([\\w.]+)\\s*;");

    private final JavaParser parser;
    private final List<Relocation> relocations = new ArrayList<>();

    LocalTypeDeclarations(JavaParser parser) {
        this.parser = parser;
    }

    /** La unidad del fuente; si no parsea por un tipo local, su lectura reubicada o el sustituto ilegible. */
    CompilationUnit read(Path file, String source) {
        ParseResult<CompilationUnit> result = parser.parse(source);
        String text = source;
        for (int rewrites = 0; !result.isSuccessful() && rewrites < MAX_REWRITES; rewrites++) {
            Optional<String> rewritten = rewrittenAt(text, result);
            if (rewritten.isEmpty()) {
                break;
            }
            text = rewritten.get();
            result = parser.parse(text);
        }
        if (result.isSuccessful() && result.getResult().isPresent()) {
            CompilationUnit unit = result.getResult().get();
            if (!relocations.isEmpty()) {
                String finalText = text;
                relocations.forEach(relocation -> relocation.restorePositions(unit, finalText));
                new LocalTypeReading(unit).markRelocated();
            }
            return unit;
        }
        if (relocations.isEmpty()) {
            throw new IllegalStateException("El fuente " + file + " del dominio no parsea: " + List.copyOf(result.getProblems()));
        }
        return unreadable(file, source);
    }

    private CompilationUnit unreadable(Path file, String source) {
        Matcher declaredPackage = PACKAGE.matcher(source);
        String name = file.getFileName().toString().replaceFirst("\\.java$", "");
        String stub = (declaredPackage.find() ? "package " + declaredPackage.group(1) + ";\n" : "") + "enum " + name + " {\n}\n";
        CompilationUnit unit = parser.parse(stub).getResult()
                .orElseThrow(() -> new IllegalStateException("El fuente " + file + " del dominio no parsea"));
        new LocalTypeReading(unit).markUnreadable();
        return unit;
    }

    private Optional<String> rewrittenAt(String text, ParseResult<CompilationUnit> result) {
        Optional<Integer> offset = result.getProblems().stream().findFirst().flatMap(Problem::getLocation)
                .flatMap(range -> range.getBegin().getRange()).map(range -> offsetOf(text, range.begin));
        if (offset.isEmpty() || offset.get() >= text.length()) {
            return Optional.empty();
        }
        JavaText java = new JavaText(text);
        int open = text.indexOf('{', offset.get());
        while (open >= 0 && !java.isCode(open)) {
            open = text.indexOf('{', open + 1);
        }
        if (open < 0) {
            return Optional.empty();
        }
        Matcher header = LOCAL_HEADER.matcher(text.substring(0, open));
        if (!header.find() || header.start() > offset.get() || !java.isCode(header.start())) {
            return Optional.empty();
        }
        int close = java.matchingBrace(open);
        int block = java.enclosingOpen(header.start());
        int type = java.outermostOpen(header.start());
        int blockEnd = block < 0 ? -1 : java.matchingBrace(block);
        int typeEnd = type < 0 ? -1 : java.matchingBrace(type);
        if (close < 0 || blockEnd < close || typeEnd < blockEnd) {
            return Optional.empty();
        }
        String name = header.group(2).trim().split("[\\s<]")[0];
        String unique = name + "$" + (relocations.size() + 1);
        String declaration = text.substring(header.start(), close + 1);
        int nameAt = header.start(2) + (header.group(2).length() - header.group(2).stripLeading().length());
        String hoisted = (text.substring(header.start(), nameAt) + unique + text.substring(nameAt + name.length(), close + 1))
                .replace('\n', ' ');
        StringBuilder rewritten = new StringBuilder(text.substring(0, header.start()));
        rewritten.append("class ").append(unique).append("$ {");
        declaration.chars().filter(character -> character == '\n').forEach(newline -> rewritten.append('\n'));
        rewritten.append('}')
                .append(java.replacingIdentifier(close + 1, blockEnd, name, unique))
                .append(text, blockEnd, typeEnd)
                .append(' ').append(hoisted).append(' ')
                .append(text.substring(typeEnd));
        relocations.add(new Relocation(unique, hoisted, declaration, positionOf(text, header.start())));
        return Optional.of(rewritten.toString());
    }

    private static int offsetOf(String text, Position position) {
        int line = 1;
        int index = 0;
        while (line < position.line && index < text.length()) {
            if (text.charAt(index++) == '\n') {
                line++;
            }
        }
        return index + position.column - 1;
    }

    private static Position positionOf(String text, int offset) {
        int line = 1;
        int lineStart = 0;
        for (int index = 0; index < offset; index++) {
            if (text.charAt(index) == '\n') {
                line++;
                lineStart = index + 1;
            }
        }
        return new Position(line, offset - lineStart + 1);
    }

    /** Un tipo local reubicado: dónde estaba en el texto y cómo quedó, para devolverle sus posiciones. */
    private record Relocation(String unique, String hoisted, String original, Position originalStart) {

        void restorePositions(CompilationUnit unit, String finalText) {
            int segment = finalText.indexOf(hoisted);
            if (segment < 0) {
                return;
            }
            unit.findAll(TypeDeclaration.class, type -> type.getNameAsString().equals(unique)).forEach(type ->
                    type.walk(node -> node.getRange().ifPresent(range -> node.setRange(new Range(
                            restored(range.begin, finalText, segment), restored(range.end, finalText, segment))))));
        }

        /** La posición en el texto original de una posición dentro del tipo reubicado (una sola línea). */
        private Position restored(Position position, String finalText, int segment) {
            int relative = offsetOf(finalText, position) - segment;
            if (relative < 0 || relative >= hoisted.length()) {
                return position;
            }
            int nameEnd = hoisted.indexOf(unique) + unique.length();
            int inOriginal = relative >= nameEnd ? relative - (hoisted.length() - original.length()) : relative;
            int line = originalStart.line;
            int column = originalStart.column;
            for (int index = 0; index < inOriginal && index < original.length(); index++) {
                if (original.charAt(index) == '\n') {
                    line++;
                    column = 1;
                } else {
                    column++;
                }
            }
            return new Position(line, column);
        }
    }

    @Override
    public String toString() {
        return "LocalTypeDeclarations" + relocations;
    }
}

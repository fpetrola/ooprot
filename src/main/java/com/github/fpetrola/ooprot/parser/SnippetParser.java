package com.github.fpetrola.ooprot.parser;

import java.util.Map;
import java.util.function.Function;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.model.VariableName;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParseStart;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Providers;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.type.VoidType;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.type.Type;

/**
 * Convierte los strings que manda el agente en nodos AST o value objects, exigiendo que el texto
 * se consuma completo y que el resultado sea del tipo esperado. Es la defensa contra inyección:
 * un cuerpo que cierra la llave y abre otro método no parsea como bloque. Todo fallo es un rechazo
 * {@code INVALID_INPUT} que nombra el argumento. Rechaza todo fragmento con escapes Unicode
 * ({@code \\uXXXX}): javac los traduce antes de tokenizar y JavaParser no, así que el mismo texto
 * sería para uno un comentario o un literal y para el otro código (D-030, E-025).
 */
public final class SnippetParser {

    private static final int SHOWN_PREFIX = 120;
    private static final int MAX_RESPONSIBILITY_LENGTH = 500;

    private final ParserConfiguration configuration;

    public SnippetParser(int javaRelease) {
        this.configuration = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + javaRelease));
    }

    /** Las sentencias de un cuerpo de método, sin las llaves. */
    public ParsedBody body(String argument, String statements) {
        rejectUnicodeEscapes(argument, statements);
        BlockStmt block = parse(argument, statements, ParseStart.BLOCK, "{\n" + statements + "\n}",
                "las sentencias de un cuerpo de método, sin llaves exteriores ni declaraciones de otros miembros");
        return new ParsedBody(block);
    }

    public ParsedType type(String argument, String typeText) {
        rejectUnicodeEscapes(argument, typeText);
        String expected = "un tipo Java y nada más, sin anotaciones, void ni var (por ejemplo Dinero o Map<Libro, Dinero>)";
        Type type = parse(argument, typeText, ParseStart.TYPE, typeText.strip(), expected);
        if (!type.findAll(AnnotationExpr.class).isEmpty()) {
            throw invalid(argument, typeText, expected, "tiene anotaciones");
        }
        if (type.isVoidType() || type.isVarType() || "var".equals(type.asString())) {
            throw invalid(argument, typeText, expected, "void y var no son tipos de un valor; cada operación"
                    + " que acepte void (como tipo de retorno) lo pide aparte");
        }
        return new ParsedType(type);
    }

    /** Un tipo de retorno: un tipo como en {@link #type} o {@code void}. */
    public ParsedType returnType(String argument, String typeText) {
        rejectUnicodeEscapes(argument, typeText);
        if (typeText.strip().equals("void")) {
            return new ParsedType(new VoidType());
        }
        return type(argument, typeText);
    }

    /** Una única expresión Java, consumida completa (un argumento de constructor, un valor inicial). */
    public ParsedExpression expression(String argument, String text) {
        rejectUnicodeEscapes(argument, text);
        return new ParsedExpression(parse(argument, text, ParseStart.EXPRESSION, text.strip(),
                "una única expresión Java (por ejemplo BigDecimal.ZERO o new Dinero(0))"));
    }

    /**
     * Una expresión que no usa {@code null} en ninguna parte (ni envuelto en paréntesis, casts, ternarios o
     * llamadas): para los argumentos de constructor y los valores iniciales (E-079). {@code INVALID_INPUT} con
     * subcódigo {@code NULL_VALUE}.
     */
    public ParsedExpression nonNullExpression(String argument, String text) {
        ParsedExpression parsed = expression(argument, text);
        if (!parsed.copy().findAll(com.github.javaparser.ast.expr.NullLiteralExpr.class).isEmpty()) {
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "El argumento '" + argument + "' usa null: un"
                            + " colaborador ausente no es un objeto del dominio.")
                    .withSubcode("NULL_VALUE")
                    .withEvidence(Map.of("argument", argument, "value", shown(text)))
                    .requiring("Pasar el objeto que corresponde, un objeto nulo del dominio (Tipo.NINGUNO) o declarar el"
                            + " colaborador como estado interno con un valor inicial.")
                    .notValid("envolver null en un cast, un ternario o una llamada", "pasar un valor centinela sin comportamiento"));
        }
        return parsed;
    }

    /**
     * Una condición: una expresión con forma booleana (comparación, conector lógico, negación, mensaje,
     * nombre, literal booleano, {@code instanceof} o ternario). Una asignación, un literal que no es
     * booleano, una cuenta o una lambda no son condiciones. Si un mensaje no devuelve {@code boolean}, lo
     * dice javac.
     */
    public ParsedExpression condition(String argument, String text) {
        ParsedExpression parsed = expression(argument, text);
        if (!parsed.copy().accept(new BooleanShape(), null)) {
            throw invalid(argument, text, "una expresión booleana (por ejemplo monto.signum() >= 0)",
                    "no tiene forma de condición");
        }
        return parsed;
    }

    /** Un nombre de campo o de parámetro: un identificador que empieza con minúscula. */
    public VariableName variableName(String argument, String text) {
        rejectUnicodeEscapes(argument, text);
        return valueObject(argument, text, VariableName::new,
                "un identificador Java que empiece con minúscula (por ejemplo precios)");
    }

    /**
     * La responsabilidad de un concepto: una sola línea no vacía, de hasta 500 caracteres, sin caracteres de
     * control, sin cierre de comentario ({@code *}{@code /}) ni escapes Unicode: va dentro del Javadoc de la
     * clase y no puede convertirse en código.
     */
    public ParsedResponsibility responsibility(String argument, String text) {
        rejectUnicodeEscapes(argument, text);
        String expected = "una oración corta en una sola línea (por ejemplo Conoce el precio de cada libro.)";
        if (text.isBlank()) {
            throw invalid(argument, text, expected, "está vacía");
        }
        if (text.length() > MAX_RESPONSIBILITY_LENGTH) {
            throw invalid(argument, text, expected, "tiene más de " + MAX_RESPONSIBILITY_LENGTH + " caracteres");
        }
        if (text.codePoints().anyMatch(Character::isISOControl)) {
            throw invalid(argument, text, expected, "tiene caracteres de control o saltos de línea");
        }
        if (text.contains("*/")) {
            throw invalid(argument, text, expected, "contiene el cierre de un comentario");
        }
        return new ParsedResponsibility(text.strip());
    }


    public Selector selector(String argument, String text) {
        rejectUnicodeEscapes(argument, text);
        return valueObject(argument, text, Selector::new, "un identificador Java (por ejemplo precioDe)");
    }

    public ClassName className(String argument, String text) {
        rejectUnicodeEscapes(argument, text);
        return valueObject(argument, text, ClassName::new,
                "un nombre de clase simple, sin paquete, que empiece con mayúscula (por ejemplo Carrito)");
    }

    public PackageName packageName(String argument, String text) {
        rejectUnicodeEscapes(argument, text);
        return valueObject(argument, text, PackageName::new,
                "un nombre de paquete calificado (por ejemplo com.empresa.proyecto.domain)");
    }

    private <N extends Node> N parse(String argument, String original, ParseStart<N> start, String source,
            String expected) {
        ParseResult<N> result;
        try {
            result = new JavaParser(configuration).parse(start, Providers.provider(source));
        } catch (StackOverflowError e) {
            throw invalid(argument, original, expected, "anidamiento demasiado profundo");
        }
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            String problem = result.getProblems().isEmpty() ? "no parsea" : result.getProblem(0).getVerboseMessage();
            throw invalid(argument, original, expected, problem);
        }
        return result.getResult().get();
    }

    private <V> V valueObject(String argument, String text, Function<String, V> constructor, String expected) {
        try {
            return constructor.apply(text);
        } catch (IllegalArgumentException e) {
            throw invalid(argument, text, expected, e.getMessage());
        }
    }

    private static void rejectUnicodeEscapes(String argument, String text) {
        new UnicodeEscapes(text).firstPosition().ifPresent(position -> {
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                            "El argumento '" + argument + "' contiene un escape Unicode (\\u...) en la posición "
                                    + position + ". No se aceptan: javac los traduce antes de leer el código y"
                                    + " cambiarían el significado del fragmento.")
                    .withSubcode("UNICODE_ESCAPE")
                    .withEvidence(Map.of("argument", argument, "position", position, "value", shown(text)))
                    .requiring("Reenviar '" + argument + "' escribiendo los caracteres directamente, sin \\u.")
                    .notValid("usar \\u en comentarios o literales", "repetir la u (\\uu...)"));
        });
    }

    private static RejectedException invalid(String argument, String text, String expected, String problem) {
        return new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                        "El argumento '" + argument + "' no es " + expected + ": " + firstLine(problem))
                .withEvidence(Map.of("argument", argument, "value", shown(text)))
                .requiring("Reenviar la operación con '" + argument + "' como " + expected + ".")
                .notValid("incluir código fuera del fragmento pedido", "partir el fragmento en varios argumentos"));
    }

    private static String firstLine(String problem) {
        int end = problem.indexOf('\n');
        return end < 0 ? problem : problem.substring(0, end);
    }

    private static String shown(String text) {
        StringBuilder shown = new StringBuilder();
        text.codePoints().limit(SHOWN_PREFIX).forEach(c -> shown.append(Character.isISOControl(c) && c != '\n'
                ? String.format("\\u%04x", c) : Character.toString(c)));
        return text.codePointCount(0, text.length()) > SHOWN_PREFIX ? shown + "..." : shown.toString();
    }
}

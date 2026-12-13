package com.github.fpetrola.ooprot.operation.modeling;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.stmt.Statement;

/**
 * El código que genera el servidor alrededor de lo que mandó el agente (constructores, {@code equals},
 * inicializadores, constantes). Solo arma texto con nombres y fragmentos ya validados por el
 * {@code SnippetParser} y reimpresos desde su AST; lo parsea con el nivel de lenguaje del proyecto. Público desde la
 * Fase 9b: lo usan los refactorings que generan clases ({@code replaceTypeCodeWithState}).
 */
public final class GeneratedCode {

    private static final JavaParser PARSER = new JavaParser(new ParserConfiguration()
            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));

    private final String text;

    public GeneratedCode(String text) {
        this.text = text;
    }

    public Statement statement() {
        return parsed(PARSER.parseStatement(text));
    }

    public BodyDeclaration<?> member() {
        return parsed(PARSER.parseBodyDeclaration(text));
    }

    public Expression expression() {
        return parsed(PARSER.parseExpression(text));
    }

    private <N extends Node> N parsed(ParseResult<N> result) {
        return result.getResult().filter(node -> result.isSuccessful())
                .orElseThrow(() -> new IllegalStateException("El servidor generó código inválido: " + text + " "
                        + result.getProblems()));
    }
}

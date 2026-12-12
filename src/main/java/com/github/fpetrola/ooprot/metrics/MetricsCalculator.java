package com.github.fpetrola.ooprot.metrics;

import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Calcula las métricas de Lanza y Marinescu de un tipo del dominio sobre su AST con símbolos
 * resueltos. Las definiciones exactas (qué cuenta y qué no) están en DECISIONS D-036. Todo el código
 * del archivo se atribuye a su tipo principal: también el de clases anónimas, locales y anidadas, y el
 * de inicializadores (E-038, E-039). Si un símbolo que hace falta no resuelve, falla cerrado con
 * {@link UnresolvedSymbolException}.
 */
public final class MetricsCalculator {

    public ClassMetrics measure(TypeDeclaration<?> type) {
        return new ClassCode(type, new MeasuredClass(type)).metrics();
    }
}

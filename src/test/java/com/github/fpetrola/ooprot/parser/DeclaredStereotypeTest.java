package com.github.fpetrola.ooprot.parser;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.TypeDeclaration;

/** El estereotipo se deriva de la estructura (D-005, D-038); lo comparten la vista de lectura y las reglas. */
class DeclaredStereotypeTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "interface Pago { void pagar(); }|ROLE",
        "record Par(int x, int y) { }|VALUE_OBJECT",
        "enum Palo { ESPADA, BASTO }|VALUE_OBJECT",
        "class Dinero { private final int m; public boolean equals(Object o) { return false; } }|VALUE_OBJECT",
        "class Dinero { private final int m; }|CONCEPT",
        "class Contador { private int n; public boolean equals(Object o) { return false; } }|CONCEPT",
        "class Vacia { public boolean equals(Object o) { return false; } }|CONCEPT"
    })
    void derivaElEstereotipoDeLaEstructura(String codigo, Stereotype esperado) {
        TypeDeclaration<?> tipo = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25)).parse(codigo).getResult().orElseThrow().getType(0);

        assertThat(new DeclaredStereotype(tipo).stereotype()).isEqualTo(esperado);
    }
}

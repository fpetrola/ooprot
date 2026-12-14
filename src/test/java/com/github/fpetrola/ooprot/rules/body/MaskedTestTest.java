package com.github.fpetrola.ooprot.rules.body;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.javaparser.StaticJavaParser;

/**
 * D-160 (tramo 12d): el normalizador de máscaras de {@code TYPE_DISPATCH}. {@code (x & m)}, {@code ((x >> s) & m)},
 * {@code (x >>> s & m)} y {@code (x >> s)} con {@code m} y {@code s} literales o constantes son pruebas sobre {@code x},
 * con la máscara como parte del caso. Con la máscara o el corrimiento en un campo o un parámetro es el reconocimiento
 * genérico ({@code BitPattern}), no una prueba de caso.
 */
class MaskedTestTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(op & 0xC0)|op|&0xC0",
        "op & 0xC0|op|&0xC0",
        "(0xC0 & op)|op|&0xC0",
        "((op >> 3) & 0x07)|op|>>3&0x07",
        "(op >>> 3 & 7)|op|>>>3&7",
        "(op >> 6)|op|>>6",
        "(this.value & 0xC7)|this.value|&0xC7"
    })
    void lasFormasDeD160SonPruebasSobreX(String expresion, String sujeto, String mascara) {
        MaskedTest.Masked normalizada = MaskedTest.of(StaticJavaParser.parseExpression(expresion)).orElseThrow();

        assertThat(normalizada.subject().toString()).isEqualTo(sujeto);
        assertThat(normalizada.mask()).isEqualTo(mascara);
        assertThat(MaskedTest.isGeneric(StaticJavaParser.parseExpression(expresion))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"(value & mask)", "((value >> shift) & 0x07)", "(value & expected)", "(value >> shift)"})
    void conLaMascaraEnUnCampoOUnParametroNoEsPruebaDeCaso(String expresion) {
        assertThat(MaskedTest.of(StaticJavaParser.parseExpression(expresion))).isEmpty();
        assertThat(MaskedTest.isGeneric(StaticJavaParser.parseExpression(expresion))).isTrue();
    }

    @Test
    void loQueNoEsMascaraNoSeToca() {
        for (String expresion : new String[] {"op", "op + 1", "op.value()", "(op | 0x01)"}) {
            assertThat(MaskedTest.of(StaticJavaParser.parseExpression(expresion))).as(expresion).isEmpty();
            assertThat(MaskedTest.isGeneric(StaticJavaParser.parseExpression(expresion))).as(expresion).isFalse();
        }
    }
}

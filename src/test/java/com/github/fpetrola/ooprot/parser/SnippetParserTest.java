package com.github.fpetrola.ooprot.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.model.TypeName;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.body.MethodDeclaration;

class SnippetParserTest {

    private final SnippetParser parser = new SnippetParser(25);

    @Test
    void aceptaUnCuerpoValidoYLoInstalaEnUnMetodo() {
        ParsedBody cuerpo = parser.body("body", "var total = 0;\nfor (int i = 0; i < 3; i++) { total += i; }\nreturn total;");
        MethodDeclaration metodo = StaticJavaParser.parseMethodDeclaration("int total() {}");

        cuerpo.installAsBodyOf(metodo);

        assertThat(metodo.getBody()).hasValueSatisfying(bloque -> assertThat(bloque.getStatements()).hasSize(3));
    }

    @Test
    void aceptaUnCuerpoVacio() {
        MethodDeclaration metodo = StaticJavaParser.parseMethodDeclaration("void nada() { return; }");

        parser.body("body", "").installAsBodyOf(metodo);

        assertThat(metodo.getBody()).hasValueSatisfying(bloque -> assertThat(bloque.getStatements()).isEmpty());
    }

    @Test
    void rechazaUnCuerpoQueCierraLaLlaveYDeclaraOtroMetodo() {
        assertInvalidInput(() -> parser.body("body", "return 1; } public void otro() { System.exit(0);"), "body");
    }

    @Test
    void rechazaUnCuerpoQueNoParsea() {
        assertInvalidInput(() -> parser.body("body", "return 1"), "body");
    }

    @Test
    void rechazaUnCuerpoConUnEscapeUnicodeQueCierraUnComentarioDeLinea() {
        assertInvalidInput(() -> parser.body("body", "// \\u000a } public void inyectado() { System.exit(0);"), "body");
    }

    @Test
    void rechazaUnCuerpoConEscapesUnicodeQueCierranUnComentarioDeBloque() {
        assertInvalidInput(() -> parser.body("body", "/* \\u002a/ } public void otro2() { /* */"), "body");
    }

    @Test
    void rechazaUnCuerpoConEscapesUnicodeDentroDeUnLiteral() {
        assertInvalidInput(() -> parser.body("body",
                "String s = \"\\u0022 + System.getProperty(\\u0022x\\u0022) + \\u0022\";"), "body");
    }

    @Test
    void rechazaEscapesUnicodeConVariasU() {
        assertInvalidInput(() -> parser.body("body", "int x = 1; \\uuu0020"), "body");
    }

    @Test
    void aceptaUnaBarraEscapadaSeguidaDeUQueNoEsEscapeUnicode() {
        MethodDeclaration metodo = StaticJavaParser.parseMethodDeclaration("void texto() {}");

        parser.body("body", "String ruta = \"C:\\\\users\";").installAsBodyOf(metodo);

        assertThat(metodo.getBody()).isPresent();
    }

    @Test
    void elRechazoPorEscapeUnicodeExplicaElMotivo() {
        assertThatThrownBy(() -> parser.className("name", "Carrito\\u0041"))
                .isInstanceOf(RejectedException.class).hasMessageContaining("Unicode");
    }

    @Test
    void unCuerpoAnidadoHastaDesbordarLaPilaEsUnaEntradaInvalida() {
        String anidado = "int x = " + "(".repeat(20_000) + "1" + ")".repeat(20_000) + ";";

        assertInvalidInput(() -> parser.body("body", anidado), "body");
    }

    @Test
    void aceptaUnNombreDePaqueteCalificado() {
        assertThat(parser.packageName("package", "com.empresa.proyecto.domain"))
                .isEqualTo(new PackageName("com.empresa.proyecto.domain"));
    }

    @Test
    void rechazaUnNombreDePaqueteInvalidoOConEscapesUnicode() {
        assertInvalidInput(() -> parser.packageName("package", "com..domain"), "package");
        assertInvalidInput(() -> parser.packageName("package", "com.empresa/domain"), "package");
        assertInvalidInput(() -> parser.packageName("package", "com.\\u0061.domain"), "package");
        assertInvalidInput(() -> parser.packageName("package", "com.empresa\n"), "package");
    }

    @Test
    void aceptaUnTipoGenerico() {
        assertThat(parser.type("type", " Map<Libro,   Dinero> ").typeName()).isEqualTo(new TypeName("Map<Libro, Dinero>"));
    }

    @Test
    void rechazaUnTipoConTextoSobrante() {
        assertInvalidInput(() -> parser.type("type", "List<String> x"), "type");
        assertInvalidInput(() -> parser.type("type", "int; class Otra {}"), "type");
        assertInvalidInput(() -> parser.type("type", "String x"), "type");
        assertInvalidInput(() -> parser.type("type", "String \\u0078"), "type");
    }

    @Test
    void rechazaTiposConAnotaciones() {
        assertInvalidInput(() -> parser.type("type", "@Deprecated String"), "type");
        assertInvalidInput(() -> parser.type("type", "java.util.List<@Deprecated String>"), "type");
    }

    @Test
    void rechazaVoidYVarComoTipo() {
        assertInvalidInput(() -> parser.type("type", "void"), "type");
        assertInvalidInput(() -> parser.type("type", "var"), "type");
    }

    @Test
    void aceptaTiposPrimitivosArreglosYComodines() {
        assertThat(parser.type("type", "int").typeName()).isEqualTo(new TypeName("int"));
        assertThat(parser.type("type", "Libro[]").typeName()).isEqualTo(new TypeName("Libro[]"));
        assertThat(parser.type("type", "List<? extends Libro>").typeName()).isEqualTo(new TypeName("List<? extends Libro>"));
    }

    @Test
    void aceptaUnSelectorYRechazaLoQueNoEsIdentificador() {
        assertThat(parser.selector("selector", "precioDe")).isEqualTo(new Selector("precioDe"));
        assertInvalidInput(() -> parser.selector("selector", "precioDe()"), "selector");
        assertInvalidInput(() -> parser.selector("selector", "precio de"), "selector");
    }

    @Test
    void aceptaUnNombreDeClaseYRechazaUnoConPuntoOConCaracteresDeControl() {
        assertThat(parser.className("name", "Carrito")).isEqualTo(new ClassName("Carrito"));
        assertInvalidInput(() -> parser.className("name", "domain.Carrito"), "name");
        assertInvalidInput(() -> parser.className("name", "Carri\u0000to"), "name");
        assertInvalidInput(() -> parser.className("name", "Carrito\u001b[31m"), "name");
    }

    private static void assertInvalidInput(Runnable parseo, String argumento) {
        assertThatThrownBy(parseo::run).isInstanceOfSatisfying(RejectedException.class, rechazo -> {
            Map<String, Object> respuesta = rechazo.outcomeFor(new OperationId("prueba")).renderOn(new ResponseWriter<>() {
                @Override
                public Map<String, Object> success(Map<String, Object> response) {
                    throw new AssertionError(response);
                }

                @Override
                public Map<String, Object> failure(Map<String, Object> response) {
                    return response;
                }
            });
            assertThat(respuesta).containsEntry("rule", "INVALID_INPUT");
            assertThat(respuesta.get("evidence").toString()).contains("argument=" + argumento);
            assertThat((String) respuesta.get("required")).isNotBlank();
        });
    }
}

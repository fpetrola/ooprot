package com.github.fpetrola.ooprot.protocol;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;

/**
 * Lo que el servidor le dice a la LLM ({@code alternative}, {@code required}, {@code reason}, las sugerencias, las
 * descripciones y las {@code instructions}) solo manda a operaciones que existen (revisión de la Fase 5). Una
 * operación documentada en OPERACIONES.md que el catálogo de producción todavía no registra aparece, si aparece,
 * seguida de "(planificada)"; y una sugerencia ({@code suggesting(operación, ...)}) nombra siempre una operación
 * registrada.
 */
class TextosConOperacionesRegistradasTest {

    private static final Pattern FILA_DEL_INDICE = Pattern.compile("^\\| \\[(\\w+)\\]\\(#\\w+\\) \\|.*$");
    private static final String MARCA = " (planificada)";

    private final List<String> registradas = new ArrayList<>();
    private final List<String> planificadas = new ArrayList<>();
    private final JavaParser parser = new JavaParser(new ParserConfiguration()
            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));

    @BeforeEach
    void leerCatalogos() throws IOException {
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        OperationCatalog.production(reglas, new WritePipeline(new InMemoryCompiler(), reglas))
                .forEach(operacion -> registradas.add(operacion.describeOn((nombre, descripcion, parametros) -> nombre.toString())));
        for (String linea : Files.readAllLines(Path.of("wiki/OPERACIONES.md"))) {
            Matcher fila = FILA_DEL_INDICE.matcher(linea);
            if (fila.matches() && !registradas.contains(fila.group(1))) {
                planificadas.add(fila.group(1));
            }
        }
    }

    @Test
    void hayOperacionesPlanificadasQueVigilar() {
        assertThat(planificadas).contains("exposeForBoundary", "requestApproval")
                .doesNotContain("removeMethod", "defineRole", "addImplementor", "generalizeCollaborator");
    }

    /** Fase 9: una operación que ya está registrada no se sigue anunciando como planificada. */
    @Test
    void ningunTextoMarcaComoPlanificadaUnaOperacionRegistrada() throws IOException {
        List<String> marcadas = new ArrayList<>();
        for (Path fuente : fuentes()) {
            CompilationUnit unidad = parser.parse(fuente).getResult().orElseThrow();
            Stream.concat(unidad.findAll(Expression.class).stream().filter(TextosConOperacionesRegistradasTest::esTextoEntero)
                            .map(TextosConOperacionesRegistradasTest::texto),
                    unidad.findAll(TextBlockLiteralExpr.class).stream().map(TextBlockLiteralExpr::asString))
                    .forEach(texto -> registradas.forEach(operacion -> {
                        if (Pattern.compile("\\b" + operacion + MARCA.replace("(", "\\(").replace(")", "\\)"))
                                .matcher(texto).find()) {
                            marcadas.add(fuente.getFileName() + ": " + operacion);
                        }
                    }));
        }

        assertThat(marcadas).isEmpty();
    }

    @Test
    void ningunTextoNombraUnaOperacionNoRegistradaSinMarcarlaComoPlanificada() throws IOException {
        List<String> sinMarca = new ArrayList<>();
        for (Path fuente : fuentes()) {
            CompilationUnit unidad = parser.parse(fuente).getResult().orElseThrow();
            Stream.concat(unidad.findAll(Expression.class).stream().filter(TextosConOperacionesRegistradasTest::esTextoEntero)
                            .map(TextosConOperacionesRegistradasTest::texto),
                    unidad.findAll(TextBlockLiteralExpr.class).stream().map(TextBlockLiteralExpr::asString))
                    .forEach(texto -> planificadas.forEach(operacion -> {
                        Matcher nombre = Pattern.compile("\\b" + operacion + "\\b").matcher(texto);
                        while (nombre.find()) {
                            if (!texto.startsWith(MARCA, nombre.end())) {
                                sinMarca.add(fuente.getFileName() + ": " + texto);
                            }
                        }
                    }));
        }

        assertThat(sinMarca).isEmpty();
    }

    @Test
    void cadaSugerenciaNombraUnaOperacionRegistrada() throws IOException {
        List<String> ajenas = new ArrayList<>();
        for (Path fuente : fuentes()) {
            parser.parse(fuente).getResult().orElseThrow().findAll(MethodCallExpr.class).stream()
                    .filter(llamada -> llamada.getNameAsString().equals("suggesting") && llamada.getArguments().size() == 3)
                    .map(llamada -> llamada.getArgument(0))
                    .filter(StringLiteralExpr.class::isInstance)
                    .map(argumento -> ((StringLiteralExpr) argumento).asString())
                    .filter(operacion -> !registradas.contains(operacion))
                    .forEach(operacion -> ajenas.add(fuente.getFileName() + ": " + operacion));
        }

        assertThat(ajenas).isEmpty();
    }

    /** Un literal o una concatenación con {@code +} que no es parte de otra más grande. */
    private static boolean esTextoEntero(Expression expresion) {
        boolean parteDeOtra = expresion.getParentNode().filter(TextosConOperacionesRegistradasTest::esConcatenacion).isPresent();
        return !parteDeOtra && (expresion instanceof StringLiteralExpr || esConcatenacion(expresion));
    }

    private static boolean esConcatenacion(Node nodo) {
        return nodo instanceof BinaryExpr binaria && binaria.getOperator() == BinaryExpr.Operator.PLUS;
    }

    /** El texto de los literales, en orden; lo que no es literal queda como un hueco. */
    private static String texto(Expression expresion) {
        if (expresion instanceof StringLiteralExpr literal) {
            return literal.asString();
        }
        if (esConcatenacion(expresion)) {
            BinaryExpr binaria = (BinaryExpr) expresion;
            return texto(binaria.getLeft()) + texto(binaria.getRight());
        }
        return "\u0000";
    }

    private static List<Path> fuentes() throws IOException {
        try (Stream<Path> archivos = Files.walk(Path.of("src/main/java"))) {
            return archivos.filter(archivo -> archivo.toString().endsWith(".java")).sorted().toList();
        }
    }
}

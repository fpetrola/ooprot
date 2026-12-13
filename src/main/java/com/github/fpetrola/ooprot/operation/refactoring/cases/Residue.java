package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchStmt;

/**
 * El residuo de la especialización (9b.2, falla cerrado): los usos del código de tipo que no se pudieron evaluar, cada
 * uno con su subcódigo de 9b.3 y {@code {method, case, expression, reason}}. Se juntan todos (de todos los métodos y
 * casos, y de los usos en el resto del dominio) y se responden en un solo rechazo, un {@code PRECONDITION_FAILED} por
 * subcódigo con su lista en {@code evidence.items}. Lista cerrada de usos (riesgo de 9b.11): lo que no está en la lista
 * y no se pudo evaluar también es residuo.
 */
public final class Residue {

    private final List<Map<String, Object>> items = new ArrayList<>();

    /** Agrega un impedimento. */
    public void add(String subcode, String method, String caseName, String expression, String reason) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("subcode", subcode);
        item.put("method", method);
        item.put("case", caseName);
        item.put("expression", expression);
        item.put("reason", reason);
        if (!items.contains(item)) {
            items.add(Collections.unmodifiableMap(item));
        }
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Los subcódigos encontrados, sin repetir, en el orden en que aparecieron. */
    public List<String> subcodes() {
        Set<String> subcodes = new LinkedHashSet<>();
        items.forEach(item -> subcodes.add((String) item.get("subcode")));
        return List.copyOf(subcodes);
    }

    /** Cada impedimento ({@code subcode}, {@code method}, {@code case}, {@code expression}, {@code reason}). */
    public List<Map<String, Object>> items() {
        return List.copyOf(items);
    }

    /** Un {@code PRECONDITION_FAILED} por subcódigo, con sus impedimentos en {@code evidence.items}. */
    public List<Rejection> asRejections(Function<String, String> required) {
        List<Rejection> rejections = new ArrayList<>();
        for (String subcode : subcodes()) {
            List<Map<String, Object>> found = items.stream().filter(item -> subcode.equals(item.get("subcode")))
                    .map(item -> {
                        Map<String, Object> copy = new LinkedHashMap<>(item);
                        copy.remove("subcode");
                        return (Map<String, Object>) copy;
                    }).toList();
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, found.size() + " uso(s) del código de tipo que el"
                            + " refactoring no puede trasladar sin cambiar el comportamiento: " + found.getFirst().get("reason"))
                    .withSubcode(subcode)
                    .withEvidence(Map.of("items", found))
                    .requiring(required.apply(subcode))
                    .notValid("escribir el cambio a mano por fuera del protocolo",
                            "esconder la prueba en un método privado o en otra clase"));
        }
        return rejections;
    }

    /**
     * Revisa un cuerpo ya especializado (antes de materializar los casos) con la lista blanca por omisión: los
     * argumentos solo valen para métodos que nadie declara (ninguno), y los {@code return} devuelven el código.
     *
     * @param roleSelectors los mensajes del rol: enviarlos a un caso es válido
     * @param insideType    si el cuerpo es de un método del código de tipo (el código suelto es suyo)
     */
    public void scan(BlockStmt body, OrdinalCases cases, Set<String> roleSelectors, boolean insideType, String method,
            String caseName) {
        scan(body, cases, CodePositions.inSpecializedBody(cases, roleSelectors, null, true, (call, index) -> false, body),
                insideType, method, caseName);
    }

    /**
     * Revisa un cuerpo ya especializado (antes de materializar los casos): lo que quedó del código, cada caso fuera de
     * las posiciones de la lista blanca ({@link CodePositions}), su texto, estáticos, envíos que no se pudieron evaluar
     * y pruebas que no se pudieron podar.
     *
     * @param insideType si el cuerpo es de un método del código de tipo (el código suelto es suyo)
     */
    public void scan(BlockStmt body, OrdinalCases cases, CodePositions positions, boolean insideType, String method,
            String caseName) {
        String code = cases.codeField();
        String type = cases.typeName();
        body.walk(Node.class, node -> {
            if (node instanceof Expression expression && CaseMark.isMarked(expression)) {
                positions.check(expression).ifPresent(found -> add(found.subcode(), method, caseName, found.node(),
                        found.reason()));
            }
            switch (node) {
                case FieldAccessExpr access when access.getNameAsString().equals(code) && !CaseMark.isMarked(access.getScope()) ->
                        add("CODE_OF_ANOTHER_INSTANCE", method, caseName, access, "se lee el código de otra instancia que no"
                                + " es una constante conocida");
                case FieldAccessExpr access when isType(access.getScope(), type) -> add("STATIC_MEMBER", method, caseName,
                        access, "usa un miembro estático del código de tipo que no es una de sus constantes");
                case NameExpr name when insideType && name.getNameAsString().equals(code) -> add("CODE_OF_ANOTHER_INSTANCE",
                        method, caseName, name, "el código queda sin evaluar");
                case ObjectCreationExpr creation when creation.getType().getNameAsString().equals(type) ->
                        add("CODE_WITHOUT_CASE", method, caseName, creation, "construye un código que no es el de ninguna"
                                + " constante (o que no se pudo plegar)");
                case MethodCallExpr call -> call(call, type, insideType, method, caseName);
                case MethodReferenceExpr reference when insideType && reference.getScope() instanceof ThisExpr ->
                        add("CASE_COMPARISON", method, caseName, reference, "usa el propio caso en una referencia a método");
                case SwitchExpr switchExpr when ConstantFolding.integralValue(switchExpr.getSelector()).isPresent()
                        || switchExpr.getSelector().isStringLiteralExpr() ->
                        add(thrownSend(switchExpr) ? "CODE_OF_ANOTHER_INSTANCE" : "UNFOLDABLE_TEST", method, caseName,
                                switchExpr, thrownSend(switchExpr) ? "un envío con argumento constante que lanza no es el lado"
                                        + " derecho entero de una asignación al campo, la expresión de un return ni una sentencia"
                                        : "un switch con selector constante que no se pudo podar");
                case com.github.javaparser.ast.stmt.TryStmt tryStmt -> add("UNFOLDABLE_TEST", method, caseName,
                        "try { ... }", "un try: la especialización no razona sobre catch ni finally");
                case IfStmt ifStmt when ifStmt.getCondition().isBooleanLiteralExpr() -> add("UNFOLDABLE_TEST", method,
                        caseName, ifStmt.getCondition(), "una prueba que no se pudo podar");
                case ConditionalExpr conditional when conditional.getCondition().isBooleanLiteralExpr() ->
                        add("UNFOLDABLE_TEST", method, caseName, conditional, "un ternario que no se pudo podar");
                case SwitchStmt switchStmt when ConstantFolding.integralValue(switchStmt.getSelector()).isPresent() ->
                        add("UNFOLDABLE_TEST", method, caseName, switchStmt.getSelector(), "un switch que no se pudo podar"
                                + " (un break anidado en la entrada elegida)");
                default -> {
                }
            }
        });
    }

    private void call(MethodCallExpr call, String type, boolean insideType, String method, String caseName) {
        String selector = call.getNameAsString();
        if (call.getScope().filter(scope -> isType(scope, type)).isPresent()
                && (selector.equals("values") || selector.equals("valueOf"))) {
            add("TEXT_OF_THE_CODE", method, caseName, call, "usa la lista o el nombre de los casos del enum");
        } else if (call.getScope().filter(scope -> isType(scope, type)).isPresent()) {
            add("STATIC_MEMBER", method, caseName, call, "usa un método estático del código de tipo");
        } else if (insideType && call.getScope().isEmpty() && (selector.equals("equals") || selector.equals("hashCode"))) {
            add("CASE_COMPARISON", method, caseName, call, "usa la igualdad o el hash del propio caso: después del cambio"
                    + " son los de otro objeto");
        } else if (insideType && call.getScope().isEmpty() && (selector.equals("toString") || selector.equals("name")
                || selector.equals("ordinal") || selector.equals("compareTo") || selector.equals("values")
                || selector.equals("valueOf"))) {
            add("TEXT_OF_THE_CODE", method, caseName, call, "usa el texto, el orden o la posición del propio caso");
        }
    }

    private static boolean thrownSend(SwitchExpr switchExpr) {
        return ConstantFolding.thrownBy(switchExpr).isPresent();
    }

    private static boolean isType(Expression expression, String type) {
        return expression instanceof NameExpr name && name.getNameAsString().equals(type) && !CaseMark.isMarked(name);
    }

    private void add(String subcode, String method, String caseName, Node node, String reason) {
        add(subcode, method, caseName, node.toString(), reason);
    }
}

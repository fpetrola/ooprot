package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.operation.modeling.GeneratedCode;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;

/**
 * Un método del dueño que pasa a ser un mensaje del rol de estado (9b.3, segunda y tercera fuente), con el mismo
 * selector: recibe los parámetros del método más los campos del dueño que lee el cuerpo; en forma de valor devuelve lo
 * mismo, en forma de transición devuelve el rol. El dueño queda delegando: {@code return estado.penalidad(costo);},
 * {@code estado.verificar();} o {@code estado = estado.retirar();} (D-096).
 */
public final class MovedMessage {

    private final MethodDeclaration ownerMethod;
    private final TranslatableShape shape;
    private final Map<String, Type> fieldTypes;
    private final String stateField;
    private final boolean stateShadowed;

    /**
     * @param fieldTypes    el tipo declarado de cada campo del dueño
     * @param stateShadowed si un parámetro o una variable local del método se llama como el campo de estado
     */
    public MovedMessage(MethodDeclaration ownerMethod, TranslatableShape shape, Map<String, Type> fieldTypes,
            String stateField, boolean stateShadowed) {
        this.ownerMethod = ownerMethod;
        this.shape = shape;
        this.fieldTypes = Map.copyOf(fieldTypes);
        this.stateField = stateField;
        this.stateShadowed = stateShadowed;
    }

    public String selector() {
        return ownerMethod.getNameAsString();
    }

    /** La aridad del método del dueño (para encontrarlo al reescribirlo). */
    public int ownerArity() {
        return ownerMethod.getParameters().size();
    }

    /** La firma del mensaje del rol, sin cuerpo ni modificadores. */
    public MethodDeclaration signature(String role) {
        MethodDeclaration signature = new MethodDeclaration();
        signature.setName(selector());
        signature.setType(shape.isTransition() ? new ClassOrInterfaceType(null, role) : ownerMethod.getType().clone());
        NodeList<Parameter> parameters = new NodeList<>();
        ownerMethod.getParameters().forEach(parameter -> parameters.add(parameter.clone()));
        shape.fieldsRead().forEach(field -> parameters.add(new Parameter(fieldTypes.get(field).clone(), field)));
        signature.setParameters(parameters);
        signature.setThrownExceptions(new NodeList<>(ownerMethod.getThrownExceptions().stream()
                .map(thrown -> (com.github.javaparser.ast.type.ReferenceType) thrown.clone()).toList()));
        signature.removeBody();
        return signature;
    }

    /** El cuerpo del caso, adaptado a la forma (con las marcas de los casos). */
    public BlockStmt bodyFor(String caseName) {
        return shape.bodyFor(caseName);
    }

    /** El cuerpo con que queda el método en el dueño: delega en el estado. */
    public BlockStmt ownerBody() {
        List<String> arguments = new ArrayList<>();
        ownerMethod.getParameters().forEach(parameter -> arguments.add(parameter.getNameAsString()));
        arguments.addAll(shape.fieldsRead());
        String state = stateShadowed ? "this." + stateField : stateField;
        String send = state + "." + selector() + "(" + String.join(", ", arguments) + ")";
        String statement = shape.isTransition() ? state + " = " + send + ";"
                : ownerMethod.getType().isVoidType() ? send + ";" : "return " + send + ";";
        return new GeneratedCode("{\n" + statement + "\n}").statement().asBlockStmt();
    }
}

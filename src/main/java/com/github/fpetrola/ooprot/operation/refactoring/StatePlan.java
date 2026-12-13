package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.operation.modeling.NewClass;
import com.github.fpetrola.ooprot.operation.polymorphism.RoleContract;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.operation.refactoring.cases.MovedMessage;
import com.github.fpetrola.ooprot.operation.refactoring.cases.OrdinalCases;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * El resultado de {@code replaceTypeCodeWithState} ya decidido (9b.3, "qué genera"), listo para convertirse en un
 * {@link ChangeSet}: el rol con sus mensajes (los métodos del código de tipo que dependen del receptor y los que se
 * trasladan desde el dueño), un implementador {@code final} por constante, sin colaboradores y con constructor sin
 * argumentos, y la reescritura del dominio: el dueño delega en el estado, cada referencia a una constante pasa a
 * {@code new Caso()} (también el {@code initial} del campo), las referencias de tipo pasan al rol si se llama distinto, y
 * el archivo del código de tipo se borra (o lo reemplaza el rol, si se llama igual). Una sola escritura, atómica.
 */
final class StatePlan {

    private final ClassName code;
    private final PackageName codePackage;
    private final ClassName role;
    private final ParsedResponsibility roleResponsibility;
    private final OrdinalCases cases;
    private final StateNames names;
    private final Map<String, ParsedResponsibility> stateResponsibilities;
    private final List<MethodDeclaration> roleMessages = new ArrayList<>();
    private final Map<String, List<MethodDeclaration>> implementations = new LinkedHashMap<>();
    private final List<MovedMessage> moved;
    private final ClassName owner;
    private final List<ClassName> mentioning;
    private final List<ImportDeclaration> imports;

    StatePlan(ClassName code, PackageName codePackage, ClassName role, ParsedResponsibility roleResponsibility,
            OrdinalCases cases, StateNames names, Map<String, ParsedResponsibility> stateResponsibilities,
            Map<MethodDeclaration, Map<String, BlockStmt>> receiverBodies, List<MovedMessage> moved, ClassName owner,
            List<ClassName> mentioning, List<ImportDeclaration> imports) {
        this.code = code;
        this.codePackage = codePackage;
        this.role = role;
        this.roleResponsibility = roleResponsibility;
        this.cases = cases;
        this.names = names;
        this.stateResponsibilities = Map.copyOf(stateResponsibilities);
        this.moved = List.copyOf(moved);
        this.owner = owner;
        this.mentioning = List.copyOf(mentioning);
        this.imports = List.copyOf(imports);
        cases.cases().forEach(constant -> implementations.put(constant, new ArrayList<>()));
        receiverBodies.forEach((method, bodies) -> {
            MethodDeclaration signature = method.clone();
            signature.removeBody();
            signature.setModifiers(new NodeList<>());
            signature.setAnnotations(new NodeList<>());
            signature.removeJavaDocComment();
            add(signature, bodies::get);
        });
        moved.forEach(message -> add(message.signature(role.toString()), message::bodyFor));
    }

    private void add(MethodDeclaration signature, java.util.function.Function<String, BlockStmt> bodyFor) {
        renameCode(signature);
        roleMessages.add(signature);
        for (String constant : cases.cases()) {
            BlockStmt body = bodyFor.apply(constant);
            OrdinalCases.materialize(body, constant, names::of);
            MethodDeclaration implementation = signature.clone();
            implementation.setModifiers(Modifier.Keyword.PUBLIC);
            implementation.addMarkerAnnotation("Override");
            implementation.setBody(body);
            renameCode(implementation);
            implementations.get(constant).add(implementation);
        }
    }

    /**
     * El rol y los cuerpos generados pasan por las mismas revisiones que {@code defineRole} y {@code addImplementor}
     * (D-111): un mensaje sin parámetros que devuelve un dato suelto es {@code ROLE_ACCESSOR} (D-103) y un cuerpo que
     * solo lanza {@code UnsupportedOperationException} es {@code REFUSED_MESSAGE} (D-105). Un estado que lanza
     * {@code IllegalStateException} con el motivo sigue siendo legítimo.
     */
    List<Rejection> verify(DomainSnapshot snapshot) {
        List<Rejection> rejections = new ArrayList<>();
        roleMessages.stream().filter(message -> message.getParameters().isEmpty()
                        && RoleContract.isLooseData(message.getType(), role, snapshot))
                .forEach(message -> rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "El rol " + role + " tendría el"
                                + " mensaje '" + message.getNameAsString() + "', que no recibe nada y devuelve un "
                                + message.getType() + ": es un dato de cada estado, no un comportamiento.")
                        .withSubcode("ROLE_ACCESSOR")
                        .withEvidence(Map.of("role", role.toString(), "member", message.getNameAsString() + "/0",
                                "returnType", message.getType().toString()))
                        .requiring("Antes de reemplazar el código de tipo, reescribir lo que lee ese dato para que le pida"
                                + " al código el trabajo (defineMessage) y quitar el método con removeMethod; si no se puede,"
                                + " escalate.")
                        .notValid("devolver el dato envuelto en un value object sin comportamiento",
                                "un código, un nombre o un número por estado para decidir afuera")));
        implementations.forEach((constant, methods) -> methods.stream().filter(RoleContract::refuses)
                .forEach(method -> rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, names.of(constant)
                                + " contestaría el mensaje '" + method.getNameAsString() + "' de " + role + " lanzando"
                                + " UnsupportedOperationException: no cumpliría el rol, lo rechazaría.")
                        .withSubcode("REFUSED_MESSAGE")
                        .withEvidence(Map.of("class", names.of(constant), "role", role.toString(),
                                "member", method.getNameAsString() + "/" + method.getParameters().size()))
                        .requiring("Que el código de tipo diga con la regla del dominio por qué ese caso no admite el"
                                + " mensaje (IllegalStateException con el motivo) antes de reemplazarlo; si no se puede,"
                                + " escalate.")
                        .notValid("cuerpos vacíos o que lanzan UnsupportedOperationException para cumplir el rol"))));
        return rejections;
    }

    ChangeSet changes(DomainSnapshot snapshot) {
        ChangeSet changes = role.equals(code) ? ChangeSet.empty() : snapshot.deleting(code);
        changes = changes.followedBy(NewClass.named(role, codePackage).createRole(snapshot, declaration -> {
            roleResponsibility.installAsJavadocOf(declaration);
            roleMessages.forEach(message -> declaration.addMember(message.clone()));
            addImports(declaration);
        }));
        for (String constant : cases.cases()) {
            changes = changes.followedBy(NewClass.named(new ClassName(names.of(constant)), codePackage).create(snapshot,
                    declaration -> {
                        stateResponsibilities.get(constant).installAsJavadocOf(declaration);
                        declaration.addImplementedType(role.toString());
                        implementations.get(constant).forEach(declaration::addMember);
                        addImports(declaration);
                    }));
        }
        for (ClassName name : mentioning) {
            changes = changes.followedBy(snapshot.edit(name, type -> rewrite(type, name.equals(owner))));
        }
        return changes.withNext(next());
    }

    /**
     * Lo que queda a criterio del agente (9b.3, respuesta): cada mensaje generado que lanza en todos los estados menos
     * uno (puede ser una pregunta disfrazada o un mensaje que sobra), y cerrar la sesión con {@code validateSession}.
     */
    List<Map<String, Object>> next() {
        List<Map<String, Object>> next = new ArrayList<>();
        for (int i = 0; i < roleMessages.size(); i++) {
            int index = i;
            List<String> answering = cases.cases().stream()
                    .filter(constant -> !onlyThrows(implementations.get(constant).get(index))).map(names::of).toList();
            if (answering.size() == 1 && cases.cases().size() > 1) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("review", roleMessages.get(i).getNameAsString());
                item.put("answeredOnlyBy", answering.getFirst());
                item.put("reason", "el mensaje lanza en todos los estados menos " + answering.getFirst() + ": revisar si"
                        + " es la transición del dominio o si sobra");
                next.add(item);
            }
        }
        next.add(Map.of("operation", "validateSession", "reason", "cerrar la sesión revisa el rol " + role
                + " y sus estados con las reglas de sesión"));
        return next;
    }

    private static boolean onlyThrows(MethodDeclaration method) {
        return method.getBody().map(body -> body.getStatements().size() == 1
                && body.getStatement(0).isThrowStmt()).orElse(false);
    }

    private void rewrite(TypeDeclaration<?> type, boolean isOwner) {
        if (isOwner) {
            for (MovedMessage message : moved) {
                type.getMethodsByName(message.selector()).stream()
                        .filter(method -> method.getParameters().size() == message.ownerArity()).findFirst()
                        .ifPresent(method -> method.setBody(message.ownerBody()));
            }
        }
        type.findAll(FieldAccessExpr.class, access -> access.getScope() instanceof NameExpr scope
                        && scope.getNameAsString().equals(code.toString()) && cases.cases().contains(access.getNameAsString()))
                .forEach(access -> access.replace(new ObjectCreationExpr(null,
                        new ClassOrInterfaceType(null, names.of(access.getNameAsString())), new NodeList<>())));
        renameCode(type);
        if (!role.equals(code)) {
            type.findCompilationUnit().ifPresent(unit -> unit.getImports().stream()
                    .filter(found -> !found.isStatic() && found.getName().getIdentifier().equals(code.toString()))
                    .forEach(found -> found.setName(found.getName().getQualifier()
                            .map(qualifier -> qualifier + "." + role).orElse(role.toString()))));
        }
    }

    /** Las referencias de tipo al código pasan al rol (si se llama distinto). */
    private void renameCode(Node node) {
        if (role.equals(code)) {
            return;
        }
        node.findAll(ClassOrInterfaceType.class, type -> type.getScope().isEmpty()
                        && type.getNameAsString().equals(code.toString()))
                .forEach(type -> type.setName(role.toString()));
    }

    /** Los imports del código de tipo y del dueño que la clase nueva usa. */
    private void addImports(ClassOrInterfaceDeclaration declaration) {
        Set<String> used = new HashSet<>();
        declaration.findAll(ClassOrInterfaceType.class).forEach(type -> used.add(type.getNameAsString()));
        declaration.findAll(NameExpr.class).forEach(name -> used.add(name.getNameAsString()));
        declaration.findCompilationUnit().ifPresent(unit -> imports.stream()
                .filter(found -> found.isAsterisk() || used.contains(found.getName().getIdentifier()))
                .filter(found -> !found.getName().getIdentifier().equals(code.toString()))
                .filter(found -> unit.getImports().stream().noneMatch(present -> present.equals(found)))
                .forEach(found -> unit.addImport(found.clone())));
    }
}

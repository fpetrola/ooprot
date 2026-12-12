package com.github.fpetrola.ooprot.pipeline;

import java.util.List;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.BodyDeclaration;

/**
 * Operación de escritura de prueba (Fase 3), solo para ejercitar las reglas en escenarios mientras el
 * catálogo no tiene operaciones de escritura: agrega un miembro completo (método o campo, escrito por
 * el agente) a una clase del dominio, o crea la clase con ese miembro si no existe. No valida nada por
 * su cuenta: todo lo juzgan las reglas y javac.
 */
public final class AgregarMiembroDePrueba implements WriteOperation<AgregarMiembroDePrueba.Intencion> {

    public static final OperationId NOMBRE = new OperationId("agregarMiembroDePrueba");

    private static final JavaParser PARSER = new JavaParser(new ParserConfiguration()
            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));

    /** Lo que pidió el agente: la clase y el miembro, ya parseado. */
    public record Intencion(ClassName clase, BodyDeclaration<?> miembro) {
    }

    @Override
    public boolean answersTo(OperationId name) {
        return NOMBRE.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NOMBRE, "Agrega un miembro a una clase de prueba.", ParameterSpec.none()
                .withRequiredText("class", "Nombre simple de la clase.")
                .withRequiredText("member", "Declaración completa del método o campo."));
    }

    @Override
    public Intencion parse(OperationRequest request, SnippetParser parser) {
        return new Intencion(parser.className("class", request.requiredText("class")),
                PARSER.parseBodyDeclaration(request.requiredText("member")).getResult().orElseThrow());
    }

    @Override
    public List<Precondition<Intencion>> preconditions() {
        return List.of();
    }

    @Override
    public ChangeSet transform(Intencion intencion, DomainSnapshot foto) {
        if (foto.contains(intencion.clase())) {
            return foto.edit(intencion.clase(), clase -> clase.addMember(intencion.miembro().clone()));
        }
        return foto.newClass(intencion.clase(), clase -> {
            clase.setJavadocComment("Clase de prueba.");
            clase.addMember(intencion.miembro().clone());
        });
    }
}

package com.github.fpetrola.ooprot.pipeline;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedBody;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.MethodDeclaration;

/**
 * Operación de escritura mínima, solo para probar el núcleo (Fase 1): crea una clase del dominio
 * con un método {@code void probar()} cuyo cuerpo manda el agente. Precondición: la clase no existe.
 */
public final class CrearClaseDePrueba implements WriteOperation<CrearClaseDePrueba.Intencion> {

    public static final OperationId NOMBRE = new OperationId("crearClaseDePrueba");

    private final Runnable duranteLaTransformacion;
    private final List<Precondition<Intencion>> precondiciones;

    public CrearClaseDePrueba() {
        this(() -> { });
    }

    public CrearClaseDePrueba(Runnable duranteLaTransformacion) {
        this(duranteLaTransformacion, List.of(CrearClaseDePrueba::laClaseNoExiste));
    }

    private CrearClaseDePrueba(Runnable duranteLaTransformacion, List<Precondition<Intencion>> precondiciones) {
        this.duranteLaTransformacion = duranteLaTransformacion;
        this.precondiciones = precondiciones;
    }

    /** La misma operación con otra precondición en lugar de la propia. */
    public static CrearClaseDePrueba conPrecondicion(Precondition<Intencion> precondicion) {
        return new CrearClaseDePrueba(() -> { }, List.of(precondicion));
    }

    /** Lo que pidió el agente, ya parseado. */
    public record Intencion(ClassName nombre, Optional<ParsedBody> cuerpo) {
    }

    @Override
    public boolean answersTo(OperationId name) {
        return NOMBRE.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NOMBRE, "Crea una clase de prueba con un método probar().", ParameterSpec.none()
                .withRequiredText("name", "Nombre simple de la clase.")
                .withOptionalText("body", "Sentencias del método probar()."));
    }

    @Override
    public Intencion parse(OperationRequest request, SnippetParser parser) {
        return new Intencion(parser.className("name", request.requiredText("name")),
                request.text("body").map(texto -> parser.body("body", texto)));
    }

    @Override
    public List<Precondition<Intencion>> preconditions() {
        return precondiciones;
    }

    private static Optional<Rejection> laClaseNoExiste(Intencion intencion, DomainSnapshot foto) {
        return foto.contains(intencion.nombre())
                ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + intencion.nombre() + " ya existe.")
                        .withSubcode("CLASS_EXISTS")
                        .withEvidence(Map.of("class", intencion.nombre().toString()))
                        .requiring("Elegir otro nombre."))
                : Optional.empty();
    }

    @Override
    public ChangeSet transform(Intencion intencion, DomainSnapshot foto) {
        duranteLaTransformacion.run();
        return foto.newClass(intencion.nombre(), clase -> {
            clase.setJavadocComment("Clase de prueba.");
            MethodDeclaration probar = clase.addMethod("probar", Modifier.Keyword.PUBLIC);
            intencion.cuerpo().ifPresent(cuerpo -> cuerpo.installAsBodyOf(probar));
        });
    }
}

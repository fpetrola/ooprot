package com.github.fpetrola.ooprot.rules;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Rejected;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Un dominio armado con fuentes de prueba (en el paquete {@code com.empresa.proyecto.domain}) para
 * evaluar reglas sobre sus clases. Cada fuente se escribe sin la línea de paquete, que se agrega sola.
 */
public final class DominioDePrueba {

    public static final RuleSettings PERFIL = RuleSettings.defaults();

    private final DomainSnapshot foto;

    private DominioDePrueba(DomainSnapshot foto) {
        this.foto = foto;
    }

    /** Un dominio con las clases dadas ({@code nombre -> código sin paquete}). */
    public static DominioDePrueba con(Path raiz, Map<String, String> clases) {
        Dominios dominios = new Dominios(raiz);
        clases.forEach((nombre, codigo) -> dominios.conFuente(nombre + ".java",
                "package com.empresa.proyecto.domain;\n\n" + codigo));
        try (Workspace workspace = Workspace.at(raiz)) {
            return new DominioDePrueba(workspace.snapshot());
        }
    }

    /** Las violaciones de las reglas de clase y de cuerpo dadas sobre una clase. */
    public List<Violation> violaciones(String clase, ClassRule... reglas) {
        return evaluar(clase, new RuleSet(List.of(reglas), List.of(), List.of()));
    }

    /** Las violaciones de las reglas de cuerpo dadas sobre una clase. */
    public List<Violation> violaciones(String clase, BodyRule... reglas) {
        return evaluar(clase, new RuleSet(List.of(), List.of(reglas), List.of()));
    }

    /** Las violaciones de todas las reglas de clase y de cuerpo de un perfil sobre una clase. */
    public List<Violation> violaciones(String clase, RuleSet reglas) {
        return evaluar(clase, reglas);
    }

    /** Las violaciones de una regla que mira la clase y sus cuerpos (como {@code BODY_SUBSET}). */
    public <R extends ClassRule & BodyRule> List<Violation> violaciones(String clase, R regla) {
        return evaluar(clase, new RuleSet(List.of(regla), List.of(regla), List.of()));
    }

    /** Las violaciones de las reglas de modelo dadas sobre todo el dominio. */
    public List<Violation> violacionesDelModelo(ModelRule... reglas) {
        return foto.inspectModel(new RuleSet(List.of(), List.of(), List.of(reglas))::evaluateModel)
                .findings(violacion -> violacion);
    }

    private List<Violation> evaluar(String clase, RuleSet reglas) {
        return foto.inspect(new ClassName(clase), reglas::evaluate).orElseThrow().findings(violacion -> violacion);
    }

    /** {@code REGLA/SUBCODIGO} de cada violación, en orden. */
    public static List<String> codigos(List<Violation> violaciones) {
        return violaciones.stream().map(violacion -> violacion.describeOn(
                (regla, subcodigo, miembro, evidencia, motivo, refactoring, destino, pista) -> regla + "/" + subcodigo)).toList();
    }

    /** {@code SUBCODIGO@miembro} de cada violación, en orden. */
    public static List<String> enMiembros(List<Violation> violaciones) {
        return violaciones.stream().map(violacion -> violacion.describeOn(
                (regla, subcodigo, miembro, evidencia, motivo, refactoring, destino, pista) -> subcodigo + "@" + miembro)).toList();
    }

    /** La evidencia de la única violación. */
    public static List<Map<String, Object>> evidencia(Violation violacion) {
        return violacion.describeOn((regla, subcodigo, miembro, evidencia, motivo, refactoring, destino, pista) -> evidencia);
    }

    /** El required y los not_valid de una violación, en un solo texto (para verificar que guían). */
    public static String guia(Violation violacion) {
        Map<String, Object> rechazo = Respuesta.de(new Rejected(new OperationId("probar"), List.of(violacion.asRejection())))
                .campos();
        return rechazo.get("reason") + " | " + rechazo.get("required") + " | " + rechazo.get("not_valid") + " | "
                + violacion.describeOn((regla, subcodigo, miembro, evidencia, motivo, refactoring, destino, pista) ->
                        refactoring + " " + destino + " " + pista);
    }

    /** Las clases de un dominio con varias versiones de una misma clase de prueba. */
    public static Map<String, String> clase(String nombre, String codigo) {
        return Map.of(nombre, codigo);
    }
}

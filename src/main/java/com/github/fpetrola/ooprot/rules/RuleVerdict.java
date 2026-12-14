package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;

/**
 * Lo que dicen las reglas (y, en una escritura, las métricas) sobre una foto: las violaciones
 * encontradas y, si el analizador no pudo resolver algún símbolo, el primero que no resolvió. Decide
 * según D-042: en una consulta, un símbolo sin resolver es {@code UNRESOLVED_TYPE} con un
 * {@code required} neutro; en la foto resultante de una escritura, el veredicto espera a javac (si no
 * compila, manda {@code COMPILE_FAILED}; si compila, las violaciones encontradas más
 * {@code UNRESOLVED_TYPE/ANALYZER_LIMIT}). Inmutable.
 */
public final class RuleVerdict {

    /**
     * Los hallazgos de clase que se repiten en cada implementador de un rol ({@code TYPE_FLAG/CONSTANT_ANSWER}): viajan
     * como uno por mensaje, para que la rama que decide ({@code FLAG_BRANCH}) no quede enterrada entre ellos.
     */
    private static final Set<String> GROUPED = Set.of("TYPE_FLAG/CONSTANT_ANSWER");

    private static final RuleVerdict CLEAN = new RuleVerdict(List.of(), Optional.empty());

    private final List<Violation> violations;
    private final Optional<UnresolvedSymbolException> unresolved;

    private RuleVerdict(List<Violation> violations, Optional<UnresolvedSymbolException> unresolved) {
        this.violations = List.copyOf(violations);
        this.unresolved = unresolved;
    }

    public static RuleVerdict clean() {
        return CLEAN;
    }

    /** Los veredictos de varias clases, en orden. */
    public static RuleVerdict combining(Collection<RuleVerdict> verdicts) {
        return verdicts.stream().reduce(CLEAN, RuleVerdict::plus);
    }

    public RuleVerdict plus(RuleVerdict other) {
        List<Violation> joined = new ArrayList<>(violations);
        joined.addAll(other.violations);
        return new RuleVerdict(joined, unresolved.or(() -> other.unresolved));
    }

    RuleVerdict with(List<Violation> found) {
        return plus(new RuleVerdict(found, Optional.empty()));
    }

    /** El mismo veredicto con un símbolo que no se pudo resolver (se conserva el primero). */
    public RuleVerdict unresolvedAt(UnresolvedSymbolException e) {
        return new RuleVerdict(violations, unresolved.or(() -> Optional.of(e)));
    }

    /**
     * Lo que este veredicto agrega respecto de uno anterior de la misma clase: las violaciones que no
     * estaban, contadas (cada hallazgo anterior cubre uno solo; ver {@link Violation#sameFindingAs}), y el
     * símbolo sin resolver salvo que antes no resolviera la misma expresión (D-067).
     * Es lo que una escritura introduce en una clase que no tocó (D-051).
     */
    public RuleVerdict introducedSince(RuleVerdict earlier) {
        List<Violation> pending = new ArrayList<>(earlier.violations);
        List<Violation> introduced = new ArrayList<>();
        for (Violation violation : violations) {
            Optional<Violation> same = pending.stream().filter(violation::sameFindingAs).findFirst();
            same.ifPresentOrElse(pending::remove, () -> introduced.add(violation));
        }
        return new RuleVerdict(introduced, unresolved.filter(symbol -> earlier.unresolved
                .filter(symbol::sameSymbolAs).isEmpty()));
    }

    /**
     * Las mismas violaciones, con las que ya estaban en {@code earlier} marcadas como deuda anterior
     * ({@link Violation#asPreexistingDebt()}): para las clases que la escritura toca.
     */
    public RuleVerdict markingPreexistingFrom(RuleVerdict earlier) {
        List<Violation> pending = new ArrayList<>(earlier.violations);
        List<Violation> marked = new ArrayList<>();
        for (Violation violation : violations) {
            Optional<Violation> same = pending.stream().filter(violation::sameFindingAs).findFirst();
            same.ifPresent(pending::remove);
            marked.add(same.isPresent() ? violation.asPreexistingDebt() : violation);
        }
        return new RuleVerdict(marked, unresolved);
    }

    /** Las mismas violaciones, con la deuda anterior de esos hallazgos como advertencia (D-118). */
    public RuleVerdict tolerating(Set<String> findings) {
        return findings.isEmpty() ? this
                : new RuleVerdict(violations.stream().map(violation -> violation.toleratedIf(findings)).toList(), unresolved);
    }

    /** Las mismas violaciones, con esos hallazgos como advertencia aunque sean nuevos (D-140). */
    public RuleVerdict toleratingAlways(Set<String> findings) {
        return findings.isEmpty() ? this
                : new RuleVerdict(violations.stream().map(violation -> violation.toleratedAlwaysIf(findings)).toList(),
                        unresolved);
    }

    /**
     * D-161 (tramo 12d): la deuda que no congela la clase. La salida de {@code TYPE_DISPATCH/CODE_FACTORY} necesita
     * agregarle a la clase que decodifica el mensaje que reconoce un patrón y redefinir el envío que usa la fábrica; una
     * escritura que deja ese hallazgo igual (el mismo, en el mismo lugar) se acepta con la deuda como advertencia, y
     * redefinir el método de la fábrica sigue exigiendo quitarla (D-156). {@code validateSession} no la tolera.
     */
    public static final Set<String> DEBT_THAT_DOES_NOT_FREEZE = Set.of("TYPE_DISPATCH/CODE_FACTORY");

    /**
     * D-163 (tramo 12e): la deuda de modelo que no congela sus clases. Un grupo de {@code PARAMETERIZABLE_CLONES} anterior
     * a la escritura no bloquea a una clase que ya estaba en un grupo (la salida necesita redefinir cada clon antes de
     * {@code parameterizeClasses}); una clase que pasa a ser clon sí, salvo que la escritura sea la redefinición de esa
     * clase y la deje en un grupo listo para {@code parameterizeClasses} (solo literales y constantes: el último clon de la
     * ruta, que al redefinir los otros quedó solo un momento). {@code validateSession} no la tolera.
     */
    public static final Set<String> MODEL_DEBT_THAT_DOES_NOT_FREEZE = Set.of("PARAMETERIZABLE_CLONES/CONSTANT_HOLES",
            "PARAMETERIZABLE_CLONES/RECEIVER_HOLES");

    /** D-163: lo que se tolera aunque sea nuevo en la clase que una redefinición deja lista para la salida. */
    public static final Set<String> MODEL_DEBT_READY_FOR_EXIT = Set.of("PARAMETERIZABLE_CLONES/CONSTANT_HOLES");

    /** Si alguna violación es de esos hallazgos ({@code REGLA/SUBCÓDIGO}). */
    public boolean hasAny(Set<String> findings) {
        return violations.stream().anyMatch(violation -> findings.contains(violation.finding()));
    }

    /**
     * Las mismas violaciones, con las de esos hallazgos que la clase ya tenía en {@code earlier} (la misma regla sobre la
     * misma clase, aunque cambien los huecos), o que son de {@code readyForExit} en la clase redefinida, como deuda
     * anterior en advertencia (D-163).
     */
    public RuleVerdict toleratingPreexisting(Set<String> findings, RuleVerdict earlier, Optional<String> redefinedClass,
            Set<String> readyForExit) {
        return new RuleVerdict(violations.stream().map(violation -> findings.contains(violation.finding())
                && (earlier.violations.stream().anyMatch(old -> findings.contains(old.finding())
                        && old.concerns(violation.qualifiedClass()))
                        || readyForExit.contains(violation.finding())
                        && redefinedClass.filter(violation::concerns).isPresent())
                ? violation.asPreexistingDebt().withSeverity(com.github.fpetrola.ooprot.outcome.Severity.WARNING)
                : violation).toList(), unresolved);
    }

    /**
     * D-156: con este veredicto como el de la clase antes de redefinir un miembro y {@code after} como el de después,
     * {@code PRECONDITION_FAILED/PREEXISTING_DEBT} si la clase tenía deuda que bloquea y la redefinición no la quita:
     * porque el miembro redefinido no tenía deuda (la de la clase está en otro lado y no se puede quitar desde acá) o
     * porque sigue con alguna. Sin deuda anterior, nada: lo nuevo lo juzgan las reglas como en cualquier escritura.
     */
    public Optional<Rejection> debtNotRemovedFrom(String qualifiedClass, String member, RuleVerdict after) {
        List<Violation> debt = debtOf(qualifiedClass).stream().filter(violation -> violation.member().equals(member)
                || !DEBT_THAT_DOES_NOT_FREEZE.contains(violation.finding())).toList();
        if (debt.isEmpty()) {
            return Optional.empty();
        }
        if (debt.stream().noneMatch(violation -> violation.member().equals(member))) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase tiene deuda anterior y " + member
                            + " no tiene ninguna: redefinirlo no la quita, y con deuda solo se redefine para quitarla.")
                    .withSubcode("PREEXISTING_DEBT")
                    .withEvidence(Map.of("class", simpleName(qualifiedClass), "member", member, "items",
                            located(debt)))
                    .requiring("Quitar antes esa deuda: redefinir el método que la tiene (redefineMessage) o aplicar el"
                            + " refactoring que la quita (replaceConditionalWithPolymorphism, replaceTypeCodeWithState,"
                            + " replacePrimitiveWithObject). Si no se puede con el protocolo, escalate."));
        }
        List<Violation> remaining = after.violations.stream().filter(Violation::blocks)
                .filter(violation -> violation.concerns(qualifiedClass) && violation.member().equals(member)).toList();
        return remaining.isEmpty() ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, member
                        + " tenía deuda y el cuerpo nuevo no la quita: una redefinición de un método con deuda tiene que"
                        + " dejarlo sin ninguna.")
                .withSubcode("PREEXISTING_DEBT")
                .withEvidence(Map.of("class", simpleName(qualifiedClass), "member", member, "items", located(remaining)))
                .requiring("Redefinir " + member + " con un cuerpo que no tenga la deuda (por ejemplo, que le envíe el"
                        + " mensaje a un colaborador que ya sabe responderlo), o el refactoring que la quita.")
                .notValid("agregar un caso a la cadena con deuda", "mover la deuda a otro método"));
    }

    /**
     * D-156: los hallazgos ({@code REGLA/SUBCÓDIGO}) de la deuda anterior de la clase en otros miembros que el
     * redefinido. Cuando la redefinición quita la deuda de su método, esa otra deuda sigue siendo deuda (no bloquea esta
     * escritura, viaja como señal; {@code validateSession} no la tolera).
     */
    public Set<String> debtFindingsOutside(String qualifiedClass, String member) {
        Set<String> findings = new java.util.LinkedHashSet<>();
        debtOf(qualifiedClass).stream().filter(violation -> !violation.member().equals(member))
                .forEach(violation -> findings.add(violation.finding()));
        return findings;
    }

    private List<Violation> debtOf(String qualifiedClass) {
        return violations.stream().filter(Violation::blocks).filter(violation -> violation.concerns(qualifiedClass))
                .toList();
    }

    private static List<String> located(List<Violation> found) {
        return found.stream().map(violation -> violation.finding() + " en "
                + (violation.member().isEmpty() ? "la clase" : violation.member())).distinct().toList();
    }

    private static String simpleName(String qualifiedClass) {
        return qualifiedClass.substring(qualifiedClass.lastIndexOf('.') + 1);
    }

    /** Solo las violaciones sobre una clase (nombre calificado). */
    public RuleVerdict about(String qualifiedClass) {
        return aboutAny(List.of(qualifiedClass));
    }

    /** Solo las violaciones sobre alguna de esas clases (nombres calificados). */
    public RuleVerdict aboutAny(Collection<String> qualifiedClasses) {
        return new RuleVerdict(violations.stream()
                .filter(violation -> qualifiedClasses.stream().anyMatch(violation::concerns)).toList(), unresolved);
    }

    /**
     * Para una consulta: cada violación convertida con {@code finding}, en orden. Si un símbolo no se
     * resolvió, {@code UNRESOLVED_TYPE} con un {@code required} neutro.
     */
    public <T> List<T> findings(Function<Violation, T> finding) {
        unresolved.ifPresent(e -> {
            throw e.asQueryRejection();
        });
        return violations.stream().map(finding).toList();
    }

    /**
     * Antes de compilar: si todo resolvió y alguna violación bloquea, rechaza con todas (también las que
     * no bloquean, que viajan en {@code violations[]}). Si algo no
     * resolvió, no decide todavía: espera a javac ({@link #enforceAfterCompiling()}).
     */
    public void enforceBeforeCompiling() {
        if (unresolved.isEmpty()) {
            rejectBlocking(List.of());
        }
    }

    /**
     * Con la foto resultante ya compilada sin errores: rechaza con las violaciones que bloquean y, si
     * algo no resolvió, con {@code UNRESOLVED_TYPE/ANALYZER_LIMIT} al final (falla cerrado, D-042).
     */
    public void enforceAfterCompiling() {
        rejectBlocking(unresolved.map(e -> List.of(e.asAnalyzerLimit())).orElse(List.of()));
    }

    /**
     * Antes de escribir: si quedó un símbolo sin resolver es porque nadie compiló la foto resultante;
     * no se escribe (el fallar cerrado no depende de que exista la etapa de compilación).
     */
    public void requireResolved() {
        unresolved.ifPresent(e -> {
            throw e.asRejection();
        });
    }

    /** Las violaciones que no bloquean (advertencias y revisiones humanas), para {@code signals[]} de una escritura aplicada. */
    public List<Rejection> signals() {
        return grouped(violations.stream().filter(violation -> !violation.blocks()).toList()).stream()
                .map(Violation::asRejection).toList();
    }

    /** Si alguna violación bloquea (o hay un rechazo al final), rechaza con todas, en orden, y el final. */
    private void rejectBlocking(List<Rejection> trailing) {
        if (violations.stream().noneMatch(Violation::blocks) && trailing.isEmpty()) {
            return;
        }
        List<Rejection> rejections = new ArrayList<>(grouped(violations).stream().map(Violation::asRejection).toList());
        rejections.addAll(trailing);
        throw new RejectedException(rejections);
    }

    /** Las violaciones, con las de {@link #GROUPED} del mismo miembro en otras clases juntas en la primera. */
    private static List<Violation> grouped(List<Violation> found) {
        List<Violation> result = new ArrayList<>();
        List<Violation> absorbed = new ArrayList<>();
        for (Violation violation : found) {
            if (absorbed.stream().anyMatch(other -> other == violation)) {
                continue;
            }
            if (!GROUPED.contains(violation.finding())) {
                result.add(violation);
                continue;
            }
            List<Violation> same = found.stream().filter(other -> other != violation && other.blocks() == violation.blocks()
                    && violation.sameMemberFindingAs(other)).toList();
            absorbed.addAll(same);
            result.add(same.isEmpty() ? violation : violation.representing(same));
        }
        return result;
    }

    @Override
    public String toString() {
        return violations + unresolved.map(e -> " sin resolver: " + e.getMessage()).orElse("");
    }
}

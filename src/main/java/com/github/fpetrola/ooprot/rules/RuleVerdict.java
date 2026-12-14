package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;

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

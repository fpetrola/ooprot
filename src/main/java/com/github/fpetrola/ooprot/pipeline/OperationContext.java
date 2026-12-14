package com.github.fpetrola.ooprot.pipeline;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.fpetrola.ooprot.audit.JournalEntry;
import com.github.fpetrola.ooprot.audit.OperationJournal;
import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.metrics.MetricsCalculator;
import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.Applied;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.ServerFault;
import com.github.fpetrola.ooprot.outcome.Timings;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.RuleVerdict;
import com.github.fpetrola.ooprot.rules.session.ChannelFingerprint;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.TypeInspector;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * El estado de una ejecución de una operación de escritura mientras recorre el pipeline: la
 * intención parseada, la foto de partida, los cambios propuestos, la foto resultante y los tiempos.
 * Cada etapa le pide el paso que le toca; el contexto sabe hacerlo con sus colaboradores.
 */
final class OperationContext<I> {

    private static final Logger LOGGER = LoggerFactory.getLogger(OperationContext.class);

    private final WriteOperation<I> operation;
    private final OperationId operationId;
    private final ParameterSpec parameters;
    private final Workspace workspace;
    private final OperationRequest request;
    private final OperationJournal journal;
    private final UUID executionId;
    private final Instant startedAt;

    private Timings timings = Timings.none();
    private I intent;
    private DomainSnapshot before;
    private ChangeSet changes;
    private DomainSnapshot after;
    private Map<String, Map<String, Object>> metricsBefore = Map.of();
    private Map<String, Map<String, Object>> metricsAfter = Map.of();
    private RuleVerdict verdict = RuleVerdict.clean();
    private List<Rejection> outOfChannel = List.of();

    /**
     * @param operationId  el nombre con que la operación se describe (para el {@code op} de cada resultado)
     * @param parameters   los parámetros con que se describe (para validar la forma del pedido)
     */
    OperationContext(WriteOperation<I> operation, OperationId operationId, ParameterSpec parameters, Workspace workspace,
            OperationRequest request, Instant startedAt) {
        this.operation = operation;
        this.operationId = operationId;
        this.parameters = parameters;
        this.workspace = workspace;
        this.request = request;
        this.journal = workspace.journal();
        this.executionId = UUID.randomUUID();
        this.startedAt = startedAt;
    }

    /** Recorre las etapas en orden y devuelve el resultado. Todo rechazo o falla queda en la bitácora. */
    Outcome runThrough(List<Stage> stages) {
        try {
            outOfChannel = workspace.outOfChannel().map(difference -> List.of(ChannelFingerprint.signal(
                    difference.missing(), difference.extra(), difference.changed()))).orElse(List.of());
            stages.forEach(this::timed);
            return applied().withSession(journal.session().status());
        } catch (RejectedException e) {
            return journaled(e.outcomeFor(operationId));
        } catch (RuntimeException | StackOverflowError e) {
            LOGGER.error("Falla interna en {} (opId {})", operationId, executionId, e);
            return journaled(ServerFault.journaled(operationId, executionId, e));
        }
    }

    void parseArguments() {
        parameters.validate(request);
        intent = operation.parse(request, workspace.snippetParser());
    }

    void verifyPreconditions() {
        before = workspace.snapshot();
        List<Rejection> failed = operation.preconditions().stream()
                .map(precondition -> precondition.verify(intent, before))
                .flatMap(Optional::stream)
                .toList();
        if (!failed.isEmpty()) {
            throw new RejectedException(failed);
        }
    }

    void transform() {
        changes = operation.transform(intent, before);
        after = before.apply(changes);
    }

    /**
     * Las métricas de cada clase tocada, en la foto de partida y en la resultante (D-042). La de
     * partida nunca rechaza: una clase que no se puede medir va con sus métricas en {@code null}. Si la
     * resultante no se puede medir, el veredicto espera a javac ({@link #compileWith}).
     */
    void measureWith(MetricsCalculator calculator) {
        metricsBefore = metricsOf(before, type -> measuredOrUnmeasurable(calculator, type));
        try {
            metricsAfter = metricsOf(after, type -> calculator.measure(type).asJsonObject());
        } catch (UnresolvedSymbolException e) {
            verdict = verdict.unresolvedAt(e);
        }
    }

    /**
     * Las reglas sobre la foto resultante: las clases que toca el cambio tienen que quedar bien; de las que
     * las nombran o dependen de ellas solo cuenta lo que el cambio introduce (D-051, D-068: la deuda
     * preexistente de una clase no tocada no bloquea); y las reglas del dominio entero en lo que dicen de
     * esas clases (una violación preexistente en otra parte del dominio no bloquea esta escritura). Si todo resolvió y alguna violación bloquea, rechaza; si algo no
     * resolvió, el veredicto espera a javac (D-042). Las reglas no miran la foto de partida, salvo para la deuda
     * confinada de una redefinición (D-156): si la clase tenía deuda y el cambio no la quita del miembro redefinido,
     * {@code PRECONDITION_FAILED/PREEXISTING_DEBT} antes que cualquier otra violación.
     */
    void checkWith(RuleSet rules) {
        Map<String, RuleVerdict> touched = after.inspectTouched(changes, rules::evaluate);
        Map<String, RuleVerdict> mentioning = after.inspectMentioning(changes, rules::evaluate);
        Map<String, RuleVerdict> untouched = new LinkedHashMap<>(mentioning);
        untouched.putAll(after.inspectContractDependents(before, changes, rules::evaluate));
        Set<String> evaluatedBefore = new LinkedHashSet<>(untouched.keySet());
        evaluatedBefore.addAll(touched.keySet());
        Map<String, RuleVerdict> previously = before.inspectQualified(evaluatedBefore, rules::evaluate);
        Set<String> toleratedDebt = new LinkedHashSet<>(changes.toleratedDebt());
        toleratedDebt.addAll(RuleVerdict.DEBT_THAT_DOES_NOT_FREEZE);
        changes.debtConfinement().ifPresent(confined -> {
            RuleVerdict debt = previously.getOrDefault(confined.qualifiedClass(), RuleVerdict.clean());
            debt.debtNotRemovedFrom(confined.qualifiedClass(), confined.member(),
                            touched.getOrDefault(confined.qualifiedClass(), RuleVerdict.clean()))
                    .ifPresent(rejection -> {
                        throw new RejectedException(List.of(rejection));
                    });
            toleratedDebt.addAll(debt.debtFindingsOutside(confined.qualifiedClass(), confined.member()));
        });
        untouched.forEach((qualified, found) -> verdict = verdict.plus(
                found.introducedSince(previously.getOrDefault(qualified, RuleVerdict.clean()))));
        Set<String> affected = new LinkedHashSet<>(touched.keySet());
        affected.addAll(mentioning.keySet());
        verdict = verdict.plus(RuleVerdict.combining(touched.entrySet().stream().map(entry -> entry.getValue()
                        .markingPreexistingFrom(previously.getOrDefault(entry.getKey(), RuleVerdict.clean()))
                        .tolerating(toleratedDebt).toleratingAlways(changes.toleratedResult())).toList()))
                .plus(modelVerdict(rules, affected));
        verdict.enforceBeforeCompiling();
    }

    /**
     * Las reglas del dominio entero en lo que dicen de las clases afectadas. La deuda de modelo que no congela sus clases
     * ({@link RuleVerdict#MODEL_DEBT_THAT_DOES_NOT_FREEZE}, D-163) se tolera si la clase ya la tenía antes de la escritura:
     * la foto de partida solo se evalúa si hace falta.
     */
    private RuleVerdict modelVerdict(RuleSet rules, Set<String> affected) {
        RuleVerdict model = after.inspectModel(rules::evaluateModel).aboutAny(affected);
        if (!model.hasAny(RuleVerdict.MODEL_DEBT_THAT_DOES_NOT_FREEZE)) {
            return model;
        }
        return model.toleratingPreexisting(RuleVerdict.MODEL_DEBT_THAT_DOES_NOT_FREEZE,
                before.inspectModel(rules::evaluateModel).aboutAny(affected),
                changes.debtConfinement().map(confined -> confined.qualifiedClass()), RuleVerdict.MODEL_DEBT_READY_FOR_EXIT);
    }

    /**
     * La foto resultante tiene que compilar. Si compila pero quedó un símbolo sin resolver, el código es
     * válido y el límite es del analizador: igual falla cerrado, con las violaciones encontradas y
     * {@code UNRESOLVED_TYPE/ANALYZER_LIMIT} (D-042).
     */
    void compileWith(InMemoryCompiler compiler) {
        compiler.compile(after).requireClean();
        verdict.enforceAfterCompiling();
    }

    /** Escribe. Si quedó un símbolo sin resolver (nadie compiló la foto resultante), no escribe: falla cerrado. */
    void commit() {
        verdict.requireResolved();
        workspace.commit(changes, () -> journal.append(entryFor(applied())));
    }

    /** Con la señal {@code OUT_OF_CHANNEL} primero si el dominio había cambiado fuera del protocolo (D-167). */
    private Applied applied() {
        List<Rejection> signals = new java.util.ArrayList<>(outOfChannel);
        signals.addAll(verdict.signals());
        return new Applied(operationId, changes.files(), metricsBefore, metricsAfter, timings, signals)
                .withNext(changes.next()).withReport(changes.report());
    }

    private Map<String, Map<String, Object>> metricsOf(DomainSnapshot snapshot, TypeInspector<Map<String, Object>> metrics) {
        return new LinkedHashMap<>(snapshot.inspectEach(changes, metrics));
    }

    private static Map<String, Object> measuredOrUnmeasurable(MetricsCalculator calculator, TypeDeclaration<?> type) {
        try {
            return calculator.measure(type).asJsonObject();
        } catch (UnresolvedSymbolException e) {
            return e.asUnmeasuredMetrics();
        }
    }

    private void timed(Stage stage) {
        long start = System.nanoTime();
        try {
            stage.advance(this);
        } finally {
            timings = timings.with(stage.name(), Duration.ofNanos(System.nanoTime() - start));
        }
    }

    private Outcome journaled(Outcome outcome) {
        try {
            journal.append(entryFor(outcome));
        } catch (RuntimeException e) {
            LOGGER.error("No se pudo registrar en la bitácora el resultado de {}", operationId, e);
        }
        return outcome;
    }

    private JournalEntry entryFor(Outcome outcome) {
        return new JournalEntry(executionId, startedAt, request.asJsonObject(), outcome, timings);
    }
}

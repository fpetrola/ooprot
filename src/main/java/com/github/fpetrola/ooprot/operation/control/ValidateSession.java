package com.github.fpetrola.ooprot.operation.control;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ArrayList;
import java.util.SortedSet;
import java.util.TreeSet;

import com.github.fpetrola.ooprot.audit.Session;
import com.github.fpetrola.ooprot.operation.JournaledOperation;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.Ok;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.RuleVerdict;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.rules.session.ChannelFingerprint;
import com.github.fpetrola.ooprot.rules.session.IncompleteConcept;
import com.github.fpetrola.ooprot.rules.session.Reachability;
import com.github.fpetrola.ooprot.rules.session.SingleImplementorRole;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code validateSession} (mcp2.md, Control): valida lo tocado desde el último cierre y, si cumple, cierra la
 * sesión. Sobre cada clase tocada que sigue en el dominio evalúa {@code INCOMPLETE_CONCEPT} (un concepto sin
 * mensajes públicos), todas las reglas del perfil y las reglas del dominio entero en lo que dicen de esas clases.
 * Si alguna violación bloquea, responde {@code rejected} con todas (también las que no bloquean) y la sesión sigue
 * abierta; si no, {@code ok} con {@code touched}, {@code session: "closed"} y las señales que no bloquean. El
 * código ya compiló al escribirse: un símbolo que el analizador no resuelve es {@code UNRESOLVED_TYPE/ANALYZER_LIMIT}
 * (D-042). El cierre queda en la bitácora; de ahí lo toma la sesión, también al reiniciar.
 *
 * <p>Desde la Fase 9 evalúa también {@code SINGLE_IMPLEMENTOR_ROLE} sobre los roles tocados: un rol con menos de dos
 * implementadores en el dominio que no es un puerto aprobado ({@code roles.approvedPorts}) no deja cerrar la sesión.
 *
 * <p>Si la sesión es desconocida (una línea ilegible en la bitácora, D-085), evalúa todo el dominio; el cierre
 * lleva {@code scope: "domain"} y es el punto de corte desde el que la sesión vuelve a conocerse.
 *
 * <p>Versión 2 (D-158): si en la sesión hubo {@code redefineMessage}, el cierre las lista en {@code redefinitions[]}
 * ({@code {class, method, intent, reason}}) y las de {@code intent: change} también en {@code behaviorChanges}. Es
 * informativo: no bloquea.
 *
 * <p>Tramo 12b (D-167, P-33 (a)): si el paquete de dominio no coincide con la huella que dejó la última escritura o la
 * última reconciliación, rechaza con {@code OUT_OF_CHANNEL} (lo que falta, sobra o cambió) y la sesión sigue abierta
 * hasta que el humano reconcilie con {@code oopprotocol accept-tree} o deshaga el cambio.
 *
 * <p>Tramo 12c (D-165, P-32 (a)): sobre lo tocado, {@code UNREACHABLE/CONCEPT} (una clase que nadie construye ni nombra)
 * y {@code UNREACHABLE/MESSAGE} (un mensaje público sin emisores que no cumple un rol) viajan en {@code signals[]} del
 * cierre: no bloquean, porque un mensaje puede ser API del borde.
 */
public final class ValidateSession extends JournaledOperation {

    private static final OperationId NAME = new OperationId("validateSession");

    private final RuleSet rules;
    private final RuleSet sessionRules = new RuleSet(List.of(new IncompleteConcept()), List.of(), List.of());

    public ValidateSession(RuleSet rules) {
        super(NAME, "Valida lo tocado en la sesión y la cierra. Falla si quedan conceptos sin comportamiento"
                + " (PRECONDITION_FAILED/INCOMPLETE_CONCEPT), roles con menos de 2 implementadores que no son puertos"
                + " aprobados (SINGLE_IMPLEMENTOR_ROLE) o clases que no cumplen las reglas; responde ok con touched y"
                + " session: closed.", ParameterSpec.none(), Clock.systemUTC());
        this.rules = rules;
    }

    @Override
    protected Outcome perform(Workspace workspace, OperationRequest request, Execution execution) {
        Optional<Rejection> outOfChannel = workspace.outOfChannel().map(difference -> ChannelFingerprint.blocking(
                difference.missing(), difference.extra(), difference.changed()));
        Session session = workspace.journal().session();
        boolean wholeDomain = !session.isKnown();
        DomainSnapshot snapshot = workspace.snapshot();
        List<String> touched = wholeDomain ? everything(snapshot, session) : session.touched();
        RuleVerdict verdict = RuleVerdict.combining(snapshot.inspectQualified(touched, sessionRules::evaluate).values())
                .plus(RuleVerdict.combining(snapshot.inspectQualified(touched, rules::evaluate).values()))
                .plus(snapshot.inspectModel(rules::evaluateModel).aboutAny(touched))
                .plus(snapshot.inspectModel(new RuleSet(List.of(), List.of(),
                        List.of(new SingleImplementorRole(snapshot.approvedPorts())))::evaluateModel).aboutAny(touched));
        try {
            verdict.enforceAfterCompiling();
        } catch (RejectedException e) {
            throw outOfChannel.map(e::precededBy).orElse(e);
        }
        if (outOfChannel.isPresent()) {
            List<Rejection> all = new ArrayList<>(List.of(outOfChannel.get()));
            all.addAll(verdict.signals());
            throw new RejectedException(all);
        }
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("touched", touched);
        fields.put("session", "closed");
        if (wholeDomain) {
            fields.put("scope", "domain");
        }
        List<Map<String, Object>> redefinitions = session.redefinitions();
        if (!redefinitions.isEmpty()) {
            fields.put("redefinitions", redefinitions);
            List<Map<String, Object>> changes = redefinitions.stream()
                    .filter(redefinition -> "change".equals(redefinition.get("intent"))).toList();
            if (!changes.isEmpty()) {
                fields.put("behaviorChanges", changes);
            }
        }
        List<Rejection> signals = new ArrayList<>(verdict.signals());
        signals.addAll(unreachable(snapshot, touched));
        return new Ok(NAME, fields, signals);
    }

    /** {@code UNREACHABLE} sobre lo tocado que sigue en el dominio (D-165, tramo 12c): señales, no bloquean. */
    private static List<Rejection> unreachable(DomainSnapshot snapshot, List<String> touched) {
        List<Rejection> signals = new ArrayList<>();
        snapshot.unreachableConcepts(touched).forEach(qualified -> signals.add(Reachability.concept(qualified)));
        snapshot.unreachableMessages(touched).forEach((qualified, messages) -> messages
                .forEach(signature -> signals.add(Reachability.message(qualified, signature))));
        return signals;
    }

    /** Todo el dominio y lo que la sesión conoce (también las clases borradas, para que dejen de estar pendientes). */
    private static List<String> everything(DomainSnapshot snapshot, Session session) {
        SortedSet<String> all = new TreeSet<>(snapshot.qualifiedNames());
        all.addAll(session.touched());
        return List.copyOf(all);
    }
}

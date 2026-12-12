package com.github.fpetrola.ooprot.rules;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.RuleId;

/** Recibe la descripción completa de una violación para construir otra cosa con ella (un hallazgo de {@code smells}). */
@FunctionalInterface
public interface ViolationDescriber<T> {

    T describe(RuleId rule, String subcode, String member, List<Map<String, Object>> evidence, String reason,
            String refactoring, String target, String hint);
}

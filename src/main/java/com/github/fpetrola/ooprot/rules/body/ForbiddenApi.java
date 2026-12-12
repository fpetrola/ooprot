package com.github.fpetrola.ooprot.rules.body;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.github.fpetrola.ooprot.rules.TypeList;

/**
 * Las APIs del JDK que quedan fuera del subconjunto de cuerpos, por el tipo que las declara: el entorno
 * ({@code System}, {@code Runtime}), los hilos y la concurrencia, y la reflexión. Son parte de la
 * definición de {@code BODY_SUBSET}, no de la config: la lista blanca configurable es la de llamadas
 * estáticas admitidas.
 */
enum ForbiddenApi {
    SYSTEM("el entorno de ejecución", "java.lang.System", "java.lang.Runtime", "java.lang.ProcessBuilder",
            "java.lang.Process", "java.lang.ProcessHandle"),
    CONCURRENCY("hilos y concurrencia", "java.lang.Thread", "java.lang.ThreadLocal", "java.lang.ThreadGroup",
            "java.lang.InheritableThreadLocal", "java.util.concurrent.*", "java.util.Timer", "java.util.TimerTask"),
    REFLECTION("reflexión", "java.lang.Class", "java.lang.ClassLoader", "java.lang.reflect.*", "java.lang.invoke.*");

    private final String description;
    private final TypeList types;

    ForbiddenApi(String description, String... types) {
        this.description = description;
        this.types = new TypeList(List.of(types));
    }

    /** A qué API prohibida pertenece un tipo, por su nombre calificado. */
    static Optional<ForbiddenApi> of(String qualifiedName) {
        return Arrays.stream(values()).filter(api -> api.types.contains(qualifiedName)).findFirst();
    }

    @Override
    public String toString() {
        return description;
    }
}

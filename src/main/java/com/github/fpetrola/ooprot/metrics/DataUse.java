package com.github.fpetrola.ooprot.metrics;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Los datos que usa un código (D-036): los ajenos ({@link ForeignDataAccess}) y cuántos propios. De ahí
 * salen ATFD (ajenos distintos), LAA (propios sobre propios más ajenos) y FDP (clases que proveen los ajenos).
 */
final class DataUse {

    private final Set<ForeignDataAccess> foreignData;
    private final int localData;

    DataUse(Set<ForeignDataAccess> foreignData, int localData) {
        this.foreignData = Set.copyOf(foreignData);
        this.localData = localData;
    }

    int foreignCount() {
        return foreignData.size();
    }

    int localCount() {
        return localData;
    }

    Ratio locality() {
        return Ratio.of(localData, localData + foreignData.size());
    }

    int providerCount() {
        return dataByProvider().size();
    }

    /** Cuántos datos ajenos aporta cada proveedor (nombre calificado). */
    Map<String, Integer> dataByProvider() {
        Map<String, Integer> byProvider = new TreeMap<>();
        foreignData.forEach(access -> access.countIn(byProvider));
        return byProvider;
    }

    /** El proveedor que más datos aporta (a igual cantidad, el primero por nombre). */
    Optional<Map.Entry<String, Integer>> dominantProvider() {
        return dataByProvider().entrySet().stream()
                .max(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()));
    }

    List<Map<String, Object>> foreignDataAsJson() {
        return new TreeSet<>(foreignData).stream().map(ForeignDataAccess::asJsonObject).toList();
    }
}

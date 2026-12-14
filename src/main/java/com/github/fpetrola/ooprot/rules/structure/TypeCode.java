package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code TYPE_CODE}: un value object que es un código de tipo con nombres (E-095, corrida real de la Fase 6, D-090).
 * Lo es cuando, a la vez: su único dato es un entero ({@code byte}, {@code short}, {@code int}, {@code long} o
 * {@code char}); se instancia solo en sus propias constantes {@code static final} (al menos dos) y en ningún otro lugar
 * de la clase, así que el conjunto de valores es cerrado; y alguna operación (no la igualdad ni el constructor, donde
 * viven las invariantes) compara el código por igualdad consigo mismo o con un literal
 * ({@code siguiente.etapa != etapa + 1}, {@code etapa == 3}), lo ordena contra un literal ({@code etapa >= 2}) o
 * ramifica con un {@code switch} sobre él. Los casos son números que se comparan, no objetos con comportamiento propio.
 * El reconocimiento lo hace {@link TypeCodeShape}, compartido con {@code replaceTypeCodeWithState} (Fase 9b).
 * Determinística. Severidad {@code error} desde el paso 8 de la Fase 9b (decisión del usuario, D-090 y D-095; D-115):
 * hasta entonces fue {@code human_review} porque no había cómo escribir el polimorfismo que pide. El {@code required}
 * depende de la situación (D-074): a una clase nueva le pide la forma manual de State ({@code defineRole} más
 * {@code addImplementor} y el estado interno reasignable, D-091); a un código de tipo que ya está en el dominio (deuda
 * previa) le pide {@code replaceTypeCodeWithState} y ofrece {@code escalate}. La sugerencia de {@code smells}, que solo
 * ve código existente, es {@code replaceTypeCodeWithState}.
 *
 * <p>No cuentan (casos legítimos vecinos): constantes que varían solo en datos ({@code Urgencia} con su recargo,
 * {@code Movilidad} con su carga máxima, L-014); un entero que es una cantidad, porque entra en aritmética con un
 * parámetro u otro valor ({@code Descuento.aplicadoA}: {@code importe * porcentaje / 100}, E-096); una escala ordenada
 * que solo compara el orden entre sus valores ({@code Prioridad}: {@code nivel > otra.nivel}); y los value objects que
 * construyen valores nuevos ({@code Cantidad.sumar}, {@code Mes.siguiente}): su conjunto no es cerrado.
 *
 * <p>Desde el tramo 8a (D-136) también reconoce la igualdad por la biblioteca ({@code Objects.equals},
 * {@code Integer.valueOf(a).equals(b)}, E-119), {@code compare} y {@code signum} contra un literal (E-120, E-121), la
 * fábrica con el constructor acotado y cubierto (T10), el campo de adorno (T9) y el {@code new} sin cota reconocida con
 * una transición entre casos o una cota con {@code Math.min} (E-127).
 *
 * <p><b>Evasión más barata</b> (E-152): comparar con {@code equals} contra las constantes, dejar las instancias en un
 * concepto sin constantes o usar un {@code boolean}. El entero cambiado por un {@code String} lo rechaza
 * {@code TYPE_DISPATCH} (E-009).
 */
public final class TypeCode implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("TYPE_CODE"),
            "Un value object no es un código de tipo: un entero de valores cerrados (sus constantes) que se compara"
                    + " consigo mismo o con un literal.",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-095: lo que queda, catalogado en E-152: comparar con equals contra las constantes (T6), dejar las instancias en un concepto sin constantes"
                    + " (T11) o usar un boolean (T14); el entero cambiado por un String lo rechaza TYPE_DISPATCH (E-009).");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            typeCode(type, declared).ifPresent(violations::add);
        }
        return violations;
    }

    private Optional<Violation> typeCode(InspectedType type, TypeDeclaration<?> declared) {
        Optional<TypeCodeShape> shape = TypeCodeShape.of(declared);
        if (shape.isEmpty()) {
            return Optional.empty();
        }
        String code = shape.get().codeField();
        List<String> constants = shape.get().constants();
        Map<String, String> comparisons = shape.get().comparisons();
        String name = declared.getNameAsString();
        Map.Entry<String, String> first = comparisons.entrySet().iterator().next();
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("valueObject", name);
        evidence.put("code", code);
        evidence.put("constants", constants);
        evidence.put("comparisons", comparisons);
        return Optional.of(type.violation(DESCRIPTION, "El value object '" + name + "' es un código de tipo: su único"
                        + " dato, '" + code + "', es un entero de valores cerrados: fuera de sus constantes ("
                        + String.join(", ", constants) + ") solo se construye como copia o con un código acotado que"
                        + " ellas cubren, y el código se compara en `" + first.getKey() + "` ("
                        + first.getValue() + "). Cada caso es un número, no un objeto con su comportamiento: lo que"
                        + " cambia de un caso a otro lo decide quien pregunta.")
                .withSubcode("ORDINAL_CONSTANTS").inMember(type.isMain(declared) ? "" : name)
                .withEvidence(evidence)
                .requiring("Que cada caso sea un objeto con el comportamiento de su caso (el patrón State): el rol de"
                        + " estado con defineRole (lo que cambia de un caso a otro, por ejemplo siguiente()); un concepto"
                        + " por caso, sin colaboradores si no tiene datos, que cumple el rol con addImplementor; y en quien"
                        + " guardaba el código, un estado interno del tipo del rol (internal, initial: new CasoInicial()) que"
                        + " cambia con estado = estado.siguiente(). Si los casos solo difieren en datos, que el value object"
                        + " guarde ese dato (un recargo, una carga máxima) en lugar de un número que se compara.")
                .requiringWhenPreexisting("El código de tipo " + name + " ya está en el dominio: no se puede tocar sin"
                        + " eliminarlo. replaceTypeCodeWithState lo reemplaza en una llamada por un rol de estado y un"
                        + " implementador por constante: class y field son la clase y el campo que guardan un " + name
                        + " (describeModel los muestra), stateRoleName el nombre del rol (puede ser " + name + "), y"
                        + " responsibility y states[] las responsabilidades. Si responde una precondición en las clases que"
                        + " sí se pueden tocar (por ejemplo, una comparación entre casos), resolverla antes (removeMethod)"
                        + " y reintentar.")
                .notValid("cambiar el entero por un String, un enum o un boolean",
                        "abrir el conjunto con una fábrica que construya el código desde un parámetro",
                        "esconder la comparación en un método privado o en otra clase")
                .suggesting("replaceTypeCodeWithState", name, "Un rol de estado y un implementador por constante, en"
                        + " una llamada (class y field: quien guarda un " + name + ")."));
    }
}

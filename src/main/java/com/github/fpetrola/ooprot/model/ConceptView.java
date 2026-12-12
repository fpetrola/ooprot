package com.github.fpetrola.ooprot.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vista de lectura de un tipo del dominio, tal como la lista {@code describeModel}: nombre, paquete,
 * clase de tipo, estereotipo, responsabilidad, supertipos, colaboradores y mensajes públicos. Es un
 * value object sin referencias al AST: la arma el workspace leyendo los fuentes (D-034).
 */
public final class ConceptView {

    /** La clase de declaración Java ({@code mcp2.md}: CLASS / INTERFACE; también ENUM y RECORD). */
    public enum Kind {
        CLASS,
        INTERFACE,
        ENUM,
        RECORD
    }

    private final ClassName name;
    private final PackageName packageName;
    private final Kind kind;
    private final Stereotype stereotype;
    private final Responsibility responsibility;
    private final List<TypeName> extended;
    private final List<TypeName> implemented;
    private final List<Collaborator> collaborators;
    private final List<MessageSignature> messages;

    public ConceptView(ClassName name, PackageName packageName, Kind kind, Stereotype stereotype,
            Responsibility responsibility, List<TypeName> extended, List<TypeName> implemented,
            List<Collaborator> collaborators, List<MessageSignature> messages) {
        this.name = name;
        this.packageName = packageName;
        this.kind = kind;
        this.stereotype = stereotype;
        this.responsibility = responsibility;
        this.extended = List.copyOf(extended);
        this.implemented = List.copyOf(implemented);
        this.collaborators = List.copyOf(collaborators);
        this.messages = List.copyOf(messages);
    }

    public boolean isIn(PackageName candidate) {
        return packageName.equals(candidate);
    }

    /** Un elemento de {@code classes[]} de {@code describeModel}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("class", name.qualifiedIn(packageName.toString()));
        json.put("name", name.toString());
        json.put("package", packageName.toString());
        json.put("kind", kind.name());
        json.put("stereotype", stereotype.name());
        json.put("responsibility", responsibility.toString());
        json.put("extends", extended.stream().map(TypeName::toString).toList());
        json.put("implements", implemented.stream().map(TypeName::toString).toList());
        json.put("collaborators", collaborators.stream().map(Collaborator::asJsonObject).toList());
        json.put("messages", messages.stream().map(MessageSignature::asJsonObject).toList());
        return Collections.unmodifiableMap(json);
    }

    @Override
    public String toString() {
        return name.qualifiedIn(packageName.toString());
    }
}

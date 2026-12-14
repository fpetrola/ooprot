package com.github.fpetrola.ooprot.rules;

import java.util.List;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.rules.body.BodySubset;
import com.github.fpetrola.ooprot.rules.body.TypeDispatch;
import com.github.fpetrola.ooprot.rules.design.AntiFragmentation;
import com.github.fpetrola.ooprot.rules.design.DataClass;
import com.github.fpetrola.ooprot.rules.design.DisguisedAccessor;
import com.github.fpetrola.ooprot.rules.design.FeatureEnvy;
import com.github.fpetrola.ooprot.rules.design.GodClass;
import com.github.fpetrola.ooprot.rules.design.ParameterizableClones;
import com.github.fpetrola.ooprot.rules.design.PerFieldMessages;
import com.github.fpetrola.ooprot.rules.body.LawOfDemeter;
import com.github.fpetrola.ooprot.rules.identity.DisguisedIdentity;
import com.github.fpetrola.ooprot.rules.identity.InternalLookupAsCollaboration;
import com.github.fpetrola.ooprot.rules.naming.Naming;
import com.github.fpetrola.ooprot.rules.naming.ReservedSelector;
import com.github.fpetrola.ooprot.rules.naming.UniqueSimpleNames;
import com.github.fpetrola.ooprot.rules.structure.EmptyValueObject;
import com.github.fpetrola.ooprot.rules.structure.TypeCode;
import com.github.fpetrola.ooprot.rules.structure.TypeFlag;
import com.github.fpetrola.ooprot.rules.structure.TypeLabel;
import com.github.fpetrola.ooprot.rules.structure.PrimitiveCollaborator;
import com.github.fpetrola.ooprot.rules.structure.PrimitiveRecognition;

/**
 * Un perfil de reglas: qué reglas rigen en un área del proyecto, con los léxicos y umbrales de la
 * config protegida. En esta etapa solo existe el del paquete de dominio; el de frontera (adaptadores,
 * DTOs) llega con la Fase 10.
 */
public enum Profile {

    /** El paquete de dominio: el perfil OOP completo (D-008). */
    DOMAIN {
        @Override
        public RuleSet rulesWith(RuleSettings settings) {
            BodySubset bodySubset = new BodySubset(settings);
            return new RuleSet(List.of(new Naming(settings), new ReservedSelector(settings),
                    new PrimitiveCollaborator(settings), new EmptyValueObject(), new TypeCode(), bodySubset, new TypeDispatch(),
                    new InternalLookupAsCollaboration(), new FeatureEnvy(settings), new DataClass(settings), new GodClass(settings), new AntiFragmentation(settings),
                    new TypeFlag(), new DisguisedAccessor(), new PerFieldMessages()),
                    List.of(new LawOfDemeter(settings), bodySubset),
                    List.of(new UniqueSimpleNames(), new TypeLabel(), new DisguisedIdentity(settings), new PrimitiveRecognition(),
                            new ParameterizableClones(settings)));
        }
    };

    /** Las reglas del perfil, con los léxicos y umbrales dados. */
    public abstract RuleSet rulesWith(RuleSettings settings);
}

package com.oosd.tracker.config;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.oosd.tracker.domain.model.AccuracyRating;
import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.AssociativeFunctionWeight;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.MeasurementKind;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.Patient;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.domain.model.Protocol;
import com.oosd.tracker.domain.model.StrategyType;
import com.oosd.tracker.domain.model.TrackerUser;
import com.oosd.tracker.domain.model.UserRole;
import com.oosd.tracker.resource.AssociativeFunctionResourceAccess;
import com.oosd.tracker.resource.AssociativeFunctionWeightResourceAccess;
import com.oosd.tracker.resource.ObservationResourceAccess;
import com.oosd.tracker.resource.PatientResourceAccess;
import com.oosd.tracker.resource.PhenomenonResourceAccess;
import com.oosd.tracker.resource.PhenomenonTypeResourceAccess;
import com.oosd.tracker.resource.ProtocolResourceAccess;
import com.oosd.tracker.resource.TrackerUserResourceAccess;

@Configuration
public class DataSeeder {

    private static final String RULE_NAME = "Poor Condition Plus Fever";
    private static final String RULE_WEIGHTED_FEVER_FATIGUE = "Fever-fatigue alert";
    private static final String LEGACY_RULE_WEIGHTED_FEVER_FATIGUE_OLD = "Weighted fever-fatigue alert";
    private static final String RULE_FAIR_COUGH_MODERATE = "Fair structure with cough";

    /** Inferred assessments — not symptoms; kept separate from the Symptom phenomenon type. */
    private static final String TYPE_RISK_STRATIFICATION = "Risk stratification";

    private static final String TYPE_SYMPTOM = "Symptom";

    @Bean
    CommandLineRunner seedCatalogueAndRules(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository,
            AssociativeFunctionResourceAccess associativeFunctionRepository,
            ProtocolResourceAccess protocolRepository,
            AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess,
            TrackerUserResourceAccess trackerUserResourceAccess,
            PatientResourceAccess patientResourceAccess,
            ObservationResourceAccess observationResourceAccess
    ) {
        return args -> {
            seedPhenomenonTypes(phenomenonTypeRepository, phenomenonRepository);
            mergeLegacyRiskPhenomenaFromSymptomType(
                    phenomenonTypeRepository,
                    phenomenonRepository,
                    associativeFunctionRepository,
                    associativeFunctionWeightResourceAccess,
                    observationResourceAccess
            );
            applyNormalRangesIfUnset(phenomenonTypeRepository);
            seedProtocols(protocolRepository);
            seedUsers(trackerUserResourceAccess);
            seedStarterRuleIfMissing(
                    phenomenonTypeRepository,
                    phenomenonRepository,
                    associativeFunctionRepository,
                    associativeFunctionWeightResourceAccess
            );
            deleteRuleIfExists(
                    associativeFunctionRepository,
                    associativeFunctionWeightResourceAccess,
                    LEGACY_RULE_WEIGHTED_FEVER_FATIGUE_OLD
            );
            seedAdditionalAssociativeRulesIfMissing(
                    phenomenonTypeRepository,
                    phenomenonRepository,
                    associativeFunctionRepository,
                    associativeFunctionWeightResourceAccess
            );
            seedDemoHierarchyIfAbsent(phenomenonTypeRepository, phenomenonRepository);
            seedDemoPatientsIfEmpty(patientResourceAccess);
        };
    }

    private void seedPhenomenonTypes(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository
    ) {
        ensureQuantitativeType(phenomenonTypeRepository, "Body Temperature", Set.of("C", "F"));
        ensureQuantitativeType(phenomenonTypeRepository, "Blood Glucose", Set.of("mg/dL", "mmol/L"));
        ensureQuantitativeType(phenomenonTypeRepository, "Systolic Blood Pressure", Set.of("mmHg"));
        ensureQuantitativeType(phenomenonTypeRepository, "Body Weight", Set.of("kg", "lb"));
        ensureQuantitativeType(phenomenonTypeRepository, "Height", Set.of("cm", "in"));
        ensureQualitativeType(phenomenonTypeRepository, phenomenonRepository, "Blood Group", Set.of("A", "B", "AB", "O"));
        ensureQualitativeType(
                phenomenonTypeRepository,
                phenomenonRepository,
                "Hydration level",
                Set.of("Well hydrated", "Mild dehydration", "Moderate dehydration", "Severe dehydration")
        );
        ensureQualitativeType(
                phenomenonTypeRepository,
                phenomenonRepository,
                "Stress level",
                Set.of("Low", "Moderate", "High")
        );
        ensureQualitativeType(phenomenonTypeRepository, phenomenonRepository, "Structural Condition", Set.of("Good", "Fair", "Poor"));
        ensureQualitativeType(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_SYMPTOM,
                Set.of("Fever", "Fatigue", "Cough", "Nausea")
        );
        ensureQualitativeType(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_RISK_STRATIFICATION,
                Set.of("High Risk", "Moderate Risk")
        );
    }

    /**
     * Older databases stored risk labels under the Symptom type. After splitting catalogue data,
     * that produced duplicate phenomenon rows (same name, two types) and a misleading Symptom row
     * like "Fever, High Risk". Rewire foreign keys to the canonical Risk stratification concept and
     * delete the stray Symptom copy.
     */
    private void mergeLegacyRiskPhenomenaFromSymptomType(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository,
            AssociativeFunctionResourceAccess associativeFunctionRepository,
            AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess,
            ObservationResourceAccess observationResourceAccess
    ) {
        Optional<PhenomenonType> symptomType = phenomenonTypeRepository.findByName(TYPE_SYMPTOM);
        Optional<PhenomenonType> riskType = phenomenonTypeRepository.findByName(TYPE_RISK_STRATIFICATION);
        if (symptomType.isEmpty() || riskType.isEmpty()) {
            return;
        }
        for (String conceptName : List.of("High Risk", "Moderate Risk")) {
            Phenomenon stray = findNamedPhenomenon(
                    phenomenonRepository.findByPhenomenonTypeId(symptomType.get().getId()),
                    conceptName
            );
            Phenomenon canonical = findNamedPhenomenon(
                    phenomenonRepository.findByPhenomenonTypeId(riskType.get().getId()),
                    conceptName
            );
            if (stray == null || canonical == null || stray.getId().equals(canonical.getId())) {
                continue;
            }
            Long strayId = stray.getId();
            for (AssociativeFunction rule : associativeFunctionRepository.findAll()) {
                boolean dirty = false;
                if (rule.getProductConcept() != null && strayId.equals(rule.getProductConcept().getId())) {
                    rule.setProductConcept(canonical);
                    dirty = true;
                }
                if (rule.getArgumentConcepts().removeIf(p -> strayId.equals(p.getId()))) {
                    rule.getArgumentConcepts().add(canonical);
                    dirty = true;
                }
                if (dirty) {
                    associativeFunctionRepository.save(rule);
                }
            }
            for (AssociativeFunctionWeight weight : associativeFunctionWeightResourceAccess.findAll()) {
                if (weight.getArgumentConcept() != null && strayId.equals(weight.getArgumentConcept().getId())) {
                    weight.setArgumentConcept(canonical);
                    associativeFunctionWeightResourceAccess.save(weight);
                }
            }
            for (Observation observation : observationResourceAccess.findAll()) {
                if (observation instanceof CategoryObservation categoryObservation
                        && categoryObservation.getPhenomenon() != null
                        && strayId.equals(categoryObservation.getPhenomenon().getId())) {
                    categoryObservation.setPhenomenon(canonical);
                    observationResourceAccess.save(categoryObservation);
                }
            }
            for (Phenomenon phenomenon : phenomenonRepository.findAll()) {
                if (phenomenon.getParentConcept() != null && strayId.equals(phenomenon.getParentConcept().getId())) {
                    phenomenon.setParentConcept(canonical);
                    phenomenonRepository.save(phenomenon);
                }
            }
            phenomenonRepository.delete(stray);
        }
    }

    /**
     * Typical resting ranges for demo anomaly-flagging (only applied when min/max are still unset).
     */
    private void applyNormalRangesIfUnset(PhenomenonTypeResourceAccess phenomenonTypeRepository) {
        patchNormalRange(phenomenonTypeRepository, "Body Temperature", 36.0, 37.5);
        patchNormalRange(phenomenonTypeRepository, "Blood Glucose", 70.0, 140.0);
        patchNormalRange(phenomenonTypeRepository, "Systolic Blood Pressure", 90.0, 120.0);
        patchNormalRange(phenomenonTypeRepository, "Height", 48.0, 84.0);
    }

    private void patchNormalRange(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            String typeName,
            double normalMin,
            double normalMax
    ) {
        phenomenonTypeRepository.findByName(typeName).ifPresent(type -> {
            boolean changed = false;
            if (type.getMeasurementKind() == MeasurementKind.QUANTITATIVE) {
                if (type.getNormalMin() == null) {
                    type.setNormalMin(normalMin);
                    changed = true;
                }
                if (type.getNormalMax() == null) {
                    type.setNormalMax(normalMax);
                    changed = true;
                }
                if (changed) {
                    phenomenonTypeRepository.save(type);
                }
            }
        });
    }

    private void seedProtocols(ProtocolResourceAccess protocolRepository) {
        ensureProtocol(
                protocolRepository,
                "Standard Thermometer",
                "Standard body temperature measurement using a calibrated thermometer.",
                AccuracyRating.HIGH
        );
        ensureProtocol(
                protocolRepository,
                "Finger-Prick Glucose Test",
                "Point-of-care blood glucose measurement using a finger-prick sample.",
                AccuracyRating.MEDIUM
        );
        ensureProtocol(
                protocolRepository,
                "Rapid Visual Assessment",
                "Quick bedside qualitative assessment based on visible patient condition.",
                AccuracyRating.LOW
        );
    }

    private void seedStarterRuleIfMissing(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository,
            AssociativeFunctionResourceAccess associativeFunctionRepository,
            AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess
    ) {
        Phenomenon poor = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                "Structural Condition",
                "Poor"
        );
        Phenomenon fever = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_SYMPTOM,
                "Fever"
        );
        Phenomenon highRisk = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_RISK_STRATIFICATION,
                "High Risk"
        );

        AssociativeFunction rule = associativeFunctionRepository.findByName(RULE_NAME).orElseGet(() -> {
            AssociativeFunction created = new AssociativeFunction();
            created.setName(RULE_NAME);
            created.setActive(true);
            created.setStrategyType(StrategyType.CONJUNCTIVE);
            created.setThreshold(1.0);
            created.setArgumentConcepts(new LinkedHashSet<>());
            created.getArgumentConcepts().add(poor);
            created.getArgumentConcepts().add(fever);
            created.setProductConcept(highRisk);
            return associativeFunctionRepository.save(created);
        });
        ensureWeight(associativeFunctionWeightResourceAccess, rule, poor, 1.0);
        ensureWeight(associativeFunctionWeightResourceAccess, rule, fever, 1.0);
    }

    /**
     * Extra rules demonstrating WEIGHTED scoring and an alternate CONJUNCTIVE pathway.
     */
    private void seedAdditionalAssociativeRulesIfMissing(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository,
            AssociativeFunctionResourceAccess associativeFunctionRepository,
            AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess
    ) {
        Phenomenon fever = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_SYMPTOM,
                "Fever"
        );
        Phenomenon fatigue = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_SYMPTOM,
                "Fatigue"
        );
        Phenomenon highRisk = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_RISK_STRATIFICATION,
                "High Risk"
        );
        AssociativeFunction weightedRule = associativeFunctionRepository.findByName(RULE_WEIGHTED_FEVER_FATIGUE).orElseGet(() -> {
            AssociativeFunction created = new AssociativeFunction();
            created.setName(RULE_WEIGHTED_FEVER_FATIGUE);
            created.setActive(true);
            created.setStrategyType(StrategyType.WEIGHTED);
            created.setThreshold(2.0);
            created.setArgumentConcepts(new LinkedHashSet<>());
            created.getArgumentConcepts().add(fever);
            created.getArgumentConcepts().add(fatigue);
            created.setProductConcept(highRisk);
            return associativeFunctionRepository.save(created);
        });
        ensureWeight(associativeFunctionWeightResourceAccess, weightedRule, fever, 2.0);
        ensureWeight(associativeFunctionWeightResourceAccess, weightedRule, fatigue, 1.5);

        Phenomenon fair = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                "Structural Condition",
                "Fair"
        );
        Phenomenon cough = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_SYMPTOM,
                "Cough"
        );
        Phenomenon moderateRisk = findOrCreatePhenomenon(
                phenomenonTypeRepository,
                phenomenonRepository,
                TYPE_RISK_STRATIFICATION,
                "Moderate Risk"
        );
        AssociativeFunction fairCoughRule = associativeFunctionRepository.findByName(RULE_FAIR_COUGH_MODERATE).orElseGet(() -> {
            AssociativeFunction created = new AssociativeFunction();
            created.setName(RULE_FAIR_COUGH_MODERATE);
            created.setActive(true);
            created.setStrategyType(StrategyType.CONJUNCTIVE);
            created.setThreshold(1.0);
            created.setArgumentConcepts(new LinkedHashSet<>());
            created.getArgumentConcepts().add(fair);
            created.getArgumentConcepts().add(cough);
            created.setProductConcept(moderateRisk);
            return associativeFunctionRepository.save(created);
        });
        ensureWeight(associativeFunctionWeightResourceAccess, fairCoughRule, fair, 1.0);
        ensureWeight(associativeFunctionWeightResourceAccess, fairCoughRule, cough, 1.0);
    }

    private void deleteRuleIfExists(
            AssociativeFunctionResourceAccess associativeFunctionRepository,
            AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess,
            String ruleName
    ) {
        associativeFunctionRepository.findByName(ruleName).ifPresent(rule -> {
            List<AssociativeFunctionWeight> weights = associativeFunctionWeightResourceAccess
                    .findByAssociativeFunctionId(rule.getId());
            if (!weights.isEmpty()) {
                associativeFunctionWeightResourceAccess.deleteAll(weights);
            }
            associativeFunctionRepository.delete(rule);
        });
    }

    /**
     * Demo parent link so propagation can infer an ancestor from a descendant observation.
     */
    private void seedDemoHierarchyIfAbsent(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository
    ) {
        phenomenonTypeRepository.findByName(TYPE_SYMPTOM).ifPresent(symptomType -> {
            List<Phenomenon> phenomena = phenomenonRepository.findByPhenomenonTypeId(symptomType.getId());
            Phenomenon fever = findNamedPhenomenon(phenomena, "Fever");
            Phenomenon fatigue = findNamedPhenomenon(phenomena, "Fatigue");
            if (fever != null && fatigue != null && fatigue.getParentConcept() == null) {
                fatigue.setParentConcept(fever);
                phenomenonRepository.save(fatigue);
            }
        });
    }

    private Phenomenon findNamedPhenomenon(List<Phenomenon> phenomena, String name) {
        return phenomena.stream()
                .filter(p -> name.equals(p.getName()))
                .findFirst()
                .orElse(null);
    }

    private void seedDemoPatientsIfEmpty(PatientResourceAccess patientResourceAccess) {
        if (patientResourceAccess.count() > 0) {
            return;
        }
        Patient alpha = new Patient();
        alpha.setFullName("Demo Patient Alpha");
        alpha.setDateOfBirth(LocalDate.of(1985, 3, 15));
        alpha.setNote("Seeded for Week 2 demos — try observations and inference.");
        patientResourceAccess.save(alpha);

        Patient beta = new Patient();
        beta.setFullName("Demo Patient Beta");
        beta.setDateOfBirth(LocalDate.of(1992, 11, 2));
        beta.setNote("Seeded secondary demo patient.");
        patientResourceAccess.save(beta);
    }

    private void ensureWeight(
            AssociativeFunctionWeightResourceAccess weightResourceAccess,
            AssociativeFunction rule,
            Phenomenon concept,
            double weightValue
    ) {
        if (weightResourceAccess.findByAssociativeFunctionIdAndArgumentConceptId(rule.getId(), concept.getId()).isPresent()) {
            return;
        }
        AssociativeFunctionWeight weight = new AssociativeFunctionWeight();
        weight.setAssociativeFunction(rule);
        weight.setArgumentConcept(concept);
        weight.setWeight(weightValue);
        weightResourceAccess.save(weight);
    }

    private void seedUsers(TrackerUserResourceAccess trackerUserResourceAccess) {
        ensureUser(trackerUserResourceAccess, "alice.clinician", UserRole.CLINICIAN);
        ensureUser(trackerUserResourceAccess, "bob.admin", UserRole.ADMIN);
    }

    private void ensureUser(TrackerUserResourceAccess trackerUserResourceAccess, String username, UserRole role) {
        if (trackerUserResourceAccess.findByUsername(username).isPresent()) {
            return;
        }
        TrackerUser user = new TrackerUser();
        user.setUsername(username);
        user.setRole(role);
        trackerUserResourceAccess.save(user);
    }

    private Phenomenon findOrCreatePhenomenon(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository,
            String typeName,
            String phenomenonName
    ) {
        Optional<PhenomenonType> typeOpt = phenomenonTypeRepository.findByName(typeName);
        if (typeOpt.isEmpty()) {
            throw new IllegalStateException("Missing phenomenon type for rule: " + typeName);
        }
        PhenomenonType type = typeOpt.get();
        List<Phenomenon> existing = phenomenonRepository.findByPhenomenonTypeId(type.getId());
        for (Phenomenon phenomenon : existing) {
            if (phenomenonName.equals(phenomenon.getName())) {
                return phenomenon;
            }
        }
        Phenomenon created = new Phenomenon();
        created.setName(phenomenonName);
        created.setPhenomenonType(type);
        return phenomenonRepository.save(created);
    }

    private void ensureQuantitativeType(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            String name,
            Set<String> defaultUnits
    ) {
        Optional<PhenomenonType> existing = phenomenonTypeRepository.findByName(name);
        if (existing.isEmpty()) {
            PhenomenonType type = new PhenomenonType();
            type.setName(name);
            type.setMeasurementKind(MeasurementKind.QUANTITATIVE);
            type.setAllowedUnits(new LinkedHashSet<>(defaultUnits));
            phenomenonTypeRepository.save(type);
            return;
        }
        PhenomenonType type = existing.get();
        if (type.getMeasurementKind() != MeasurementKind.QUANTITATIVE) {
            return;
        }
        LinkedHashSet<String> merged = new LinkedHashSet<>(type.getAllowedUnits());
        merged.addAll(defaultUnits);
        type.setAllowedUnits(merged);
        phenomenonTypeRepository.save(type);
    }

    private void ensureQualitativeType(
            PhenomenonTypeResourceAccess phenomenonTypeRepository,
            PhenomenonResourceAccess phenomenonRepository,
            String name,
            Set<String> phenomenaNames
    ) {
        Optional<PhenomenonType> existing = phenomenonTypeRepository.findByName(name);
        if (existing.isEmpty()) {
            PhenomenonType type = new PhenomenonType();
            type.setName(name);
            type.setMeasurementKind(MeasurementKind.QUALITATIVE);
            PhenomenonType saved = phenomenonTypeRepository.save(type);
            for (String phenomenonName : phenomenaNames) {
                Phenomenon phenomenon = new Phenomenon();
                phenomenon.setName(phenomenonName);
                phenomenon.setPhenomenonType(saved);
                phenomenonRepository.save(phenomenon);
            }
            return;
        }
        PhenomenonType type = existing.get();
        if (type.getMeasurementKind() != MeasurementKind.QUALITATIVE) {
            return;
        }
        List<Phenomenon> current = phenomenonRepository.findByPhenomenonTypeId(type.getId());
        Set<String> have = current.stream().map(Phenomenon::getName).collect(Collectors.toSet());
        for (String phenomenonName : phenomenaNames) {
            if (!have.contains(phenomenonName)) {
                Phenomenon phenomenon = new Phenomenon();
                phenomenon.setName(phenomenonName);
                phenomenon.setPhenomenonType(type);
                phenomenonRepository.save(phenomenon);
            }
        }
    }

    private void ensureProtocol(
            ProtocolResourceAccess protocolRepository,
            String name,
            String description,
            AccuracyRating accuracyRating
    ) {
        if (protocolRepository.findByName(name).isPresent()) {
            return;
        }
        Protocol protocol = new Protocol();
        protocol.setName(name);
        protocol.setDescription(description);
        protocol.setAccuracyRating(accuracyRating);
        protocolRepository.save(protocol);
    }
}

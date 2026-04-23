package com.oosd.tracker.listener;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.oosd.tracker.domain.event.ObservationSavedEvent;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Patient;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.resource.ObservationResourceAccess;
import com.oosd.tracker.resource.PhenomenonResourceAccess;

@Component
public class PropagationListener {

    private final ObservationResourceAccess observationResourceAccess;
    private final PhenomenonResourceAccess phenomenonResourceAccess;
    private final Clock clock;

    public PropagationListener(
            ObservationResourceAccess observationResourceAccess,
            PhenomenonResourceAccess phenomenonResourceAccess,
            Clock clock
    ) {
        this.observationResourceAccess = observationResourceAccess;
        this.phenomenonResourceAccess = phenomenonResourceAccess;
        this.clock = clock;
    }

    @EventListener
    public void onObservationSaved(ObservationSavedEvent event) {
        if (!(event.getObservation() instanceof CategoryObservation categoryObservation)) {
            return;
        }
        if (categoryObservation.getSource() == ObservationSource.INFERRED) {
            return;
        }
        if (categoryObservation.getStatus() != ObservationStatus.ACTIVE) {
            return;
        }

        Patient patient = categoryObservation.getPatient();
        List<Observation> existing = observationResourceAccess.findByPatientIdOrderByRecordingTimeDescIdDesc(patient.getId());
        if (categoryObservation.getPresence() == Presence.PRESENT) {
            for (Phenomenon ancestor : ancestors(categoryObservation.getPhenomenon())) {
                if (!hasCategoryPresence(existing, ancestor.getId(), Presence.PRESENT)) {
                    observationResourceAccess.save(inferred(patient, ancestor, Presence.PRESENT, event.getOccurredAt()));
                }
            }
            return;
        }
        for (Phenomenon descendant : descendants(categoryObservation.getPhenomenon())) {
            if (!hasCategoryPresence(existing, descendant.getId(), Presence.ABSENT)) {
                observationResourceAccess.save(inferred(patient, descendant, Presence.ABSENT, event.getOccurredAt()));
            }
        }
    }

    private CategoryObservation inferred(Patient patient, Phenomenon phenomenon, Presence presence, LocalDateTime time) {
        CategoryObservation inferred = new CategoryObservation();
        inferred.setPatient(patient);
        inferred.setPhenomenon(phenomenon);
        inferred.setPresence(presence);
        inferred.setRecordingTime(time != null ? time : LocalDateTime.now(clock));
        inferred.setApplicabilityTime(time != null ? time : LocalDateTime.now(clock));
        inferred.setSource(ObservationSource.INFERRED);
        inferred.setStatus(ObservationStatus.ACTIVE);
        inferred.setActingUser("system");
        inferred.setAnomalyFlag(false);
        return inferred;
    }

    private boolean hasCategoryPresence(List<Observation> observations, Long phenomenonId, Presence presence) {
        return observations.stream()
                .filter(observation -> observation.getStatus() == ObservationStatus.ACTIVE)
                .filter(CategoryObservation.class::isInstance)
                .map(CategoryObservation.class::cast)
                .anyMatch(observation -> observation.getPhenomenon().getId().equals(phenomenonId)
                        && observation.getPresence() == presence);
    }

    private List<Phenomenon> ancestors(Phenomenon start) {
        List<Phenomenon> ancestors = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        Phenomenon cursor = start.getParentConcept();
        while (cursor != null && cursor.getId() != null && seen.add(cursor.getId())) {
            ancestors.add(cursor);
            cursor = cursor.getParentConcept();
        }
        return ancestors;
    }

    private List<Phenomenon> descendants(Phenomenon root) {
        List<Phenomenon> out = new ArrayList<>();
        collectDescendants(root.getId(), out, new HashSet<>());
        return out;
    }

    private void collectDescendants(Long parentId, List<Phenomenon> sink, Set<Long> seen) {
        if (parentId == null || !seen.add(parentId)) {
            return;
        }
        List<Phenomenon> children = phenomenonResourceAccess.findByParentConceptId(parentId);
        sink.addAll(children);
        for (Phenomenon child : children) {
            collectDescendants(child.getId(), sink, seen);
        }
    }
}

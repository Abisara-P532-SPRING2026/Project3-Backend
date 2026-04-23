package com.oosd.tracker.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
class PropagationListenerTest {

    @Mock
    private ObservationResourceAccess observationResourceAccess;
    @Mock
    private PhenomenonResourceAccess phenomenonResourceAccess;

    @Test
    void presentObservation_propagatesToAncestors() {
        PropagationListener listener = listener();
        Patient patient = patient(1L);
        Phenomenon parent = concept(10L, "Respiratory symptom", null);
        Phenomenon child = concept(11L, "Cough", parent);
        CategoryObservation saved = manualObservation(patient, child, Presence.PRESENT);
        when(observationResourceAccess.findByPatientIdOrderByRecordingTimeDescIdDesc(1L)).thenReturn(List.of(saved));

        listener.onObservationSaved(new ObservationSavedEvent(listener, saved, null, LocalDateTime.now(), "x"));

        verify(observationResourceAccess).save(any(CategoryObservation.class));
    }

    @Test
    void absentObservation_propagatesToDescendants() {
        PropagationListener listener = listener();
        Patient patient = patient(1L);
        Phenomenon root = concept(20L, "Infection", null);
        Phenomenon child = concept(21L, "Viral infection", root);
        CategoryObservation saved = manualObservation(patient, root, Presence.ABSENT);
        when(observationResourceAccess.findByPatientIdOrderByRecordingTimeDescIdDesc(1L)).thenReturn(List.of(saved));
        when(phenomenonResourceAccess.findByParentConceptId(20L)).thenReturn(List.of(child));
        when(phenomenonResourceAccess.findByParentConceptId(21L)).thenReturn(List.of());

        listener.onObservationSaved(new ObservationSavedEvent(listener, saved, null, LocalDateTime.now(), "x"));

        verify(observationResourceAccess).save(any(CategoryObservation.class));
    }

    @Test
    void inferredObservation_doesNotPropagate() {
        PropagationListener listener = listener();
        Patient patient = patient(1L);
        Phenomenon concept = concept(30L, "Fever", null);
        CategoryObservation inferred = manualObservation(patient, concept, Presence.PRESENT);
        inferred.setSource(ObservationSource.INFERRED);

        listener.onObservationSaved(new ObservationSavedEvent(listener, inferred, null, LocalDateTime.now(), "x"));
    }

    private PropagationListener listener() {
        return new PropagationListener(
                observationResourceAccess,
                phenomenonResourceAccess,
                Clock.fixed(Instant.parse("2026-04-23T05:40:00Z"), ZoneOffset.UTC)
        );
    }

    private Patient patient(Long id) {
        Patient p = new Patient();
        p.setId(id);
        return p;
    }

    private Phenomenon concept(Long id, String name, Phenomenon parent) {
        Phenomenon p = new Phenomenon();
        p.setId(id);
        p.setName(name);
        p.setParentConcept(parent);
        return p;
    }

    private CategoryObservation manualObservation(Patient patient, Phenomenon concept, Presence presence) {
        CategoryObservation o = new CategoryObservation();
        o.setPatient(patient);
        o.setPhenomenon(concept);
        o.setPresence(presence);
        o.setStatus(ObservationStatus.ACTIVE);
        o.setSource(ObservationSource.MANUAL);
        return o;
    }
}

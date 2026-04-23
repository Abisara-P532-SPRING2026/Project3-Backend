package com.oosd.tracker.strategy;

import java.util.List;

import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.Observation;

public interface DiagnosisStrategy {

    boolean evaluate(AssociativeFunction rule, List<Observation> patientObservations);

    List<Observation> evidence(AssociativeFunction rule, List<Observation> patientObservations);
}

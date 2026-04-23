package com.oosd.tracker.resource;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.oosd.tracker.domain.model.AssociativeFunctionWeight;

public interface AssociativeFunctionWeightResourceAccess extends JpaRepository<AssociativeFunctionWeight, Long> {

    List<AssociativeFunctionWeight> findByAssociativeFunctionId(Long associativeFunctionId);

    Optional<AssociativeFunctionWeight> findByAssociativeFunctionIdAndArgumentConceptId(
            Long associativeFunctionId,
            Long argumentConceptId
    );
}

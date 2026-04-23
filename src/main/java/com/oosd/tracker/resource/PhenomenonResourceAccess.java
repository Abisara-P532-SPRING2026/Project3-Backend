package com.oosd.tracker.resource;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.oosd.tracker.domain.model.Phenomenon;

public interface PhenomenonResourceAccess extends JpaRepository<Phenomenon, Long> {

    List<Phenomenon> findByPhenomenonTypeId(Long phenomenonTypeId);

    List<Phenomenon> findByParentConceptId(Long parentConceptId);
}

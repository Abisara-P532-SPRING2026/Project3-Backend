package com.oosd.tracker.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.oosd.tracker.dto.PhenomenonResponse;
import com.oosd.tracker.dto.UpdateParentConceptRequest;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.resource.PhenomenonResourceAccess;

@RestController
@RequestMapping("/api/phenomena")
public class PhenomenonController {

    private final PhenomenonResourceAccess phenomenonResourceAccess;

    public PhenomenonController(PhenomenonResourceAccess phenomenonResourceAccess) {
        this.phenomenonResourceAccess = phenomenonResourceAccess;
    }

    @GetMapping
    public List<PhenomenonResponse> list() {
        return phenomenonResourceAccess.findAll().stream()
                .map(phenomenon -> new PhenomenonResponse(phenomenon.getId(), phenomenon.getName()))
                .toList();
    }

    @PutMapping("/{id}/parent")
    public PhenomenonResponse updateParent(@PathVariable Long id, @RequestBody UpdateParentConceptRequest request) {
        var phenomenon = phenomenonResourceAccess.findById(id)
                .orElseThrow(() -> new NotFoundException("Phenomenon not found"));
        if (request.parentConceptId() == null) {
            phenomenon.setParentConcept(null);
        } else {
            var parent = phenomenonResourceAccess.findById(request.parentConceptId())
                    .orElseThrow(() -> new NotFoundException("Parent concept not found"));
            phenomenon.setParentConcept(parent);
        }
        var saved = phenomenonResourceAccess.save(phenomenon);
        return new PhenomenonResponse(saved.getId(), saved.getName());
    }
}

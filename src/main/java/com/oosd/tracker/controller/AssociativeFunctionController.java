package com.oosd.tracker.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.oosd.tracker.dto.AssociativeFunctionResponse;
import com.oosd.tracker.dto.UpdateRuleStrategyRequest;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.resource.AssociativeFunctionResourceAccess;
import com.oosd.tracker.resource.AssociativeFunctionWeightResourceAccess;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/associative-functions")
public class AssociativeFunctionController {

    private final AssociativeFunctionResourceAccess associativeFunctionResourceAccess;
    private final AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess;

    public AssociativeFunctionController(
            AssociativeFunctionResourceAccess associativeFunctionResourceAccess,
            AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess
    ) {
        this.associativeFunctionResourceAccess = associativeFunctionResourceAccess;
        this.associativeFunctionWeightResourceAccess = associativeFunctionWeightResourceAccess;
    }

    @GetMapping
    public List<AssociativeFunctionResponse> list() {
        return associativeFunctionResourceAccess.findAll().stream()
                .map(rule -> new AssociativeFunctionResponse(
                        rule.getId(),
                        rule.getName(),
                        rule.getProductConcept().getId(),
                        rule.getProductConcept().getName(),
                        rule.getStrategyType().name(),
                        rule.getThreshold(),
                        associativeFunctionWeightResourceAccess.findByAssociativeFunctionId(rule.getId()).stream()
                                .map(weight -> new AssociativeFunctionResponse.WeightResponse(
                                        weight.getArgumentConcept().getId(),
                                        weight.getArgumentConcept().getName(),
                                        weight.getWeight()
                                ))
                                .toList()
                ))
                .toList();
    }

    @PutMapping("/{id}/strategy")
    public AssociativeFunctionResponse updateStrategy(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRuleStrategyRequest request
    ) {
        var rule = associativeFunctionResourceAccess.findById(id)
                .orElseThrow(() -> new NotFoundException("Associative function not found"));
        rule.setStrategyType(request.strategyType());
        rule.setThreshold(request.threshold());
        var saved = associativeFunctionResourceAccess.save(rule);
        return new AssociativeFunctionResponse(
                saved.getId(),
                saved.getName(),
                saved.getProductConcept().getId(),
                saved.getProductConcept().getName(),
                saved.getStrategyType().name(),
                saved.getThreshold(),
                associativeFunctionWeightResourceAccess.findByAssociativeFunctionId(saved.getId()).stream()
                        .map(weight -> new AssociativeFunctionResponse.WeightResponse(
                                weight.getArgumentConcept().getId(),
                                weight.getArgumentConcept().getName(),
                                weight.getWeight()
                        ))
                        .toList()
        );
    }
}

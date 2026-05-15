package com.oosd.tracker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "associative_function_weight",
        uniqueConstraints = @UniqueConstraint(columnNames = { "associative_function_id", "argument_concept_id" })
)
public class AssociativeFunctionWeight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "associative_function_id")
    private AssociativeFunction associativeFunction;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "argument_concept_id")
    private Phenomenon argumentConcept;

    @Column(nullable = false)
    private Double weight = 1.0;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AssociativeFunction getAssociativeFunction() {
        return associativeFunction;
    }

    public void setAssociativeFunction(AssociativeFunction associativeFunction) {
        this.associativeFunction = associativeFunction;
    }

    public Phenomenon getArgumentConcept() {
        return argumentConcept;
    }

    public void setArgumentConcept(Phenomenon argumentConcept) {
        this.argumentConcept = argumentConcept;
    }

    public Double getWeight() {
        return weight;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }
}

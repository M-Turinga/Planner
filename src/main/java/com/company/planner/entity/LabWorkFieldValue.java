package com.company.planner.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JmixEntity
@Table(name = "PLAN_LAB_WORK_FIELD_VALUE", uniqueConstraints = {
        @UniqueConstraint(name = "UK_PLAN_LAB_WORK_FIELD", columnNames = {"LAB_WORK_ID", "FIELD_ID"})
})
@Entity(name = "plan_LabWorkFieldValue")
public class LabWorkFieldValue {
    @JmixGeneratedValue
    @Id
    @Column(name = "ID", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "LAB_WORK_ID", nullable = false)
    private LabWork labWork;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "FIELD_ID", nullable = false)
    private LabsTableField field;

    @Column(name = "COMPLETED", nullable = false)
    private Boolean completed = false;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public LabWork getLabWork() { return labWork; }
    public void setLabWork(LabWork labWork) { this.labWork = labWork; }
    public LabsTableField getField() { return field; }
    public void setField(LabsTableField field) { this.field = field; }
    public Boolean getCompleted() { return completed; }
    public void setCompleted(Boolean completed) { this.completed = completed; }
}

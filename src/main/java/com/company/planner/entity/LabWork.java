package com.company.planner.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.JmixEntity;
import io.jmix.core.metamodel.annotation.Composition;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

@JmixEntity
@Table(name = "PLAN_LAB_WORK", indexes = {
        @Index(name = "IDX_PLAN_LAB_WORK_TABLE", columnList = "LABS_TABLE_ID")
})
@Entity(name = "plan_LabWork")
public class LabWork {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @NotNull
    @JoinColumn(name = "LABS_TABLE_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private LabsTable labsTable;

    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Lob
    @Column(name = "DESCRIPTION")
    private String description;

    @Column(name = "DEADLINE")
    private LocalDate deadline;

    @Column(name = "COMPLETED", nullable = false)
    private Boolean completed = false;

    @OneToMany(mappedBy = "labWork", cascade = CascadeType.ALL, orphanRemoval = true)
    @Composition
    private java.util.List<LabWorkFieldValue> fieldValues = new java.util.ArrayList<>();

    @Transient
    public TaskStatus getStatus() {
        boolean hasFields = labsTable != null
                && labsTable.getFields() != null
                && labsTable.getFields().stream()
                .anyMatch(field -> !Boolean.TRUE.equals(field.getDeleted()));
        boolean fieldsCompleted = hasFields
                && fieldValues.stream()
                .filter(value -> value.getField() != null
                        && !Boolean.TRUE.equals(value.getField().getDeleted()))
                .count() == labsTable.getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .count()
                && fieldValues.stream()
                .filter(value -> value.getField() != null
                        && !Boolean.TRUE.equals(value.getField().getDeleted()))
                .allMatch(value -> Boolean.TRUE.equals(value.getCompleted()));

        if (Boolean.TRUE.equals(completed) || fieldsCompleted) {
            return TaskStatus.COMPLETED;
        }
        if (deadline != null && deadline.isBefore(LocalDate.now())) {
            return TaskStatus.EXPIRED;
        }
        if (deadline != null && deadline.isEqual(LocalDate.now())) {
            return TaskStatus.DEADLINE_DAY;
        }
        return TaskStatus.IN_PROGRESS;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LabsTable getLabsTable() {
        return labsTable;
    }

    public void setLabsTable(LabsTable labsTable) {
        this.labsTable = labsTable;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }

    public java.util.List<LabWorkFieldValue> getFieldValues() {
        return fieldValues;
    }

    public void setFieldValues(java.util.List<LabWorkFieldValue> fieldValues) {
        this.fieldValues = fieldValues;
    }
}

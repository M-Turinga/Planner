package com.company.planner.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JmixEntity
@Table(name = "PLAN_LABS_TABLE_FIELD", indexes = {
        @Index(name = "IDX_PLAN_LABS_FIELD_TABLE", columnList = "LABS_TABLE_ID")
})
@Entity(name = "plan_LabsTableField")
public class LabsTableField {
    @JmixGeneratedValue
    @Id
    @Column(name = "ID", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "LABS_TABLE_ID", nullable = false)
    private LabsTable labsTable;

    @InstanceName
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Column(name = "ORDER_NUM", nullable = false)
    private Integer orderNum = 0;

    @Column(name = "DELETED", nullable = false)
    private Boolean deleted = false;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public LabsTable getLabsTable() { return labsTable; }
    public void setLabsTable(LabsTable labsTable) { this.labsTable = labsTable; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }
    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
}

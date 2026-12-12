package com.company.planner.security;

import com.company.planner.entity.Task;
import com.company.planner.entity.TaskCategory;
import com.company.planner.entity.TaskSchedule;
import com.company.planner.entity.LabWork;
import com.company.planner.entity.LabsTable;
import com.company.planner.entity.LabsTableField;
import com.company.planner.entity.LabWorkFieldValue;
import io.jmix.security.role.annotation.JpqlRowLevelPolicy;
import io.jmix.security.role.annotation.RowLevelRole;

@RowLevelRole(name = "UserRowLevelRole", code = UserRowLevelRole.CODE)
public interface UserRowLevelRole {
    String CODE = "user-row-level-role";

    @JpqlRowLevelPolicy(entityClass = Task.class, where = "{E}.createdBy = :current_user_username")
    void task();

    @JpqlRowLevelPolicy(entityClass = TaskCategory.class, where = "{E}.createdBy = :current_user_username")
    void taskCategory();

    @JpqlRowLevelPolicy(entityClass = TaskSchedule.class, where = "{E}.createdBy = :current_user_username")
    void taskSchedule();

    @JpqlRowLevelPolicy(entityClass = LabsTable.class, where = "{E}.createdBy = :current_user_username")
    void labsTable();

    @JpqlRowLevelPolicy(entityClass = LabWork.class,
            join = "join {E}.labsTable t",
            where = "t.createdBy = :current_user_username")
    void labWork();

    @JpqlRowLevelPolicy(entityClass = LabsTableField.class,
            join = "join {E}.labsTable t",
            where = "t.createdBy = :current_user_username")
    void labsTableField();

    @JpqlRowLevelPolicy(entityClass = LabWorkFieldValue.class,
            join = "join {E}.labWork w join w.labsTable t",
            where = "t.createdBy = :current_user_username")
    void labWorkFieldValue();

}

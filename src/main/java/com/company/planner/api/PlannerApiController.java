package com.company.planner.api;

import com.company.planner.entity.*;
import io.jmix.core.DataManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "basicAuth")
@Tag(name = "Planner")
public class PlannerApiController {
    private final DataManager dataManager;

    public PlannerApiController(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    @GetMapping("/tasks")
    @Operation(summary = "List current user's tasks")
    public List<TaskResponse> tasks(Authentication authentication) {
        return dataManager.load(Task.class)
                .query("select t from plan_Task t where t.user.username = :username order by t.deadline nulls last, t.name")
                .parameter("username", username(authentication))
                .list().stream().map(this::taskResponse).toList();
    }

    @GetMapping("/tasks/{id}")
    @Operation(summary = "Get a task")
    public TaskResponse task(@PathVariable UUID id, Authentication authentication) {
        return taskResponse(ownedTask(id, authentication));
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a task")
    public TaskResponse createTask(@RequestBody TaskRequest request, Authentication authentication) {
        Task task = dataManager.create(Task.class);
        task.setUser(currentUser(authentication));
        applyTask(task, request, authentication);
        return taskResponse(dataManager.save(task));
    }

    @PutMapping("/tasks/{id}")
    @Operation(summary = "Update a task")
    public TaskResponse updateTask(@PathVariable UUID id, @RequestBody TaskRequest request,
                                   Authentication authentication) {
        Task task = ownedTask(id, authentication);
        applyTask(task, request, authentication);
        return taskResponse(dataManager.save(task));
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a task")
    public void deleteTask(@PathVariable UUID id, Authentication authentication) {
        dataManager.remove(ownedTask(id, authentication));
    }

    @GetMapping("/categories")
    @Operation(summary = "List current user's task categories")
    public List<CategoryResponse> categories(Authentication authentication) {
        return dataManager.load(TaskCategory.class)
                .query("select c from plan_TaskCategory c where c.user.username = :username order by c.name")
                .parameter("username", username(authentication))
                .list().stream().map(c -> new CategoryResponse(c.getId(), c.getName())).toList();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a task category")
    public CategoryResponse createCategory(@RequestBody CategoryRequest request,
                                           Authentication authentication) {
        requireText(request.name(), "Category name");
        TaskCategory category = dataManager.create(TaskCategory.class);
        category.setName(request.name().trim());
        category.setUser(currentUser(authentication));
        return categoryResponse(dataManager.save(category));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Rename a task category")
    public CategoryResponse updateCategory(@PathVariable UUID id, @RequestBody CategoryRequest request,
                                           Authentication authentication) {
        requireText(request.name(), "Category name");
        TaskCategory category = ownedCategory(id, authentication);
        category.setName(request.name().trim());
        return categoryResponse(dataManager.save(category));
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a task category")
    public void deleteCategory(@PathVariable UUID id, Authentication authentication) {
        dataManager.remove(ownedCategory(id, authentication));
    }

    @GetMapping("/schedules")
    @Operation(summary = "List scheduled tasks")
    public List<ScheduleResponse> schedules(@RequestParam(required = false) LocalDate date,
                                            Authentication authentication) {
        String query = "select s from plan_TaskSchedule s where s.task.user.username = :username"
                + (date == null ? "" : " and s.planDate = :date")
                + " order by s.planDate desc, s.orderNum, s.id";
        var loader = dataManager.load(TaskSchedule.class).query(query)
                .parameter("username", username(authentication));
        if (date != null) loader.parameter("date", date);
        return loader.list().stream().map(this::scheduleResponse).toList();
    }

    @PostMapping("/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a task to the daily plan")
    public ScheduleResponse createSchedule(@RequestBody ScheduleRequest request,
                                            Authentication authentication) {
        Task task = ownedTask(request.taskId(), authentication);
        if (request.planDate() == null) {
            throw badRequest("Plan date is required");
        }
        TaskSchedule schedule = dataManager.create(TaskSchedule.class);
        schedule.setTask(task);
        schedule.setPlanDate(request.planDate());
        schedule.setIsCompleted(Boolean.TRUE.equals(request.completed()));
        schedule.setOrderNum(request.orderNum());
        return scheduleResponse(dataManager.save(schedule));
    }

    @PutMapping("/schedules/{id}")
    @Operation(summary = "Update a scheduled task")
    public ScheduleResponse updateSchedule(@PathVariable UUID id, @RequestBody ScheduleRequest request,
                                           Authentication authentication) {
        TaskSchedule schedule = ownedSchedule(id, authentication);
        if (request.planDate() != null) schedule.setPlanDate(request.planDate());
        if (request.completed() != null) schedule.setIsCompleted(request.completed());
        if (request.orderNum() != null) schedule.setOrderNum(request.orderNum());
        return scheduleResponse(dataManager.save(schedule));
    }

    @DeleteMapping("/schedules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a task from the daily plan")
    public void deleteSchedule(@PathVariable UUID id, Authentication authentication) {
        dataManager.remove(ownedSchedule(id, authentication));
    }

    @GetMapping("/lab-tables")
    @Operation(summary = "List current user's laboratory tables")
    public List<LabsTableResponse> labTables(Authentication authentication) {
        return dataManager.load(LabsTable.class)
                .query("select t from plan_LabsTable t where t.user.username = :username and t.template = false order by t.createdDate desc, t.name")
                .parameter("username", username(authentication))
                .list().stream().map(this::labsTableResponse).toList();
    }

    @PostMapping("/lab-tables")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a laboratory table")
    public LabsTableResponse createLabTable(@RequestBody LabsTableRequest request,
                                            Authentication authentication) {
        requireText(request.name(), "Laboratory table name");
        LabsTable table = dataManager.create(LabsTable.class);
        table.setUser(currentUser(authentication));
        table.setName(request.name().trim());
        table.setDescription(request.description());
        table.setTemplate(false);
        return labsTableResponse(dataManager.save(table));
    }

    @GetMapping("/lab-tables/{tableId}/works")
    @Operation(summary = "List laboratory works in a table")
    public List<LabWorkResponse> labWorks(@PathVariable UUID tableId, Authentication authentication) {
        LabsTable table = ownedTable(tableId, authentication);
        return dataManager.load(LabWork.class)
                .query("select w from plan_LabWork w where w.labsTable = :table order by w.deadline nulls last, w.name")
                .parameter("table", table).list().stream().map(this::labWorkResponse).toList();
    }

    @PutMapping("/lab-tables/{id}")
    @Operation(summary = "Update a laboratory table")
    public LabsTableResponse updateLabTable(@PathVariable UUID id, @RequestBody LabsTableRequest request,
                                            Authentication authentication) {
        LabsTable table = ownedTable(id, authentication);
        if (request.name() != null) {
            requireText(request.name(), "Laboratory table name");
            table.setName(request.name().trim());
        }
        if (request.description() != null) table.setDescription(request.description());
        return labsTableResponse(dataManager.save(table));
    }

    @DeleteMapping("/lab-tables/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a laboratory table")
    public void deleteLabTable(@PathVariable UUID id, Authentication authentication) {
        dataManager.remove(ownedTable(id, authentication));
    }

    @PostMapping("/lab-tables/{tableId}/works")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a laboratory work")
    public LabWorkResponse createLabWork(@PathVariable UUID tableId, @RequestBody LabWorkRequest request,
                                         Authentication authentication) {
        requireText(request.name(), "Laboratory work name");
        LabsTable table = ownedTable(tableId, authentication);
        LabWork work = dataManager.create(LabWork.class);
        work.setLabsTable(table);
        work.setName(request.name().trim());
        work.setDescription(request.description());
        work.setDeadline(request.deadline());
        work.setCompleted(Boolean.TRUE.equals(request.completed()));
        return labWorkResponse(dataManager.save(work));
    }

    @PutMapping("/lab-works/{id}")
    @Operation(summary = "Update a laboratory work")
    public LabWorkResponse updateLabWork(@PathVariable UUID id, @RequestBody LabWorkRequest request,
                                         Authentication authentication) {
        LabWork work = ownedLabWork(id, authentication);
        if (request.name() != null) {
            requireText(request.name(), "Laboratory work name");
            work.setName(request.name().trim());
        }
        if (request.description() != null) work.setDescription(request.description());
        if (request.deadline() != null) work.setDeadline(request.deadline());
        if (request.completed() != null) work.setCompleted(request.completed());
        return labWorkResponse(dataManager.save(work));
    }

    @GetMapping("/lab-works/{id}")
    @Operation(summary = "Get a laboratory work")
    public LabWorkResponse labWork(@PathVariable UUID id, Authentication authentication) {
        return labWorkResponse(ownedLabWork(id, authentication));
    }

    @DeleteMapping("/lab-works/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a laboratory work")
    public void deleteLabWork(@PathVariable UUID id, Authentication authentication) {
        dataManager.remove(ownedLabWork(id, authentication));
    }

    private void applyTask(Task task, TaskRequest request, Authentication authentication) {
        requireText(request.name(), "Task name");
        task.setName(request.name().trim());
        task.setDescription(request.description());
        task.setDeadline(request.deadline());
        task.setStatus(request.status() == null ? TaskStatus.IN_PROGRESS : parseStatus(request.status()));
        if (request.categoryId() != null) {
            task.setCategory(ownedCategory(request.categoryId(), authentication));
        } else {
            task.setCategory(null);
        }
    }

    private TaskStatus parseStatus(String value) {
        try {
            return TaskStatus.valueOf(value.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            TaskStatus status = TaskStatus.fromId(value.trim());
            if (status == null) throw badRequest("Unknown task status: " + value);
            return status;
        }
    }

    private String username(Authentication authentication) {
        return authentication.getName();
    }

    private User currentUser(Authentication authentication) {
        return dataManager.load(User.class).query("select u from plan_User u where u.username = :username")
                .parameter("username", username(authentication)).one();
    }

    private Task ownedTask(UUID id, Authentication authentication) {
        return dataManager.load(Task.class).query("select t from plan_Task t where t.id = :id and t.user.username = :username")
                .parameter("id", id).parameter("username", username(authentication)).optional()
                .orElseThrow(() -> notFound("Task"));
    }

    private TaskCategory ownedCategory(UUID id, Authentication authentication) {
        return dataManager.load(TaskCategory.class).query("select c from plan_TaskCategory c where c.id = :id and c.user.username = :username")
                .parameter("id", id).parameter("username", username(authentication)).optional()
                .orElseThrow(() -> notFound("Category"));
    }

    private TaskSchedule ownedSchedule(UUID id, Authentication authentication) {
        return dataManager.load(TaskSchedule.class).query("select s from plan_TaskSchedule s where s.id = :id and s.task.user.username = :username")
                .parameter("id", id).parameter("username", username(authentication)).optional()
                .orElseThrow(() -> notFound("Schedule"));
    }

    private LabsTable ownedTable(UUID id, Authentication authentication) {
        return dataManager.load(LabsTable.class).query("select t from plan_LabsTable t where t.id = :id and t.user.username = :username")
                .parameter("id", id).parameter("username", username(authentication)).optional()
                .orElseThrow(() -> notFound("Laboratory table"));
    }

    private LabWork ownedLabWork(UUID id, Authentication authentication) {
        return dataManager.load(LabWork.class).query("select w from plan_LabWork w where w.id = :id and w.labsTable.user.username = :username")
                .parameter("id", id).parameter("username", username(authentication)).optional()
                .orElseThrow(() -> notFound("Laboratory work"));
    }

    private TaskResponse taskResponse(Task t) {
        return new TaskResponse(t.getId(), t.getName(), t.getDescription(), t.getDeadline(),
                t.getStatus() == null ? null : t.getStatus().name(),
                t.getStatusDisplay(), t.getCategory() == null ? null : t.getCategory().getId(),
                t.getCategory() == null ? null : t.getCategory().getName());
    }

    private CategoryResponse categoryResponse(TaskCategory c) {
        return new CategoryResponse(c.getId(), c.getName());
    }

    private ScheduleResponse scheduleResponse(TaskSchedule s) {
        return new ScheduleResponse(s.getId(), s.getTask().getId(), s.getTask().getName(),
                s.getPlanDate(), Boolean.TRUE.equals(s.getIsCompleted()), s.getOrderNum());
    }

    private LabsTableResponse labsTableResponse(LabsTable t) {
        return new LabsTableResponse(t.getId(), t.getName(), t.getDescription(),
                t.getCreatedDate(), t.getLabWorks() == null ? 0 : t.getLabWorks().size());
    }

    private LabWorkResponse labWorkResponse(LabWork w) {
        TaskStatus status = w.getStatus();
        return new LabWorkResponse(w.getId(), w.getLabsTable().getId(), w.getName(),
                w.getDescription(), w.getDeadline(), Boolean.TRUE.equals(w.getCompleted()),
                status.name(), statusDisplay(status));
    }

    private String statusDisplay(TaskStatus status) {
        return switch (status) {
            case IN_PROGRESS -> "In Progress";
            case COMPLETED -> "Completed";
            case EXPIRED -> "Expired";
            case DEADLINE_DAY -> "Deadline Day";
        };
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) throw badRequest(field + " is required");
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException notFound(String entity) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, entity + " not found");
    }

    public record TaskRequest(String name, String description, LocalDate deadline,
                              String status, UUID categoryId) {}
    public record TaskResponse(UUID id, String name, String description, LocalDate deadline,
                               String status, String statusDisplay, UUID categoryId, String categoryName) {}
    public record CategoryRequest(String name) {}
    public record CategoryResponse(UUID id, String name) {}
    public record ScheduleRequest(UUID taskId, LocalDate planDate, Boolean completed, Integer orderNum) {}
    public record ScheduleResponse(UUID id, UUID taskId, String taskName, LocalDate planDate,
                                   boolean completed, Integer orderNum) {}
    public record LabsTableRequest(String name, String description) {}
    public record LabsTableResponse(UUID id, String name, String description,
                                    LocalDateTime createdDate, int laboratoryWorks) {}
    public record LabWorkRequest(String name, String description, LocalDate deadline, Boolean completed) {}
    public record LabWorkResponse(UUID id, UUID tableId, String name, String description,
                                  LocalDate deadline, boolean completed, String status, String statusDisplay) {}
}

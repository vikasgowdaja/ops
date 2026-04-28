package com.crud.ops.controller;

import com.crud.ops.model.Task;
import com.crud.ops.model.User;
import com.crud.ops.model.ExecutionLog;
import com.crud.ops.service.TaskManagementService;
import com.crud.ops.service.TaskSchedulerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Task Management Controller - exposes task management APIs.
 * 
 * Endpoints for:
 * - CRUD operations on tasks
 * - Task scheduling and execution
 * - Task status tracking
 * - User management
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskManagementController {
    
    private final TaskManagementService taskManagementService;
    private final TaskSchedulerService taskScheduler;

    @Autowired
    public TaskManagementController(TaskManagementService taskManagementService,
                                   TaskSchedulerService taskScheduler) {
        this.taskManagementService = taskManagementService;
        this.taskScheduler = taskScheduler;
    }

    /**
     * Create a new task.
     * 
     * Request body: { "userId": "user-123", "taskName": "Process Data", 
     *                 "description": "...", "priority": 4, "requiredMemory": 500 }
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createTask(
            @RequestBody TaskCreationRequest request) {
        
        if (request.getUserId() == null || request.getTaskName() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Missing required fields"));
        }

        Task task = taskManagementService.createTask(
                request.getUserId(),
                request.getTaskName(),
                request.getDescription(),
                request.getPriority(),
                request.getRequiredMemory()
        );

        if (task == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found or inactive"));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "task", task
        ));
    }

    /**
     * Create and schedule a task.
     */
    @PostMapping("/create-and-schedule")
    public ResponseEntity<Map<String, Object>> createAndScheduleTask(
            @RequestBody TaskCreationRequest request) {
        
        if (request.getUserId() == null || request.getTaskName() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Missing required fields"));
        }

        Task task = taskManagementService.createAndScheduleTask(
                request.getUserId(),
                request.getTaskName(),
                request.getDescription(),
                request.getPriority(),
                request.getRequiredMemory()
        );

        if (task == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found or inactive"));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "task", task,
                "message", "Task created and scheduled"
        ));
    }

    /**
     * Get task details.
     */
    @GetMapping("/{taskId}")
    public ResponseEntity<Map<String, Object>> getTask(
            @PathVariable String taskId) {
        
        Task task = taskManagementService.getTask(taskId);
        
        if (task == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Task not found"));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "task", task
        ));
    }

    /**
     * Update task.
     */
    @PutMapping("/{taskId}")
    public ResponseEntity<Map<String, Object>> updateTask(
            @PathVariable String taskId,
            @RequestBody Task updatedTask) {
        
        Task task = taskManagementService.updateTask(taskId, updatedTask);
        
        if (task == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Task not found"));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "task", task
        ));
    }

    /**
     * Delete task.
     */
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Map<String, Object>> deleteTask(
            @PathVariable String taskId) {
        
        boolean deleted = taskManagementService.deleteTask(taskId);
        
        if (!deleted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Task not found"));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Task deleted",
                "taskId", taskId
        ));
    }

    /**
     * Get all tasks for a user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserTasks(
            @PathVariable String userId) {
        
        List<Task> tasks = taskManagementService.getUserTasks(userId);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "userId", userId,
                "tasks", tasks,
                "count", tasks.size()
        ));
    }

    /**
     * Get pending tasks.
     */
    @GetMapping("/status/pending")
    public ResponseEntity<Map<String, Object>> getPendingTasks() {
        List<Task> tasks = taskManagementService.getTasksByStatus(Task.STATUS_PENDING);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "tasks", tasks,
                "count", tasks.size()
        ));
    }

    /**
     * Get running tasks.
     */
    @GetMapping("/status/running")
    public ResponseEntity<Map<String, Object>> getRunningTasks() {
        List<Task> tasks = taskManagementService.getTasksByStatus(Task.STATUS_RUNNING);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "tasks", tasks,
                "count", tasks.size()
        ));
    }

    /**
     * Get completed tasks.
     */
    @GetMapping("/status/completed")
    public ResponseEntity<Map<String, Object>> getCompletedTasks() {
        List<Task> tasks = taskManagementService.getTasksByStatus(Task.STATUS_COMPLETED);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "tasks", tasks,
                "count", tasks.size()
        ));
    }

    /**
     * Execute a task.
     */
    @PostMapping("/{taskId}/execute")
    public ResponseEntity<Map<String, Object>> executeTask(
            @PathVariable String taskId) {
        
        boolean executed = taskManagementService.executeTask(taskId);
        
        if (!executed) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Failed to execute task - check task ID and resources"));
        }

        Task task = taskManagementService.getTask(taskId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Task execution started",
                "task", task
        ));
    }

    /**
     * Complete a task.
     */
    @PostMapping("/{taskId}/complete")
    public ResponseEntity<Map<String, Object>> completeTask(
            @PathVariable String taskId,
            @RequestBody Map<String, String> request) {
        
        String result = request.getOrDefault("result", "");
        boolean completed = taskManagementService.completeTask(taskId, result);
        
        if (!completed) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Task not found"));
        }

        Task task = taskManagementService.getTask(taskId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Task completed",
                "task", task
        ));
    }

    /**
     * Fail a task with error message.
     */
    @PostMapping("/{taskId}/fail")
    public ResponseEntity<Map<String, Object>> failTask(
            @PathVariable String taskId,
            @RequestBody Map<String, String> request) {
        
        String errorMessage = request.getOrDefault("errorMessage", "Unknown error");
        boolean result = taskManagementService.failTask(taskId, errorMessage);
        
        Task task = taskManagementService.getTask(taskId);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", result ? "Task failed and will be retried" : "Task failed permanently",
                "willRetry", result,
                "task", task
        ));
    }

    /**
     * Get task execution history.
     */
    @GetMapping("/{taskId}/history")
    public ResponseEntity<Map<String, Object>> getTaskExecutionHistory(
            @PathVariable String taskId) {
        
        List<ExecutionLog> logs = taskManagementService.getTaskExecutionHistory(taskId);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "taskId", taskId,
                "executionLogs", logs,
                "count", logs.size()
        ));
    }

    /**
     * Get next task from scheduler.
     */
    @GetMapping("/scheduler/next")
    public ResponseEntity<Map<String, Object>> getNextTask() {
        Task task = taskScheduler.getNextTask();
        
        if (task == null) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "task", null,
                    "message", "No tasks in queue"
            ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "task", task
        ));
    }

    /**
     * Peek at next task without removing.
     */
    @GetMapping("/scheduler/peek")
    public ResponseEntity<Map<String, Object>> peekNextTask() {
        Task task = taskScheduler.peekNextTask();
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "task", task
        ));
    }

    /**
     * Get scheduler statistics.
     */
    @GetMapping("/scheduler/stats")
    public ResponseEntity<Map<String, Object>> getSchedulerStats() {
        TaskSchedulerService.SchedulerStats stats = taskScheduler.getStats();
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "stats", stats
        ));
    }

    /**
     * Get task management statistics.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getTaskStats() {
        TaskManagementService.TaskManagementStats stats = taskManagementService.getStats();
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "stats", stats
        ));
    }

    /**
     * Create user endpoint.
     */
    @PostMapping("/users/create")
    public ResponseEntity<Map<String, Object>> createUser(
            @RequestBody UserCreationRequest request) {
        
        if (request.getUsername() == null || request.getEmail() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Missing required fields"));
        }

        User user = taskManagementService.createUser(
                request.getUsername(),
                request.getEmail(),
                request.getRole()
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "user", user
        ));
    }

    /**
     * Request DTOs
     */
    @SuppressWarnings("unused")
    public static class TaskCreationRequest {
        private String userId;
        private String taskName;
        private String description;
        private int priority = 3;
        private int requiredMemory = 100;

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }

        public String getTaskName() { return taskName; }
        public void setTaskName(String taskName) { this.taskName = taskName; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public int getPriority() { return priority; }
        public void setPriority(int priority) { this.priority = priority; }

        public int getRequiredMemory() { return requiredMemory; }
        public void setRequiredMemory(int requiredMemory) { this.requiredMemory = requiredMemory; }
    }

    @SuppressWarnings("unused")
    public static class UserCreationRequest {
        private String username;
        private String email;
        private String role = "USER";

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}

package com.crud.ops.service;

import com.crud.ops.model.Task;
import com.crud.ops.model.User;
import com.crud.ops.model.ExecutionLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Task Management Service - manages CRUD operations for tasks.
 * 
 * Responsibilities:
 * - Create, Read, Update, Delete tasks
 * - Manage task lifecycle (scheduling, execution, completion)
 * - Track execution history
 * - Handle task retry logic
 */
@Service
public class TaskManagementService {
    
    private final Map<String, Task> taskMap; // taskId -> Task
    private final Map<String, User> userMap; // userId -> User
    private final Map<String, ExecutionLog> executionLogMap; // executionLogId -> ExecutionLog
    private final Map<String, List<String>> userTaskMap; // userId -> List of taskIds
    private final Map<String, List<String>> taskExecutionLogMap; // taskId -> List of executionLogIds
    
    private final TaskSchedulerService taskScheduler;
    private final ResourceAllocatorService resourceAllocator;

    @Autowired
    public TaskManagementService(TaskSchedulerService taskScheduler,
                               ResourceAllocatorService resourceAllocator) {
        this.taskScheduler = taskScheduler;
        this.resourceAllocator = resourceAllocator;
        this.taskMap = new ConcurrentHashMap<>();
        this.userMap = new ConcurrentHashMap<>();
        this.executionLogMap = new ConcurrentHashMap<>();
        this.userTaskMap = new ConcurrentHashMap<>();
        this.taskExecutionLogMap = new ConcurrentHashMap<>();
    }

    /**
     * Create a new task.
     */
    public Task createTask(String userId, String taskName, String description, 
                          int priority, int requiredMemory) {
        User user = userMap.get(userId);
        if (user == null || !user.isActive()) {
            return null;
        }

        Task task = new Task(userId, taskName, description, priority, requiredMemory);
        taskMap.put(task.getTaskId(), task);
        userTaskMap.computeIfAbsent(userId, k -> new ArrayList<>()).add(task.getTaskId());
        
        return task;
    }

    /**
     * Create and schedule task in one operation.
     */
    public Task createAndScheduleTask(String userId, String taskName, String description,
                                     int priority, int requiredMemory) {
        Task task = createTask(userId, taskName, description, priority, requiredMemory);
        
        if (task != null) {
            taskScheduler.addTask(task);
        }
        
        return task;
    }

    /**
     * Get task by ID.
     */
    public Task getTask(String taskId) {
        return taskMap.get(taskId);
    }

    /**
     * Update task.
     */
    public Task updateTask(String taskId, Task updatedTask) {
        Task existing = taskMap.get(taskId);
        
        if (existing == null) {
            return null;
        }

        // Update allowed fields
        if (updatedTask.getTaskName() != null) {
            existing.setTaskName(updatedTask.getTaskName());
        }
        if (updatedTask.getDescription() != null) {
            existing.setDescription(updatedTask.getDescription());
        }
        if (updatedTask.getPriority() > 0) {
            existing.setPriority(updatedTask.getPriority());
        }
        existing.setUpdatedAt(System.currentTimeMillis());

        return existing;
    }

    /**
     * Delete task.
     */
    public boolean deleteTask(String taskId) {
        Task task = taskMap.remove(taskId);
        
        if (task == null) {
            return false;
        }

        // Remove from user's task list
        List<String> userTasks = userTaskMap.get(task.getUserId());
        if (userTasks != null) {
            userTasks.remove(taskId);
        }

        return true;
    }

    /**
     * Get all tasks for a user.
     */
    public List<Task> getUserTasks(String userId) {
        List<String> taskIds = userTaskMap.get(userId);
        if (taskIds == null) {
            return Collections.emptyList();
        }

        List<Task> tasks = new ArrayList<>();
        for (String taskId : taskIds) {
            Task task = taskMap.get(taskId);
            if (task != null) {
                tasks.add(task);
            }
        }
        return tasks;
    }

    /**
     * Get all tasks with specific status.
     */
    public List<Task> getTasksByStatus(int statusBit) {
        List<Task> tasks = new ArrayList<>();
        for (Task task : taskMap.values()) {
            if (task.hasStatusBit(statusBit)) {
                tasks.add(task);
            }
        }
        return tasks;
    }

    /**
     * Execute task: allocate resources and mark as running.
     */
    public boolean executeTask(String taskId) {
        Task task = taskMap.get(taskId);
        
        if (task == null) {
            return false;
        }

        // Allocate resources
        var resource = resourceAllocator.allocateResourceForTask(taskId, task.getRequiredMemory());
        
        if (resource == null) {
            return false; // Resource allocation failed
        }

        // Mark task as running
        task.markRunning();
        
        // Create execution log
        ExecutionLog log = new ExecutionLog(taskId, task.getUserId(), task.getRetryCount() + 1);
        log.markRunning();
        executionLogMap.put(log.getExecutionLogId(), log);
        taskExecutionLogMap.computeIfAbsent(taskId, k -> new ArrayList<>()).add(log.getExecutionLogId());
        task.setExecutionLogId(log.getExecutionLogId());

        return true;
    }

    /**
     * Complete task: record result and release resources.
     */
    public boolean completeTask(String taskId, String result) {
        Task task = taskMap.get(taskId);
        
        if (task == null) {
            return false;
        }

        task.markCompleted();
        taskScheduler.markTaskCompleted(task);
        
        // Update execution log
        ExecutionLog log = executionLogMap.get(task.getExecutionLogId());
        if (log != null) {
            log.markComplete(result);
        }

        // Release resources
        resourceAllocator.releaseResourcesForTask(taskId);

        return true;
    }

    /**
     * Fail task: handle failure and potentially retry.
     */
    public boolean failTask(String taskId, String errorMessage) {
        Task task = taskMap.get(taskId);
        
        if (task == null) {
            return false;
        }

        task.markFailed();
        
        // Update execution log
        ExecutionLog log = executionLogMap.get(task.getExecutionLogId());
        if (log != null) {
            log.markFailed(errorMessage);
        }

        // Release resources
        resourceAllocator.releaseResourcesForTask(taskId);

        // Check if retryable
        if (task.isRetryable()) {
            task.markRetrying();
            task.clearStatusBit(Task.STATUS_FAILED); // Clear FAILED bit
            task.setStatusBit(Task.STATUS_PENDING); // Set PENDING bit for re-queuing
            taskScheduler.reQueueTask(task);
            return true; // Will be retried
        }

        return false; // Task failed permanently
    }

    /**
     * Create user.
     */
    public User createUser(String username, String email, String role) {
        User user = new User(username, email, role);
        userMap.put(user.getUserId(), user);
        return user;
    }

    /**
     * Get user.
     */
    public User getUser(String userId) {
        return userMap.get(userId);
    }

    /**
     * Deactivate user.
     */
    public boolean deactivateUser(String userId) {
        User user = userMap.get(userId);
        if (user == null) {
            return false;
        }
        user.setActive(false);
        return true;
    }

    /**
     * Get task management statistics.
     */
    public TaskManagementStats getStats() {
        List<Task> allTasks = new ArrayList<>(taskMap.values());
        
        int pendingTasks = (int) allTasks.stream()
                .filter(t -> t.hasStatusBit(Task.STATUS_PENDING))
                .count();
        
        int runningTasks = (int) allTasks.stream()
                .filter(t -> t.hasStatusBit(Task.STATUS_RUNNING))
                .count();
        
        int completedTasks = (int) allTasks.stream()
                .filter(t -> t.hasStatusBit(Task.STATUS_COMPLETED))
                .count();
        
        int failedTasks = (int) allTasks.stream()
                .filter(t -> t.hasStatusBit(Task.STATUS_FAILED))
                .count();

        return new TaskManagementStats(
                taskMap.size(),
                userMap.size(),
                executionLogMap.size(),
                pendingTasks,
                runningTasks,
                completedTasks,
                failedTasks
        );
    }

    /**
     * Get execution history for a task.
     */
    public List<ExecutionLog> getTaskExecutionHistory(String taskId) {
        List<String> logIds = taskExecutionLogMap.get(taskId);
        if (logIds == null) {
            return Collections.emptyList();
        }

        List<ExecutionLog> logs = new ArrayList<>();
        for (String logId : logIds) {
            ExecutionLog log = executionLogMap.get(logId);
            if (log != null) {
                logs.add(log);
            }
        }
        return logs;
    }

    /**
     * Task management statistics.
     */
    public static class TaskManagementStats {
        public final int totalTasks;
        public final int totalUsers;
        public final int totalExecutionLogs;
        public final int pendingTasks;
        public final int runningTasks;
        public final int completedTasks;
        public final int failedTasks;

        public TaskManagementStats(int totalTasks, int totalUsers, int totalExecutionLogs,
                                  int pendingTasks, int runningTasks, int completedTasks,
                                  int failedTasks) {
            this.totalTasks = totalTasks;
            this.totalUsers = totalUsers;
            this.totalExecutionLogs = totalExecutionLogs;
            this.pendingTasks = pendingTasks;
            this.runningTasks = runningTasks;
            this.completedTasks = completedTasks;
            this.failedTasks = failedTasks;
        }

        @Override
        public String toString() {
            return "TaskManagementStats{" +
                    "totalTasks=" + totalTasks +
                    ", totalUsers=" + totalUsers +
                    ", pendingTasks=" + pendingTasks +
                    ", runningTasks=" + runningTasks +
                    ", completedTasks=" + completedTasks +
                    ", failedTasks=" + failedTasks +
                    '}';
        }
    }
}

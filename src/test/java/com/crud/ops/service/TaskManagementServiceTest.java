package com.crud.ops.service;

import com.crud.ops.model.Task;
import com.crud.ops.model.User;
import com.crud.ops.model.ExecutionLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TaskManagementService.
 * 
 * Test scenarios:
 * - CRUD operations on tasks
 * - Task lifecycle (creation, execution, completion)
 * - Retry logic
 * - User management
 */
public class TaskManagementServiceTest {
    
    private TaskManagementService taskManagementService;
    private TaskSchedulerService taskScheduler;
    private MemoryPoolManager memoryPoolManager;
    private ResourceAllocatorService resourceAllocator;

    @BeforeEach
    public void setUp() {
        memoryPoolManager = new MemoryPoolManager(10000);
        resourceAllocator = new ResourceAllocatorService(memoryPoolManager);
        taskScheduler = new TaskSchedulerService(TaskSchedulerService.SchedulingStrategy.PRIORITY_QUEUE);
        taskManagementService = new TaskManagementService(taskScheduler, resourceAllocator);
    }

    @Test
    public void testCreateUser() {
        User user = taskManagementService.createUser("john", "john@example.com", "USER");

        assertNotNull(user);
        assertEquals("john", user.getUsername());
        assertEquals("john@example.com", user.getEmail());
        assertTrue(user.isActive());
    }

    @Test
    public void testGetUser() {
        User created = taskManagementService.createUser("jane", "jane@example.com", "ADMIN");
        User retrieved = taskManagementService.getUser(created.getUserId());

        assertNotNull(retrieved);
        assertEquals(created.getUserId(), retrieved.getUserId());
        assertEquals("jane", retrieved.getUsername());
    }

    @Test
    public void testDeactivateUser() {
        User user = taskManagementService.createUser("bob", "bob@example.com", "USER");
        
        boolean deactivated = taskManagementService.deactivateUser(user.getUserId());

        assertTrue(deactivated);
        assertFalse(taskManagementService.getUser(user.getUserId()).isActive());
    }

    @Test
    public void testCreateTask() {
        User user = taskManagementService.createUser("alice", "alice@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Process Data", 
                                                     "Data processing task", 4, 500);

        assertNotNull(task);
        assertEquals("Process Data", task.getTaskName());
        assertEquals(4, task.getPriority());
        assertEquals(500, task.getRequiredMemory());
    }

    @Test
    public void testCreateTaskWithInactiveUser() {
        User user = taskManagementService.createUser("charlie", "charlie@example.com", "USER");
        taskManagementService.deactivateUser(user.getUserId());
        
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Description", 3, 100);

        assertNull(task);
    }

    @Test
    public void testGetTask() {
        User user = taskManagementService.createUser("dave", "dave@example.com", "USER");
        Task created = taskManagementService.createTask(user.getUserId(), "Task 1", "Desc", 3, 100);
        
        Task retrieved = taskManagementService.getTask(created.getTaskId());

        assertNotNull(retrieved);
        assertEquals(created.getTaskId(), retrieved.getTaskId());
    }

    @Test
    public void testUpdateTask() {
        User user = taskManagementService.createUser("eve", "eve@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Original", "Desc", 2, 100);
        
        Task updated = new Task();
        updated.setTaskName("Updated");
        updated.setPriority(5);
        
        Task result = taskManagementService.updateTask(task.getTaskId(), updated);

        assertNotNull(result);
        assertEquals("Updated", result.getTaskName());
        assertEquals(5, result.getPriority());
    }

    @Test
    public void testDeleteTask() {
        User user = taskManagementService.createUser("frank", "frank@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 100);
        
        boolean deleted = taskManagementService.deleteTask(task.getTaskId());

        assertTrue(deleted);
        assertNull(taskManagementService.getTask(task.getTaskId()));
    }

    @Test
    public void testGetUserTasks() {
        User user = taskManagementService.createUser("grace", "grace@example.com", "USER");
        
        for (int i = 0; i < 5; i++) {
            taskManagementService.createTask(user.getUserId(), "Task " + i, "Desc", 3, 100);
        }

        List<Task> tasks = taskManagementService.getUserTasks(user.getUserId());

        assertEquals(5, tasks.size());
    }

    @Test
    public void testGetTasksByStatus() {
        User user = taskManagementService.createUser("henry", "henry@example.com", "USER");
        
        Task task1 = taskManagementService.createTask(user.getUserId(), "Task 1", "Desc", 3, 100);
        Task task2 = taskManagementService.createTask(user.getUserId(), "Task 2", "Desc", 3, 100);

        // Execute and complete task1 (properly clears PENDING bit)
        taskManagementService.executeTask(task1.getTaskId());
        taskManagementService.completeTask(task1.getTaskId(), "Result");

        List<Task> completedTasks = taskManagementService.getTasksByStatus(Task.STATUS_COMPLETED);
        List<Task> pendingTasks = taskManagementService.getTasksByStatus(Task.STATUS_PENDING);

        assertEquals(1, completedTasks.size());
        assertEquals(1, pendingTasks.size());
    }

    @Test
    public void testCreateAndScheduleTask() {
        User user = taskManagementService.createUser("iris", "iris@example.com", "USER");
        
        Task task = taskManagementService.createAndScheduleTask(user.getUserId(), "Task", 
                                                                "Desc", 4, 200);

        assertNotNull(task);
        assertEquals(1, taskScheduler.getStats().pendingTasks);
    }

    @Test
    public void testExecuteTask() {
        User user = taskManagementService.createUser("jack", "jack@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 300);
        
        boolean executed = taskManagementService.executeTask(task.getTaskId());

        assertTrue(executed);
        assertTrue(task.hasStatusBit(Task.STATUS_RUNNING));
        assertNotNull(task.getExecutionLogId());
    }

    @Test
    public void testExecuteTaskInsufficientMemory() {
        User user = taskManagementService.createUser("kate", "kate@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 20000);
        
        boolean executed = taskManagementService.executeTask(task.getTaskId());

        assertFalse(executed);
    }

    @Test
    public void testCompleteTask() {
        User user = taskManagementService.createUser("liam", "liam@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 300);
        
        taskManagementService.executeTask(task.getTaskId());
        boolean completed = taskManagementService.completeTask(task.getTaskId(), "Success");

        assertTrue(completed);
        assertTrue(task.hasStatusBit(Task.STATUS_COMPLETED));
    }

    @Test
    public void testFailTaskWithRetry() {
        User user = taskManagementService.createUser("mia", "mia@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 300);
        
        // Set max retries BEFORE executing (so it's configured)
        task.setMaxRetries(2);
        task.setRetryCount(0); // Ensure starts at 0
        
        // Execute task to get it running
        taskManagementService.executeTask(task.getTaskId());
        
        // Verify it's running before failing
        assertTrue(task.hasStatusBit(Task.STATUS_RUNNING), "Task should be running");
        assertTrue(task.isRetryable(), "Task should be retryable (0 < 2)");
        
        // Fail the task
        boolean result = taskManagementService.failTask(task.getTaskId(), "Network timeout");

        // Should be retryable (retryCount 0 < maxRetries 2)
        assertTrue(result, "Task should be retryable after first failure");
        assertEquals(1, task.getRetryCount());
        assertTrue(task.hasStatusBit(Task.STATUS_RETRYING));
    }

    @Test
    public void testFailTaskWithoutRetry() {
        User user = taskManagementService.createUser("noah", "noah@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 300);
        task.setMaxRetries(0);
        
        taskManagementService.executeTask(task.getTaskId());
        boolean result = taskManagementService.failTask(task.getTaskId(), "Fatal error");

        assertFalse(result);
        assertTrue(task.hasStatusBit(Task.STATUS_FAILED));
    }

    @Test
    public void testTaskExecutionHistory() {
        User user = taskManagementService.createUser("olivia", "olivia@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 300);
        
        // Execute and complete
        taskManagementService.executeTask(task.getTaskId());
        taskManagementService.completeTask(task.getTaskId(), "Result");

        List<ExecutionLog> logs = taskManagementService.getTaskExecutionHistory(task.getTaskId());

        assertEquals(1, logs.size());
        assertEquals("COMPLETED", logs.get(0).getStatus());
    }

    @Test
    public void testTaskManagementStats() {
        User user1 = taskManagementService.createUser("peter", "peter@example.com", "USER");
        User user2 = taskManagementService.createUser("quinn", "quinn@example.com", "USER");
        
        Task task1 = taskManagementService.createTask(user1.getUserId(), "Task 1", "Desc", 3, 100);
        Task task2 = taskManagementService.createTask(user2.getUserId(), "Task 2", "Desc", 3, 100);

        task1.setStatus(Task.STATUS_COMPLETED);
        task2.setStatus(Task.STATUS_RUNNING);

        TaskManagementService.TaskManagementStats stats = taskManagementService.getStats();

        assertEquals(2, stats.totalTasks);
        assertEquals(2, stats.totalUsers);
        assertEquals(1, stats.completedTasks);
        assertEquals(1, stats.runningTasks);
    }

    @Test
    public void testTaskRetryFlow() {
        User user = taskManagementService.createUser("rachel", "rachel@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 300);
        task.setMaxRetries(2);

        // First attempt - fails
        taskManagementService.executeTask(task.getTaskId());
        boolean retry1 = taskManagementService.failTask(task.getTaskId(), "Error 1");
        assertTrue(retry1);
        assertEquals(1, task.getRetryCount());

        // Second attempt - fails
        taskManagementService.executeTask(task.getTaskId());
        boolean retry2 = taskManagementService.failTask(task.getTaskId(), "Error 2");
        assertTrue(retry2);
        assertEquals(2, task.getRetryCount());

        // Third attempt - succeeds
        taskManagementService.executeTask(task.getTaskId());
        boolean completed = taskManagementService.completeTask(task.getTaskId(), "Success");
        assertTrue(completed);
    }

    @Test
    public void testMultipleUsersWithTasks() {
        // Create multiple users with multiple tasks each
        for (int i = 0; i < 3; i++) {
            User user = taskManagementService.createUser("user-" + i, "user" + i + "@example.com", "USER");
            for (int j = 0; j < 4; j++) {
                taskManagementService.createTask(user.getUserId(), "Task-" + j, "Desc", 3, 100);
            }
        }

        TaskManagementService.TaskManagementStats stats = taskManagementService.getStats();

        assertEquals(3, stats.totalUsers);
        assertEquals(12, stats.totalTasks);
        assertEquals(12, stats.pendingTasks);
    }

    @Test
    public void testTaskStatusBits() {
        User user = taskManagementService.createUser("sam", "sam@example.com", "USER");
        Task task = taskManagementService.createTask(user.getUserId(), "Task", "Desc", 3, 100);

        // Check initial state
        assertTrue(task.hasStatusBit(Task.STATUS_PENDING));
        assertFalse(task.hasStatusBit(Task.STATUS_RUNNING));
        assertFalse(task.hasStatusBit(Task.STATUS_COMPLETED));

        // Transition to running
        task.markRunning();
        assertFalse(task.hasStatusBit(Task.STATUS_PENDING));
        assertTrue(task.hasStatusBit(Task.STATUS_RUNNING));

        // Transition to completed
        task.markCompleted();
        assertFalse(task.hasStatusBit(Task.STATUS_RUNNING));
        assertTrue(task.hasStatusBit(Task.STATUS_COMPLETED));
    }
}

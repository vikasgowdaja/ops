package com.crud.ops.service;

import com.crud.ops.model.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TaskSchedulerService.
 * 
 * Test scenarios:
 * - FIFO scheduling
 * - Priority Queue scheduling
 * - Task status management
 * - Scheduling statistics
 */
public class TaskSchedulerServiceTest {
    
    private TaskSchedulerService fifoScheduler;
    private TaskSchedulerService priorityScheduler;

    @BeforeEach
    public void setUp() {
        fifoScheduler = new TaskSchedulerService(TaskSchedulerService.SchedulingStrategy.FIFO);
        priorityScheduler = new TaskSchedulerService(TaskSchedulerService.SchedulingStrategy.PRIORITY_QUEUE);
    }

    @Test
    public void testFIFOScheduling() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 3, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);
        Task task3 = new Task("user-1", "Task 3", "Description 3", 1, 200);

        fifoScheduler.addTask(task1);
        fifoScheduler.addTask(task2);
        fifoScheduler.addTask(task3);

        // FIFO: tasks should be returned in order of addition
        Task retrieved1 = fifoScheduler.getNextTask();
        Task retrieved2 = fifoScheduler.getNextTask();
        Task retrieved3 = fifoScheduler.getNextTask();

        assertEquals(task1.getTaskId(), retrieved1.getTaskId());
        assertEquals(task2.getTaskId(), retrieved2.getTaskId());
        assertEquals(task3.getTaskId(), retrieved3.getTaskId());
    }

    @Test
    public void testPriorityQueueScheduling() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 2, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);
        Task task3 = new Task("user-1", "Task 3", "Description 3", 3, 200);

        priorityScheduler.addTask(task1);
        priorityScheduler.addTask(task2);
        priorityScheduler.addTask(task3);

        // Priority Queue: highest priority (5) should be first
        Task retrieved1 = priorityScheduler.getNextTask();
        assertEquals(5, retrieved1.getPriority());

        Task retrieved2 = priorityScheduler.getNextTask();
        assertEquals(3, retrieved2.getPriority());

        Task retrieved3 = priorityScheduler.getNextTask();
        assertEquals(2, retrieved3.getPriority());
    }

    @Test
    public void testPeekNextTask() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 3, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);

        fifoScheduler.addTask(task1);
        fifoScheduler.addTask(task2);

        // Peek should not remove
        Task peeked = fifoScheduler.peekNextTask();
        assertEquals(task1.getTaskId(), peeked.getTaskId());

        // Peek again should return same task
        Task peeked2 = fifoScheduler.peekNextTask();
        assertEquals(task1.getTaskId(), peeked2.getTaskId());

        // Get should remove
        Task retrieved = fifoScheduler.getNextTask();
        assertEquals(task1.getTaskId(), retrieved.getTaskId());

        // Next peek should be task2
        Task nextPeeked = fifoScheduler.peekNextTask();
        assertEquals(task2.getTaskId(), nextPeeked.getTaskId());
    }

    @Test
    public void testReQueueTask() {
        Task task = new Task("user-1", "Task 1", "Description 1", 3, 100);

        fifoScheduler.addTask(task);
        Task retrieved = fifoScheduler.getNextTask();

        // Task is retrieved (removed from queue)
        assertTrue(fifoScheduler.getPendingTasks().isEmpty());

        // Re-queue the task
        fifoScheduler.reQueueTask(retrieved);

        // Task should be back in queue
        assertFalse(fifoScheduler.getPendingTasks().isEmpty());
    }

    @Test
    public void testMarkTaskCompleted() {
        Task task = new Task("user-1", "Task 1", "Description 1", 3, 100);

        fifoScheduler.addTask(task);
        fifoScheduler.getNextTask();

        // Task should be running
        assertTrue(task.hasStatusBit(Task.STATUS_RUNNING));

        // Mark as completed
        fifoScheduler.markTaskCompleted(task);

        // Task should be completed
        assertTrue(task.hasStatusBit(Task.STATUS_COMPLETED));
    }

    @Test
    public void testSchedulerStats() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 3, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);

        fifoScheduler.addTask(task1);
        fifoScheduler.addTask(task2);

        TaskSchedulerService.SchedulerStats stats = fifoScheduler.getStats();

        assertEquals(2, stats.pendingTasks);
        assertEquals(2, stats.totalScheduled);
        assertEquals(0, stats.totalCompleted);
        assertEquals(2, stats.activeOrWaiting);
    }

    @Test
    public void testGetPendingTasks() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 3, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);

        fifoScheduler.addTask(task1);
        fifoScheduler.addTask(task2);

        List<Task> tasks = fifoScheduler.getPendingTasks();

        assertEquals(2, tasks.size());
    }

    @Test
    public void testChangeSchedulingStrategy() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 2, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);

        // Start with FIFO
        fifoScheduler.addTask(task1);
        fifoScheduler.addTask(task2);

        // Change to priority (would need to implement migration logic)
        // For now, just verify the change doesn't error
        assertDoesNotThrow(() -> {
            fifoScheduler.setSchedulingStrategy(TaskSchedulerService.SchedulingStrategy.PRIORITY_QUEUE);
        });
    }

    @Test
    public void testClearQueue() {
        Task task1 = new Task("user-1", "Task 1", "Description 1", 3, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 5, 150);

        fifoScheduler.addTask(task1);
        fifoScheduler.addTask(task2);

        assertEquals(2, fifoScheduler.getPendingTasks().size());

        fifoScheduler.clearQueue();

        assertEquals(0, fifoScheduler.getPendingTasks().size());
    }

    @Test
    public void testEmptyQueueReturn() {
        Task retrieved = fifoScheduler.getNextTask();

        assertNull(retrieved);
    }

    @Test
    public void testTaskStatusMarkings() {
        Task task = new Task("user-1", "Task 1", "Description 1", 3, 100);

        // Initially pending
        assertTrue(task.hasStatusBit(Task.STATUS_PENDING));

        // Mark running
        task.markRunning();
        assertTrue(task.hasStatusBit(Task.STATUS_RUNNING));
        assertFalse(task.hasStatusBit(Task.STATUS_PENDING));

        // Mark completed
        task.markCompleted();
        assertTrue(task.hasStatusBit(Task.STATUS_COMPLETED));
        assertFalse(task.hasStatusBit(Task.STATUS_RUNNING));
    }

    @Test
    public void testPriorityWithSamePriority() {
        // Create tasks with same priority
        Task task1 = new Task("user-1", "Task 1", "Description 1", 3, 100);
        Task task2 = new Task("user-1", "Task 2", "Description 2", 3, 150);
        Task task3 = new Task("user-1", "Task 3", "Description 3", 3, 200);

        // Add in order
        priorityScheduler.addTask(task1);
        priorityScheduler.addTask(task2);
        priorityScheduler.addTask(task3);

        // With same priority, should return in creation order (FIFO within priority)
        Task retrieved1 = priorityScheduler.getNextTask();
        Task retrieved2 = priorityScheduler.getNextTask();
        Task retrieved3 = priorityScheduler.getNextTask();

        // All should have same priority
        assertEquals(3, retrieved1.getPriority());
        assertEquals(3, retrieved2.getPriority());
        assertEquals(3, retrieved3.getPriority());
        
        // Verify all tasks were retrieved
        assertNotNull(retrieved1);
        assertNotNull(retrieved2);
        assertNotNull(retrieved3);
    }

    @Test
    public void testComplexSchedulingScenario() {
        // Mix of priorities
        Task[] tasks = new Task[10];
        for (int i = 0; i < 10; i++) {
            tasks[i] = new Task("user-1", "Task " + i, "Description " + i, 
                              (i % 5) + 1, 100 + i * 10);
            priorityScheduler.addTask(tasks[i]);
        }

        assertEquals(10, priorityScheduler.getStats().pendingTasks);

        // Get all tasks and verify they come out in priority order
        Task prevTask = priorityScheduler.getNextTask();
        for (int i = 1; i < 10; i++) {
            Task currentTask = priorityScheduler.getNextTask();
            assertTrue(currentTask.getPriority() <= prevTask.getPriority(),
                      "Tasks should be returned in descending priority order");
            prevTask = currentTask;
        }
    }
}

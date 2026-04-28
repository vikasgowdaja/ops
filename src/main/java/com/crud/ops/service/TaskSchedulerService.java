package com.crud.ops.service;

import com.crud.ops.model.Task;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Task Scheduler Service - manages task scheduling algorithms.
 * 
 * Scheduling Strategies:
 * 1. FIFO (First In First Out) - Simple queue
 * 2. PRIORITY_QUEUE - Priority-based scheduling
 * 3. ROUND_ROBIN - Time slice-based scheduling (future)
 */
@Service
public class TaskSchedulerService {
    
    public enum SchedulingStrategy {
        FIFO,
        PRIORITY_QUEUE,
        ROUND_ROBIN
    }

    private Queue<Task> fifoQueue;
    private PriorityQueue<Task> priorityQueue;
    private SchedulingStrategy strategy;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private long totalTasksScheduled = 0;
    private long totalTasksCompleted = 0;

    public TaskSchedulerService() {
        this(SchedulingStrategy.PRIORITY_QUEUE);
    }

    public TaskSchedulerService(SchedulingStrategy strategy) {
        this.strategy = strategy;
        this.fifoQueue = new ConcurrentLinkedQueue<>();
        
        // Priority Queue: higher priority (5) tasks first, then by creation time
        this.priorityQueue = new PriorityQueue<>((t1, t2) -> {
            // Compare by priority (descending)
            int priorityCompare = Integer.compare(t2.getPriority(), t1.getPriority());
            if (priorityCompare != 0) {
                return priorityCompare;
            }
            // If same priority, use creation time (FIFO)
            return Long.compare(t1.getCreatedAt(), t2.getCreatedAt());
        });
    }

    /**
     * Add task to scheduler.
     */
    public void addTask(Task task) {
        lock.writeLock().lock();
        try {
            if (strategy == SchedulingStrategy.FIFO) {
                fifoQueue.offer(task);
            } else if (strategy == SchedulingStrategy.PRIORITY_QUEUE) {
                priorityQueue.offer(task);
            }
            totalTasksScheduled++;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get next task to execute based on scheduling strategy.
     */
    public Task getNextTask() {
        lock.writeLock().lock();
        try {
            if (strategy == SchedulingStrategy.FIFO) {
                Task task = fifoQueue.poll();
                if (task != null) {
                    task.markRunning();
                }
                return task;
            } else if (strategy == SchedulingStrategy.PRIORITY_QUEUE) {
                Task task = priorityQueue.poll();
                if (task != null) {
                    task.markRunning();
                }
                return task;
            }
            return null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Peek at the next task without removing it.
     */
    public Task peekNextTask() {
        lock.readLock().lock();
        try {
            if (strategy == SchedulingStrategy.FIFO) {
                return fifoQueue.peek();
            } else if (strategy == SchedulingStrategy.PRIORITY_QUEUE) {
                return priorityQueue.peek();
            }
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Re-queue task (for retry scenarios).
     */
    public void reQueueTask(Task task) {
        lock.writeLock().lock();
        try {
            if (strategy == SchedulingStrategy.FIFO) {
                fifoQueue.offer(task);
            } else if (strategy == SchedulingStrategy.PRIORITY_QUEUE) {
                priorityQueue.offer(task);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Mark task as completed.
     */
    public void markTaskCompleted(Task task) {
        lock.writeLock().lock();
        try {
            task.markCompleted();
            totalTasksCompleted++;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get queue statistics.
     */
    public SchedulerStats getStats() {
        lock.readLock().lock();
        try {
            int queueSize;
            if (strategy == SchedulingStrategy.FIFO) {
                queueSize = fifoQueue.size();
            } else {
                queueSize = priorityQueue.size();
            }

            return new SchedulerStats(
                    strategy.name(),
                    queueSize,
                    totalTasksScheduled,
                    totalTasksCompleted,
                    totalTasksScheduled - totalTasksCompleted
            );
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get all pending tasks (snapshot).
     */
    public List<Task> getPendingTasks() {
        lock.readLock().lock();
        try {
            if (strategy == SchedulingStrategy.FIFO) {
                return new ArrayList<>(fifoQueue);
            } else {
                return new ArrayList<>(priorityQueue);
            }
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Change scheduling strategy.
     */
    public void setSchedulingStrategy(SchedulingStrategy newStrategy) {
        lock.writeLock().lock();
        try {
            if (newStrategy == strategy) {
                return;
            }

            // Migrate tasks from old queue to new queue
            List<Task> tasks = getPendingTasks();
            
            this.strategy = newStrategy;
            fifoQueue.clear();
            priorityQueue.clear();

            for (Task task : tasks) {
                if (newStrategy == SchedulingStrategy.FIFO) {
                    fifoQueue.offer(task);
                } else if (newStrategy == SchedulingStrategy.PRIORITY_QUEUE) {
                    priorityQueue.offer(task);
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Clear all pending tasks.
     */
    public void clearQueue() {
        lock.writeLock().lock();
        try {
            fifoQueue.clear();
            priorityQueue.clear();
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Scheduler statistics.
     */
    public static class SchedulerStats {
        public final String strategy;
        public final int pendingTasks;
        public final long totalScheduled;
        public final long totalCompleted;
        public final long activeOrWaiting;

        public SchedulerStats(String strategy, int pendingTasks, long totalScheduled,
                            long totalCompleted, long activeOrWaiting) {
            this.strategy = strategy;
            this.pendingTasks = pendingTasks;
            this.totalScheduled = totalScheduled;
            this.totalCompleted = totalCompleted;
            this.activeOrWaiting = activeOrWaiting;
        }

        @Override
        public String toString() {
            return "SchedulerStats{" +
                    "strategy='" + strategy + '\'' +
                    ", pendingTasks=" + pendingTasks +
                    ", totalScheduled=" + totalScheduled +
                    ", totalCompleted=" + totalCompleted +
                    ", activeOrWaiting=" + activeOrWaiting +
                    '}';
        }
    }
}

package com.crud.ops.model;

import java.util.UUID;

/**
 * Represents a task in the system.
 * 
 * Task Status Bits:
 * Bit 0 (1):   PENDING
 * Bit 1 (2):   RUNNING
 * Bit 2 (4):   COMPLETED
 * Bit 3 (8):   FAILED
 * Bit 4 (16):  RETRYING
 * Bit 5 (32):  BLOCKED
 */
public class Task {
    private String taskId;
    private String userId;
    private String taskName;
    private String description;
    private int priority; // 1-5, where 5 is highest
    private int status; // Bit flags for status
    private int requiredMemory;
    private long createdAt;
    private long updatedAt;
    private long startedAt;
    private long completedAt;
    private int retryCount;
    private int maxRetries;
    private String executionLogId;

    // Status bit constants
    public static final int STATUS_PENDING = 1;    // 001
    public static final int STATUS_RUNNING = 2;    // 010
    public static final int STATUS_COMPLETED = 4;  // 100
    public static final int STATUS_FAILED = 8;     // 1000
    public static final int STATUS_RETRYING = 16;  // 10000
    public static final int STATUS_BLOCKED = 32;   // 100000

    public Task() {
        this.taskId = UUID.randomUUID().toString();
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.status = STATUS_PENDING;
        this.priority = 3; // Default medium priority
        this.retryCount = 0;
        this.maxRetries = 3;
    }

    public Task(String userId, String taskName, String description, int priority, int requiredMemory) {
        this();
        this.userId = userId;
        this.taskName = taskName;
        this.description = description;
        this.priority = priority;
        this.requiredMemory = requiredMemory;
    }

    // Status bit manipulation methods
    public void setStatusBit(int statusBit) {
        this.status = this.status | statusBit;
        this.updatedAt = System.currentTimeMillis();
    }

    public void clearStatusBit(int statusBit) {
        this.status = this.status & ~statusBit;
        this.updatedAt = System.currentTimeMillis();
    }

    public boolean hasStatusBit(int statusBit) {
        return (this.status & statusBit) == statusBit;
    }

    public void markRunning() {
        clearStatusBit(STATUS_PENDING);
        setStatusBit(STATUS_RUNNING);
        this.startedAt = System.currentTimeMillis();
    }

    public void markCompleted() {
        clearStatusBit(STATUS_RUNNING);
        setStatusBit(STATUS_COMPLETED);
        this.completedAt = System.currentTimeMillis();
    }

    public void markFailed() {
        clearStatusBit(STATUS_RUNNING);
        setStatusBit(STATUS_FAILED);
        this.completedAt = System.currentTimeMillis();
    }

    public void markRetrying() {
        clearStatusBit(STATUS_FAILED);
        setStatusBit(STATUS_RETRYING);
        this.retryCount++;
    }

    public boolean isRetryable() {
        return retryCount < maxRetries;
    }

    public String getStatusString() {
        StringBuilder sb = new StringBuilder();
        if (hasStatusBit(STATUS_PENDING)) sb.append("PENDING ");
        if (hasStatusBit(STATUS_RUNNING)) sb.append("RUNNING ");
        if (hasStatusBit(STATUS_COMPLETED)) sb.append("COMPLETED ");
        if (hasStatusBit(STATUS_FAILED)) sb.append("FAILED ");
        if (hasStatusBit(STATUS_RETRYING)) sb.append("RETRYING ");
        if (hasStatusBit(STATUS_BLOCKED)) sb.append("BLOCKED ");
        return sb.toString().trim();
    }

    // Getters and Setters
    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getRequiredMemory() {
        return requiredMemory;
    }

    public void setRequiredMemory(int requiredMemory) {
        this.requiredMemory = requiredMemory;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getCompletedAt() {
        return completedAt;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public String getExecutionLogId() {
        return executionLogId;
    }

    public void setExecutionLogId(String executionLogId) {
        this.executionLogId = executionLogId;
    }

    @Override
    public String toString() {
        return "Task{" +
                "taskId='" + taskId + '\'' +
                ", taskName='" + taskName + '\'' +
                ", priority=" + priority +
                ", status=" + getStatusString() +
                ", requiredMemory=" + requiredMemory +
                '}';
    }
}

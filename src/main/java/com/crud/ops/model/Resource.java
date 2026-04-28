package com.crud.ops.model;

import java.util.UUID;

/**
 * Represents a resource block allocated for a task.
 * Contains metadata about the memory allocation.
 */
public class Resource {
    private String resourceId;
    private int memoryStartAddress;
    private int memorySize;
    private String taskId;
    private ResourceStatus status;
    private long createdAt;
    private long updatedAt;

    public enum ResourceStatus {
        ALLOCATED,
        IN_USE,
        RELEASED,
        FAILED
    }

    public Resource() {
        this.resourceId = UUID.randomUUID().toString();
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.status = ResourceStatus.ALLOCATED;
    }

    public Resource(int memoryStartAddress, int memorySize, String taskId) {
        this();
        this.memoryStartAddress = memoryStartAddress;
        this.memorySize = memorySize;
        this.taskId = taskId;
    }

    // Getters and Setters
    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public int getMemoryStartAddress() {
        return memoryStartAddress;
    }

    public void setMemoryStartAddress(int memoryStartAddress) {
        this.memoryStartAddress = memoryStartAddress;
    }

    public int getMemorySize() {
        return memorySize;
    }

    public void setMemorySize(int memorySize) {
        this.memorySize = memorySize;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
        this.updatedAt = System.currentTimeMillis();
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

    @Override
    public String toString() {
        return "Resource{" +
                "resourceId='" + resourceId + '\'' +
                ", memoryStartAddress=" + memoryStartAddress +
                ", memorySize=" + memorySize +
                ", taskId='" + taskId + '\'' +
                ", status=" + status +
                '}';
    }
}

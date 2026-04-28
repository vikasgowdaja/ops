package com.crud.ops.model;

import java.util.UUID;

/**
 * Represents an execution log for a task.
 * Tracks task execution history, timing, and results.
 */
public class ExecutionLog {
    private String executionLogId;
    private String taskId;
    private String userId;
    private long startTime;
    private long endTime;
    private String status; // RUNNING, COMPLETED, FAILED
    private String result; // Output/result of execution
    private String errorMessage; // If execution failed
    private int executionNumber; // Retry attempt number
    private int memoryUsed; // Actual memory used
    private long duration; // Execution duration in milliseconds
    private String hostname; // Which host executed it

    public ExecutionLog() {
        this.executionLogId = UUID.randomUUID().toString();
        this.startTime = System.currentTimeMillis();
    }

    public ExecutionLog(String taskId, String userId, int executionNumber) {
        this();
        this.taskId = taskId;
        this.userId = userId;
        this.executionNumber = executionNumber;
    }

    public void markComplete(String result) {
        this.endTime = System.currentTimeMillis();
        this.status = "COMPLETED";
        this.result = result;
        this.duration = endTime - startTime;
    }

    public void markFailed(String errorMessage) {
        this.endTime = System.currentTimeMillis();
        this.status = "FAILED";
        this.errorMessage = errorMessage;
        this.duration = endTime - startTime;
    }

    public void markRunning() {
        this.status = "RUNNING";
    }

    // Getters and Setters
    public String getExecutionLogId() {
        return executionLogId;
    }

    public void setExecutionLogId(String executionLogId) {
        this.executionLogId = executionLogId;
    }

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

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public void setEndTime(long endTime) {
        this.endTime = endTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public int getExecutionNumber() {
        return executionNumber;
    }

    public void setExecutionNumber(int executionNumber) {
        this.executionNumber = executionNumber;
    }

    public int getMemoryUsed() {
        return memoryUsed;
    }

    public void setMemoryUsed(int memoryUsed) {
        this.memoryUsed = memoryUsed;
    }

    public long getDuration() {
        return duration;
    }

    public void setDuration(long duration) {
        this.duration = duration;
    }

    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    @Override
    public String toString() {
        return "ExecutionLog{" +
                "executionLogId='" + executionLogId + '\'' +
                ", taskId='" + taskId + '\'' +
                ", status='" + status + '\'' +
                ", duration=" + duration + "ms" +
                '}';
    }
}

package com.crud.ops.service;

import com.crud.ops.model.Task;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * TaskStatusManager - Dedicated service for bit-level task status operations.
 *
 * Core concept (Module 3):
 * Each task status is tracked with bit flags on a single int field.
 * This minimises memory and allows O(1) multi-status checks via bitwise AND.
 *
 * Bit layout:
 *   Bit 0 (1)  = PENDING
 *   Bit 1 (2)  = RUNNING
 *   Bit 2 (4)  = COMPLETED
 *   Bit 3 (8)  = FAILED
 *   Bit 4 (16) = RETRYING
 *   Bit 5 (32) = BLOCKED
 *
 * Techniques demonstrated:
 *  - Set bit:    status |=  flag
 *  - Clear bit:  status &= ~flag
 *  - Toggle bit: status ^=  flag
 *  - Test bit:   (status & flag) != 0
 *  - Bulk check: (status & mask) == mask  (all flags set)
 *  - Any check:  (status & mask) != 0     (at least one flag set)
 */
@Service
public class TaskStatusManager {

    /* ---------------------------------------------------------------
     *  Status bit constants  (mirrors Task model for convenience)
     * ------------------------------------------------------------- */
    public static final int STATUS_PENDING   = 1;   // 0b000001
    public static final int STATUS_RUNNING   = 2;   // 0b000010
    public static final int STATUS_COMPLETED = 4;   // 0b000100
    public static final int STATUS_FAILED    = 8;   // 0b001000
    public static final int STATUS_RETRYING  = 16;  // 0b010000
    public static final int STATUS_BLOCKED   = 32;  // 0b100000

    /** Terminal states – task lifecycle is over */
    public static final int TERMINAL_MASK = STATUS_COMPLETED | STATUS_FAILED;

    /** Active states – task is consuming resources */
    public static final int ACTIVE_MASK = STATUS_RUNNING | STATUS_RETRYING;

    /** Waiting states – task is queued but not running */
    public static final int WAITING_MASK = STATUS_PENDING | STATUS_BLOCKED;

    /** Per-task status storage (taskId → status int) */
    private final Map<String, Integer> statusRegistry = new ConcurrentHashMap<>();

    /** Per-task transition history (taskId → list of status strings) */
    private final Map<String, List<String>> transitionHistory = new ConcurrentHashMap<>();

    /* ---------------------------------------------------------------
     *  Core bit operations
     * ------------------------------------------------------------- */

    /** Set one or more status bits. */
    public void setStatus(String taskId, int flags) {
        statusRegistry.merge(taskId, flags, (old, f) -> old | f);
        recordTransition(taskId, "SET", flags);
    }

    /** Clear one or more status bits. */
    public void clearStatus(String taskId, int flags) {
        statusRegistry.merge(taskId, ~flags, (old, mask) -> old & mask);
        recordTransition(taskId, "CLR", flags);
    }

    /** Toggle one or more status bits. */
    public void toggleStatus(String taskId, int flags) {
        statusRegistry.merge(taskId, flags, (old, f) -> old ^ f);
        recordTransition(taskId, "TGL", flags);
    }

    /** Replace status entirely (use sparingly). */
    public void replaceStatus(String taskId, int newStatus) {
        statusRegistry.put(taskId, newStatus);
        recordTransition(taskId, "RPL", newStatus);
    }

    /** Get raw status bits. Returns 0 if task not registered. */
    public int getStatus(String taskId) {
        return statusRegistry.getOrDefault(taskId, 0);
    }

    /* ---------------------------------------------------------------
     *  Query helpers
     * ------------------------------------------------------------- */

    /** True if ALL supplied flags are set. */
    public boolean hasAll(String taskId, int flags) {
        int status = getStatus(taskId);
        return (status & flags) == flags;
    }

    /** True if AT LEAST ONE of the supplied flags is set. */
    public boolean hasAny(String taskId, int flags) {
        int status = getStatus(taskId);
        return (status & flags) != 0;
    }

    /** True if NONE of the supplied flags is set. */
    public boolean hasNone(String taskId, int flags) {
        int status = getStatus(taskId);
        return (status & flags) == 0;
    }

    public boolean isPending(String taskId)   { return hasAll(taskId, STATUS_PENDING); }
    public boolean isRunning(String taskId)   { return hasAll(taskId, STATUS_RUNNING); }
    public boolean isCompleted(String taskId) { return hasAll(taskId, STATUS_COMPLETED); }
    public boolean isFailed(String taskId)    { return hasAll(taskId, STATUS_FAILED); }
    public boolean isRetrying(String taskId)  { return hasAll(taskId, STATUS_RETRYING); }
    public boolean isBlocked(String taskId)   { return hasAll(taskId, STATUS_BLOCKED); }
    public boolean isTerminal(String taskId)  { return hasAny(taskId, TERMINAL_MASK); }
    public boolean isActive(String taskId)    { return hasAny(taskId, ACTIVE_MASK); }
    public boolean isWaiting(String taskId)   { return hasAny(taskId, WAITING_MASK); }

    /* ---------------------------------------------------------------
     *  Lifecycle transitions  (validated, idempotent)
     * ------------------------------------------------------------- */

    public void transitionToPending(String taskId) {
        replaceStatus(taskId, STATUS_PENDING);
    }

    public void transitionToRunning(String taskId) {
        int status = getStatus(taskId);
        status &= ~STATUS_PENDING;
        status &= ~STATUS_RETRYING;
        status |= STATUS_RUNNING;
        replaceStatus(taskId, status);
    }

    public void transitionToCompleted(String taskId) {
        int status = getStatus(taskId);
        status &= ~STATUS_RUNNING;
        status &= ~STATUS_PENDING;
        status &= ~STATUS_RETRYING;
        status |= STATUS_COMPLETED;
        replaceStatus(taskId, status);
    }

    public void transitionToFailed(String taskId) {
        int status = getStatus(taskId);
        status &= ~STATUS_RUNNING;
        status &= ~STATUS_PENDING;
        status &= ~STATUS_RETRYING;
        status |= STATUS_FAILED;
        replaceStatus(taskId, status);
    }

    public void transitionToRetrying(String taskId) {
        int status = getStatus(taskId);
        status &= ~STATUS_FAILED;
        status &= ~STATUS_RUNNING;
        status |= STATUS_RETRYING;
        status |= STATUS_PENDING;
        replaceStatus(taskId, status);
    }

    public void transitionToBlocked(String taskId) {
        int status = getStatus(taskId);
        status &= ~STATUS_PENDING;
        status |= STATUS_BLOCKED;
        replaceStatus(taskId, status);
    }

    /* ---------------------------------------------------------------
     *  Bulk operations — O(n) but single-pass
     * ------------------------------------------------------------- */

    /** Get task IDs matching all supplied flags. */
    public Set<String> findByAllFlags(int flags) {
        return statusRegistry.entrySet().stream()
                .filter(e -> (e.getValue() & flags) == flags)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    /** Get task IDs matching any of the supplied flags. */
    public Set<String> findByAnyFlag(int flags) {
        return statusRegistry.entrySet().stream()
                .filter(e -> (e.getValue() & flags) != 0)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    /** Batch-transition a set of tasks to the same new status (bulk operation). */
    public int batchTransition(Set<String> taskIds, int clearFlags, int setFlags) {
        int count = 0;
        for (String taskId : taskIds) {
            if (statusRegistry.containsKey(taskId)) {
                int s = statusRegistry.get(taskId);
                s &= ~clearFlags;
                s |= setFlags;
                statusRegistry.put(taskId, s);
                recordTransition(taskId, "BATCH", setFlags);
                count++;
            }
        }
        return count;
    }

    /* ---------------------------------------------------------------
     *  Registration / removal
     * ------------------------------------------------------------- */

    public void registerTask(String taskId) {
        statusRegistry.put(taskId, STATUS_PENDING);
        transitionHistory.put(taskId, new ArrayList<>(List.of("INIT→PENDING")));
    }

    public void registerTask(Task task) {
        statusRegistry.put(task.getTaskId(), task.getStatus());
        transitionHistory.put(task.getTaskId(), new ArrayList<>(List.of("REGISTERED")));
    }

    public void deregisterTask(String taskId) {
        statusRegistry.remove(taskId);
        transitionHistory.remove(taskId);
    }

    /* ---------------------------------------------------------------
     *  Introspection / diagnostics
     * ------------------------------------------------------------- */

    /** Human-readable status string for a task. */
    public String statusString(String taskId) {
        int s = getStatus(taskId);
        List<String> flags = new ArrayList<>();
        if ((s & STATUS_PENDING)   != 0) flags.add("PENDING");
        if ((s & STATUS_RUNNING)   != 0) flags.add("RUNNING");
        if ((s & STATUS_COMPLETED) != 0) flags.add("COMPLETED");
        if ((s & STATUS_FAILED)    != 0) flags.add("FAILED");
        if ((s & STATUS_RETRYING)  != 0) flags.add("RETRYING");
        if ((s & STATUS_BLOCKED)   != 0) flags.add("BLOCKED");
        return flags.isEmpty() ? "UNKNOWN" : String.join("|", flags);
    }

    /** Binary representation of status bits. */
    public String statusBinary(String taskId) {
        return String.format("0b%6s", Integer.toBinaryString(getStatus(taskId)))
                .replace(' ', '0');
    }

    public List<String> getTransitionHistory(String taskId) {
        return Collections.unmodifiableList(
                transitionHistory.getOrDefault(taskId, Collections.emptyList()));
    }

    /** Snapshot of all registered tasks and their status ints. */
    public Map<String, Integer> getStatusSnapshot() {
        return Collections.unmodifiableMap(statusRegistry);
    }

    /** Count tasks whose status matches the given flag(s). */
    public StatusSummary getSummary() {
        int total = statusRegistry.size();
        int pending   = (int) statusRegistry.values().stream().filter(s -> (s & STATUS_PENDING)   != 0).count();
        int running   = (int) statusRegistry.values().stream().filter(s -> (s & STATUS_RUNNING)   != 0).count();
        int completed = (int) statusRegistry.values().stream().filter(s -> (s & STATUS_COMPLETED) != 0).count();
        int failed    = (int) statusRegistry.values().stream().filter(s -> (s & STATUS_FAILED)    != 0).count();
        int retrying  = (int) statusRegistry.values().stream().filter(s -> (s & STATUS_RETRYING)  != 0).count();
        int blocked   = (int) statusRegistry.values().stream().filter(s -> (s & STATUS_BLOCKED)   != 0).count();
        return new StatusSummary(total, pending, running, completed, failed, retrying, blocked);
    }

    /* ---------------------------------------------------------------
     *  Internal helpers
     * ------------------------------------------------------------- */

    private void recordTransition(String taskId, String op, int flags) {
        String label = op + "(" + statusLabelOf(flags) + ")";
        transitionHistory.computeIfAbsent(taskId, k -> new ArrayList<>()).add(label);
    }

    private String statusLabelOf(int flags) {
        List<String> parts = new ArrayList<>();
        if ((flags & STATUS_PENDING)   != 0) parts.add("PENDING");
        if ((flags & STATUS_RUNNING)   != 0) parts.add("RUNNING");
        if ((flags & STATUS_COMPLETED) != 0) parts.add("COMPLETED");
        if ((flags & STATUS_FAILED)    != 0) parts.add("FAILED");
        if ((flags & STATUS_RETRYING)  != 0) parts.add("RETRYING");
        if ((flags & STATUS_BLOCKED)   != 0) parts.add("BLOCKED");
        return parts.isEmpty() ? Integer.toHexString(flags) : String.join("+", parts);
    }

    /* ---------------------------------------------------------------
     *  Inner DTOs
     * ------------------------------------------------------------- */

    public static class StatusSummary {
        public final int total, pending, running, completed, failed, retrying, blocked;

        public StatusSummary(int total, int pending, int running, int completed,
                             int failed, int retrying, int blocked) {
            this.total     = total;
            this.pending   = pending;
            this.running   = running;
            this.completed = completed;
            this.failed    = failed;
            this.retrying  = retrying;
            this.blocked   = blocked;
        }

        @Override
        public String toString() {
            return "StatusSummary{total=" + total +
                   ", pending=" + pending + ", running=" + running +
                   ", completed=" + completed + ", failed=" + failed +
                   ", retrying=" + retrying + ", blocked=" + blocked + "}";
        }
    }
}

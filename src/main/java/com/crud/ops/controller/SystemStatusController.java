package com.crud.ops.controller;

import com.crud.ops.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

/**
 * SystemStatusController — REST API for bit-level system monitoring.
 *
 * Exposes:
 *  - Task status management (bit flags)
 *  - CPU resource simulation
 *  - System performance monitoring
 *  - Health checks with bit-packed health word
 */
@RestController
@RequestMapping("/api/system")
public class SystemStatusController {

    private final TaskStatusManager    taskStatusManager;
    private final CpuResourceSimulator cpuSimulator;
    private final PerformanceMonitor   performanceMonitor;

    @Autowired
    public SystemStatusController(TaskStatusManager taskStatusManager,
                                  CpuResourceSimulator cpuSimulator,
                                  PerformanceMonitor performanceMonitor) {
        this.taskStatusManager  = taskStatusManager;
        this.cpuSimulator       = cpuSimulator;
        this.performanceMonitor = performanceMonitor;
    }

    /* ======================================================
     *  Task Status Management
     * ==================================================== */

    /**
     * Register a task for bit-level tracking.
     * POST /api/system/status/register/{taskId}
     */
    @PostMapping("/status/register/{taskId}")
    public ResponseEntity<Map<String, Object>> registerTask(@PathVariable String taskId) {
        taskStatusManager.registerTask(taskId);
        return ResponseEntity.ok(Map.of(
                "taskId",     taskId,
                "status",     taskStatusManager.getStatus(taskId),
                "statusName", taskStatusManager.statusString(taskId),
                "binary",     taskStatusManager.statusBinary(taskId)
        ));
    }

    /**
     * Get current status bits for a task.
     * GET /api/system/status/{taskId}
     */
    @GetMapping("/status/{taskId}")
    public ResponseEntity<Map<String, Object>> getTaskStatus(@PathVariable String taskId) {
        return ResponseEntity.ok(Map.of(
                "taskId",     taskId,
                "status",     taskStatusManager.getStatus(taskId),
                "statusName", taskStatusManager.statusString(taskId),
                "binary",     taskStatusManager.statusBinary(taskId),
                "isPending",  taskStatusManager.isPending(taskId),
                "isRunning",  taskStatusManager.isRunning(taskId),
                "isTerminal", taskStatusManager.isTerminal(taskId),
                "history",    taskStatusManager.getTransitionHistory(taskId)
        ));
    }

    /**
     * Transition a task to a lifecycle state.
     * POST /api/system/status/{taskId}/transition
     * Body: { "to": "RUNNING" }
     */
    @PostMapping("/status/{taskId}/transition")
    public ResponseEntity<Map<String, Object>> transitionTask(
            @PathVariable String taskId,
            @RequestBody Map<String, String> body) {

        String target = body.getOrDefault("to", "").toUpperCase();

        switch (target) {
            case "PENDING"   -> taskStatusManager.transitionToPending(taskId);
            case "RUNNING"   -> taskStatusManager.transitionToRunning(taskId);
            case "COMPLETED" -> taskStatusManager.transitionToCompleted(taskId);
            case "FAILED"    -> taskStatusManager.transitionToFailed(taskId);
            case "RETRYING"  -> taskStatusManager.transitionToRetrying(taskId);
            case "BLOCKED"   -> taskStatusManager.transitionToBlocked(taskId);
            default -> {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Unknown transition target: " + target));
            }
        }

        return ResponseEntity.ok(Map.of(
                "taskId",     taskId,
                "transition", target,
                "status",     taskStatusManager.getStatus(taskId),
                "statusName", taskStatusManager.statusString(taskId),
                "binary",     taskStatusManager.statusBinary(taskId)
        ));
    }

    /**
     * Find tasks by status flag.
     * GET /api/system/status/find?flag=RUNNING
     */
    @GetMapping("/status/find")
    public ResponseEntity<Map<String, Object>> findByFlag(@RequestParam String flag) {
        int bits = resolveFlagName(flag.toUpperCase());
        if (bits == 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Unknown flag: " + flag));
        }
        Set<String> taskIds = taskStatusManager.findByAllFlags(bits);
        return ResponseEntity.ok(Map.of(
                "flag",    flag,
                "bits",    bits,
                "taskIds", taskIds,
                "count",   taskIds.size()
        ));
    }

    /**
     * Get status summary across all tracked tasks.
     * GET /api/system/status/summary
     */
    @GetMapping("/status/summary")
    public ResponseEntity<Map<String, Object>> getStatusSummary() {
        TaskStatusManager.StatusSummary summary = taskStatusManager.getSummary();
        return ResponseEntity.ok(Map.of(
                "summary", summary
        ));
    }

    /* ======================================================
     *  CPU Resource Simulation
     * ==================================================== */

    /**
     * Allocate a CPU core for a task (auto-selects first free core).
     * POST /api/system/cpu/allocate
     * Body: { "taskId": "task-123" }
     */
    @PostMapping("/cpu/allocate")
    public ResponseEntity<Map<String, Object>> allocateCpuCore(
            @RequestBody Map<String, String> body) {
        String taskId = body.get("taskId");
        if (taskId == null) return ResponseEntity.badRequest()
                .body(Map.of("error", "taskId required"));

        int coreIndex = cpuSimulator.allocateCore(taskId);
        if (coreIndex < 0) {
            return ResponseEntity.status(507)
                    .body(Map.of("error", "No free CPU cores available",
                                 "coreMask", cpuSimulator.getCoreMaskBinary()));
        }
        return ResponseEntity.ok(Map.of(
                "taskId",        taskId,
                "allocatedCore", coreIndex,
                "coreMask",      cpuSimulator.getCoreMaskBinary(),
                "freeCores",     cpuSimulator.getFreeCoreCount()
        ));
    }

    /**
     * Release a CPU core for a task.
     * POST /api/system/cpu/release
     * Body: { "taskId": "task-123" }
     */
    @PostMapping("/cpu/release")
    public ResponseEntity<Map<String, Object>> releaseCpuCore(
            @RequestBody Map<String, String> body) {
        String taskId = body.get("taskId");
        if (taskId == null) return ResponseEntity.badRequest()
                .body(Map.of("error", "taskId required"));

        boolean released = cpuSimulator.releaseCore(taskId);
        if (!released) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "No core allocated for task: " + taskId));
        }
        return ResponseEntity.ok(Map.of(
                "taskId",    taskId,
                "released",  true,
                "coreMask",  cpuSimulator.getCoreMaskBinary(),
                "freeCores", cpuSimulator.getFreeCoreCount()
        ));
    }

    /**
     * Get CPU statistics.
     * GET /api/system/cpu/stats
     */
    @GetMapping("/cpu/stats")
    public ResponseEntity<Map<String, Object>> getCpuStats() {
        return ResponseEntity.ok(Map.of(
                "stats", cpuSimulator.getStats()
        ));
    }

    /**
     * Take a core offline.
     * POST /api/system/cpu/core/{index}/offline
     */
    @PostMapping("/cpu/core/{index}/offline")
    public ResponseEntity<Map<String, Object>> takeCoreOffline(@PathVariable int index) {
        boolean ok = cpuSimulator.takeCoreOffline(index);
        return ResponseEntity.ok(Map.of(
                "coreIndex",  index,
                "success",    ok,
                "coreMask",   cpuSimulator.getCoreMaskBinary(),
                "onlineCores", cpuSimulator.getOnlineCoreCount()
        ));
    }

    /**
     * Bring a core online.
     * POST /api/system/cpu/core/{index}/online
     */
    @PostMapping("/cpu/core/{index}/online")
    public ResponseEntity<Map<String, Object>> bringCoreOnline(@PathVariable int index) {
        boolean ok = cpuSimulator.bringCoreOnline(index);
        return ResponseEntity.ok(Map.of(
                "coreIndex",   index,
                "success",     ok,
                "coreMask",    cpuSimulator.getCoreMaskBinary(),
                "onlineCores", cpuSimulator.getOnlineCoreCount()
        ));
    }

    /* ======================================================
     *  Performance Monitoring
     * ==================================================== */

    /**
     * Trigger a performance snapshot.
     * POST /api/system/monitor/snapshot
     */
    @PostMapping("/monitor/snapshot")
    public ResponseEntity<Map<String, Object>> takeSnapshot() {
        PerformanceMonitor.PerformanceSnapshot snap = performanceMonitor.takeSnapshot();
        return ResponseEntity.ok(Map.of(
                "snapshot",    snap,
                "healthBits",  performanceMonitor.getHealthBinary(),
                "healthy",     snap.isHealthy()
        ));
    }

    /**
     * Get full system health report.
     * GET /api/system/monitor/report
     */
    @GetMapping("/monitor/report")
    public ResponseEntity<Map<String, Object>> getSystemReport() {
        PerformanceMonitor.SystemReport report = performanceMonitor.getSystemReport();
        return ResponseEntity.ok(Map.of(
                "report", report
        ));
    }

    /**
     * Health check (lightweight – no snapshot taken).
     * GET /api/system/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status",          performanceMonitor.isSystemHealthy() ? "HEALTHY" : "DEGRADED",
                "healthWord",      performanceMonitor.getHealthWord(),
                "healthBinary",    performanceMonitor.getHealthBinary(),
                "description",     performanceMonitor.getHealthDescription(),
                "memoryOk",        performanceMonitor.isMemoryHealthy(),
                "cpuOk",           performanceMonitor.isCpuHealthy(),
                "queueOk",         performanceMonitor.isQueueHealthy(),
                "fragOk",          performanceMonitor.isFragHealthy(),
                "activeAlerts",    performanceMonitor.getActiveAlerts().size()
        ));
    }

    /**
     * Get snapshot history.
     * GET /api/system/monitor/history
     */
    @GetMapping("/monitor/history")
    public ResponseEntity<Map<String, Object>> getHistory() {
        return ResponseEntity.ok(Map.of(
                "history",        performanceMonitor.getHistory(),
                "totalSnapshots", performanceMonitor.getTotalSnapshots()
        ));
    }

    /**
     * Get active alerts.
     * GET /api/system/monitor/alerts
     */
    @GetMapping("/monitor/alerts")
    public ResponseEntity<Map<String, Object>> getAlerts() {
        return ResponseEntity.ok(Map.of(
                "alerts",       performanceMonitor.getActiveAlerts(),
                "alertCount",   performanceMonitor.getActiveAlerts().size(),
                "totalRaised",  performanceMonitor.getTotalAlertsRaised()
        ));
    }

    /* ======================================================
     *  Private helpers
     * ==================================================== */

    private int resolveFlagName(String name) {
        return switch (name) {
            case "PENDING"   -> TaskStatusManager.STATUS_PENDING;
            case "RUNNING"   -> TaskStatusManager.STATUS_RUNNING;
            case "COMPLETED" -> TaskStatusManager.STATUS_COMPLETED;
            case "FAILED"    -> TaskStatusManager.STATUS_FAILED;
            case "RETRYING"  -> TaskStatusManager.STATUS_RETRYING;
            case "BLOCKED"   -> TaskStatusManager.STATUS_BLOCKED;
            case "TERMINAL"  -> TaskStatusManager.TERMINAL_MASK;
            case "ACTIVE"    -> TaskStatusManager.ACTIVE_MASK;
            case "WAITING"   -> TaskStatusManager.WAITING_MASK;
            default          -> 0;
        };
    }
}

package com.crud.ops.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * PerformanceMonitor — aggregates system-wide performance metrics.
 *
 * Uses bit-packed metric flags to represent system health in a single int,
 * enabling fast health checks without string comparisons.
 *
 * Health flags (bit-packed):
 *   Bit 0 (1)  = MEMORY_OK
 *   Bit 1 (2)  = CPU_OK
 *   Bit 2 (4)  = QUEUE_OK
 *   Bit 3 (8)  = FRAGMENTATION_OK
 *   Bit 4 (16) = LOAD_OK
 *
 * If ALL bits are set → system is HEALTHY.
 * Any cleared bit    → corresponding subsystem needs attention.
 */
@Service
public class PerformanceMonitor {

    /* ---------------------------------------------------------------
     *  Health bit constants
     * ------------------------------------------------------------- */
    public static final int HEALTH_MEMORY        = 1;   // 0x01
    public static final int HEALTH_CPU           = 2;   // 0x02
    public static final int HEALTH_QUEUE         = 4;   // 0x04
    public static final int HEALTH_FRAGMENTATION = 8;   // 0x08
    public static final int HEALTH_LOAD          = 16;  // 0x10
    public static final int HEALTH_ALL           =      // all subsystems OK
            HEALTH_MEMORY | HEALTH_CPU | HEALTH_QUEUE | HEALTH_FRAGMENTATION | HEALTH_LOAD;

    /* ---------------------------------------------------------------
     *  Thresholds
     * ------------------------------------------------------------- */
    private static final double MEM_USAGE_WARN      = 80.0; // % above which HEALTH_MEMORY clears
    private static final double CPU_LOAD_WARN        = 85.0;
    private static final int    QUEUE_DEPTH_WARN     = 50;
    private static final double FRAG_WARN            = 30.0;
    private static final double LOAD_AVG_WARN        = 75.0;

    /* ---------------------------------------------------------------
     *  Dependencies
     * ------------------------------------------------------------- */
    private final ResourceAllocatorService resourceAllocator;
    private final CpuResourceSimulator     cpuSimulator;
    private final TaskSchedulerService     taskScheduler;

    /* ---------------------------------------------------------------
     *  Internal state
     * ------------------------------------------------------------- */
    /** Bit-packed health word – updated on every snapshot. */
    private volatile int healthWord = HEALTH_ALL;

    /** Metric history – sliding window of last 60 snapshots. */
    private final Deque<PerformanceSnapshot> history = new ArrayDeque<>(60);

    /** Per-event counters. */
    private final AtomicLong totalSnapshots = new AtomicLong();
    private final AtomicLong alertsRaised   = new AtomicLong();

    /** Active alert registry (metric name → alert message). */
    private final Map<String, String> activeAlerts = new ConcurrentHashMap<>();

    @Autowired
    public PerformanceMonitor(ResourceAllocatorService resourceAllocator,
                              CpuResourceSimulator cpuSimulator,
                              TaskSchedulerService taskScheduler) {
        this.resourceAllocator = resourceAllocator;
        this.cpuSimulator      = cpuSimulator;
        this.taskScheduler     = taskScheduler;
    }

    /* ---------------------------------------------------------------
     *  Snapshot / refresh
     * ------------------------------------------------------------- */

    /**
     * Take a performance snapshot and update the health word.
     * Should be called periodically (e.g., every second by a scheduler).
     */
    public PerformanceSnapshot takeSnapshot() {
        MemoryPoolManager.MemoryPoolStats memStats = resourceAllocator.getMemoryStats();
        CpuResourceSimulator.CpuStats     cpuStats = cpuSimulator.getStats();
        TaskSchedulerService.SchedulerStats qStats = taskScheduler.getStats();

        double memUsagePct = memStats.totalMemory == 0 ? 0.0
                : (double) memStats.allocatedMemory / memStats.totalMemory * 100.0;
        double fragPct     = memStats.fragmentationPercentage;
        double cpuLoadPct  = cpuStats.averageLoad;
        int    queueDepth  = qStats.pendingTasks;

        // Rebuild health word using bit operations
        int hw = HEALTH_ALL;
        if (memUsagePct   > MEM_USAGE_WARN)   hw &= ~HEALTH_MEMORY;
        if (cpuLoadPct    > CPU_LOAD_WARN)     hw &= ~HEALTH_CPU;
        if (queueDepth    > QUEUE_DEPTH_WARN)  hw &= ~HEALTH_QUEUE;
        if (fragPct       > FRAG_WARN)         hw &= ~HEALTH_FRAGMENTATION;
        double loadAvg = (memUsagePct + cpuLoadPct) / 2.0;
        if (loadAvg       > LOAD_AVG_WARN)     hw &= ~HEALTH_LOAD;

        this.healthWord = hw;
        updateAlerts(hw, memUsagePct, cpuLoadPct, queueDepth, fragPct);

        PerformanceSnapshot snap = new PerformanceSnapshot(
                System.currentTimeMillis(), hw, memUsagePct, fragPct,
                cpuLoadPct, queueDepth, activeAlerts.size());

        synchronized (history) {
            if (history.size() >= 60) history.pollFirst();
            history.addLast(snap);
        }

        totalSnapshots.incrementAndGet();
        return snap;
    }

    /* ---------------------------------------------------------------
     *  Health queries (all O(1) bit checks)
     * ------------------------------------------------------------- */

    public boolean isSystemHealthy()    { return healthWord == HEALTH_ALL; }
    public boolean isMemoryHealthy()    { return (healthWord & HEALTH_MEMORY)        != 0; }
    public boolean isCpuHealthy()       { return (healthWord & HEALTH_CPU)           != 0; }
    public boolean isQueueHealthy()     { return (healthWord & HEALTH_QUEUE)         != 0; }
    public boolean isFragHealthy()      { return (healthWord & HEALTH_FRAGMENTATION) != 0; }
    public boolean isLoadHealthy()      { return (healthWord & HEALTH_LOAD)          != 0; }

    public int getHealthWord()          { return healthWord; }

    public String getHealthBinary() {
        return String.format("0b%5s", Integer.toBinaryString(healthWord)).replace(' ', '0');
    }

    public String getHealthDescription() {
        if (isSystemHealthy()) return "ALL_HEALTHY";
        List<String> issues = new ArrayList<>();
        if (!isMemoryHealthy())  issues.add("MEMORY_HIGH");
        if (!isCpuHealthy())     issues.add("CPU_OVERLOAD");
        if (!isQueueHealthy())   issues.add("QUEUE_DEEP");
        if (!isFragHealthy())    issues.add("FRAGMENTED");
        if (!isLoadHealthy())    issues.add("LOAD_HIGH");
        return String.join(",", issues);
    }

    /* ---------------------------------------------------------------
     *  Alert management
     * ------------------------------------------------------------- */

    public Map<String, String> getActiveAlerts() {
        return Collections.unmodifiableMap(activeAlerts);
    }

    public long getTotalAlertsRaised() {
        return alertsRaised.get();
    }

    /* ---------------------------------------------------------------
     *  History
     * ------------------------------------------------------------- */

    public List<PerformanceSnapshot> getHistory() {
        synchronized (history) {
            return new ArrayList<>(history);
        }
    }

    public Optional<PerformanceSnapshot> getLastSnapshot() {
        synchronized (history) {
            return history.isEmpty() ? Optional.empty() : Optional.of(history.peekLast());
        }
    }

    public long getTotalSnapshots() {
        return totalSnapshots.get();
    }

    /* ---------------------------------------------------------------
     *  Full system report
     * ------------------------------------------------------------- */

    public SystemReport getSystemReport() {
        PerformanceSnapshot last = getLastSnapshot().orElse(null);
        return new SystemReport(
                healthWord,
                getHealthBinary(),
                getHealthDescription(),
                isSystemHealthy(),
                new ArrayList<>(activeAlerts.entrySet().stream()
                        .map(e -> e.getKey() + ": " + e.getValue())
                        .toList()),
                last,
                totalSnapshots.get(),
                alertsRaised.get(),
                resourceAllocator.getMemoryStats(),
                cpuSimulator.getStats(),
                taskScheduler.getStats()
        );
    }

    /* ---------------------------------------------------------------
     *  Private helpers
     * ------------------------------------------------------------- */

    private void updateAlerts(int hw, double memPct, double cpuPct, int qDepth, double fragPct) {
        updateAlert(hw, HEALTH_MEMORY,        "memory",        "Memory usage high: " + String.format("%.1f%%", memPct));
        updateAlert(hw, HEALTH_CPU,           "cpu",           "CPU load high: "     + String.format("%.1f%%", cpuPct));
        updateAlert(hw, HEALTH_QUEUE,         "queue",         "Queue depth high: "  + qDepth + " tasks");
        updateAlert(hw, HEALTH_FRAGMENTATION, "fragmentation", "Fragmentation high: "+ String.format("%.1f%%", fragPct));
        updateAlert(hw, HEALTH_LOAD,          "load",          "System load high (avg memory+CPU)");
    }

    private void updateAlert(int hw, int flag, String key, String message) {
        if ((hw & flag) == 0) {
            if (activeAlerts.put(key, message) == null) {
                alertsRaised.incrementAndGet();
            }
        } else {
            activeAlerts.remove(key);
        }
    }

    /* ---------------------------------------------------------------
     *  Inner DTOs
     * ------------------------------------------------------------- */

    public static class PerformanceSnapshot {
        public final long   timestamp;
        public final int    healthWord;
        public final double memUsagePct;
        public final double fragPct;
        public final double cpuLoadPct;
        public final int    queueDepth;
        public final int    activeAlertCount;

        public PerformanceSnapshot(long timestamp, int healthWord, double memUsagePct,
                                   double fragPct, double cpuLoadPct, int queueDepth,
                                   int activeAlertCount) {
            this.timestamp        = timestamp;
            this.healthWord       = healthWord;
            this.memUsagePct      = memUsagePct;
            this.fragPct          = fragPct;
            this.cpuLoadPct       = cpuLoadPct;
            this.queueDepth       = queueDepth;
            this.activeAlertCount = activeAlertCount;
        }

        public boolean isHealthy() { return healthWord == HEALTH_ALL; }

        @Override
        public String toString() {
            return "Snapshot{ts=" + timestamp +
                   ", mem=" + String.format("%.1f%%", memUsagePct) +
                   ", cpu=" + String.format("%.1f%%", cpuLoadPct) +
                   ", queue=" + queueDepth +
                   ", health=0b" + Integer.toBinaryString(healthWord) + "}";
        }
    }

    public static class SystemReport {
        public final int    healthWord;
        public final String healthBinary;
        public final String healthDescription;
        public final boolean isHealthy;
        public final List<String> alerts;
        public final PerformanceSnapshot lastSnapshot;
        public final long totalSnapshots;
        public final long totalAlerts;
        public final MemoryPoolManager.MemoryPoolStats memStats;
        public final CpuResourceSimulator.CpuStats    cpuStats;
        public final TaskSchedulerService.SchedulerStats queueStats;

        public SystemReport(int healthWord, String healthBinary, String healthDescription,
                            boolean isHealthy, List<String> alerts,
                            PerformanceSnapshot lastSnapshot, long totalSnapshots,
                            long totalAlerts,
                            MemoryPoolManager.MemoryPoolStats memStats,
                            CpuResourceSimulator.CpuStats cpuStats,
                            TaskSchedulerService.SchedulerStats queueStats) {
            this.healthWord         = healthWord;
            this.healthBinary       = healthBinary;
            this.healthDescription  = healthDescription;
            this.isHealthy          = isHealthy;
            this.alerts             = alerts;
            this.lastSnapshot       = lastSnapshot;
            this.totalSnapshots     = totalSnapshots;
            this.totalAlerts        = totalAlerts;
            this.memStats           = memStats;
            this.cpuStats           = cpuStats;
            this.queueStats         = queueStats;
        }
    }
}

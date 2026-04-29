package com.crud.ops.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * CpuResourceSimulator — simulates OS-style CPU scheduling and core management.
 *
 * Concepts demonstrated (Module 3 — bit-level):
 *
 *  1. CPU core availability is tracked as a BITMASK:
 *        int coreMask = 0b1111  → 4 cores all available
 *        coreMask &= ~(1 << n)  → allocate core n
 *        coreMask |=  (1 << n)  → release core n
 *
 *  2. CPU feature flags (e.g., SIMD, hyperthreading) are packed into one int:
 *        FEATURE_HYPER_THREAD = 0x01
 *        FEATURE_SIMD         = 0x02
 *        FEATURE_TURBO_BOOST  = 0x04
 *
 *  3. Task-to-core mapping is maintained for affinity simulation.
 *
 * Why this matters:
 *  - Real OS kernels represent CPU core masks as bitfields (cpu_set_t in Linux)
 *  - Bit operations are O(1) and cache-friendly
 *  - Demonstrates "think like a C programmer" inside Java
 */
@Service
public class CpuResourceSimulator {

    /* ---------------------------------------------------------------
     *  CPU feature flags
     * ------------------------------------------------------------- */
    public static final int FEATURE_HYPER_THREAD  = 0x01;  // bit 0
    public static final int FEATURE_SIMD          = 0x02;  // bit 1
    public static final int FEATURE_TURBO_BOOST   = 0x04;  // bit 2
    public static final int FEATURE_CACHE_L3      = 0x08;  // bit 3
    public static final int FEATURE_VIRTUALIZED   = 0x10;  // bit 4

    /* ---------------------------------------------------------------
     *  CPU state flags (per core)
     * ------------------------------------------------------------- */
    public static final int CORE_FREE      = 0x01;  // core available
    public static final int CORE_BUSY      = 0x02;  // core executing a task
    public static final int CORE_THROTTLED = 0x04;  // core throttled (thermal)
    public static final int CORE_OFFLINE   = 0x08;  // core taken offline

    private final int totalCores;
    private final int featureFlags;

    /**
     * coreMask: each bit represents one core.
     * bit = 1 → core is FREE; bit = 0 → core is BUSY (or offline).
     */
    private volatile int coreMask;

    /** Per-core state flags (core index → state bitmask). */
    private final int[] coreStateMask;

    /** Task-to-core affinity (taskId → core index). */
    private final Map<String, Integer> taskCoreMap = new ConcurrentHashMap<>();

    /** Per-core load (simulated utilisation 0-100). */
    private final int[] coreLoad;

    /** Atomic counters for statistics. */
    private final AtomicInteger totalAllocations   = new AtomicInteger();
    private final AtomicInteger totalDeallocations = new AtomicInteger();
    private final AtomicInteger allocationFailures = new AtomicInteger();

    private final ReentrantLock coreLock = new ReentrantLock();

    /* ---------------------------------------------------------------
     *  Constructors
     * ------------------------------------------------------------- */

    public CpuResourceSimulator() {
        this(4, FEATURE_HYPER_THREAD | FEATURE_SIMD | FEATURE_TURBO_BOOST);
    }

    public CpuResourceSimulator(int totalCores, int featureFlags) {
        if (totalCores < 1 || totalCores > 32) {
            throw new IllegalArgumentException("totalCores must be between 1 and 32");
        }
        this.totalCores  = totalCores;
        this.featureFlags = featureFlags;

        // Initialise coreMask: set bits 0..totalCores-1 to 1 (all free)
        this.coreMask     = (1 << totalCores) - 1;
        this.coreStateMask = new int[totalCores];
        this.coreLoad      = new int[totalCores];

        Arrays.fill(coreStateMask, CORE_FREE);
    }

    /* ---------------------------------------------------------------
     *  Core allocation
     * ------------------------------------------------------------- */

    /**
     * Allocate the first available (free, not offline) core to a task.
     *
     * Algorithm: scan from LSB; if bit is 1 → core is free.
     *   Use {@code Integer.numberOfTrailingZeros(coreMask)} for O(1) pick.
     *
     * @return core index (0-based), or -1 if no free core.
     */
    public int allocateCore(String taskId) {
        coreLock.lock();
        try {
            // Find lowest free core using bit trick
            int freeCores = coreMask & ~getOfflineMask();  // exclude offline cores
            if (freeCores == 0) {
                allocationFailures.incrementAndGet();
                return -1;
            }

            int coreIndex = Integer.numberOfTrailingZeros(freeCores); // O(1)

            // Mark core as BUSY: clear the bit in coreMask
            coreMask &= ~(1 << coreIndex);

            // Update per-core state
            coreStateMask[coreIndex] &= ~CORE_FREE;
            coreStateMask[coreIndex] |= CORE_BUSY;

            // Record affinity
            taskCoreMap.put(taskId, coreIndex);
            totalAllocations.incrementAndGet();

            return coreIndex;
        } finally {
            coreLock.unlock();
        }
    }

    /**
     * Allocate a specific core to a task (CPU affinity pinning).
     *
     * @return true if allocation succeeded.
     */
    public boolean allocateCore(String taskId, int coreIndex) {
        if (coreIndex < 0 || coreIndex >= totalCores) return false;

        coreLock.lock();
        try {
            boolean isFree = (coreMask & (1 << coreIndex)) != 0;
            boolean isOnline = (coreStateMask[coreIndex] & CORE_OFFLINE) == 0;

            if (!isFree || !isOnline) {
                allocationFailures.incrementAndGet();
                return false;
            }

            coreMask &= ~(1 << coreIndex);
            coreStateMask[coreIndex] &= ~CORE_FREE;
            coreStateMask[coreIndex] |=  CORE_BUSY;
            taskCoreMap.put(taskId, coreIndex);
            totalAllocations.incrementAndGet();
            return true;
        } finally {
            coreLock.unlock();
        }
    }

    /**
     * Release a core back to the pool.
     *
     * @return true if the core was successfully released.
     */
    public boolean releaseCore(String taskId) {
        coreLock.lock();
        try {
            Integer coreIndex = taskCoreMap.remove(taskId);
            if (coreIndex == null) return false;

            // Mark core FREE: set the bit in coreMask
            coreMask |= (1 << coreIndex);

            coreStateMask[coreIndex] &= ~CORE_BUSY;
            coreStateMask[coreIndex] |=  CORE_FREE;
            coreLoad[coreIndex] = 0;

            totalDeallocations.incrementAndGet();
            return true;
        } finally {
            coreLock.unlock();
        }
    }

    /* ---------------------------------------------------------------
     *  Core management
     * ------------------------------------------------------------- */

    /** Take a core offline (e.g., for maintenance). */
    public boolean takeCoreOffline(int coreIndex) {
        if (coreIndex < 0 || coreIndex >= totalCores) return false;

        coreLock.lock();
        try {
            // Force free first, then mark offline
            coreMask &= ~(1 << coreIndex);
            coreStateMask[coreIndex] = CORE_OFFLINE;
            coreLoad[coreIndex] = 0;
            return true;
        } finally {
            coreLock.unlock();
        }
    }

    /** Bring a core back online. */
    public boolean bringCoreOnline(int coreIndex) {
        if (coreIndex < 0 || coreIndex >= totalCores) return false;

        coreLock.lock();
        try {
            if ((coreStateMask[coreIndex] & CORE_OFFLINE) == 0) return false; // already online
            coreMask |= (1 << coreIndex);
            coreStateMask[coreIndex] = CORE_FREE;
            return true;
        } finally {
            coreLock.unlock();
        }
    }

    /** Throttle a core (thermal/power management). */
    public void throttleCore(int coreIndex, boolean throttle) {
        if (coreIndex < 0 || coreIndex >= totalCores) return;
        coreLock.lock();
        try {
            if (throttle) {
                coreStateMask[coreIndex] |= CORE_THROTTLED;
            } else {
                coreStateMask[coreIndex] &= ~CORE_THROTTLED;
            }
        } finally {
            coreLock.unlock();
        }
    }

    /* ---------------------------------------------------------------
     *  Load simulation
     * ------------------------------------------------------------- */

    /** Simulate updating the load on a core (0–100 %). */
    public void updateCoreLoad(int coreIndex, int loadPercent) {
        if (coreIndex < 0 || coreIndex >= totalCores) return;
        coreLoad[coreIndex] = Math.max(0, Math.min(100, loadPercent));
    }

    /** Calculate average CPU load across all online cores. */
    public double getAverageCpuLoad() {
        int onlineCores = 0;
        int totalLoad   = 0;
        for (int i = 0; i < totalCores; i++) {
            if ((coreStateMask[i] & CORE_OFFLINE) == 0) {
                totalLoad += coreLoad[i];
                onlineCores++;
            }
        }
        return onlineCores == 0 ? 0.0 : (double) totalLoad / onlineCores;
    }

    /* ---------------------------------------------------------------
     *  Queries
     * ------------------------------------------------------------- */

    public int getFreeCoreCount() {
        return Integer.bitCount(coreMask & ~getOfflineMask());
    }

    public int getBusyCoreCount() {
        return (int) taskCoreMap.values().stream().distinct().count();
    }

    public int getOnlineCoreCount() {
        int offlineCount = 0;
        for (int state : coreStateMask) {
            if ((state & CORE_OFFLINE) != 0) offlineCount++;
        }
        return totalCores - offlineCount;
    }

    public boolean isCoreAvailable(int coreIndex) {
        if (coreIndex < 0 || coreIndex >= totalCores) return false;
        return (coreMask & (1 << coreIndex)) != 0;
    }

    public boolean hasFeature(int featureBit) {
        return (featureFlags & featureBit) != 0;
    }

    public int getCoreForTask(String taskId) {
        return taskCoreMap.getOrDefault(taskId, -1);
    }

    /** Get raw coreMask integer (for diagnostics). */
    public int getCoreMask() {
        return coreMask;
    }

    /** Binary string of coreMask (1 = free, 0 = busy). */
    public String getCoreMaskBinary() {
        return String.format("%" + totalCores + "s",
                Integer.toBinaryString(coreMask)).replace(' ', '0');
    }

    /* ---------------------------------------------------------------
     *  Statistics
     * ------------------------------------------------------------- */

    public CpuStats getStats() {
        return new CpuStats(
                totalCores,
                getOnlineCoreCount(),
                getFreeCoreCount(),
                getBusyCoreCount(),
                getAverageCpuLoad(),
                featureFlags,
                totalAllocations.get(),
                totalDeallocations.get(),
                allocationFailures.get(),
                getCoreMaskBinary(),
                buildFeatureList()
        );
    }

    /* ---------------------------------------------------------------
     *  Private helpers
     * ------------------------------------------------------------- */

    private int getOfflineMask() {
        int offline = 0;
        for (int i = 0; i < totalCores; i++) {
            if ((coreStateMask[i] & CORE_OFFLINE) != 0) {
                offline |= (1 << i);
            }
        }
        return offline;
    }

    private List<String> buildFeatureList() {
        List<String> features = new ArrayList<>();
        if (hasFeature(FEATURE_HYPER_THREAD)) features.add("HYPER_THREAD");
        if (hasFeature(FEATURE_SIMD))         features.add("SIMD");
        if (hasFeature(FEATURE_TURBO_BOOST))  features.add("TURBO_BOOST");
        if (hasFeature(FEATURE_CACHE_L3))     features.add("CACHE_L3");
        if (hasFeature(FEATURE_VIRTUALIZED))  features.add("VIRTUALIZED");
        return features;
    }

    /* ---------------------------------------------------------------
     *  Inner DTO
     * ------------------------------------------------------------- */

    public static class CpuStats {
        public final int totalCores;
        public final int onlineCores;
        public final int freeCores;
        public final int busyCores;
        public final double averageLoad;
        public final int featureFlags;
        public final int totalAllocations;
        public final int totalDeallocations;
        public final int allocationFailures;
        public final String coreMaskBinary;
        public final List<String> features;

        public CpuStats(int totalCores, int onlineCores, int freeCores, int busyCores,
                        double averageLoad, int featureFlags,
                        int totalAllocations, int totalDeallocations,
                        int allocationFailures, String coreMaskBinary, List<String> features) {
            this.totalCores         = totalCores;
            this.onlineCores        = onlineCores;
            this.freeCores          = freeCores;
            this.busyCores          = busyCores;
            this.averageLoad        = averageLoad;
            this.featureFlags       = featureFlags;
            this.totalAllocations   = totalAllocations;
            this.totalDeallocations = totalDeallocations;
            this.allocationFailures = allocationFailures;
            this.coreMaskBinary     = coreMaskBinary;
            this.features           = features;
        }

        @Override
        public String toString() {
            return "CpuStats{cores=" + totalCores +
                   ", online=" + onlineCores +
                   ", free=" + freeCores +
                   ", busy=" + busyCores +
                   ", avgLoad=" + String.format("%.1f%%", averageLoad) +
                   ", mask=" + coreMaskBinary + "}";
        }
    }
}

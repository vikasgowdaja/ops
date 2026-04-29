package com.crud.ops.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PerformanceMonitor — bit-packed health word and system metrics.
 */
class PerformanceMonitorTest {

    private MemoryPoolManager      memoryPool;
    private ResourceAllocatorService allocator;
    private CpuResourceSimulator   cpu;
    private TaskSchedulerService   scheduler;
    private PerformanceMonitor     monitor;

    @BeforeEach
    void setUp() {
        memoryPool = new MemoryPoolManager(10_000);
        allocator  = new ResourceAllocatorService(memoryPool);
        cpu        = new CpuResourceSimulator(4, CpuResourceSimulator.FEATURE_SIMD);
        scheduler  = new TaskSchedulerService();
        monitor    = new PerformanceMonitor(allocator, cpu, scheduler);
    }

    /* ---------------------------------------------------------------
     *  Initial health state
     * ------------------------------------------------------------- */

    @Test
    void testInitialSystemIsHealthy() {
        // Before any snapshot, the health word defaults to ALL-HEALTHY
        assertTrue(monitor.isSystemHealthy());
        assertEquals(PerformanceMonitor.HEALTH_ALL, monitor.getHealthWord());
    }

    @Test
    void testHealthBinaryFormatStartsWith0b() {
        String binary = monitor.getHealthBinary();
        assertTrue(binary.startsWith("0b"), "Expected '0b' prefix, got: " + binary);
    }

    /* ---------------------------------------------------------------
     *  Snapshot
     * ------------------------------------------------------------- */

    @Test
    void testTakeSnapshotReturnsSnapshot() {
        PerformanceMonitor.PerformanceSnapshot snap = monitor.takeSnapshot();
        assertNotNull(snap);
        assertTrue(snap.timestamp > 0);
        assertEquals(1, monitor.getTotalSnapshots());
    }

    @Test
    void testSnapshotIsStoredInHistory() {
        monitor.takeSnapshot();
        monitor.takeSnapshot();
        assertEquals(2, monitor.getHistory().size());
    }

    @Test
    void testSnapshotWithFreshSystemIsHealthy() {
        PerformanceMonitor.PerformanceSnapshot snap = monitor.takeSnapshot();
        // Memory pool is empty, CPU is idle → should be healthy
        assertTrue(snap.isHealthy(), "Fresh system snapshot should be healthy");
    }

    @Test
    void testLastSnapshotIsAvailableAfterTaking() {
        monitor.takeSnapshot();
        assertTrue(monitor.getLastSnapshot().isPresent());
    }

    /* ---------------------------------------------------------------
     *  Health bits — individual flags
     * ------------------------------------------------------------- */

    @Test
    void testAllHealthFlagsSetInHealthySystem() {
        monitor.takeSnapshot();
        int hw = monitor.getHealthWord();
        assertTrue((hw & PerformanceMonitor.HEALTH_MEMORY)        != 0);
        assertTrue((hw & PerformanceMonitor.HEALTH_CPU)           != 0);
        assertTrue((hw & PerformanceMonitor.HEALTH_QUEUE)         != 0);
        assertTrue((hw & PerformanceMonitor.HEALTH_FRAGMENTATION) != 0);
        assertTrue((hw & PerformanceMonitor.HEALTH_LOAD)          != 0);
    }

    @Test
    void testHealthWordAllConstantHasAllBitsSet() {
        int all = PerformanceMonitor.HEALTH_ALL;
        // OR-ing any individual flag into HEALTH_ALL should be idempotent
        assertEquals(all, all | PerformanceMonitor.HEALTH_MEMORY);
        assertEquals(all, all | PerformanceMonitor.HEALTH_CPU);
        assertEquals(all, all | PerformanceMonitor.HEALTH_QUEUE);
        // AND-ing HEALTH_ALL with an individual flag yields that flag (membership check)
        assertEquals(PerformanceMonitor.HEALTH_MEMORY, all & PerformanceMonitor.HEALTH_MEMORY);
        assertEquals(PerformanceMonitor.HEALTH_CPU,    all & PerformanceMonitor.HEALTH_CPU);
    }

    /* ---------------------------------------------------------------
     *  Alerts
     * ------------------------------------------------------------- */

    @Test
    void testNoActiveAlertsInHealthySystem() {
        monitor.takeSnapshot();
        assertEquals(0, monitor.getActiveAlerts().size());
    }

    @Test
    void testTotalAlertsRaisedInitiallyZero() {
        assertEquals(0, monitor.getTotalAlertsRaised());
    }

    /* ---------------------------------------------------------------
     *  System report
     * ------------------------------------------------------------- */

    @Test
    void testGetSystemReportIsNotNull() {
        PerformanceMonitor.SystemReport report = monitor.getSystemReport();
        assertNotNull(report);
        assertNotNull(report.memStats);
        assertNotNull(report.cpuStats);
        assertNotNull(report.queueStats);
    }

    @Test
    void testSystemReportHealthyForFreshSystem() {
        monitor.takeSnapshot();
        PerformanceMonitor.SystemReport report = monitor.getSystemReport();
        assertTrue(report.isHealthy);
    }

    @Test
    void testSystemReportContainsExpectedFields() {
        PerformanceMonitor.SystemReport report = monitor.getSystemReport();
        assertNotNull(report.healthBinary);
        assertNotNull(report.healthDescription);
        assertNotNull(report.alerts);
    }

    /* ---------------------------------------------------------------
     *  History sliding window
     * ------------------------------------------------------------- */

    @Test
    void testHistoryIsLimitedTo60Entries() {
        for (int i = 0; i < 65; i++) monitor.takeSnapshot();
        // Window should be capped at 60
        assertTrue(monitor.getHistory().size() <= 60);
        assertEquals(65, monitor.getTotalSnapshots());
    }

    /* ---------------------------------------------------------------
     *  Health description
     * ------------------------------------------------------------- */

    @Test
    void testHealthDescriptionIsAllHealthyForFreshSystem() {
        monitor.takeSnapshot();
        assertEquals("ALL_HEALTHY", monitor.getHealthDescription());
    }

    /* ---------------------------------------------------------------
     *  Bit constant sanity checks
     * ------------------------------------------------------------- */

    @Test
    void testHealthConstantsAreDistinctBits() {
        int[] flags = {
            PerformanceMonitor.HEALTH_MEMORY,
            PerformanceMonitor.HEALTH_CPU,
            PerformanceMonitor.HEALTH_QUEUE,
            PerformanceMonitor.HEALTH_FRAGMENTATION,
            PerformanceMonitor.HEALTH_LOAD
        };
        // No two flags should overlap
        for (int i = 0; i < flags.length; i++) {
            for (int j = i + 1; j < flags.length; j++) {
                assertEquals(0, flags[i] & flags[j],
                        "Flags at index " + i + " and " + j + " share bits");
            }
        }
    }

    @Test
    void testHealthAllEqualsOrOfAllIndividualFlags() {
        int expected = PerformanceMonitor.HEALTH_MEMORY
                | PerformanceMonitor.HEALTH_CPU
                | PerformanceMonitor.HEALTH_QUEUE
                | PerformanceMonitor.HEALTH_FRAGMENTATION
                | PerformanceMonitor.HEALTH_LOAD;
        assertEquals(expected, PerformanceMonitor.HEALTH_ALL);
    }
}

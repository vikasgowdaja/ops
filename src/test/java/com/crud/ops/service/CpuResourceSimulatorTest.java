package com.crud.ops.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CpuResourceSimulator — bit-level CPU core allocation.
 */
class CpuResourceSimulatorTest {

    private CpuResourceSimulator cpu;

    @BeforeEach
    void setUp() {
        // 4 cores, standard features
        cpu = new CpuResourceSimulator(4, CpuResourceSimulator.FEATURE_HYPER_THREAD
                | CpuResourceSimulator.FEATURE_SIMD);
    }

    /* ---------------------------------------------------------------
     *  Initial state
     * ------------------------------------------------------------- */

    @Test
    void testInitialStateAllCoresFree() {
        assertEquals(4, cpu.getFreeCoreCount());
        assertEquals(4, cpu.getOnlineCoreCount());
        assertEquals(0, cpu.getBusyCoreCount());
    }

    @Test
    void testInitialCoreMaskAllBitsSet() {
        // 4 cores → mask 0b1111 = 15
        assertEquals(0b1111, cpu.getCoreMask());
    }

    @Test
    void testFeatureDetection() {
        assertTrue(cpu.hasFeature(CpuResourceSimulator.FEATURE_HYPER_THREAD));
        assertTrue(cpu.hasFeature(CpuResourceSimulator.FEATURE_SIMD));
        assertFalse(cpu.hasFeature(CpuResourceSimulator.FEATURE_TURBO_BOOST));
    }

    /* ---------------------------------------------------------------
     *  Core allocation
     * ------------------------------------------------------------- */

    @Test
    void testAllocateCoreReducesFreeCores() {
        int core = cpu.allocateCore("task-1");
        assertTrue(core >= 0 && core < 4, "Core index out of range: " + core);
        assertEquals(3, cpu.getFreeCoreCount());
        assertEquals(1, cpu.getBusyCoreCount());
    }

    @Test
    void testAllocateCorePicksLowestFreeCore() {
        // First allocation should get core 0 (LSB trick)
        int core = cpu.allocateCore("task-1");
        assertEquals(0, core);
    }

    @Test
    void testAllocateAllCores() {
        for (int i = 0; i < 4; i++) {
            int c = cpu.allocateCore("task-" + i);
            assertTrue(c >= 0, "Allocation failed for task-" + i);
        }
        assertEquals(0, cpu.getFreeCoreCount());
        assertEquals(4, cpu.getBusyCoreCount());
    }

    @Test
    void testAllocateWhenAllBusyReturnsMinus1() {
        for (int i = 0; i < 4; i++) cpu.allocateCore("task-" + i);
        int result = cpu.allocateCore("task-overflow");
        assertEquals(-1, result);
    }

    @Test
    void testAllocateSpecificCoreByIndex() {
        boolean ok = cpu.allocateCore("task-pin", 2);
        assertTrue(ok);
        assertEquals(2, cpu.getCoreForTask("task-pin"));
        assertFalse(cpu.isCoreAvailable(2));
    }

    @Test
    void testAllocateAlreadyAllocatedCoreReturnsFalse() {
        cpu.allocateCore("task-1", 1);
        boolean ok = cpu.allocateCore("task-2", 1);
        assertFalse(ok);
    }

    /* ---------------------------------------------------------------
     *  Core release
     * ------------------------------------------------------------- */

    @Test
    void testReleaseCoreIncreasesFreeCores() {
        cpu.allocateCore("task-1");
        boolean released = cpu.releaseCore("task-1");
        assertTrue(released);
        assertEquals(4, cpu.getFreeCoreCount());
        assertEquals(0, cpu.getBusyCoreCount());
    }

    @Test
    void testReleaseUnknownTaskReturnsFalse() {
        assertFalse(cpu.releaseCore("no-such-task"));
    }

    @Test
    void testAllocateAfterReleaseSucceeds() {
        cpu.allocateCore("task-1");
        cpu.releaseCore("task-1");
        int core = cpu.allocateCore("task-2");
        assertTrue(core >= 0);
    }

    /* ---------------------------------------------------------------
     *  Core online / offline management
     * ------------------------------------------------------------- */

    @Test
    void testTakeCoreOfflineReducesOnlineCount() {
        cpu.takeCoreOffline(3);
        assertEquals(3, cpu.getOnlineCoreCount());
        // Offline core should not be available
        assertFalse(cpu.isCoreAvailable(3));
    }

    @Test
    void testOfflineCoreCannotBeAllocated() {
        cpu.takeCoreOffline(0);
        // Even though core 0 is offline, allocation should skip it
        int core = cpu.allocateCore("task-1");
        assertNotEquals(0, core); // core 0 must not be assigned
    }

    @Test
    void testBringCoreOnlineRestoresAvailability() {
        cpu.takeCoreOffline(1);
        cpu.bringCoreOnline(1);
        assertEquals(4, cpu.getOnlineCoreCount());
        assertTrue(cpu.isCoreAvailable(1));
    }

    @Test
    void testBringAlreadyOnlineCoreReturnsFalse() {
        assertFalse(cpu.bringCoreOnline(0)); // already online
    }

    /* ---------------------------------------------------------------
     *  Load simulation
     * ------------------------------------------------------------- */

    @Test
    void testUpdateCoreLoadAndAverage() {
        cpu.updateCoreLoad(0, 80);
        cpu.updateCoreLoad(1, 60);
        cpu.updateCoreLoad(2, 40);
        cpu.updateCoreLoad(3, 20);
        double avg = cpu.getAverageCpuLoad();
        assertEquals(50.0, avg, 0.01);
    }

    @Test
    void testLoadClampedAt100() {
        cpu.updateCoreLoad(0, 150); // should clamp to 100
        cpu.updateCoreLoad(1, 0);
        cpu.updateCoreLoad(2, 0);
        cpu.updateCoreLoad(3, 0);
        double avg = cpu.getAverageCpuLoad();
        assertEquals(25.0, avg, 0.01);
    }

    /* ---------------------------------------------------------------
     *  Statistics
     * ------------------------------------------------------------- */

    @Test
    void testStatsReflectCurrentState() {
        cpu.allocateCore("task-1");
        cpu.allocateCore("task-2");

        CpuResourceSimulator.CpuStats stats = cpu.getStats();
        assertEquals(4, stats.totalCores);
        assertEquals(4, stats.onlineCores);
        assertEquals(2, stats.freeCores);
        assertEquals(2, stats.busyCores);
        assertEquals(2, stats.totalAllocations);
        assertEquals(0, stats.allocationFailures);
    }

    @Test
    void testCoreMaskBinaryLength() {
        String binary = cpu.getCoreMaskBinary();
        assertEquals(4, binary.length(), "Binary string should have one char per core");
    }

    /* ---------------------------------------------------------------
     *  Invalid input guard
     * ------------------------------------------------------------- */

    @Test
    void testConstructorRejectsInvalidCoreCount() {
        assertThrows(IllegalArgumentException.class, () -> new CpuResourceSimulator(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new CpuResourceSimulator(33, 0));
    }

    @Test
    void testAllocateSpecificCoreOutOfRangeReturnsFalse() {
        assertFalse(cpu.allocateCore("task-x", -1));
        assertFalse(cpu.allocateCore("task-x", 100));
    }
}

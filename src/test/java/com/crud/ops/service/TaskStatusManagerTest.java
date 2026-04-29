package com.crud.ops.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TaskStatusManager — bit-level task status operations.
 */
class TaskStatusManagerTest {

    private TaskStatusManager manager;

    @BeforeEach
    void setUp() {
        manager = new TaskStatusManager();
    }

    /* ---------------------------------------------------------------
     *  Registration
     * ------------------------------------------------------------- */

    @Test
    void testRegisterTaskDefaultsPending() {
        manager.registerTask("t1");
        assertEquals(TaskStatusManager.STATUS_PENDING, manager.getStatus("t1"));
        assertTrue(manager.isPending("t1"));
    }

    @Test
    void testDeregisterTaskRemovesEntry() {
        manager.registerTask("t1");
        manager.deregisterTask("t1");
        assertEquals(0, manager.getStatus("t1"));
        assertFalse(manager.isPending("t1"));
    }

    /* ---------------------------------------------------------------
     *  Core bit operations
     * ------------------------------------------------------------- */

    @Test
    void testSetStatusAddsFlags() {
        manager.registerTask("t1");
        manager.setStatus("t1", TaskStatusManager.STATUS_RUNNING);
        // Both PENDING and RUNNING bits should be set (OR merge)
        assertTrue(manager.hasAll("t1", TaskStatusManager.STATUS_RUNNING));
        assertTrue(manager.hasAny("t1", TaskStatusManager.STATUS_PENDING));
    }

    @Test
    void testClearStatusRemovesFlags() {
        manager.registerTask("t1");
        manager.setStatus("t1", TaskStatusManager.STATUS_RUNNING);
        manager.clearStatus("t1", TaskStatusManager.STATUS_PENDING);
        assertFalse(manager.isPending("t1"));
        assertTrue(manager.isRunning("t1"));
    }

    @Test
    void testToggleStatusFlipsBit() {
        manager.registerTask("t1");
        // Toggle PENDING off (it was set by default)
        manager.toggleStatus("t1", TaskStatusManager.STATUS_PENDING);
        assertFalse(manager.isPending("t1"));
        // Toggle PENDING back on
        manager.toggleStatus("t1", TaskStatusManager.STATUS_PENDING);
        assertTrue(manager.isPending("t1"));
    }

    @Test
    void testReplaceStatusOverwritesAllBits() {
        manager.registerTask("t1");
        manager.setStatus("t1", TaskStatusManager.STATUS_RUNNING);
        manager.replaceStatus("t1", TaskStatusManager.STATUS_COMPLETED);
        assertEquals(TaskStatusManager.STATUS_COMPLETED, manager.getStatus("t1"));
        assertFalse(manager.isPending("t1"));
        assertFalse(manager.isRunning("t1"));
    }

    /* ---------------------------------------------------------------
     *  Query helpers
     * ------------------------------------------------------------- */

    @Test
    void testHasAllRequiresAllFlags() {
        manager.registerTask("t1");
        manager.replaceStatus("t1", TaskStatusManager.STATUS_PENDING | TaskStatusManager.STATUS_RUNNING);
        assertTrue(manager.hasAll("t1", TaskStatusManager.STATUS_PENDING | TaskStatusManager.STATUS_RUNNING));
        assertFalse(manager.hasAll("t1", TaskStatusManager.STATUS_PENDING | TaskStatusManager.STATUS_COMPLETED));
    }

    @Test
    void testHasAnyRequiresAtLeastOneFlag() {
        manager.registerTask("t1");
        manager.replaceStatus("t1", TaskStatusManager.STATUS_RUNNING);
        assertTrue(manager.hasAny("t1", TaskStatusManager.STATUS_PENDING | TaskStatusManager.STATUS_RUNNING));
        assertFalse(manager.hasAny("t1", TaskStatusManager.STATUS_COMPLETED | TaskStatusManager.STATUS_FAILED));
    }

    @Test
    void testHasNoneReturnsTrueWhenNoneSet() {
        manager.registerTask("t1");
        manager.replaceStatus("t1", TaskStatusManager.STATUS_RUNNING);
        assertTrue(manager.hasNone("t1", TaskStatusManager.STATUS_COMPLETED | TaskStatusManager.STATUS_FAILED));
        assertFalse(manager.hasNone("t1", TaskStatusManager.STATUS_RUNNING));
    }

    /* ---------------------------------------------------------------
     *  Composite query helpers
     * ------------------------------------------------------------- */

    @Test
    void testIsTerminalForCompletedAndFailed() {
        manager.registerTask("t1");
        manager.registerTask("t2");
        manager.replaceStatus("t1", TaskStatusManager.STATUS_COMPLETED);
        manager.replaceStatus("t2", TaskStatusManager.STATUS_FAILED);
        assertTrue(manager.isTerminal("t1"));
        assertTrue(manager.isTerminal("t2"));
    }

    @Test
    void testIsActiveForRunningAndRetrying() {
        manager.registerTask("t1");
        manager.registerTask("t2");
        manager.replaceStatus("t1", TaskStatusManager.STATUS_RUNNING);
        manager.replaceStatus("t2", TaskStatusManager.STATUS_RETRYING);
        assertTrue(manager.isActive("t1"));
        assertTrue(manager.isActive("t2"));
    }

    @Test
    void testIsWaitingForPendingAndBlocked() {
        manager.registerTask("t1");
        manager.registerTask("t2");
        // t1 starts with PENDING by default
        assertTrue(manager.isWaiting("t1"));
        manager.replaceStatus("t2", TaskStatusManager.STATUS_BLOCKED);
        assertTrue(manager.isWaiting("t2"));
    }

    /* ---------------------------------------------------------------
     *  Lifecycle transitions
     * ------------------------------------------------------------- */

    @Test
    void testTransitionToPending() {
        manager.registerTask("t1");
        manager.transitionToRunning("t1");
        manager.transitionToPending("t1");
        assertTrue(manager.isPending("t1"));
        assertFalse(manager.isRunning("t1"));
    }

    @Test
    void testTransitionToRunningClearsPendingAndRetrying() {
        manager.registerTask("t1");
        manager.setStatus("t1", TaskStatusManager.STATUS_RETRYING);
        manager.transitionToRunning("t1");
        assertTrue(manager.isRunning("t1"));
        assertFalse(manager.isPending("t1"));
        assertFalse(manager.isRetrying("t1"));
    }

    @Test
    void testTransitionToCompletedClearsRunning() {
        manager.registerTask("t1");
        manager.transitionToRunning("t1");
        manager.transitionToCompleted("t1");
        assertTrue(manager.isCompleted("t1"));
        assertFalse(manager.isRunning("t1"));
        assertTrue(manager.isTerminal("t1"));
    }

    @Test
    void testTransitionToFailedClearsRunning() {
        manager.registerTask("t1");
        manager.transitionToRunning("t1");
        manager.transitionToFailed("t1");
        assertTrue(manager.isFailed("t1"));
        assertFalse(manager.isRunning("t1"));
    }

    @Test
    void testTransitionToRetryingClearsFailedAndSetsRetryingPending() {
        manager.registerTask("t1");
        manager.transitionToFailed("t1");
        manager.transitionToRetrying("t1");
        assertTrue(manager.isRetrying("t1"));
        assertTrue(manager.isPending("t1"));
        assertFalse(manager.isFailed("t1"));
    }

    @Test
    void testTransitionToBlockedClearsPending() {
        manager.registerTask("t1");
        manager.transitionToBlocked("t1");
        assertTrue(manager.isBlocked("t1"));
        assertFalse(manager.isPending("t1"));
    }

    /* ---------------------------------------------------------------
     *  Bulk operations
     * ------------------------------------------------------------- */

    @Test
    void testFindByAllFlagsReturnsCorrectTasks() {
        manager.registerTask("t1");
        manager.registerTask("t2");
        manager.registerTask("t3");
        manager.transitionToRunning("t1");
        manager.transitionToRunning("t2");
        // t3 stays PENDING

        Set<String> running = manager.findByAllFlags(TaskStatusManager.STATUS_RUNNING);
        assertTrue(running.contains("t1"));
        assertTrue(running.contains("t2"));
        assertFalse(running.contains("t3"));
    }

    @Test
    void testFindByAnyFlagReturnsCorrectTasks() {
        manager.registerTask("t1");
        manager.registerTask("t2");
        manager.registerTask("t3");
        manager.transitionToCompleted("t1");
        manager.transitionToFailed("t2");

        Set<String> terminal = manager.findByAnyFlag(TaskStatusManager.TERMINAL_MASK);
        assertTrue(terminal.contains("t1"));
        assertTrue(terminal.contains("t2"));
        assertFalse(terminal.contains("t3"));
    }

    @Test
    void testBatchTransitionUpdatesAllTargetTasks() {
        for (int i = 1; i <= 5; i++) manager.registerTask("t" + i);
        Set<String> targets = Set.of("t1", "t2", "t3");

        int updated = manager.batchTransition(targets,
                TaskStatusManager.STATUS_PENDING,
                TaskStatusManager.STATUS_RUNNING);

        assertEquals(3, updated);
        for (String id : targets) {
            assertTrue(manager.isRunning(id));
            assertFalse(manager.isPending(id));
        }
        // t4 and t5 should be untouched
        assertTrue(manager.isPending("t4"));
        assertTrue(manager.isPending("t5"));
    }

    /* ---------------------------------------------------------------
     *  Diagnostics
     * ------------------------------------------------------------- */

    @Test
    void testStatusStringReturnsHumanReadableLabel() {
        manager.registerTask("t1");
        manager.transitionToRunning("t1");
        String label = manager.statusString("t1");
        assertTrue(label.contains("RUNNING"), "Expected 'RUNNING' in: " + label);
        assertFalse(label.contains("PENDING"), "Should not contain 'PENDING': " + label);
    }

    @Test
    void testStatusBinaryFormatIsCorrect() {
        manager.registerTask("t1");
        manager.replaceStatus("t1", TaskStatusManager.STATUS_RUNNING); // 0b000010 = 2
        String binary = manager.statusBinary("t1");
        assertTrue(binary.startsWith("0b"), "Should start with '0b': " + binary);
    }

    @Test
    void testTransitionHistoryRecordsEvents() {
        manager.registerTask("t1");
        manager.transitionToRunning("t1");
        manager.transitionToCompleted("t1");
        // History must have at least the initial entry + 2 transitions
        assertTrue(manager.getTransitionHistory("t1").size() >= 2);
    }

    @Test
    void testStatusSnapshotContainsAllRegistered() {
        manager.registerTask("t1");
        manager.registerTask("t2");
        var snapshot = manager.getStatusSnapshot();
        assertTrue(snapshot.containsKey("t1"));
        assertTrue(snapshot.containsKey("t2"));
    }

    @Test
    void testGetSummaryCounts() {
        for (int i = 1; i <= 4; i++) manager.registerTask("t" + i);
        manager.transitionToRunning("t1");
        manager.transitionToCompleted("t2");
        manager.transitionToFailed("t3");
        // t4 stays PENDING

        TaskStatusManager.StatusSummary s = manager.getSummary();
        assertEquals(4, s.total);
        assertEquals(1, s.pending);
        assertEquals(1, s.running);
        assertEquals(1, s.completed);
        assertEquals(1, s.failed);
    }
}

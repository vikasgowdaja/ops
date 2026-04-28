package com.crud.ops.service;

import com.crud.ops.model.MemoryBlock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MemoryPoolManager.
 * 
 * Test scenarios:
 * - Basic allocation and deallocation
 * - Fragmentation detection
 * - Coalescing of adjacent blocks
 * - Edge cases (insufficient memory, invalid inputs)
 */
public class MemoryPoolManagerTest {
    
    private MemoryPoolManager memoryPoolManager;

    @BeforeEach
    public void setUp() {
        memoryPoolManager = new MemoryPoolManager(1000); // 1KB pool
    }

    @Test
    public void testAllocateMemory() {
        MemoryBlock block = memoryPoolManager.allocate(100);
        
        assertNotNull(block);
        assertEquals(100, block.getSize());
        assertFalse(block.isFree());
        assertEquals(100, memoryPoolManager.getAllocatedMemory());
        assertEquals(900, memoryPoolManager.getTotalAvailableMemory());
    }

    @Test
    public void testMultipleAllocations() {
        MemoryBlock block1 = memoryPoolManager.allocate(200);
        MemoryBlock block2 = memoryPoolManager.allocate(300);
        MemoryBlock block3 = memoryPoolManager.allocate(150);
        
        assertNotNull(block1);
        assertNotNull(block2);
        assertNotNull(block3);
        assertEquals(650, memoryPoolManager.getAllocatedMemory());
        assertEquals(350, memoryPoolManager.getTotalAvailableMemory());
    }

    @Test
    public void testAllocationFailure() {
        MemoryBlock block = memoryPoolManager.allocate(1500); // More than total pool
        
        assertNull(block);
        assertEquals(0, memoryPoolManager.getAllocatedMemory());
    }

    @Test
    public void testDeallocateMemory() {
        MemoryBlock block = memoryPoolManager.allocate(100);
        assertNotNull(block);
        
        boolean released = memoryPoolManager.deallocate(block.getStartAddress());
        
        assertTrue(released);
        assertEquals(0, memoryPoolManager.getAllocatedMemory());
        assertEquals(1000, memoryPoolManager.getTotalAvailableMemory());
    }

    @Test
    public void testDeallocateNonExistentBlock() {
        boolean released = memoryPoolManager.deallocate(9999); // Invalid address
        
        assertFalse(released);
    }

    @Test
    public void testFragmentation() {
        // Allocate and release to create fragmentation
        MemoryBlock block1 = memoryPoolManager.allocate(100);
        MemoryBlock block2 = memoryPoolManager.allocate(100);
        MemoryBlock block3 = memoryPoolManager.allocate(100);
        
        // Release middle block to create fragmentation
        memoryPoolManager.deallocate(block2.getStartAddress());
        
        double fragmentation = memoryPoolManager.detectFragmentation();
        assertTrue(fragmentation > 0, "Fragmentation should be detected");
    }

    @Test
    public void testCoalescingOnDeallocate() {
        MemoryBlock block1 = memoryPoolManager.allocate(100);
        MemoryBlock block2 = memoryPoolManager.allocate(100);
        MemoryBlock block3 = memoryPoolManager.allocate(100);
        
        // Deallocate block1 and block3 (adjacent when released)
        memoryPoolManager.deallocate(block1.getStartAddress());
        
        // After deallocating block2, block1 and block3 should coalesce
        memoryPoolManager.deallocate(block2.getStartAddress());
        
        // The free memory should be coalesced into one large block
        double fragmentation = memoryPoolManager.detectFragmentation();
        assertEquals(0.0, fragmentation, "All free memory should be coalesced");
    }

    @Test
    public void testDefragmentation() {
        // Create fragmented memory
        MemoryBlock block1 = memoryPoolManager.allocate(100);
        MemoryBlock block2 = memoryPoolManager.allocate(100);
        MemoryBlock block3 = memoryPoolManager.allocate(100);
        MemoryBlock block4 = memoryPoolManager.allocate(100);
        
        memoryPoolManager.deallocate(block2.getStartAddress());
        memoryPoolManager.deallocate(block4.getStartAddress());
        
        double fragmentationBefore = memoryPoolManager.detectFragmentation();
        assertTrue(fragmentationBefore > 0);
        
        memoryPoolManager.defragment();
        
        double fragmentationAfter = memoryPoolManager.detectFragmentation();
        // After defragmentation, fragmentation should be reduced or zero
        assertTrue(fragmentationAfter <= fragmentationBefore);
    }

    @Test
    public void testMemoryPoolStats() {
        memoryPoolManager.allocate(200);
        memoryPoolManager.allocate(300);
        
        MemoryPoolManager.MemoryPoolStats stats = memoryPoolManager.getStats();
        
        assertNotNull(stats);
        assertEquals(1000, stats.totalMemory);
        assertEquals(500, stats.allocatedMemory);
        assertEquals(500, stats.availableMemory);
        assertEquals(2, stats.allocatedBlocks);
        assertEquals(1, stats.freeBlocks);
    }

    @Test
    public void testIsFragmented() {
        // Create significant fragmentation
        for (int i = 0; i < 20; i++) {
            MemoryBlock block = memoryPoolManager.allocate(10);
            if (i % 2 == 0) {
                memoryPoolManager.deallocate(block.getStartAddress());
            }
        }
        
        boolean isFragmented = memoryPoolManager.isFragmented();
        assertTrue(isFragmented, "Memory should be fragmented after alternating alloc/dealloc");
    }

    @Test
    public void testInvalidAllocationSize() {
        MemoryBlock block = memoryPoolManager.allocate(-100);
        assertNull(block);
        
        block = memoryPoolManager.allocate(0);
        assertNull(block);
    }

    @Test
    public void testMemoryBlockSnapshot() {
        memoryPoolManager.allocate(100);
        memoryPoolManager.allocate(200);
        
        var blocks = memoryPoolManager.getMemoryBlocksSnapshot();
        
        assertNotNull(blocks);
        assertEquals(3, blocks.size()); // 2 allocated + 1 free
    }

    @Test
    public void testComplexScenario() {
        // Simulate complex task lifecycle
        MemoryBlock[] blocks = new MemoryBlock[5];
        
        // Allocate for 5 tasks
        for (int i = 0; i < 5; i++) {
            blocks[i] = memoryPoolManager.allocate(150);
            assertNotNull(blocks[i]);
        }
        
        assertEquals(750, memoryPoolManager.getAllocatedMemory());
        
        // Release even-indexed tasks
        for (int i = 0; i < 5; i += 2) {
            assertTrue(memoryPoolManager.deallocate(blocks[i].getStartAddress()));
        }
        
        assertEquals(300, memoryPoolManager.getAllocatedMemory());
        assertEquals(700, memoryPoolManager.getTotalAvailableMemory());
        
        // Allocate new task - should reuse fragmented space
        MemoryBlock newBlock = memoryPoolManager.allocate(200);
        assertNotNull(newBlock);
    }

    @Test
    public void testConcurrentAllocationScenario() throws InterruptedException {
        // Simulate concurrent allocations
        Thread[] threads = new Thread[5];
        
        for (int i = 0; i < 5; i++) {
            final int taskId = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 10; j++) {
                    MemoryBlock block = memoryPoolManager.allocate(10);
                    if (block != null) {
                        memoryPoolManager.deallocate(block.getStartAddress());
                    }
                }
            });
            threads[i].start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        // After concurrent operations, memory should be in valid state
        MemoryPoolManager.MemoryPoolStats stats = memoryPoolManager.getStats();
        assertEquals(1000, stats.totalMemory);
        assertTrue(stats.allocatedMemory <= stats.totalMemory);
    }
}

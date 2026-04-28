package com.crud.ops.service;

import com.crud.ops.model.MemoryBlock;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Custom Memory Pool Manager - simulates OS-level memory management.
 * 
 * Features:
 * - Allocate memory blocks for tasks
 * - Release/deallocate memory blocks
 * - Detect and report fragmentation
 * - Thread-safe operations
 * 
 * Algorithms:
 * - First Fit: allocate to first available block
 * - Coalescing: merge adjacent free blocks (reduces fragmentation)
 */
@Service
public class MemoryPoolManager {
    private static final int DEFAULT_POOL_SIZE = 10000; // 10KB total memory
    private static final int FRAGMENTATION_THRESHOLD = 30; // % threshold

    private List<MemoryBlock> memoryBlocks;
    private int totalMemory;
    private int allocatedMemory;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public MemoryPoolManager() {
        this(DEFAULT_POOL_SIZE);
    }

    public MemoryPoolManager(int poolSize) {
        this.totalMemory = poolSize;
        this.allocatedMemory = 0;
        this.memoryBlocks = new ArrayList<>();
        
        // Initialize with one large free block
        memoryBlocks.add(new MemoryBlock(0, poolSize, true));
    }

    /**
     * Allocate memory for a task using First Fit algorithm.
     * 
     * @param size Size of memory to allocate
     * @return MemoryBlock if successful, null if insufficient memory
     */
    public MemoryBlock allocate(int size) {
        if (size <= 0 || size > getTotalAvailableMemory()) {
            return null;
        }

        lock.writeLock().lock();
        try {
            // First Fit: find first free block large enough
            for (int i = 0; i < memoryBlocks.size(); i++) {
                MemoryBlock block = memoryBlocks.get(i);
                if (block.isFree() && block.getSize() >= size) {
                    return allocateFromBlock(i, size);
                }
            }
            return null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Allocate from a specific block, splitting if necessary.
     */
    private MemoryBlock allocateFromBlock(int blockIndex, int requestedSize) {
        MemoryBlock block = memoryBlocks.get(blockIndex);
        
        // Create allocated block
        MemoryBlock allocated = new MemoryBlock(block.getStartAddress(), requestedSize, false);
        this.allocatedMemory += requestedSize;

        // If block is larger than requested, split it
        if (block.getSize() > requestedSize) {
            int remainingSize = block.getSize() - requestedSize;
            MemoryBlock remaining = new MemoryBlock(
                    block.getStartAddress() + requestedSize,
                    remainingSize,
                    true
            );
            memoryBlocks.set(blockIndex, allocated);
            memoryBlocks.add(blockIndex + 1, remaining);
        } else {
            // Exact fit
            memoryBlocks.set(blockIndex, allocated);
        }

        return allocated;
    }

    /**
     * Deallocate/Release memory block.
     * Includes coalescing of adjacent free blocks to reduce fragmentation.
     * 
     * @param startAddress Start address of block to free
     * @return true if successful, false if block not found
     */
    public boolean deallocate(int startAddress) {
        lock.writeLock().lock();
        try {
            for (int i = 0; i < memoryBlocks.size(); i++) {
                MemoryBlock block = memoryBlocks.get(i);
                if (block.getStartAddress() == startAddress && !block.isFree()) {
                    this.allocatedMemory -= block.getSize();
                    block.setFree(true);
                    coalesceAdjacentBlocks(i);
                    return true;
                }
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Coalescing: merge adjacent free blocks to reduce fragmentation.
     */
    private void coalesceAdjacentBlocks(int index) {
        // Merge with next block if it's free
        if (index + 1 < memoryBlocks.size()) {
            MemoryBlock current = memoryBlocks.get(index);
            MemoryBlock next = memoryBlocks.get(index + 1);
            
            if (next.isFree() && current.getEndAddress() == next.getStartAddress()) {
                current.setSize(current.getSize() + next.getSize());
                memoryBlocks.remove(index + 1);
            }
        }

        // Merge with previous block if it's free
        if (index > 0) {
            MemoryBlock current = memoryBlocks.get(index);
            MemoryBlock previous = memoryBlocks.get(index - 1);
            
            if (previous.isFree() && previous.getEndAddress() == current.getStartAddress()) {
                previous.setSize(previous.getSize() + current.getSize());
                memoryBlocks.remove(index);
            }
        }
    }

    /**
     * Detect fragmentation - calculate fragmentation ratio.
     * External Fragmentation = (Total Free Memory - Largest Free Block) / Total Free Memory
     * 
     * @return Fragmentation percentage (0-100)
     */
    public double detectFragmentation() {
        lock.readLock().lock();
        try {
            int totalFreeMemory = getTotalAvailableMemory();
            if (totalFreeMemory == 0) {
                return 0.0;
            }

            int largestFreeBlock = 0;
            for (MemoryBlock block : memoryBlocks) {
                if (block.isFree()) {
                    largestFreeBlock = Math.max(largestFreeBlock, block.getSize());
                }
            }

            // External fragmentation = (total free - largest free) / total free * 100
            // If all free memory is in one block, fragmentation = 0%
            // If free memory is scattered, fragmentation approaches 100%
            int fragmentedMemory = totalFreeMemory - largestFreeBlock;
            return ((double) fragmentedMemory / totalFreeMemory) * 100;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get available free memory in the pool.
     */
    public int getTotalAvailableMemory() {
        lock.readLock().lock();
        try {
            return totalMemory - allocatedMemory;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get total allocated memory.
     */
    public int getAllocatedMemory() {
        lock.readLock().lock();
        try {
            return allocatedMemory;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get memory pool statistics.
     */
    public MemoryPoolStats getStats() {
        lock.readLock().lock();
        try {
            int freeBlocks = 0;
            int allocatedBlocks = 0;
            int largestFreeBlock = 0;

            for (MemoryBlock block : memoryBlocks) {
                if (block.isFree()) {
                    freeBlocks++;
                    largestFreeBlock = Math.max(largestFreeBlock, block.getSize());
                } else {
                    allocatedBlocks++;
                }
            }

            return new MemoryPoolStats(
                    totalMemory,
                    allocatedMemory,
                    getTotalAvailableMemory(),
                    freeBlocks,
                    allocatedBlocks,
                    largestFreeBlock,
                    detectFragmentation()
            );
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get snapshot of all memory blocks (for debugging/monitoring).
     */
    public List<MemoryBlock> getMemoryBlocksSnapshot() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(memoryBlocks);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Check if fragmentation is critical.
     */
    public boolean isFragmented() {
        return detectFragmentation() > FRAGMENTATION_THRESHOLD;
    }

    /**
     * Defragment memory by coalescing all adjacent free blocks.
     * This is a maintenance operation that should be called periodically.
     */
    public void defragment() {
        lock.writeLock().lock();
        try {
            boolean changed = true;
            while (changed) {
                changed = false;
                for (int i = 0; i < memoryBlocks.size() - 1; i++) {
                    MemoryBlock current = memoryBlocks.get(i);
                    MemoryBlock next = memoryBlocks.get(i + 1);
                    
                    if (current.isFree() && next.isFree() && 
                        current.getEndAddress() == next.getStartAddress()) {
                        current.setSize(current.getSize() + next.getSize());
                        memoryBlocks.remove(i + 1);
                        changed = true;
                    }
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Inner class for memory pool statistics.
     */
    public static class MemoryPoolStats {
        public final int totalMemory;
        public final int allocatedMemory;
        public final int availableMemory;
        public final int freeBlocks;
        public final int allocatedBlocks;
        public final int largestFreeBlock;
        public final double fragmentationPercentage;

        public MemoryPoolStats(int totalMemory, int allocatedMemory, int availableMemory,
                             int freeBlocks, int allocatedBlocks, int largestFreeBlock,
                             double fragmentationPercentage) {
            this.totalMemory = totalMemory;
            this.allocatedMemory = allocatedMemory;
            this.availableMemory = availableMemory;
            this.freeBlocks = freeBlocks;
            this.allocatedBlocks = allocatedBlocks;
            this.largestFreeBlock = largestFreeBlock;
            this.fragmentationPercentage = fragmentationPercentage;
        }

        @Override
        public String toString() {
            return "MemoryPoolStats{" +
                    "totalMemory=" + totalMemory +
                    ", allocatedMemory=" + allocatedMemory +
                    ", availableMemory=" + availableMemory +
                    ", freeBlocks=" + freeBlocks +
                    ", allocatedBlocks=" + allocatedBlocks +
                    ", largestFreeBlock=" + largestFreeBlock +
                    ", fragmentation=" + String.format("%.2f%%", fragmentationPercentage) +
                    '}';
        }
    }
}

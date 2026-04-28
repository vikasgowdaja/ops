package com.crud.ops.model;

/**
 * Represents a block of memory in the resource allocation pool.
 * Mimics low-level memory management concepts from C (malloc/free).
 */
public class MemoryBlock {
    private int startAddress;
    private int size;
    private boolean isFree;
    private long createdAt;
    private long lastModified;

    public MemoryBlock(int startAddress, int size, boolean isFree) {
        this.startAddress = startAddress;
        this.size = size;
        this.isFree = isFree;
        this.createdAt = System.currentTimeMillis();
        this.lastModified = System.currentTimeMillis();
    }

    // Getters and Setters
    public int getStartAddress() {
        return startAddress;
    }

    public void setStartAddress(int startAddress) {
        this.startAddress = startAddress;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public boolean isFree() {
        return isFree;
    }

    public void setFree(boolean free) {
        isFree = free;
        this.lastModified = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getLastModified() {
        return lastModified;
    }

    /**
     * Get the end address of this memory block.
     */
    public int getEndAddress() {
        return startAddress + size;
    }

    @Override
    public String toString() {
        return "MemoryBlock{" +
                "startAddress=" + startAddress +
                ", size=" + size +
                ", isFree=" + isFree +
                ", endAddress=" + getEndAddress() +
                '}';
    }
}

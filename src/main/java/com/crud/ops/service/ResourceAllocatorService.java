package com.crud.ops.service;

import com.crud.ops.model.MemoryBlock;
import com.crud.ops.model.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resource Allocator Service - manages resource allocation for tasks.
 * 
 * Responsibilities:
 * - Allocate resources (memory) for new tasks
 * - Release resources when tasks complete
 * - Track resource usage per task
 * - Monitor system health (fragmentation, allocation efficiency)
 * - Handle failure scenarios (resource exhaustion, allocation failures)
 */
@Service
public class ResourceAllocatorService {
    private final MemoryPoolManager memoryPoolManager;
    private final Map<String, Resource> resourceMap; // resourceId -> Resource
    private final Map<String, List<String>> taskResourceMap; // taskId -> List of resourceIds

    @Autowired
    public ResourceAllocatorService(MemoryPoolManager memoryPoolManager) {
        this.memoryPoolManager = memoryPoolManager;
        this.resourceMap = new ConcurrentHashMap<>();
        this.taskResourceMap = new ConcurrentHashMap<>();
    }

    /**
     * Allocate resources for a task.
     * 
     * @param taskId ID of the task requesting resources
     * @param requiredMemory Size of memory needed
     * @return Resource object if successful, null if allocation failed
     */
    public Resource allocateResourceForTask(String taskId, int requiredMemory) {
        // Allocate memory from pool
        MemoryBlock memoryBlock = memoryPoolManager.allocate(requiredMemory);
        
        if (memoryBlock == null) {
            // Allocation failed - insufficient memory
            return null;
        }

        // Create resource object
        Resource resource = new Resource(
                memoryBlock.getStartAddress(),
                memoryBlock.getSize(),
                taskId
        );
        resource.setStatus(Resource.ResourceStatus.ALLOCATED);

        // Track resource
        resourceMap.put(resource.getResourceId(), resource);
        taskResourceMap.computeIfAbsent(taskId, k -> new ArrayList<>())
                .add(resource.getResourceId());

        return resource;
    }

    /**
     * Release resources allocated for a task.
     * 
     * @param taskId ID of the task
     * @return true if all resources released successfully, false otherwise
     */
    public boolean releaseResourcesForTask(String taskId) {
        List<String> resourceIds = taskResourceMap.get(taskId);
        
        if (resourceIds == null || resourceIds.isEmpty()) {
            return true; // No resources to release
        }

        boolean allReleased = true;
        for (String resourceId : new ArrayList<>(resourceIds)) {
            Resource resource = resourceMap.get(resourceId);
            if (resource != null) {
                if (!releaseResource(resourceId)) {
                    allReleased = false;
                }
            }
        }

        taskResourceMap.remove(taskId);
        return allReleased;
    }

    /**
     * Release a specific resource.
     * 
     * @param resourceId ID of the resource to release
     * @return true if successful, false otherwise
     */
    public boolean releaseResource(String resourceId) {
        Resource resource = resourceMap.get(resourceId);
        
        if (resource == null) {
            return false;
        }

        // Deallocate from memory pool
        boolean deallocated = memoryPoolManager.deallocate(resource.getMemoryStartAddress());
        
        if (deallocated) {
            resource.setStatus(Resource.ResourceStatus.RELEASED);
            resourceMap.remove(resourceId);
            
            // Remove from task map
            List<String> taskResources = taskResourceMap.get(resource.getTaskId());
            if (taskResources != null) {
                taskResources.remove(resourceId);
            }
            
            return true;
        }

        resource.setStatus(Resource.ResourceStatus.FAILED);
        return false;
    }

    /**
     * Get resource by resource ID.
     */
    public Resource getResource(String resourceId) {
        return resourceMap.get(resourceId);
    }

    /**
     * Get all resources allocated for a task.
     */
    public List<Resource> getTaskResources(String taskId) {
        List<String> resourceIds = taskResourceMap.get(taskId);
        if (resourceIds == null) {
            return Collections.emptyList();
        }

        List<Resource> resources = new ArrayList<>();
        for (String resourceId : resourceIds) {
            Resource resource = resourceMap.get(resourceId);
            if (resource != null) {
                resources.add(resource);
            }
        }
        return resources;
    }

    /**
     * Get total resources allocated.
     */
    public int getTotalAllocatedResources() {
        return resourceMap.size();
    }

    /**
     * Get system memory stats.
     */
    public MemoryPoolManager.MemoryPoolStats getMemoryStats() {
        return memoryPoolManager.getStats();
    }

    /**
     * Check if memory is fragmented.
     */
    public boolean isMemoryFragmented() {
        return memoryPoolManager.isFragmented();
    }

    /**
     * Defragment memory (maintenance operation).
     */
    public void defragmentMemory() {
        memoryPoolManager.defragment();
    }

    /**
     * Get allocation report (for monitoring/debugging).
     */
    public AllocationReport getAllocationReport() {
        MemoryPoolManager.MemoryPoolStats stats = memoryPoolManager.getStats();
        
        return new AllocationReport(
                stats.totalMemory,
                stats.allocatedMemory,
                stats.availableMemory,
                stats.fragmentationPercentage,
                resourceMap.size(),
                taskResourceMap.size(),
                memoryPoolManager.getMemoryBlocksSnapshot()
        );
    }

    /**
     * Inner class for allocation report.
     */
    public static class AllocationReport {
        public final int totalMemory;
        public final int allocatedMemory;
        public final int availableMemory;
        public final double fragmentationPercentage;
        public final int totalResources;
        public final int totalTasks;
        public final List<MemoryBlock> memoryBlocks;

        public AllocationReport(int totalMemory, int allocatedMemory, int availableMemory,
                              double fragmentationPercentage, int totalResources,
                              int totalTasks, List<MemoryBlock> memoryBlocks) {
            this.totalMemory = totalMemory;
            this.allocatedMemory = allocatedMemory;
            this.availableMemory = availableMemory;
            this.fragmentationPercentage = fragmentationPercentage;
            this.totalResources = totalResources;
            this.totalTasks = totalTasks;
            this.memoryBlocks = memoryBlocks;
        }

        @Override
        public String toString() {
            return "AllocationReport{" +
                    "totalMemory=" + totalMemory +
                    ", allocatedMemory=" + allocatedMemory +
                    ", availableMemory=" + availableMemory +
                    ", fragmentation=" + String.format("%.2f%%", fragmentationPercentage) +
                    ", totalResources=" + totalResources +
                    ", totalTasks=" + totalTasks +
                    '}';
        }
    }
}

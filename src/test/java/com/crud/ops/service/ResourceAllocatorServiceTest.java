package com.crud.ops.service;

import com.crud.ops.model.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ResourceAllocatorService.
 * 
 * Test scenarios:
 * - Allocating resources for tasks
 * - Releasing resources
 * - Tracking resource usage
 * - Monitoring system health
 */
public class ResourceAllocatorServiceTest {
    
    private ResourceAllocatorService resourceAllocatorService;
    private MemoryPoolManager memoryPoolManager;

    @BeforeEach
    public void setUp() {
        memoryPoolManager = new MemoryPoolManager(5000); // 5KB pool
        resourceAllocatorService = new ResourceAllocatorService(memoryPoolManager);
    }

    @Test
    public void testAllocateResourceForTask() {
        Resource resource = resourceAllocatorService.allocateResourceForTask("task-1", 500);
        
        assertNotNull(resource);
        assertEquals("task-1", resource.getTaskId());
        assertEquals(500, resource.getMemorySize());
        assertEquals(Resource.ResourceStatus.ALLOCATED, resource.getStatus());
    }

    @Test
    public void testAllocateMultipleResourcesForTask() {
        Resource resource1 = resourceAllocatorService.allocateResourceForTask("task-1", 300);
        Resource resource2 = resourceAllocatorService.allocateResourceForTask("task-1", 200);
        
        assertNotNull(resource1);
        assertNotNull(resource2);
        assertNotEquals(resource1.getResourceId(), resource2.getResourceId());
        
        List<Resource> taskResources = resourceAllocatorService.getTaskResources("task-1");
        assertEquals(2, taskResources.size());
    }

    @Test
    public void testAllocateFailureInsufficientMemory() {
        Resource resource = resourceAllocatorService.allocateResourceForTask("task-1", 6000);
        
        assertNull(resource);
    }

    @Test
    public void testReleaseResourceForTask() {
        resourceAllocatorService.allocateResourceForTask("task-1", 500);
        
        boolean released = resourceAllocatorService.releaseResourcesForTask("task-1");
        
        assertTrue(released);
        List<Resource> taskResources = resourceAllocatorService.getTaskResources("task-1");
        assertEquals(0, taskResources.size());
    }

    @Test
    public void testReleaseSpecificResource() {
        Resource resource = resourceAllocatorService.allocateResourceForTask("task-1", 500);
        assertNotNull(resource);
        
        boolean released = resourceAllocatorService.releaseResource(resource.getResourceId());
        
        assertTrue(released);
        Resource retrieved = resourceAllocatorService.getResource(resource.getResourceId());
        assertNull(retrieved);
    }

    @Test
    public void testGetTaskResources() {
        resourceAllocatorService.allocateResourceForTask("task-1", 200);
        resourceAllocatorService.allocateResourceForTask("task-1", 300);
        resourceAllocatorService.allocateResourceForTask("task-2", 150);
        
        List<Resource> task1Resources = resourceAllocatorService.getTaskResources("task-1");
        List<Resource> task2Resources = resourceAllocatorService.getTaskResources("task-2");
        
        assertEquals(2, task1Resources.size());
        assertEquals(1, task2Resources.size());
    }

    @Test
    public void testGetMemoryStats() {
        resourceAllocatorService.allocateResourceForTask("task-1", 1000);
        resourceAllocatorService.allocateResourceForTask("task-2", 800);
        
        MemoryPoolManager.MemoryPoolStats stats = resourceAllocatorService.getMemoryStats();
        
        assertNotNull(stats);
        assertEquals(5000, stats.totalMemory);
        assertEquals(1800, stats.allocatedMemory);
        assertEquals(3200, stats.availableMemory);
    }

    @Test
    public void testIsMemoryFragmented() {
        // Create fragmented memory by allocating 10 chunks and releasing alternating ones
        Resource[] resources = new Resource[10];
        for (int i = 0; i < 10; i++) {
            resources[i] = resourceAllocatorService.allocateResourceForTask("task-" + i, 300);
        }
        
        // Release every other resource to create fragmentation
        for (int i = 0; i < 10; i += 2) {
            resourceAllocatorService.releaseResource(resources[i].getResourceId());
        }
        
        boolean isFragmented = resourceAllocatorService.isMemoryFragmented();
        assertTrue(isFragmented, "Memory should be fragmented after alternating allocation/deallocation");
    }

    @Test
    public void testDefragmentMemory() {
        Resource r1 = resourceAllocatorService.allocateResourceForTask("task-1", 200);
        resourceAllocatorService.allocateResourceForTask("task-2", 200);
        Resource r3 = resourceAllocatorService.allocateResourceForTask("task-3", 200);
        
        resourceAllocatorService.releaseResource(r1.getResourceId());
        resourceAllocatorService.releaseResource(r3.getResourceId());
        
        MemoryPoolManager.MemoryPoolStats statsBefore = resourceAllocatorService.getMemoryStats();
        
        resourceAllocatorService.defragmentMemory();
        
        MemoryPoolManager.MemoryPoolStats statsAfter = resourceAllocatorService.getMemoryStats();
        assertTrue(statsAfter.fragmentationPercentage <= statsBefore.fragmentationPercentage);
    }

    @Test
    public void testGetAllocationReport() {
        resourceAllocatorService.allocateResourceForTask("task-1", 500);
        resourceAllocatorService.allocateResourceForTask("task-2", 300);
        
        ResourceAllocatorService.AllocationReport report = resourceAllocatorService.getAllocationReport();
        
        assertNotNull(report);
        assertEquals(5000, report.totalMemory);
        assertEquals(800, report.allocatedMemory);
        assertEquals(4200, report.availableMemory);
        assertEquals(2, report.totalResources);
        assertEquals(2, report.totalTasks);
    }

    @Test
    public void testGetTotalAllocatedResources() {
        resourceAllocatorService.allocateResourceForTask("task-1", 200);
        resourceAllocatorService.allocateResourceForTask("task-1", 300);
        resourceAllocatorService.allocateResourceForTask("task-2", 150);
        
        int totalResources = resourceAllocatorService.getTotalAllocatedResources();
        
        assertEquals(3, totalResources);
    }

    @Test
    public void testReleaseNonExistentTask() {
        boolean released = resourceAllocatorService.releaseResourcesForTask("non-existent-task");
        
        assertTrue(released); // Should return true for non-existent task (nothing to release)
    }

    @Test
    public void testGetNonExistentResource() {
        Resource resource = resourceAllocatorService.getResource("non-existent-resource");
        
        assertNull(resource);
    }

    @Test
    public void testResourceLifecycle() {
        // Allocate
        Resource resource = resourceAllocatorService.allocateResourceForTask("task-1", 300);
        assertNotNull(resource);
        assertEquals(Resource.ResourceStatus.ALLOCATED, resource.getStatus());
        
        // Verify in collection
        Resource retrieved = resourceAllocatorService.getResource(resource.getResourceId());
        assertNotNull(retrieved);
        
        // Release
        boolean released = resourceAllocatorService.releaseResource(resource.getResourceId());
        assertTrue(released);
        
        // Verify removed
        retrieved = resourceAllocatorService.getResource(resource.getResourceId());
        assertNull(retrieved);
    }

    @Test
    public void testMultipleTasksWithMultipleResources() {
        // Task 1 allocates 3 resources
        for (int i = 0; i < 3; i++) {
            resourceAllocatorService.allocateResourceForTask("task-1", 100);
        }
        
        // Task 2 allocates 2 resources
        for (int i = 0; i < 2; i++) {
            resourceAllocatorService.allocateResourceForTask("task-2", 150);
        }
        
        assertEquals(5, resourceAllocatorService.getTotalAllocatedResources());
        assertEquals(3, resourceAllocatorService.getTaskResources("task-1").size());
        assertEquals(2, resourceAllocatorService.getTaskResources("task-2").size());
        
        // Release Task 1
        resourceAllocatorService.releaseResourcesForTask("task-1");
        
        assertEquals(2, resourceAllocatorService.getTotalAllocatedResources());
        assertEquals(0, resourceAllocatorService.getTaskResources("task-1").size());
        assertEquals(2, resourceAllocatorService.getTaskResources("task-2").size());
    }

    @Test
    public void testMemoryPressureScenario() {
        // Simulate high memory pressure - 5KB pool, allocate 4.5KB
        for (int i = 0; i < 9; i++) {
            String taskId = "task-" + i;
            resourceAllocatorService.allocateResourceForTask(taskId, 500); // 500 * 9 = 4500
        }
        
        // Check available memory - should have ~500 bytes left
        int availableMemory = memoryPoolManager.getTotalAvailableMemory();
        assertTrue(availableMemory < 600, "Should have low available memory");
        
        // Try to allocate when memory is scarce
        Resource resource = resourceAllocatorService.allocateResourceForTask("task-new", 1000);
        assertNull(resource, "Should fail to allocate large block when memory is scarce");
        
        // But smaller allocation should work
        resource = resourceAllocatorService.allocateResourceForTask("task-new", 100);
        assertNotNull(resource, "Should be able to allocate smaller block");
    }
}
